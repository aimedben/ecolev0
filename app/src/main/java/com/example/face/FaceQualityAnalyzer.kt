package com.example.face

import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.abs

data class FaceGeometryInput(
    val normalizedLeft: Float,
    val normalizedTop: Float,
    val normalizedRight: Float,
    val normalizedBottom: Float,
    val yaw: Float,
    val pitch: Float,
    val roll: Float,
    val hasLeftEye: Boolean,
    val hasRightEye: Boolean,
    val hasNose: Boolean,
    val hasMouth: Boolean,
    val leftEyeOpenProbability: Float? = null,
    val rightEyeOpenProbability: Float? = null,
    val trackingId: Int? = null,
    /**
     * Normalized horizontal nose shift relative to face center in upright sensor coordinates
     * (positive = toward image right, negative = toward image left).
     */
    val normalizedNoseOffsetX: Float? = null
) {
    val widthRatio: Float get() = (normalizedRight - normalizedLeft).coerceAtLeast(0f)
    val heightRatio: Float get() = (normalizedBottom - normalizedTop).coerceAtLeast(0f)
    val centerX: Float get() = (normalizedLeft + normalizedRight) * 0.5f
    val centerY: Float get() = (normalizedTop + normalizedBottom) * 0.5f
    val visibleLandmarkCount: Int
        get() = listOf(hasLeftEye, hasRightEye, hasNose, hasMouth).count { it }
}

data class FrameSignalMetrics(
    val meanLuma: Float,
    val lumaStdDev: Float,
    val sharpnessScore: Float
)

data class FaceQualityEvaluation(
    val state: ScannerState,
    val issue: QualityIssue,
    val isAcceptable: Boolean,
    val geometry: FaceGeometryInput? = null,
    val matchedPoseStep: EnrollmentPoseStep? = null
)

/**
 * Evaluates capture-readiness quality criteria before allowing auto-capture:
 * - Check-in mode (`evaluate`): distance-tolerant framing (down to medium/far ~7% frame width)
 *   for instant detection at short & medium range while keeping blur/lighting/anti-spoof gates.
 * - Frontal-only enrollment (`evaluateFrontalEnrollment`): strict centering, ±12° yaw & roll,
 *   open eyes verification, sharp texture, balanced lighting, and full frontal landmarks.
 */
class FaceQualityAnalyzer(
    private val config: QualityConfig = QualityConfig()
) {
    data class QualityConfig(
        // Distance-tolerant check-in thresholds (compatible with minFaceSize = 0.08f)
        val minCheckInSideRatio: Float = 0.068f,
        val minCheckInMaxSideRatio: Float = 0.085f,
        // Stricter frontal enrollment thresholds
        val minEnrollSideRatio: Float = 0.13f,
        val minEnrollMaxSideRatio: Float = 0.17f,
        val maxWidthRatio: Float = 0.84f,
        val maxHeightRatio: Float = 0.86f,
        val checkInCenterXMin: Float = 0.14f,
        val checkInCenterXMax: Float = 0.86f,
        val checkInCenterYMin: Float = 0.12f,
        val checkInCenterYMax: Float = 0.88f,
        val enrollCenterXMin: Float = 0.24f,
        val enrollCenterXMax: Float = 0.76f,
        val enrollCenterYMin: Float = 0.20f,
        val enrollCenterYMax: Float = 0.80f,
        val maxCheckInYawDeg: Float = 20f,
        val maxCheckInPitchDeg: Float = 18f,
        val maxCheckInRollDeg: Float = 16f,
        val maxFrontalYawDeg: Float = 12f,
        val maxFrontalPitchDeg: Float = 14f,
        val maxFrontalRollDeg: Float = 12f,
        val minEyeOpenProbability: Float = 0.45f,
        val minLuma: Float = 22f,
        val maxLuma: Float = 248f,
        val enrollMinLuma: Float = 32f,
        val enrollMaxLuma: Float = 242f,
        val minSharpnessScore: Float = 4.2f,
        val enrollMinSharpnessScore: Float = 5.0f,
        val minTextureStdDev: Float = 3.0f
    )

    fun evaluate(
        faces: List<FaceGeometryInput>,
        signal: FrameSignalMetrics? = null,
        requireAllLandmarks: Boolean = true
    ): FaceQualityEvaluation {
        val baseError = evaluateSharedGates(
            faces = faces,
            signal = signal,
            centerXRange = config.checkInCenterXMin..config.checkInCenterXMax,
            centerYRange = config.checkInCenterYMin..config.checkInCenterYMax,
            minSideRatio = config.minCheckInSideRatio,
            minMaxSideRatio = config.minCheckInMaxSideRatio,
            minLuma = config.minLuma,
            maxLuma = config.maxLuma,
            sharpnessThreshold = config.minSharpnessScore
        )
        if (baseError != null) return baseError

        val face = faces.first()

        if (abs(face.yaw) > config.maxCheckInYawDeg) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.LOOK_STRAIGHT,
                isAcceptable = false,
                geometry = face
            )
        }

        if (abs(face.pitch) > config.maxCheckInPitchDeg) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.PITCH_HEAD,
                isAcceptable = false,
                geometry = face
            )
        }

        if (abs(face.roll) > config.maxCheckInRollDeg) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.TILT_HEAD,
                isAcceptable = false,
                geometry = face
            )
        }

        val landmarksOk = if (requireAllLandmarks) {
            face.hasLeftEye && face.hasRightEye && face.hasNose && face.hasMouth
        } else {
            face.visibleLandmarkCount >= 2 && (face.hasLeftEye || face.hasRightEye)
        }
        if (!landmarksOk) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.OCCLUDED_LANDMARKS,
                isAcceptable = false,
                geometry = face
            )
        }

        return FaceQualityEvaluation(
            state = ScannerState.STABILIZING,
            issue = QualityIssue.NONE,
            isAcceptable = true,
            geometry = face,
            matchedPoseStep = EnrollmentPoseStep.FRONT
        )
    }

    /**
     * Real-world canteen live check-in evaluation:
     * Tolerates softer indoor front-camera sharpness, natural slightly-angled gaze toward a
     * mounted phone/tablet, and transient 1-frame mouth/nose landmark dropouts while preserving
     * anti-spoof, multi-face, extreme-blur, and extreme-darkness gates.
     */
    fun evaluateLiveCheckIn(
        faces: List<FaceGeometryInput>,
        signal: FrameSignalMetrics? = null
    ): FaceQualityEvaluation {
        val baseError = evaluateSharedGates(
            faces = faces,
            signal = signal,
            centerXRange = 0.08f..0.92f,
            centerYRange = 0.08f..0.92f,
            minSideRatio = config.minCheckInSideRatio,
            minMaxSideRatio = config.minCheckInMaxSideRatio,
            minLuma = 18f,
            maxLuma = 250f,
            sharpnessThreshold = 2.6f
        )
        if (baseError != null) return baseError

        val face = faces.first()

        if (abs(face.yaw) > 26f) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.LOOK_STRAIGHT,
                isAcceptable = false,
                geometry = face
            )
        }

        if (abs(face.pitch) > 24f) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.PITCH_HEAD,
                isAcceptable = false,
                geometry = face
            )
        }

        if (abs(face.roll) > 22f) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.TILT_HEAD,
                isAcceptable = false,
                geometry = face
            )
        }

        // Require at least eyes + one other landmark (avoids stalling when fast ML Kit briefly drops mouth)
        val eyeCount = (if (face.hasLeftEye) 1 else 0) + (if (face.hasRightEye) 1 else 0)
        if (eyeCount == 0 || face.visibleLandmarkCount < 2) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.OCCLUDED_LANDMARKS,
                isAcceptable = false,
                geometry = face
            )
        }

        return FaceQualityEvaluation(
            state = ScannerState.STABILIZING,
            issue = QualityIssue.NONE,
            isAcceptable = true,
            geometry = face,
            matchedPoseStep = EnrollmentPoseStep.FRONT
        )
    }

    /**
     * Strict frontal-only quality evaluation for student biometric enrollment:
     * - centered in oval (`0.24..0.76` X, `0.20..0.80` Y)
     * - sharp (`>= enrollMinSharpnessScore`) and well-lit (`enrollMinLuma..enrollMaxLuma`)
     * - frontal head angles (`|yaw| <= 12°`, `|roll| <= 12°`, `|pitch| <= 14°`)
     * - both eyes visibly open (`leftEyeOpenProbability` & `rightEyeOpenProbability >= 0.45f`)
     * - full frontal landmarks (`LEFT_EYE`, `RIGHT_EYE`, `NOSE_BASE`, `MOUTH_BOTTOM`)
     */
    fun evaluateFrontalEnrollment(
        faces: List<FaceGeometryInput>,
        signal: FrameSignalMetrics? = null
    ): FaceQualityEvaluation {
        val baseError = evaluateSharedGates(
            faces = faces,
            signal = signal,
            centerXRange = config.enrollCenterXMin..config.enrollCenterXMax,
            centerYRange = config.enrollCenterYMin..config.enrollCenterYMax,
            minSideRatio = config.minEnrollSideRatio,
            minMaxSideRatio = config.minEnrollMaxSideRatio,
            minLuma = config.enrollMinLuma,
            maxLuma = config.enrollMaxLuma,
            sharpnessThreshold = config.enrollMinSharpnessScore
        )
        if (baseError != null) return baseError

        val face = faces.first()

        if (abs(face.yaw) > config.maxFrontalYawDeg) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.LOOK_STRAIGHT,
                isAcceptable = false,
                geometry = face
            )
        }

        if (abs(face.roll) > config.maxFrontalRollDeg) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.TILT_HEAD,
                isAcceptable = false,
                geometry = face
            )
        }

        if (abs(face.pitch) > config.maxFrontalPitchDeg) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.PITCH_HEAD,
                isAcceptable = false,
                geometry = face
            )
        }

        val hasFrontalLandmarks = face.hasLeftEye && face.hasRightEye && face.hasNose && face.hasMouth
        if (!hasFrontalLandmarks) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.OCCLUDED_LANDMARKS,
                isAcceptable = false,
                geometry = face
            )
        }

        val leftClosed = face.leftEyeOpenProbability?.let { it in 0f..1f && it < config.minEyeOpenProbability } == true
        val rightClosed = face.rightEyeOpenProbability?.let { it in 0f..1f && it < config.minEyeOpenProbability } == true
        if (leftClosed || rightClosed) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.EYES_CLOSED,
                isAcceptable = false,
                geometry = face
            )
        }

        return FaceQualityEvaluation(
            state = ScannerState.STABILIZING,
            issue = QualityIssue.NONE,
            isAcceptable = true,
            geometry = face,
            matchedPoseStep = EnrollmentPoseStep.FRONT
        )
    }

    private fun evaluateSharedGates(
        faces: List<FaceGeometryInput>,
        signal: FrameSignalMetrics?,
        centerXRange: ClosedFloatingPointRange<Float>,
        centerYRange: ClosedFloatingPointRange<Float>,
        minSideRatio: Float,
        minMaxSideRatio: Float,
        minLuma: Float,
        maxLuma: Float,
        sharpnessThreshold: Float
    ): FaceQualityEvaluation? {
        if (faces.isEmpty()) {
            return FaceQualityEvaluation(
                state = ScannerState.NO_FACE,
                issue = QualityIssue.NO_FACE,
                isAcceptable = false
            )
        }
        if (faces.size > 1) {
            return FaceQualityEvaluation(
                state = ScannerState.MULTIPLE_FACES,
                issue = QualityIssue.MULTIPLE_FACES,
                isAcceptable = false
            )
        }

        val face = faces.first()

        if (signal != null) {
            if (signal.meanLuma < minLuma || signal.meanLuma > maxLuma) {
                return FaceQualityEvaluation(
                    state = ScannerState.ALIGNING,
                    issue = QualityIssue.LOW_LIGHT,
                    isAcceptable = false,
                    geometry = face
                )
            }
            if (signal.sharpnessScore < sharpnessThreshold) {
                return FaceQualityEvaluation(
                    state = ScannerState.ALIGNING,
                    issue = QualityIssue.BLURRY,
                    isAcceptable = false,
                    geometry = face
                )
            }
            if (signal.lumaStdDev < config.minTextureStdDev) {
                return FaceQualityEvaluation(
                    state = ScannerState.ALIGNING,
                    issue = QualityIssue.SPOOF_SUSPECTED,
                    isAcceptable = false,
                    geometry = face
                )
            }
        }

        val tooSmallForAspect = minOf(face.widthRatio, face.heightRatio) < minSideRatio ||
            maxOf(face.widthRatio, face.heightRatio) < minMaxSideRatio
        if (tooSmallForAspect) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.TOO_FAR,
                isAcceptable = false,
                geometry = face
            )
        }

        if (face.widthRatio > config.maxWidthRatio || face.heightRatio > config.maxHeightRatio) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.TOO_CLOSE,
                isAcceptable = false,
                geometry = face
            )
        }

        if (face.centerX !in centerXRange || face.centerY !in centerYRange) {
            return FaceQualityEvaluation(
                state = ScannerState.ALIGNING,
                issue = QualityIssue.OFF_CENTER,
                isAcceptable = false,
                geometry = face
            )
        }

        return null
    }

    companion object {
        fun fromMlKitFace(
            face: Face,
            imageWidth: Int,
            imageHeight: Int
        ): FaceGeometryInput {
            val w = imageWidth.coerceAtLeast(1).toFloat()
            val h = imageHeight.coerceAtLeast(1).toFloat()
            val box = face.boundingBox
            val normLeft = (box.left / w).coerceIn(0f, 1f)
            val normRight = (box.right / w).coerceIn(0f, 1f)
            val normWidth = (normRight - normLeft).coerceAtLeast(0.01f)
            val boxCenterX = (normLeft + normRight) * 0.5f
            val nosePos = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
            val noseOffsetX = nosePos?.let { p ->
                val normNoseX = (p.x / w).coerceIn(0f, 1f)
                (normNoseX - boxCenterX) / normWidth
            }
            return FaceGeometryInput(
                normalizedLeft = normLeft,
                normalizedTop = (box.top / h).coerceIn(0f, 1f),
                normalizedRight = normRight,
                normalizedBottom = (box.bottom / h).coerceIn(0f, 1f),
                yaw = face.headEulerAngleY,
                pitch = face.headEulerAngleX,
                roll = face.headEulerAngleZ,
                hasLeftEye = face.getLandmark(FaceLandmark.LEFT_EYE) != null,
                hasRightEye = face.getLandmark(FaceLandmark.RIGHT_EYE) != null,
                hasNose = nosePos != null,
                hasMouth = face.getLandmark(FaceLandmark.MOUTH_BOTTOM) != null,
                leftEyeOpenProbability = face.leftEyeOpenProbability?.takeIf { it in 0f..1f },
                rightEyeOpenProbability = face.rightEyeOpenProbability?.takeIf { it in 0f..1f },
                trackingId = face.trackingId,
                normalizedNoseOffsetX = noseOffsetX
            )
        }

        fun toUiLandmarks(
            face: Face,
            imageWidth: Int,
            imageHeight: Int,
            mirrorX: Boolean
        ): FacialLandmarksUi {
            val w = imageWidth.coerceAtLeast(1).toFloat()
            val h = imageHeight.coerceAtLeast(1).toFloat()
            fun pt(type: Int): NormalizedPoint? {
                val p = face.getLandmark(type)?.position ?: return null
                val nx = (p.x / w).coerceIn(0f, 1f)
                val ny = (p.y / h).coerceIn(0f, 1f)
                return NormalizedPoint(
                    x = if (mirrorX) 1f - nx else nx,
                    y = ny
                )
            }
            return FacialLandmarksUi(
                leftEye = pt(FaceLandmark.LEFT_EYE),
                rightEye = pt(FaceLandmark.RIGHT_EYE),
                nose = pt(FaceLandmark.NOSE_BASE),
                mouthLeft = pt(FaceLandmark.MOUTH_LEFT),
                mouthRight = pt(FaceLandmark.MOUTH_RIGHT),
                mouthBottom = pt(FaceLandmark.MOUTH_BOTTOM)
            )
        }
    }
}
