package com.example.camera

import android.graphics.RectF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.local.ProfilePhotoStorage
import com.example.face.AmbientBehaviorAnalyzer
import com.example.face.AmbientFrameSample
import com.example.face.AmbientMoodCue
import com.example.face.EnrollmentPoseStep
import com.example.face.FaceQualityAnalyzer
import com.example.face.FaceStabilityTracker
import com.example.face.QualityIssue
import com.example.face.ScannerState
import com.example.face.ScannerUiSnapshot
import com.example.face.StabilityUpdate
import com.example.face.TrackedFaceUi
import com.example.metrics.LatencyStage
import com.example.metrics.PerformanceMetricsTracker
import com.example.vision.FaceRecognitionEngine
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class CapturedLiveFaceResult(
    val descriptor: FloatArray,
    val matchedPoseStep: EnrollmentPoseStep?,
    val profilePhotoJpeg: ByteArray? = null
)

/**
 * High-speed real-time CameraX ImageAnalysis analyzer:
 * - Evaluates luminance & sharpness directly on the detected face ROI (never blank background walls)
 * - Executes all ML Kit callbacks, YUV checks, and descriptor extraction strictly OFF the main thread
 * - Supports both fast distance-tolerant Check-In mode and Frontal-Only Multi-Sample Enrollment mode
 * - Extracts canonical padded & roll-aligned descriptors directly from the live YUV frame
 */
class SmartCameraAnalyzer(
    private val engine: FaceRecognitionEngine,
    private val metricsTracker: PerformanceMetricsTracker,
    private val isAutoMode: () -> Boolean,
    private val isQrEnabled: () -> Boolean,
    private val isMirrorFront: () -> Boolean,
    private val canAcceptAnalysis: () -> Boolean,
    private val isAmbientVoiceEnabled: () -> Boolean = { false },
    private val isFrontalEnrollmentMode: () -> Boolean = { false },
    private val getEnrollmentSampleProgress: () -> Pair<Int, Int> = { 0 to 0 },
    private val captureProfilePhoto: Boolean = false,
    requiredStableFrames: Int = 1,
    captureCooldownMs: Long = 380L,
    maxCenterDelta: Float = 0.070f,
    maxScaleDelta: Float = 0.085f,
    maxAngleDeltaDeg: Float = 10f,
    ambientCooldownMs: Long = AmbientBehaviorAnalyzer.DEFAULT_COOLDOWN_MS,
    private val callbackExecutor: Executor = defaultWorkerExecutor,
    private val onSnapshotUpdated: (ScannerUiSnapshot) -> Unit,
    private val onFaceReadyForCapture: (CapturedLiveFaceResult) -> Unit,
    private val onQrBadgeScanned: (String) -> Unit,
    private val onAmbientCueDetected: (AmbientMoodCue) -> Unit = {}
) : ImageAnalysis.Analyzer {

    private val isMlBusy = AtomicBoolean(false)
    private val mlBusySinceMs = AtomicLong(0L)
    private val safeCallbackExecutor = Executor { command ->
        try {
            callbackExecutor.execute(command)
        } catch (_: RejectedExecutionException) {
            // Ensure frame release callbacks still run if the caller's executor was shut down during UI transition.
            command.run()
        }
    }
    private val stabilityTracker = FaceStabilityTracker(
        requiredStableFrames = requiredStableFrames,
        maxCenterDelta = maxCenterDelta,
        maxScaleDelta = maxScaleDelta,
        maxAngleDeltaDeg = maxAngleDeltaDeg,
        captureCooldownMs = captureCooldownMs
    )
    private val ambientAnalyzer = AmbientBehaviorAnalyzer(cooldownMs = ambientCooldownMs)
    private var lastAnalysisEpochMs = 0L
    private var lastQrEpochMs = 0L
    private var sessionStartMs = 0L
    private var firstFaceDetectedRecorded = false

    fun markSessionStarted() {
        sessionStartMs = System.currentTimeMillis()
        firstFaceDetectedRecorded = false
        isMlBusy.set(false)
        mlBusySinceMs.set(0L)
        stabilityTracker.reset(clearCooldown = false)
        ambientAnalyzer.reset(clearCooldown = false)
    }

    fun markCaptureCycleFinished() {
        stabilityTracker.completeCaptureCycle()
        ambientAnalyzer.reset(clearCooldown = false)
    }

    fun resetTracker(clearCooldown: Boolean = false) {
        isMlBusy.set(false)
        mlBusySinceMs.set(0L)
        stabilityTracker.reset(clearCooldown = clearCooldown)
        ambientAnalyzer.reset(clearCooldown = clearCooldown)
    }

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (!canAcceptAnalysis() || (now - lastAnalysisEpochMs < ANALYSIS_INTERVAL_MS)) {
            imageProxy.close()
            return
        }

        // Watchdog: recover automatically if a previous ML Kit callback ever stalled
        if (isMlBusy.get()) {
            val busySince = mlBusySinceMs.get()
            if (busySince > 0L && (now - busySince) >= ML_BUSY_TIMEOUT_MS) {
                isMlBusy.set(false)
                mlBusySinceMs.set(0L)
            }
        }

        if (!isMlBusy.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }
        mlBusySinceMs.set(now)

        val frameReleased = AtomicBoolean(false)
        fun releaseFrame() {
            if (frameReleased.compareAndSet(false, true)) {
                runCatching { imageProxy.close() }
                mlBusySinceMs.set(0L)
                isMlBusy.set(false)
            }
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            releaseFrame()
            return
        }

        lastAnalysisEpochMs = now
        if (sessionStartMs == 0L) {
            sessionStartMs = now
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val uprightWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
        val uprightHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

        val inputImage = try {
            InputImage.fromMediaImage(mediaImage, rotation)
        } catch (_: Throwable) {
            releaseFrame()
            return
        }

        try {
            engine.liveFaceDetector.process(inputImage)
                .addOnSuccessListener(safeCallbackExecutor) { faces ->
                    try {
                        val checkNow = System.currentTimeMillis()
                        if (!canAcceptAnalysis()) {
                            return@addOnSuccessListener
                        }
                        if (faces.isNotEmpty() && !firstFaceDetectedRecorded && sessionStartMs > 0L) {
                            firstFaceDetectedRecorded = true
                            metricsTracker.recordDuration(
                                LatencyStage.FIRST_DETECTION,
                                checkNow - sessionStartMs
                            )
                        }

                        val mirror = isMirrorFront()
                        val primaryUprightRoi = faces.firstOrNull()?.boundingBox?.let { b ->
                            RectF(
                                (b.left / uprightWidth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                                (b.top / uprightHeight.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                                (b.right / uprightWidth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                                (b.bottom / uprightHeight.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            )
                        }
                        val sensorRoi = primaryUprightRoi?.let {
                            CameraFrameMetrics.uprightRoiToSensorRoi(it, rotation)
                        }
                        val signalMetrics = if (faces.isNotEmpty()) {
                            runCatching { CameraFrameMetrics.analyzeYPlane(imageProxy, sensorRoi) }.getOrNull()
                        } else {
                            null
                        }

                        val enrollMode = isFrontalEnrollmentMode()
                        val (capturedCount, targetCount) = if (enrollMode) {
                            getEnrollmentSampleProgress()
                        } else {
                            0 to 0
                        }
                        val activeTargetStep = if (enrollMode) EnrollmentPoseStep.FRONT else null
                        val completedSteps = if (enrollMode && targetCount > 0 && capturedCount >= targetCount) {
                            setOf(EnrollmentPoseStep.FRONT)
                        } else {
                            emptySet()
                        }
                        val evaluation = if (enrollMode) {
                            engine.evaluateFrontalEnrollment(
                                faces = faces,
                                imageWidth = uprightWidth,
                                imageHeight = uprightHeight,
                                signalMetrics = signalMetrics
                            )
                        } else {
                            engine.evaluateLiveCheckIn(
                                faces = faces,
                                imageWidth = uprightWidth,
                                imageHeight = uprightHeight,
                                signalMetrics = signalMetrics
                            )
                        }

                        val trackedFaces = faces.map { face ->
                            val b = face.boundingBox
                            val rawLeft = (b.left / uprightWidth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            val rawRight = (b.right / uprightWidth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            val left = if (mirror) 1f - rawRight else rawLeft
                            val right = if (mirror) 1f - rawLeft else rawRight
                            val top = (b.top / uprightHeight.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            val bottom = (b.bottom / uprightHeight.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            TrackedFaceUi(
                                left = left,
                                top = top,
                                right = right,
                                bottom = bottom,
                                isAligned = evaluation.isAcceptable && faces.size == 1,
                                landmarks = FaceQualityAnalyzer.toUiLandmarks(
                                    face = face,
                                    imageWidth = uprightWidth,
                                    imageHeight = uprightHeight,
                                    mirrorX = mirror
                                )
                            )
                        }

                        val stability = if (isAutoMode()) {
                            stabilityTracker.onQualityEvaluated(evaluation, checkNow)
                        } else {
                            val manualState = if (evaluation.isAcceptable) ScannerState.READY else evaluation.state
                            val manualProgress = if (evaluation.isAcceptable) 1f else 0f
                            StabilityUpdate(
                                state = manualState,
                                issue = evaluation.issue,
                                progress = manualProgress,
                                shouldTriggerCapture = false
                            )
                        }

                        onSnapshotUpdated(
                            ScannerUiSnapshot(
                                state = stability.state,
                                qualityIssue = stability.issue,
                                stabilizationProgress = stability.progress,
                                faces = trackedFaces,
                                lumaAverage = signalMetrics?.meanLuma ?: 0f,
                                sharpnessScore = signalMetrics?.sharpnessScore ?: 0f,
                                activePoseStep = activeTargetStep,
                                completedPoseSteps = completedSteps,
                                capturedSampleCount = capturedCount,
                                targetSampleCount = targetCount
                            )
                        )

                        if (!enrollMode &&
                            isAmbientVoiceEnabled() &&
                            !stability.shouldTriggerCapture &&
                            stability.state != ScannerState.CAPTURING &&
                            faces.size == 1
                        ) {
                            val primaryFace = faces.first()
                            val geom = evaluation.geometry ?: FaceQualityAnalyzer.fromMlKitFace(
                                face = primaryFace,
                                imageWidth = uprightWidth,
                                imageHeight = uprightHeight
                            )
                            val smileProb = primaryFace.smilingProbability
                                ?.takeIf { it in 0f..1f }
                            val ambientCue = ambientAnalyzer.evaluate(
                                AmbientFrameSample(
                                    centerX = geom.centerX,
                                    centerY = geom.centerY,
                                    widthRatio = geom.widthRatio,
                                    heightRatio = geom.heightRatio,
                                    yaw = geom.yaw,
                                    pitch = geom.pitch,
                                    roll = geom.roll,
                                    smilingProbability = smileProb,
                                    isUnstable = stability.issue == QualityIssue.UNSTABLE,
                                    trackingId = geom.trackingId,
                                    timestampMs = checkNow
                                )
                            )
                            if (ambientCue != null) {
                                onAmbientCueDetected(ambientCue)
                            }
                        } else {
                            ambientAnalyzer.evaluate(null)
                        }

                        if (stability.shouldTriggerCapture && faces.size == 1) {
                            val captured = extractDescriptorFromProxy(
                                imageProxy = imageProxy,
                                rotation = rotation,
                                face = faces.first(),
                                includePortrait = captureProfilePhoto && isFrontalEnrollmentMode(),
                                mirrorPortrait = isMirrorFront()
                            )
                            if (captured != null) {
                                val stabMs = stabilityTracker.consumeStabilizationDurationMs(checkNow)
                                if (stabMs > 0L) {
                                    metricsTracker.recordDuration(LatencyStage.STABILIZATION, stabMs)
                                }
                                onFaceReadyForCapture(
                                    CapturedLiveFaceResult(
                                        descriptor = captured.first,
                                        matchedPoseStep = evaluation.matchedPoseStep ?: activeTargetStep,
                                        profilePhotoJpeg = captured.second
                                    )
                                )
                            } else {
                                stabilityTracker.completeCaptureCycle()
                            }
                            return@addOnSuccessListener
                        }

                        if (isQrEnabled() &&
                            faces.isEmpty() &&
                            (checkNow - lastQrEpochMs >= QR_CHECK_INTERVAL_MS)
                        ) {
                            lastQrEpochMs = checkNow
                            val raw = engine.decodeBarcode(imageProxy)?.trim().orEmpty()
                            if (raw.isNotEmpty() &&
                                (raw.startsWith("HORIZON-", ignoreCase = true) ||
                                    raw.matches(Regex("^\\d{4,24}$")) ||
                                    raw.matches(Regex("^(?:id|ref|uid|eleve|badge)\\s*[:=].+", RegexOption.IGNORE_CASE)) ||
                                    (raw.startsWith("{") && raw.endsWith("}")))
                            ) {
                                if (canAcceptAnalysis()) {
                                    onQrBadgeScanned(raw)
                                }
                            }
                        }
                    } finally {
                        releaseFrame()
                    }
                }
                .addOnFailureListener(safeCallbackExecutor) { err ->
                    releaseFrame()
                    val enrollActive = isFrontalEnrollmentMode()
                    val (capCount, tgtCount) = if (enrollActive) getEnrollmentSampleProgress() else (0 to 0)
                    onSnapshotUpdated(
                        ScannerUiSnapshot(
                            state = ScannerState.ERROR,
                            qualityIssue = QualityIssue.NONE,
                            errorMessage = err.localizedMessage,
                            activePoseStep = if (enrollActive) EnrollmentPoseStep.FRONT else null,
                            completedPoseSteps = emptySet(),
                            capturedSampleCount = capCount,
                            targetSampleCount = tgtCount
                        )
                    )
                }
                .addOnCanceledListener(safeCallbackExecutor) {
                    releaseFrame()
                }
        } catch (_: Throwable) {
            releaseFrame()
        }
    }

    private fun extractDescriptorFromProxy(
        imageProxy: ImageProxy,
        rotation: Int,
        face: Face,
        includePortrait: Boolean,
        mirrorPortrait: Boolean
    ): Pair<FloatArray, ByteArray?>? {
        return runCatching {
            val rawBitmap = imageProxy.toBitmap()
            val uprightBitmap = if (rotation != 0) {
                engine.rotateBitmap(rawBitmap, rotation).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }
            try {
                val descriptor = metricsTracker.measure(LatencyStage.EMBEDDING_EXTRACTION) {
                    engine.extractFaceDescriptor(uprightBitmap, face)
                }
                val portraitJpeg = if (includePortrait) {
                    ProfilePhotoStorage.encodeSquarePortraitJpeg(
                        uprightBitmap = uprightBitmap,
                        faceBoundingBox = face.boundingBox,
                        mirrorHorizontally = mirrorPortrait
                    )
                } else {
                    null
                }
                descriptor to portraitJpeg
            } finally {
                if (!uprightBitmap.isRecycled) uprightBitmap.recycle()
            }
        }.getOrNull()
    }

    companion object {
        private const val ANALYSIS_INTERVAL_MS = 45L
        private const val QR_CHECK_INTERVAL_MS = 220L
        private const val ML_BUSY_TIMEOUT_MS = 2_500L

        private val defaultWorkerExecutor: Executor by lazy {
            Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "horizon-mlkit-callback").apply { isDaemon = true }
            }
        }
    }
}
