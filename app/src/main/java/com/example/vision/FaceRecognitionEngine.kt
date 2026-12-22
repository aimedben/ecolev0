package com.example.vision

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.Shader
import androidx.camera.core.ImageProxy
import com.example.data.local.entity.StudentEntity
import com.example.data.security.BiometricCryptoManager
import com.example.face.FaceDetectorManager
import com.example.face.FaceGeometryInput
import com.example.face.FaceMatcher
import com.example.face.FaceQualityAnalyzer
import com.example.face.FaceQualityEvaluation
import com.example.face.FrameSignalMetrics
import com.example.face.MatchDecision
import com.example.face.QualityIssue
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class FaceMatchResult(
    val student: StudentEntity,
    val confidence: Float
)

enum class FaceQualityStatus(val message: String, val isAcceptable: Boolean) {
    NO_FACE("Placez votre visage dans le cadre", false),
    MULTIPLE_FACES("Un seul élève doit être devant la caméra", false),
    TOO_SMALL("Rapprochez légèrement votre visage", false),
    OFF_CENTER("Centrez votre visage dans l'ovale", false),
    BAD_POSE("Regardez bien droit vers la caméra", false),
    MISSING_LANDMARKS("Éclairage insuffisant ou visage masqué", false),
    READY("Qualité optimale — Prêt pour capture", true)
}

data class FaceQualityAssessment(
    val status: FaceQualityStatus,
    val face: Face? = null
)

data class CanonicalCropGeometry(
    val centerX: Float,
    val centerY: Float,
    val cropSidePx: Float,
    val rollAngleDeg: Float,
    val outputSizePx: Int
)

/**
 * Pure geometry & affine normalization helper:
 * - Expands raw face bounding box with ~18% padding (within 15–20%) into a distance-invariant square ROI
 * - Computes eye-line roll angle from LEFT_EYE / RIGHT_EYE landmarks (with Euler Z fallback)
 * - De-rotates both image crop and 2D facial landmarks to horizontal alignment
 * - Renders cleanly to an exact canonical resolution ([CANONICAL_INPUT_SIZE] = 128x128)
 */
object FaceCropNormalizer {
    const val PADDING_RATIO = 0.18f
    const val CANONICAL_INPUT_SIZE = 128

    fun computeEyeRollDegrees(
        leftEyeX: Float?,
        leftEyeY: Float?,
        rightEyeX: Float?,
        rightEyeY: Float?,
        fallbackEulerZ: Float = 0f
    ): Float {
        if (leftEyeX == null || leftEyeY == null || rightEyeX == null || rightEyeY == null) {
            return fallbackEulerZ.coerceIn(-45f, 45f)
        }
        val (firstX, firstY, secondX, secondY) = if (leftEyeX <= rightEyeX) {
            listOf(leftEyeX, leftEyeY, rightEyeX, rightEyeY)
        } else {
            listOf(rightEyeX, rightEyeY, leftEyeX, leftEyeY)
        }
        val dx = secondX - firstX
        val dy = secondY - firstY
        if (dx < 1f) return fallbackEulerZ.coerceIn(-45f, 45f)
        return Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat().coerceIn(-45f, 45f)
    }

    fun computeCanonicalGeometry(
        box: Rect,
        imageWidth: Int,
        imageHeight: Int,
        rollAngleDeg: Float,
        paddingRatio: Float = PADDING_RATIO,
        outputSizePx: Int = CANONICAL_INPUT_SIZE
    ): CanonicalCropGeometry = computeCanonicalGeometry(
        left = box.left.toFloat(),
        top = box.top.toFloat(),
        right = box.right.toFloat(),
        bottom = box.bottom.toFloat(),
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        rollAngleDeg = rollAngleDeg,
        paddingRatio = paddingRatio,
        outputSizePx = outputSizePx
    )

    fun computeCanonicalGeometry(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        imageWidth: Int,
        imageHeight: Int,
        rollAngleDeg: Float,
        paddingRatio: Float = PADDING_RATIO,
        outputSizePx: Int = CANONICAL_INPUT_SIZE
    ): CanonicalCropGeometry {
        val rawW = (right - left).coerceAtLeast(1f)
        val rawH = (bottom - top).coerceAtLeast(1f)
        val baseSide = maxOf(rawW, rawH)
        val paddedSide = (baseSide * (1f + paddingRatio * 2f))
            .coerceAtMost(maxOf(imageWidth, imageHeight).coerceAtLeast(1) * 1.25f)
            .coerceAtLeast(16f)
        val cx = ((left + right) * 0.5f).coerceIn(0f, imageWidth.coerceAtLeast(1).toFloat())
        val cy = ((top + bottom) * 0.5f).coerceIn(0f, imageHeight.coerceAtLeast(1).toFloat())
        return CanonicalCropGeometry(
            centerX = cx,
            centerY = cy,
            cropSidePx = paddedSide,
            rollAngleDeg = rollAngleDeg,
            outputSizePx = outputSizePx
        )
    }

    fun rotatePoint(
        x: Float,
        y: Float,
        pivotX: Float,
        pivotY: Float,
        angleDeg: Float
    ): Pair<Float, Float> {
        if (abs(angleDeg) < 0.05f) return x to y
        val rad = Math.toRadians(angleDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val dx = x - pivotX
        val dy = y - pivotY
        return (pivotX + dx * cosA - dy * sinA) to (pivotY + dx * sinA + dy * cosA)
    }

    fun cropAndAlignFace(
        source: Bitmap,
        box: Rect,
        leftEye: PointF?,
        rightEye: PointF?,
        fallbackEulerZ: Float
    ): Pair<Bitmap, CanonicalCropGeometry> {
        val rollDeg = computeEyeRollDegrees(
            leftEyeX = leftEye?.x,
            leftEyeY = leftEye?.y,
            rightEyeX = rightEye?.x,
            rightEyeY = rightEye?.y,
            fallbackEulerZ = fallbackEulerZ
        )
        val geom = computeCanonicalGeometry(
            box = box,
            imageWidth = source.width,
            imageHeight = source.height,
            rollAngleDeg = rollDeg
        )
        val outSize = geom.outputSizePx
        val aligned = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val scale = outSize.toFloat() / geom.cropSidePx.coerceAtLeast(1f)
        val matrix = Matrix().apply {
            postTranslate(-geom.centerX, -geom.centerY)
            postRotate(-geom.rollAngleDeg)
            postScale(scale, scale)
            postTranslate(outSize * 0.5f, outSize * 0.5f)
        }
        val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shader.setLocalMatrix(matrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader = shader
        }
        Canvas(aligned).drawRect(0f, 0f, outSize.toFloat(), outSize.toFloat(), paint)
        return aligned to geom
    }
}

/**
 * Pluggable local facial embedding interface.
 * Allows swapping the current encrypted 52-D geometric+luminance descriptor with an embedded
 * TensorFlow Lite (e.g. MobileFaceNet) model without changing CameraX, Matcher, or UI layers.
 */
interface FaceEmbeddingModel {
    val modelVersion: String
    val embeddingDimension: Int
    fun extractDescriptor(bitmap: Bitmap, face: Face): FloatArray
}

class GeometricLuminanceEmbeddingModel : FaceEmbeddingModel {
    override val modelVersion: String = FaceRecognitionEngine.MODEL_VERSION
    override val embeddingDimension: Int = FaceRecognitionEngine.EMBEDDING_DIMENSION

    override fun extractDescriptor(bitmap: Bitmap, face: Face): FloatArray {
        val features = FloatArray(embeddingDimension)

        val rawLeftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rawRightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val rawNose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
        val rawMouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val rawMouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        val rawMouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position
        val rawLeftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
        val rawRightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position

        val box = face.boundingBox
        val (alignedBitmap, geom) = FaceCropNormalizer.cropAndAlignFace(
            source = bitmap,
            box = box,
            leftEye = rawLeftEye,
            rightEye = rawRightEye,
            fallbackEulerZ = face.headEulerAngleZ
        )

        fun alignPoint(p: PointF?): PointF? {
            if (p == null) return null
            val (ax, ay) = FaceCropNormalizer.rotatePoint(
                x = p.x,
                y = p.y,
                pivotX = geom.centerX,
                pivotY = geom.centerY,
                angleDeg = -geom.rollAngleDeg
            )
            return PointF(ax, ay)
        }

        val leftEye = alignPoint(rawLeftEye)
        val rightEye = alignPoint(rawRightEye)
        val nose = alignPoint(rawNose)
        val mouthLeft = alignPoint(rawMouthLeft)
        val mouthRight = alignPoint(rawMouthRight)
        val mouthBottom = alignPoint(rawMouthBottom)
        val leftCheek = alignPoint(rawLeftCheek)
        val rightCheek = alignPoint(rawRightCheek)

        val boxW = box.width().coerceAtLeast(1).toFloat()
        val boxH = box.height().coerceAtLeast(1).toFloat()
        val eyeDist = if (leftEye != null && rightEye != null) {
            hypot(rightEye.x - leftEye.x, rightEye.y - leftEye.y).coerceAtLeast(1f)
        } else {
            boxW * 0.42f
        }

        val geoWeight = 1.6f
        features[0] = (eyeDist / boxW) * geoWeight
        features[1] = (boxW / boxH) * geoWeight
        if (leftEye != null && nose != null) {
            features[2] = (hypot(nose.x - leftEye.x, nose.y - leftEye.y) / eyeDist) * geoWeight
            features[3] = (abs(nose.y - leftEye.y) / boxH) * geoWeight
        }
        if (rightEye != null && nose != null) {
            features[4] = (hypot(nose.x - rightEye.x, nose.y - rightEye.y) / eyeDist) * geoWeight
        }
        if (mouthLeft != null && mouthRight != null) {
            val mouthWidth = hypot(mouthRight.x - mouthLeft.x, mouthRight.y - mouthLeft.y)
            features[5] = (mouthWidth / eyeDist) * geoWeight
            features[6] = (mouthWidth / boxW) * geoWeight
        }
        if (nose != null && mouthBottom != null) {
            features[7] = (hypot(mouthBottom.x - nose.x, mouthBottom.y - nose.y) / eyeDist) * geoWeight
            features[8] = (abs(mouthBottom.y - nose.y) / boxH) * geoWeight
        }
        if (leftEye != null && mouthLeft != null) {
            features[9] = (hypot(mouthLeft.x - leftEye.x, mouthLeft.y - leftEye.y) / eyeDist) * geoWeight
        }
        if (rightEye != null && mouthRight != null) {
            features[10] = (hypot(mouthRight.x - rightEye.x, mouthRight.y - rightEye.y) / eyeDist) * geoWeight
        }
        if (leftCheek != null && rightCheek != null) {
            val cheekWidth = hypot(rightCheek.x - leftCheek.x, rightCheek.y - leftCheek.y)
            features[11] = (cheekWidth / eyeDist) * geoWeight
            features[12] = (cheekWidth / boxW) * geoWeight
        }
        if (leftEye != null && rightEye != null && mouthBottom != null) {
            val midEyeX = (leftEye.x + rightEye.x) / 2f
            val midEyeY = (leftEye.y + rightEye.y) / 2f
            features[13] = (hypot(mouthBottom.x - midEyeX, mouthBottom.y - midEyeY) / eyeDist) * geoWeight
        }
        if (leftCheek != null && nose != null) {
            features[14] = (hypot(nose.x - leftCheek.x, nose.y - leftCheek.y) / eyeDist) * geoWeight
        }
        if (rightCheek != null && nose != null) {
            features[15] = (hypot(nose.x - rightCheek.x, nose.y - rightCheek.y) / eyeDist) * geoWeight
        }

        val patch = try {
            extractCanonicalLuminanceGrid(alignedBitmap, 6)
        } finally {
            if (!alignedBitmap.isRecycled) alignedBitmap.recycle()
        }
        for (i in patch.indices) {
            features[16 + i] = patch[i]
        }

        return l2Normalize(features)
    }

    /**
     * Extracts a zero-mean unit-variance [gridSize]x[gridSize] luminance patch using area averaging
     * over the central canonical face zone of the 128x128 aligned & padded face bitmap.
     */
    private fun extractCanonicalLuminanceGrid(alignedBitmap: Bitmap, gridSize: Int): FloatArray {
        val w = alignedBitmap.width
        val h = alignedBitmap.height
        val padFrac = FaceCropNormalizer.PADDING_RATIO / (1f + 2f * FaceCropNormalizer.PADDING_RATIO)
        val innerLeft = (w * (padFrac * 0.55f)).roundToInt().coerceIn(0, w - gridSize)
        val innerTop = (h * (padFrac * 0.55f)).roundToInt().coerceIn(0, h - gridSize)
        val innerRight = (w - innerLeft).coerceIn(innerLeft + gridSize, w)
        val innerBottom = (h - innerTop).coerceIn(innerTop + gridSize, h)
        val innerW = innerRight - innerLeft
        val innerH = innerBottom - innerTop

        val pixels = IntArray(innerW * innerH)
        alignedBitmap.getPixels(pixels, 0, innerW, innerLeft, innerTop, innerW, innerH)

        val vals = FloatArray(gridSize * gridSize)
        var sum = 0f
        for (gy in 0 until gridSize) {
            val yStart = (gy * innerH) / gridSize
            val yEnd = (((gy + 1) * innerH) / gridSize).coerceAtLeast(yStart + 1)
            for (gx in 0 until gridSize) {
                val xStart = (gx * innerW) / gridSize
                val xEnd = (((gx + 1) * innerW) / gridSize).coerceAtLeast(xStart + 1)
                var cellSum = 0f
                var count = 0
                for (y in yStart until yEnd) {
                    val rowOffset = y * innerW
                    for (x in xStart until xEnd) {
                        val px = pixels[rowOffset + x]
                        val r = (px shr 16) and 0xFF
                        val g = (px shr 8) and 0xFF
                        val b = px and 0xFF
                        cellSum += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                        count++
                    }
                }
                val cellMean = if (count > 0) cellSum / count else 0f
                val idx = gy * gridSize + gx
                vals[idx] = cellMean
                sum += cellMean
            }
        }

        // Remove global mean and dampen linear left-right illumination tilt (side-window glare)
        // so side-lit faces match evenly-lit frontal enrollments while preserving facial structure.
        val mean = sum / vals.size
        for (i in vals.indices) {
            vals[i] = vals[i] - mean
        }
        val halfGrid = (gridSize - 1) * 0.5f
        var xySum = 0f
        var xxSum = 0f
        for (gy in 0 until gridSize) {
            for (gx in 0 until gridSize) {
                val xCentered = gx - halfGrid
                xySum += xCentered * vals[gy * gridSize + gx]
                xxSum += xCentered * xCentered
            }
        }
        if (xxSum > 1e-4f) {
            val tiltSlope = (xySum / xxSum) * 0.72f
            for (gy in 0 until gridSize) {
                for (gx in 0 until gridSize) {
                    val xCentered = gx - halfGrid
                    val idx = gy * gridSize + gx
                    vals[idx] -= tiltSlope * xCentered
                }
            }
        }

        var variance = 0f
        for (i in vals.indices) {
            variance += vals[i] * vals[i]
        }
        val std = sqrt((variance / vals.size).coerceAtLeast(1e-5f))
        for (i in vals.indices) {
            vals[i] = vals[i] / std
        }
        return vals
    }

    private fun l2Normalize(vec: FloatArray): FloatArray {
        var sumSq = 0f
        for (v in vec) sumSq += v * v
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        return FloatArray(vec.size) { i -> vec[i] / norm }
    }
}

/**
 * Coordinates the separate biometric stages without conflating ML Kit detection with identity matching:
 * - [detectorManager]: Google ML Kit Face Detection & Barcode Scanning
 * - [qualityAnalyzer]: Pose, distance, lighting, blur, open-eyes, landmarks & passive anti-spoof verification
 * - [embeddingModel]: Local 52-D canonical aligned biometric descriptor extractor
 * - [matcher]: In-memory cached AES-GCM template matcher
 */
class FaceRecognitionEngine(
    val cryptoManager: BiometricCryptoManager = BiometricCryptoManager(),
    val detectorManager: FaceDetectorManager = FaceDetectorManager(),
    val qualityAnalyzer: FaceQualityAnalyzer = FaceQualityAnalyzer(),
    private val embeddingModel: FaceEmbeddingModel = GeometricLuminanceEmbeddingModel()
) {
    val matcher = FaceMatcher(
        cryptoManager = cryptoManager,
        modelVersion = embeddingModel.modelVersion,
        embeddingDimension = embeddingModel.embeddingDimension
    )

    val faceDetector: FaceDetector
        get() = detectorManager.accurateDetector

    val liveFaceDetector: FaceDetector
        get() = detectorManager.liveDetector

    fun decodeBarcode(imageProxy: ImageProxy): String? =
        detectorManager.decodeBarcode(imageProxy)

    fun decodeBarcode(bitmap: Bitmap): String? =
        detectorManager.decodeBarcode(bitmap)

    suspend fun detectFaces(bitmap: Bitmap): List<Face> {
        val image = InputImage.fromBitmap(bitmap, 0)
        return detectorManager.detectAccurate(image)
    }

    fun evaluateQuality(
        faces: List<Face>,
        imageWidth: Int,
        imageHeight: Int,
        signalMetrics: FrameSignalMetrics? = null,
        requireAllLandmarks: Boolean = true
    ): FaceQualityEvaluation {
        val inputs: List<FaceGeometryInput> = faces.map { face ->
            FaceQualityAnalyzer.fromMlKitFace(face, imageWidth, imageHeight)
        }
        return qualityAnalyzer.evaluate(
            faces = inputs,
            signal = signalMetrics,
            requireAllLandmarks = requireAllLandmarks
        )
    }

    fun evaluateLiveCheckIn(
        faces: List<Face>,
        imageWidth: Int,
        imageHeight: Int,
        signalMetrics: FrameSignalMetrics? = null
    ): FaceQualityEvaluation {
        val inputs: List<FaceGeometryInput> = faces.map { face ->
            FaceQualityAnalyzer.fromMlKitFace(face, imageWidth, imageHeight)
        }
        return qualityAnalyzer.evaluateLiveCheckIn(
            faces = inputs,
            signal = signalMetrics
        )
    }

    fun evaluateFrontalEnrollment(
        faces: List<Face>,
        imageWidth: Int,
        imageHeight: Int,
        signalMetrics: FrameSignalMetrics? = null
    ): FaceQualityEvaluation {
        val inputs: List<FaceGeometryInput> = faces.map { face ->
            FaceQualityAnalyzer.fromMlKitFace(face, imageWidth, imageHeight)
        }
        return qualityAnalyzer.evaluateFrontalEnrollment(
            faces = inputs,
            signal = signalMetrics
        )
    }

    /**
     * Averages multiple rapid frontal samples (e.g. 3–5 consecutive frames) into a single
     * L2-normalized 52-D biometric template compatible with [MODEL_VERSION].
     */
    fun fuseFrontalDescriptors(samples: List<FloatArray>): FloatArray {
        require(samples.isNotEmpty()) { "At least one frontal face sample is required" }
        val dim = embeddingModel.embeddingDimension
        val acc = FloatArray(dim)
        var validCount = 0

        for (sample in samples) {
            if (sample.size != dim) continue
            var sNormSq = 0f
            for (i in 0 until dim) sNormSq += sample[i] * sample[i]
            val sNorm = sqrt(sNormSq)
            if (sNorm <= 1e-6f) continue
            for (i in 0 until dim) {
                acc[i] += sample[i] / sNorm
            }
            validCount++
        }

        if (validCount == 0) {
            return samples.first()
        }

        var sumSq = 0f
        for (i in 0 until dim) {
            acc[i] /= validCount.toFloat()
            sumSq += acc[i] * acc[i]
        }
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        return FloatArray(dim) { i -> acc[i] / norm }
    }

    fun assessFaceQuality(
        faces: List<Face>,
        imageWidth: Int,
        imageHeight: Int
    ): FaceQualityAssessment {
        val eval = evaluateQuality(faces, imageWidth, imageHeight, signalMetrics = null)
        val legacyStatus = when (eval.issue) {
            QualityIssue.NO_FACE -> FaceQualityStatus.NO_FACE
            QualityIssue.MULTIPLE_FACES -> FaceQualityStatus.MULTIPLE_FACES
            QualityIssue.TOO_FAR, QualityIssue.TOO_CLOSE -> FaceQualityStatus.TOO_SMALL
            QualityIssue.OFF_CENTER -> FaceQualityStatus.OFF_CENTER
            QualityIssue.LOOK_STRAIGHT, QualityIssue.PITCH_HEAD, QualityIssue.TILT_HEAD ->
                FaceQualityStatus.BAD_POSE
            QualityIssue.OCCLUDED_LANDMARKS, QualityIssue.EYES_CLOSED, QualityIssue.LOW_LIGHT,
            QualityIssue.BLURRY, QualityIssue.SPOOF_SUSPECTED -> FaceQualityStatus.MISSING_LANDMARKS
            QualityIssue.NONE, QualityIssue.UNSTABLE -> FaceQualityStatus.READY
        }
        return FaceQualityAssessment(legacyStatus, faces.firstOrNull())
    }

    fun extractEncryptedEmbedding(bitmap: Bitmap, face: Face): String {
        val descriptor = extractFaceDescriptor(bitmap, face)
        return cryptoManager.encryptEmbedding(descriptor)
    }

    fun extractFaceDescriptor(bitmap: Bitmap, face: Face): FloatArray =
        embeddingModel.extractDescriptor(bitmap, face)

    fun warmUpCache(students: List<StudentEntity>, requireConsent: Boolean = true) {
        matcher.warmUp(students, requireConsent)
    }

    fun invalidateStudentCache(studentId: Int) {
        matcher.invalidateStudent(studentId)
    }

    fun invalidateAllCache() {
        matcher.invalidateAll()
    }

    fun matchWithDecision(
        probe: FloatArray,
        students: List<StudentEntity>,
        threshold: Float,
        requireConsent: Boolean = true
    ): MatchDecision = matcher.match(
        probe = probe,
        students = students,
        threshold = threshold,
        requireConsent = requireConsent
    )

    fun findBestMatch(
        probe: FloatArray,
        students: List<StudentEntity>,
        threshold: Float,
        requireConsent: Boolean = true
    ): FaceMatchResult? {
        return when (val decision = matchWithDecision(probe, students, threshold, requireConsent)) {
            is MatchDecision.Matched -> FaceMatchResult(decision.student, decision.confidence)
            is MatchDecision.Uncertain, is MatchDecision.Unknown -> null
        }
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float =
        FaceMatcher.cosineSimilarity(a, b)

    fun rotateBitmap(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun close() {
        detectorManager.close()
        matcher.invalidateAll()
    }

    companion object {
        const val MODEL_VERSION = "horizon-face-v1"
        const val EMBEDDING_DIMENSION = 52
    }
}
