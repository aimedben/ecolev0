package com.example

import com.example.attendance.AttendanceSyncQueueDao
import com.example.attendance.AttendanceSyncWorker
import com.example.attendance.RemoteAttendanceDispatcher
import com.example.camera.CameraFrameMetrics
import com.example.data.local.AppSettings
import com.example.data.local.VectorBundleStorage
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.security.BiometricCryptoManager
import com.example.data.security.BiometricKeyProvider
import com.example.face.AmbientBehaviorAnalyzer
import com.example.face.AmbientFrameSample
import com.example.face.AmbientMoodCue
import com.example.face.CheckInConsensusOutcome
import com.example.face.CheckInFrameConsensus
import com.example.face.EnrollmentPoseStep
import com.example.face.FaceGeometryInput
import com.example.face.FaceMatcher
import com.example.face.FaceQualityAnalyzer
import com.example.face.FaceStabilityTracker
import com.example.face.FrameSignalMetrics
import com.example.face.MatchDecision
import com.example.face.QualityIssue
import com.example.face.ScannerState
import com.example.metrics.LatencyStage
import com.example.metrics.PerformanceMetricsTracker
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.FrenchStrings
import com.example.ui.navigation.AppRoute
import com.example.ui.i18n.localizedInstruction
import com.example.ui.i18n.localizedMessage
import com.example.ui.i18n.localizedTitle
import com.example.ui.screens.resolveStudentByQrCode
import com.example.vision.ArabicPronunciationLexicon
import com.example.vision.FaceCropNormalizer
import com.example.vision.FaceRecognitionEngine
import com.example.vision.VoiceAssistantPlayer
import com.example.vision.VoiceCandidateDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

private class CountingTestKeyProvider : BiometricKeyProvider {
    private val key: SecretKey = SecretKeySpec(ByteArray(32) { i -> (i * 11 + 5).toByte() }, "AES")
    var keyFetchCount: Int = 0
        private set

    override fun getOrCreateMasterKey(): SecretKey {
        keyFetchCount++
        return key
    }
}

class BiometricScannerUnitTest {

    private val analyzer = FaceQualityAnalyzer()

    private fun idealGeometry(
        centerX: Float = 0.50f,
        centerY: Float = 0.48f,
        width: Float = 0.42f,
        height: Float = 0.46f,
        yaw: Float = 1.5f,
        pitch: Float = -1.0f,
        roll: Float = 0.8f,
        hasLeftEye: Boolean = true,
        hasRightEye: Boolean = true,
        hasNose: Boolean = true,
        hasMouth: Boolean = true,
        leftEyeOpenProbability: Float? = 0.92f,
        rightEyeOpenProbability: Float? = 0.91f,
        trackingId: Int? = 42
    ): FaceGeometryInput {
        val halfW = width * 0.5f
        val halfH = height * 0.5f
        return FaceGeometryInput(
            normalizedLeft = (centerX - halfW).coerceIn(0f, 1f),
            normalizedTop = (centerY - halfH).coerceIn(0f, 1f),
            normalizedRight = (centerX + halfW).coerceIn(0f, 1f),
            normalizedBottom = (centerY + halfH).coerceIn(0f, 1f),
            yaw = yaw,
            pitch = pitch,
            roll = roll,
            hasLeftEye = hasLeftEye,
            hasRightEye = hasRightEye,
            hasNose = hasNose,
            hasMouth = hasMouth,
            leftEyeOpenProbability = leftEyeOpenProbability,
            rightEyeOpenProbability = rightEyeOpenProbability,
            trackingId = trackingId
        )
    }

    private fun goodSignal(): FrameSignalMetrics = FrameSignalMetrics(
        meanLuma = 132f,
        lumaStdDev = 28f,
        sharpnessScore = 34f
    )

    @Test
    fun faceQualityAnalyzer_rejectsAllFailureModesAndAcceptsOptimalFace() {
        val noFace = analyzer.evaluate(emptyList(), goodSignal())
        assertEquals(ScannerState.NO_FACE, noFace.state)
        assertEquals(QualityIssue.NO_FACE, noFace.issue)
        assertFalse(noFace.isAcceptable)

        val multiFace = analyzer.evaluate(listOf(idealGeometry(), idealGeometry(trackingId = 43)), goodSignal())
        assertEquals(ScannerState.MULTIPLE_FACES, multiFace.state)
        assertEquals(QualityIssue.MULTIPLE_FACES, multiFace.issue)
        assertFalse(multiFace.isAcceptable)

        val dark = analyzer.evaluate(listOf(idealGeometry()), goodSignal().copy(meanLuma = 18f))
        assertEquals(ScannerState.ALIGNING, dark.state)
        assertEquals(QualityIssue.LOW_LIGHT, dark.issue)
        assertFalse(dark.isAcceptable)

        val overExposed = analyzer.evaluate(listOf(idealGeometry()), goodSignal().copy(meanLuma = 250f))
        assertEquals(QualityIssue.LOW_LIGHT, overExposed.issue)

        // Genuine heavy motion blur is still rejected, while realistic front-camera sharpness (e.g. 5.2) passes cleanly
        val blurry = analyzer.evaluate(listOf(idealGeometry()), goodSignal().copy(sharpnessScore = 2.8f))
        assertEquals(QualityIssue.BLURRY, blurry.issue)
        assertFalse(blurry.isAcceptable)

        val frontCamIndoor = analyzer.evaluate(listOf(idealGeometry()), goodSignal().copy(sharpnessScore = 5.2f))
        assertTrue("Front camera indoor sharpness must not trigger false blur", frontCamIndoor.isAcceptable)

        val flatSpoof = analyzer.evaluate(listOf(idealGeometry()), goodSignal().copy(lumaStdDev = 2.5f))
        assertEquals(QualityIssue.SPOOF_SUSPECTED, flatSpoof.issue)
        assertFalse(flatSpoof.isAcceptable)

        // Genuinely too far (< 0.068f min side / < 0.085f max side) is rejected, while medium-far 0.09x0.11 passes
        val tooFar = analyzer.evaluate(listOf(idealGeometry(width = 0.055f, height = 0.065f)), goodSignal())
        assertEquals(QualityIssue.TOO_FAR, tooFar.issue)

        val tooFarTinySide = analyzer.evaluate(listOf(idealGeometry(width = 0.055f, height = 0.14f)), goodSignal())
        assertEquals(QualityIssue.TOO_FAR, tooFarTinySide.issue)

        val mediumFarCheckIn = analyzer.evaluate(listOf(idealGeometry(width = 0.09f, height = 0.11f)), goodSignal())
        assertTrue("Medium-far distance face must be accepted during check-in", mediumFarCheckIn.isAcceptable)

        val portraitFullscreen16By9 = analyzer.evaluate(listOf(idealGeometry(width = 0.22f, height = 0.132f)), goodSignal())
        assertTrue("16:9 portrait fullscreen medium face must be accepted", portraitFullscreen16By9.isAcceptable)

        val landscapeFullscreen16By9 = analyzer.evaluate(listOf(idealGeometry(width = 0.125f, height = 0.236f)), goodSignal())
        assertTrue("16:9 landscape fullscreen medium face must be accepted", landscapeFullscreen16By9.isAcceptable)

        val tooClose = analyzer.evaluate(listOf(idealGeometry(width = 0.86f, height = 0.88f)), goodSignal())
        assertEquals(QualityIssue.TOO_CLOSE, tooClose.issue)

        val offCenter = analyzer.evaluate(listOf(idealGeometry(centerX = 0.10f, width = 0.18f)), goodSignal())
        assertEquals(QualityIssue.OFF_CENTER, offCenter.issue)

        val badYaw = analyzer.evaluate(listOf(idealGeometry(yaw = 21f)), goodSignal())
        assertEquals(QualityIssue.LOOK_STRAIGHT, badYaw.issue)

        val badPitch = analyzer.evaluate(listOf(idealGeometry(pitch = -19f)), goodSignal())
        assertEquals(QualityIssue.PITCH_HEAD, badPitch.issue)

        val badRoll = analyzer.evaluate(listOf(idealGeometry(roll = 17f)), goodSignal())
        assertEquals(QualityIssue.TILT_HEAD, badRoll.issue)

        val occluded = analyzer.evaluate(listOf(idealGeometry(hasMouth = false)), goodSignal())
        assertEquals(QualityIssue.OCCLUDED_LANDMARKS, occluded.issue)

        val optimal = analyzer.evaluate(listOf(idealGeometry()), goodSignal())
        assertEquals(ScannerState.STABILIZING, optimal.state)
        assertEquals(QualityIssue.NONE, optimal.issue)
        assertTrue(optimal.isAcceptable)
    }

    @Test
    fun cameraFrameMetrics_distinguishesDarkFlatAndSharpTexturedYuvFrames() {
        val w = 64
        val h = 64

        val dark = ByteArray(w * h) { 12.toByte() }
        val darkMetrics = CameraFrameMetrics.analyzeYByteArray(dark, w, h)
        assertTrue(darkMetrics.meanLuma < 20f)
        assertEquals(0f, darkMetrics.lumaStdDev, 0.01f)
        assertEquals(0f, darkMetrics.sharpnessScore, 0.01f)

        val flatBright = ByteArray(w * h) { 140.toByte() }
        val flatMetrics = CameraFrameMetrics.analyzeYByteArray(flatBright, w, h)
        assertEquals(140f, flatMetrics.meanLuma, 0.1f)
        assertEquals(0f, flatMetrics.lumaStdDev, 0.01f)
        assertEquals(0f, flatMetrics.sharpnessScore, 0.01f)

        val sharpPattern = ByteArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            val base = if (((x / 4) + (y / 4)) % 2 == 0) 95 else 185
            val edge = if ((x + y) % 2 == 0) -25 else 25
            (base + edge).toByte()
        }
        val sharpMetrics = CameraFrameMetrics.analyzeYByteArray(sharpPattern, w, h)
        assertTrue("Expected balanced luminance", sharpMetrics.meanLuma in 80f..190f)
        assertTrue("Expected rich texture stdDev", sharpMetrics.lumaStdDev > 20f)
        assertTrue("Expected high Laplacian sharpness", sharpMetrics.sharpnessScore > 20f)
    }

    @Test
    fun faceStabilityTracker_gatesCaptureOnConsecutiveFramesCooldownAndReset() {
        val tracker = FaceStabilityTracker(
            requiredStableFrames = 4,
            captureCooldownMs = 2000L
        )
        val okEval = analyzer.evaluate(listOf(idealGeometry()), goodSignal())

        // Motion jump resets streak
        val f1 = tracker.onQualityEvaluated(okEval, nowMs = 1000L)
        assertEquals(ScannerState.STABILIZING, f1.state)
        assertFalse(f1.shouldTriggerCapture)

        val movedEval = analyzer.evaluate(listOf(idealGeometry(centerX = 0.62f)), goodSignal())
        val fJump = tracker.onQualityEvaluated(movedEval, nowMs = 1075L)
        assertEquals(ScannerState.STABILIZING, fJump.state)
        assertEquals(QualityIssue.UNSTABLE, fJump.issue)
        assertFalse(fJump.shouldTriggerCapture)

        // 4 stable frames (counting from movedEval as frame 1)
        val stable2 = tracker.onQualityEvaluated(movedEval, nowMs = 1150L)
        assertEquals(0.50f, stable2.progress, 0.01f)
        assertFalse(stable2.shouldTriggerCapture)

        val stable3 = tracker.onQualityEvaluated(movedEval, nowMs = 1225L)
        assertEquals(0.75f, stable3.progress, 0.01f)
        assertFalse(stable3.shouldTriggerCapture)

        val ready = tracker.onQualityEvaluated(movedEval, nowMs = 1300L)
        assertEquals(ScannerState.READY, ready.state)
        assertEquals(1.0f, ready.progress, 0.01f)
        assertTrue(ready.shouldTriggerCapture)
        assertTrue(tracker.consumeStabilizationDurationMs(1300L) >= 200L)

        // Subsequent frame while capture is pending must NOT re-trigger
        val whileCapturing = tracker.onQualityEvaluated(movedEval, nowMs = 1380L)
        assertEquals(ScannerState.CAPTURING, whileCapturing.state)
        assertFalse(whileCapturing.shouldTriggerCapture)

        tracker.completeCaptureCycle()

        // Within cooldown (lastTrigger=1300, cooldown=2000 -> blocked until 3300): reset preserves cooldown
        tracker.reset(clearCooldown = false)
        repeat(5) { step ->
            val res = tracker.onQualityEvaluated(okEval, nowMs = 1500L + step * 75L)
            assertFalse("Cooldown must block rapid repeated triggers", res.shouldTriggerCapture)
        }

        // After cooldown expires, 4 stable frames trigger once
        tracker.reset(clearCooldown = false)
        var triggeredAfterCooldown = false
        for (step in 0 until 4) {
            val res = tracker.onQualityEvaluated(okEval, nowMs = 3400L + step * 75L)
            if (res.shouldTriggerCapture) {
                triggeredAfterCooldown = true
            }
        }
        assertTrue(triggeredAfterCooldown)
    }

    @Test
    fun faceMatcher_handlesKnownUnknownAmbiguousConsentAndCacheHits() {
        val keyProvider = CountingTestKeyProvider()
        val crypto = BiometricCryptoManager(keyProvider)
        val matcher = FaceMatcher(
            cryptoManager = crypto,
            modelVersion = FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = FaceRecognitionEngine.EMBEDDING_DIMENSION,
            minConfidenceMargin = 0.02f
        )

        val vecA = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[0] = 1f }
        val vecB = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply {
            this[0] = 0.80f
            this[1] = 0.60f
        }
        val vecCNoConsent = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[2] = 1f }

        val stuA = StudentEntity(
            id = 10,
            fullName = "Inès Benali",
            className = "CP A",
            badgeCode = "H-10",
            encryptedFaceEmbedding = crypto.encryptEmbedding(vecA),
            embeddingModelVersion = FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = FaceRecognitionEngine.EMBEDDING_DIMENSION,
            biometricConsent = true,
            faceEnrolledAt = 1_700_000_000L
        )
        val stuB = StudentEntity(
            id = 11,
            fullName = "Yanis Bouchareb",
            className = "CP A",
            badgeCode = "H-11",
            encryptedFaceEmbedding = crypto.encryptEmbedding(vecB),
            embeddingModelVersion = FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = FaceRecognitionEngine.EMBEDDING_DIMENSION,
            biometricConsent = true,
            faceEnrolledAt = 1_700_000_000L
        )
        val stuC = StudentEntity(
            id = 12,
            fullName = "No Consent",
            className = "CP A",
            badgeCode = "H-12",
            encryptedFaceEmbedding = crypto.encryptEmbedding(vecCNoConsent),
            embeddingModelVersion = FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = FaceRecognitionEngine.EMBEDDING_DIMENSION,
            biometricConsent = false,
            faceEnrolledAt = 1_700_000_000L
        )
        val roster = listOf(stuA, stuB, stuC)

        matcher.warmUp(roster, requireConsent = true)
        val fetchesAfterWarmup = keyProvider.keyFetchCount

        // Known student match (uses warm cache without extra Keystore decrypts)
        val probeA = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply {
            this[0] = 0.99f
            this[1] = 0.02f
        }
        val matchA = matcher.match(probeA, roster, threshold = 0.72f, requireConsent = true)
        assertTrue(matchA is MatchDecision.Matched)
        assertEquals(10, (matchA as MatchDecision.Matched).student.id)
        assertEquals("Cache must eliminate repeated decrypts", fetchesAfterWarmup, keyProvider.keyFetchCount)

        // Unknown orthogonal probe
        val probeUnknown = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[15] = 1f }
        val unknownRes = matcher.match(probeUnknown, roster, threshold = 0.72f, requireConsent = true)
        assertTrue(unknownRes is MatchDecision.Unknown)

        // Withdrawn consent must be ignored
        val probeC = vecCNoConsent.copyOf()
        val blockedConsentRes = matcher.match(probeC, roster, threshold = 0.72f, requireConsent = true)
        assertTrue(blockedConsentRes is MatchDecision.Unknown)

        // Ambiguous runner-up close to threshold
        // Halfway vector between vecA(1,0) and vecB(0.8,0.6) tilted slightly toward orthogonal so both ~0.74
        val ambiguousProbe = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply {
            this[0] = 0.72f
            this[1] = 0.24f
            this[5] = 0.65f
        }
        val ambiguousRes = matcher.match(ambiguousProbe, listOf(stuA, stuB), threshold = 0.72f, requireConsent = true)
        assertTrue("Close runner-up near threshold should be Uncertain", ambiguousRes is MatchDecision.Uncertain)

        // Invalidate cache forces fresh decrypt on next match
        matcher.invalidateAll()
        matcher.match(probeA, roster, threshold = 0.72f, requireConsent = true)
        assertTrue(keyProvider.keyFetchCount > fetchesAfterWarmup)
    }

    @Test
    fun attendanceSyncWorker_retriesOfflineFailuresAndMarksSyncedOnRecovery() = runBlocking {
        val tracker = PerformanceMetricsTracker()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val rows = mutableListOf(
                AttendanceEntity(
                    id = 1,
                    studentId = 10,
                    studentName = "Inès Benali",
                    className = "CP A",
                    dateKey = "2026-12-04",
                    timestampMillis = 1_796_400_000_000L,
                    timeFormatted = "12:01",
                    syncStatus = AttendanceEntity.SYNC_STATUS_PENDING,
                    syncAttempts = 0
                )
            )
            val dao = object : AttendanceSyncQueueDao {
                override suspend fun loadPending(maxAttempts: Int): List<AttendanceEntity> =
                    rows.filter { it.syncStatus == AttendanceEntity.SYNC_STATUS_PENDING && it.syncAttempts < maxAttempts }

                override suspend fun markSyncResult(id: Int, syncStatus: String, syncAttempts: Int) {
                    val idx = rows.indexOfFirst { it.id == id }
                    if (idx >= 0) {
                        rows[idx] = rows[idx].copy(syncStatus = syncStatus, syncAttempts = syncAttempts)
                    }
                }
            }

            var isOnline = false
            val worker = AttendanceSyncWorker(
                queueDao = dao,
                dispatcher = RemoteAttendanceDispatcher { isOnline },
                metricsTracker = tracker,
                scope = scope,
                maxAttempts = 3
            )

            // 1. Offline attempt fails and increments attempt counter while remaining PENDING
            val offlineReport = worker.flushPendingOnce()
            assertEquals(1, offlineReport.processedCount)
            assertEquals(0, offlineReport.syncedCount)
            assertEquals(1, offlineReport.failedCount)
            assertEquals(AttendanceEntity.SYNC_STATUS_PENDING, rows[0].syncStatus)
            assertEquals(1, rows[0].syncAttempts)

            // 2. Network returns -> flushes cleanly to SYNCED & records telemetry
            isOnline = true
            val onlineReport = worker.flushPendingOnce()
            assertEquals(1, onlineReport.processedCount)
            assertEquals(1, onlineReport.syncedCount)
            assertEquals(0, onlineReport.failedCount)
            assertEquals(AttendanceEntity.SYNC_STATUS_SYNCED, rows[0].syncStatus)
            assertEquals(2, rows[0].syncAttempts)
            assertEquals(1, tracker.currentSnapshot().statsFor(LatencyStage.BACKGROUND_SYNC).sampleCount)

            // 3. Distinct eventUids prevent collision
            val e1 = AttendanceEntity(studentId = 1, studentName = "A", className = "CP", dateKey = "2026-12-04", timestampMillis = 1L, timeFormatted = "12:00")
            val e2 = AttendanceEntity(studentId = 1, studentName = "A", className = "CP", dateKey = "2026-12-04", timestampMillis = 2L, timeFormatted = "12:00")
            assertNotEquals(e1.eventUid, e2.eventUid)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun performanceMetricsTracker_computesExactP50AndP95AndI18nCoversAllScannerStates() {
        val tracker = PerformanceMetricsTracker()
        val samples = (1L..20L).map { it * 10L } // 10, 20, ..., 200
        samples.forEach { tracker.recordDuration(LatencyStage.TOTAL_CHECKIN, it) }

        val stats = tracker.currentSnapshot().statsFor(LatencyStage.TOTAL_CHECKIN)
        assertEquals(20, stats.sampleCount)
        assertEquals(100L, stats.medianMs) // ceil(0.50 * 20) = 10th item = 100
        assertEquals(190L, stats.p95Ms)    // ceil(0.95 * 20) = 19th item = 190
        assertEquals(10L, stats.minMs)
        assertEquals(200L, stats.maxMs)

        tracker.reset()
        assertEquals(0, tracker.currentSnapshot().statsFor(LatencyStage.TOTAL_CHECKIN).sampleCount)

        // All ScannerState & QualityIssue localizations across FR, AR, EN
        ScannerState.entries.forEach { state ->
            assertTrue(state.localizedMessage(FrenchStrings, QualityIssue.TOO_FAR).isNotBlank())
            assertTrue(state.localizedMessage(ArabicStrings, QualityIssue.TOO_FAR).isNotBlank())
            assertTrue(state.localizedMessage(EnglishStrings, QualityIssue.TOO_FAR).isNotBlank())
        }
        QualityIssue.entries.forEach { issue ->
            assertTrue(issue.localizedMessage(FrenchStrings).isNotBlank())
            assertTrue(issue.localizedMessage(ArabicStrings).isNotBlank())
            assertTrue(issue.localizedMessage(EnglishStrings).isNotBlank())
        }
        EnrollmentPoseStep.entries.forEach { step ->
            assertTrue(step.localizedTitle(FrenchStrings).isNotBlank())
            assertTrue(step.localizedTitle(ArabicStrings).isNotBlank())
            assertTrue(step.localizedTitle(EnglishStrings).isNotBlank())
            assertTrue(step.localizedInstruction(FrenchStrings).isNotBlank())
            assertTrue(step.localizedInstruction(ArabicStrings).isNotBlank())
            assertTrue(step.localizedInstruction(EnglishStrings).isNotBlank())
        }
    }

    @Test
    fun frontalOnlyEnrollment_enforcesOpenEyesAndTightPoseAndFusesMultipleSamples() {
        val sig = goodSignal()

        // 1. Only FRONT pose step remains (Left/Right head turns removed)
        assertEquals(listOf(EnrollmentPoseStep.FRONT), EnrollmentPoseStep.entries)

        // Crisp centered frontal face with open eyes passes within ±12° yaw/roll
        val frontOk = analyzer.evaluateFrontalEnrollment(
            faces = listOf(idealGeometry(yaw = 10f, pitch = -6f, roll = -9f)),
            signal = sig
        )
        assertTrue(frontOk.isAcceptable)
        assertEquals(EnrollmentPoseStep.FRONT, frontOk.matchedPoseStep)

        // Turning head beyond ±12° yaw or roll is rejected during frontal enrollment
        val badYaw = analyzer.evaluateFrontalEnrollment(
            faces = listOf(idealGeometry(yaw = 13.5f, roll = 0f)),
            signal = sig
        )
        assertFalse(badYaw.isAcceptable)
        assertEquals(QualityIssue.LOOK_STRAIGHT, badYaw.issue)

        val badRoll = analyzer.evaluateFrontalEnrollment(
            faces = listOf(idealGeometry(yaw = 0f, roll = 13.2f)),
            signal = sig
        )
        assertFalse(badRoll.isAcceptable)
        assertEquals(QualityIssue.TILT_HEAD, badRoll.issue)

        // Closed / blinking eyes are rejected during frontal enrollment
        val closedEye = analyzer.evaluateFrontalEnrollment(
            faces = listOf(idealGeometry(leftEyeOpenProbability = 0.20f, rightEyeOpenProbability = 0.90f)),
            signal = sig
        )
        assertFalse(closedEye.isAcceptable)
        assertEquals(QualityIssue.EYES_CLOSED, closedEye.issue)

        // Off-center face beyond 0.24..0.76 is rejected during frontal enrollment
        val offCenter = analyzer.evaluateFrontalEnrollment(
            faces = listOf(idealGeometry(centerX = 0.20f)),
            signal = sig
        )
        assertFalse(offCenter.isAcceptable)
        assertEquals(QualityIssue.OFF_CENTER, offCenter.issue)

        // 2. Multi-sample frontal fusion computes normalized L2 average embedding across 4 frames
        val engine = FaceRecognitionEngine(BiometricCryptoManager(CountingTestKeyProvider()))
        val s1 = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[0] = 0.98f; this[1] = 0.12f }
        val s2 = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[0] = 0.99f; this[1] = 0.04f }
        val s3 = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[0] = 0.99f; this[1] = -0.04f }
        val s4 = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[0] = 0.98f; this[1] = -0.12f }

        val fused = engine.fuseFrontalDescriptors(listOf(s1, s2, s3, s4))
        assertEquals(FaceRecognitionEngine.EMBEDDING_DIMENSION, fused.size)
        val normSq = fused.sumOf { (it * it).toDouble() }
        assertEquals(1.0, normSq, 0.001)
        assertTrue(engine.cosineSimilarity(fused, s2) > 0.995f)
    }

    @Test
    fun faceCropNormalizerAndCheckInConsensus_ensureDistanceInvarianceAndFastValidation() {
        // Eye-landmark roll angle & 18% padded square canonical ROI
        val roll = FaceCropNormalizer.computeEyeRollDegrees(
            leftEyeX = 100f,
            leftEyeY = 100f,
            rightEyeX = 200f,
            rightEyeY = 100f
        )
        assertEquals(0f, roll, 0.01f)

        val tiltedRoll = FaceCropNormalizer.computeEyeRollDegrees(
            leftEyeX = 100f,
            leftEyeY = 100f,
            rightEyeX = 200f,
            rightEyeY = 200f
        )
        assertEquals(45f, tiltedRoll, 0.1f)

        val geom = FaceCropNormalizer.computeCanonicalGeometry(
            left = 200f,
            top = 300f,
            right = 300f,
            bottom = 420f,
            imageWidth = 1280,
            imageHeight = 720,
            rollAngleDeg = 0f
        )
        assertEquals(FaceCropNormalizer.CANONICAL_INPUT_SIZE, geom.outputSizePx)
        // baseSide = max(100, 120) = 120; padded = 120 * (1 + 2 * 0.18) = 163.2
        assertEquals(163.2f, geom.cropSidePx, 0.2f)
        assertEquals(250f, geom.centerX, 0.1f)
        assertEquals(360f, geom.centerY, 0.1f)

        // Point de-rotation restores aligned landmark horizontal symmetry
        val (rotX, rotY) = FaceCropNormalizer.rotatePoint(
            x = 100f,
            y = 10f,
            pivotX = 100f,
            pivotY = 100f,
            angleDeg = 90f
        )
        assertEquals(190f, rotX, 0.1f)
        assertEquals(100f, rotY, 0.1f)

        // Euclidean consistency matches cosine distance
        val a = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[0] = 1f }
        val b = FloatArray(FaceRecognitionEngine.EMBEDDING_DIMENSION).apply { this[1] = 1f }
        assertEquals(kotlin.math.sqrt(2f), FaceMatcher.euclideanDistance(a, b), 0.001f)

        // CheckInFrameConsensus: strong single frame validates immediately; borderline requires 2 concordant frames
        val consensus = CheckInFrameConsensus()
        val stuA = StudentEntity(id = 1, fullName = "Amina", className = "1AM", badgeCode = "B1")
        val stuB = StudentEntity(id = 2, fullName = "Rami", className = "1AM", badgeCode = "B2")

        val instant = consensus.evaluate(
            decision = MatchDecision.Matched(stuA, confidence = 0.80f, marginOverRunnerUp = 0.08f),
            threshold = 0.70f,
            nowMs = 1_000L
        )
        assertTrue(instant is CheckInConsensusOutcome.Confirmed)

        val border1 = consensus.evaluate(
            decision = MatchDecision.Matched(stuB, confidence = 0.715f, marginOverRunnerUp = 0.03f),
            threshold = 0.70f,
            nowMs = 1_400L
        )
        assertTrue(border1 is CheckInConsensusOutcome.AwaitingSecondFrame)

        val border2 = consensus.evaluate(
            decision = MatchDecision.Matched(stuB, confidence = 0.720f, marginOverRunnerUp = 0.03f),
            threshold = 0.70f,
            nowMs = 1_700L
        )
        assertTrue(border2 is CheckInConsensusOutcome.Confirmed)
        assertEquals(stuB.id, (border2 as CheckInConsensusOutcome.Confirmed).student.id)

        // Single Unknown frame does not falsely reject; 3 consecutive Unknown frames reject cleanly
        assertTrue(consensus.evaluate(MatchDecision.Unknown(0.30f), 0.70f, 2_000L) is CheckInConsensusOutcome.AwaitingSecondFrame)
        assertTrue(consensus.evaluate(MatchDecision.Unknown(0.32f), 0.70f, 2_300L) is CheckInConsensusOutcome.AwaitingSecondFrame)
        assertEquals(
            CheckInConsensusOutcome.RejectedUnknown,
            consensus.evaluate(MatchDecision.Unknown(0.29f), 0.70f, 2_600L)
        )
    }

    @Test
    fun faceMatcher_handlesTwoThousandEnrolledStudentsWithZeroExtraDecrypts() {
        val keyProvider = CountingTestKeyProvider()
        val crypto = BiometricCryptoManager(keyProvider)
        val matcher = FaceMatcher(
            cryptoManager = crypto,
            modelVersion = FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = FaceRecognitionEngine.EMBEDDING_DIMENSION
        )

        val dim = FaceRecognitionEngine.EMBEDDING_DIMENSION
        fun makeUniqueVec(idx: Int): FloatArray = FloatArray(dim).apply {
            this[idx % dim] = 1f
            this[(idx / dim) % dim] += 0.65f
            this[(idx * 7 + 3) % dim] += 0.35f + (idx % 13) * 0.03f
            this[(idx * 13 + 19) % dim] += 0.25f + ((idx / 13) % 17) * 0.025f
        }
        val roster = (1..2000).map { idx ->
            val vec = makeUniqueVec(idx)
            StudentEntity(
                id = idx,
                studentUid = StudentEntity.generateNumericReferenceId(
                    gender = if (idx % 2 == 0) "M" else "F",
                    seedIndex = idx
                ),
                fullName = "Student $idx",
                className = "1AM ${(idx % 6) + 1}",
                badgeCode = "B-$idx",
                encryptedFaceEmbedding = crypto.encryptEmbedding(vec),
                embeddingModelVersion = FaceRecognitionEngine.MODEL_VERSION,
                embeddingDimension = dim,
                biometricConsent = true,
                faceEnrolledAt = 1_700_000_000L
            )
        }

        matcher.warmUp(roster, requireConsent = true)
        val fetchesAfterWarmup = keyProvider.keyFetchCount

        val targetIdx = 1337
        val probe = makeUniqueVec(targetIdx)
        val startNs = System.nanoTime()
        val decision = matcher.match(probe, roster, threshold = 0.72f, requireConsent = true)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertTrue(decision is MatchDecision.Matched)
        assertEquals(targetIdx, (decision as MatchDecision.Matched).student.id)
        assertEquals(fetchesAfterWarmup, keyProvider.keyFetchCount)
        assertTrue("2,000-student match took ${elapsedMs}ms", elapsedMs < 250L)
    }

    @Test
    fun ambientBehaviorAnalyzer_detectsLaughingAndRestlessWithStrictCooldown() {
        val analyzer = AmbientBehaviorAnalyzer(cooldownMs = 7_000L)

        fun sample(
            ts: Long,
            smile: Float? = 0.1f,
            unstable: Boolean = false,
            cx: Float = 0.5f,
            yaw: Float = 0f
        ) = AmbientFrameSample(
            centerX = cx,
            centerY = 0.5f,
            widthRatio = 0.42f,
            heightRatio = 0.52f,
            yaw = yaw,
            pitch = 0f,
            roll = 0f,
            smilingProbability = smile,
            isUnstable = unstable,
            trackingId = 7,
            timestampMs = ts
        )

        // Single smiling frame must NOT trigger
        assertEquals(null, analyzer.evaluate(sample(ts = 1_000L, smile = 0.80f)))
        assertEquals(null, analyzer.evaluate(sample(ts = 1_050L, smile = 0.81f)))
        // Sustained laughing triggers LAUGHING
        assertEquals(AmbientMoodCue.LAUGHING, analyzer.evaluate(sample(ts = 1_100L, smile = 0.82f)))

        // Strict cooldown blocks triggers within 7,000 ms (even across NO_FACE resets)
        assertEquals(null, analyzer.evaluate(null))
        assertEquals(null, analyzer.evaluate(sample(ts = 4_000L, smile = 0.95f)))
        assertEquals(null, analyzer.evaluate(sample(ts = 4_050L, smile = 0.95f)))
        assertEquals(null, analyzer.evaluate(sample(ts = 4_100L, smile = 0.95f)))

        // After cooldown (>= 7,000 ms) consecutive agitation triggers RESTLESS
        assertEquals(null, analyzer.evaluate(sample(ts = 8_200L, unstable = true, yaw = 12f)))
        assertEquals(null, analyzer.evaluate(sample(ts = 8_250L, unstable = true, yaw = -14f)))
        assertEquals(null, analyzer.evaluate(sample(ts = 8_300L, unstable = true, yaw = 15f)))
        assertEquals(AmbientMoodCue.RESTLESS, analyzer.evaluate(sample(ts = 8_350L, unstable = true, yaw = -11f)))
    }

    @Test
    fun voiceAssistantPlayer_buildsAlreadyCheckedInAndAmbientPhrasesInFrenchAndArabic() {
        assertEquals("Déjà pointé", VoiceAssistantPlayer.buildAlreadyCheckedInPhrase("FR"))
        assertEquals("مُسَجَّلٌ مُسْبَقًا", VoiceAssistantPlayer.buildAlreadyCheckedInPhrase("AR"))

        val laughFr = VoiceAssistantPlayer.selectAmbientPhrase(AmbientMoodCue.LAUGHING, "FR", 0)
        val laughAr = VoiceAssistantPlayer.selectAmbientPhrase(AmbientMoodCue.LAUGHING, "AR", 0)
        val restlessFr = VoiceAssistantPlayer.selectAmbientPhrase(AmbientMoodCue.RESTLESS, "FR", 0)
        val restlessAr = VoiceAssistantPlayer.selectAmbientPhrase(AmbientMoodCue.RESTLESS, "AR", 0)

        assertTrue(laughFr.contains("rigoler", ignoreCase = true))
        assertTrue(VoiceAssistantPlayer.containsArabicScript(laughAr))
        assertTrue(restlessFr.isNotBlank())
        assertTrue(VoiceAssistantPlayer.containsArabicScript(restlessAr))

        // Verify all Arabic ambient phrases contain complete natural words, no XML tags,
        // no tatweel, and no isolated single Arabic letters
        val allArabicAmbient = VoiceAssistantPlayer.ambientLaughingPhrases("AR") +
            VoiceAssistantPlayer.ambientRestlessPhrases("AR")
        val isolatedArabicLetterRegex = Regex("(?<=^|\\s)[\\u0621-\\u064A][\\u064B-\\u065F\\u0670]?(?=$|\\s|[!?.،؛؟])")
        allArabicAmbient.forEach { phrase ->
            assertFalse("Unexpected XML tag in $phrase", phrase.contains('<') || phrase.contains('>'))
            assertFalse("Unexpected tatweel in $phrase", phrase.contains('\u0640'))
            assertFalse("Unexpected initial alef kasra in $phrase", phrase.contains("ا\u0650"))
            assertFalse("Unexpected isolated single Arabic letter in $phrase", isolatedArabicLetterRegex.containsMatchIn(phrase))
        }

        val defaults = AppSettings()
        assertTrue(defaults.ambientVoiceEnabled)
        assertEquals("FR", defaults.ambientVoiceLanguage)
    }

    @Test
    fun arabicPronunciationLexicon_enforcesHarakatSanitizationAndSafeSsmlFallback() {
        val lexicon = ArabicPronunciationLexicon()

        // Exact vocalization eliminates fatha/kasra ambiguity and avoids invalid initial sukun (مْ)
        assertEquals("مُسَجَّلٌ مُسْبَقًا", lexicon.applyVocalizedLexicon("مسجل مسبقا"))
        assertEquals("مُسَجَّلٌ مُسْبَقًا", lexicon.applyVocalizedLexicon("مسجل مسبقاً"))
        assertEquals("مَرْحَبًا، إيناس بن علي", lexicon.applyVocalizedLexicon("مرحباً، إيناس بن علي"))
        assertEquals("بِالصِّحَّةِ وَالْهَنَا", lexicon.applyVocalizedLexicon("بالصحة و الهنا"))

        // Residual XML/SSML tags (<phoneme>, <sub>, <prosody>, <lang>), control chars,
        // tatweel, and spaced/hyphenated single letters are stripped/normalized cleanly
        val dirtyTagInput = "<speak><lang xml:lang=\"ar-XA\"><phoneme alphabet=\"ipa\" ph=\"test\">" +
            "<prosody rate=\"slow\">لَا تَضْحَكْ</prosody></phoneme>، <sub alias=\"تَوَقَّفْ\">تـوَقَّفْ</sub></lang></speak>"
        val sanitizedFromTags = lexicon.preparePlainArabicForTts(dirtyTagInput)
        assertFalse(sanitizedFromTags.contains('<'))
        assertFalse(sanitizedFromTags.contains('>'))
        assertFalse(sanitizedFromTags.contains("phoneme"))
        assertFalse(sanitizedFromTags.contains("prosody"))
        assertFalse(sanitizedFromTags.contains('\u0640'))
        assertTrue(sanitizedFromTags.contains("لَا تَضْحَكْ"))

        val spacedLetters = lexicon.preparePlainArabicForTts("م ر ح ب ا\u200B، ا-ل-ض-ح-ك")
        assertEquals("مَرْحَبًا، الضحك", spacedLetters)

        // Safe SSML never emits unsupported <phoneme>, <lang>, <sub>, or <prosody> tags
        val ssmlAlready = lexicon.buildArabicSsml("مسجل مسبقا", "ar-XA")
        assertEquals("<speak>مُسَجَّلٌ مُسْبَقًا</speak>", ssmlAlready)
        assertFalse(ssmlAlready.contains("<phoneme"))
        assertFalse(ssmlAlready.contains("<lang"))
        assertFalse(ssmlAlready.contains("<sub"))
        assertFalse(ssmlAlready.contains("<prosody"))

        val ssmlLaugh = lexicon.buildArabicSsml("لا تضحك، توقف عن الضحك !", "ar-SA")
        assertEquals("<speak>لَا تَضْحَكْ<break time=\"110ms\"/>تَوَقَّفْ عَنِ الضَّحِكِ!</speak>", ssmlLaugh)

        // Runtime pronunciation lexicon override injects domain terms on the fly
        lexicon.registerPronunciationRule(
            term = "فطور الصباح",
            vocalized = "فُطُورُ الصَّبَاحِ"
        )
        assertEquals("فُطُورُ الصَّبَاحِ", lexicon.applyVocalizedLexicon("فطور الصباح"))

        // Only Google Speech Services supports safe SSML; Samsung & unknown engines get plain vocalized Arabic
        assertTrue(VoiceAssistantPlayer.supportsSsmlEngine(VoiceAssistantPlayer.GOOGLE_TTS_PACKAGE))
        assertFalse(VoiceAssistantPlayer.supportsSsmlEngine(VoiceAssistantPlayer.SAMSUNG_TTS_PACKAGE))
        assertFalse(VoiceAssistantPlayer.supportsSsmlEngine("org.espeak.unknown"))

        // Guaranteed plain vocalized Arabic fallback when offline / SSML disabled / unsupported engine
        val samsungPayload = VoiceAssistantPlayer.prepareSystemTtsPayload(
            rawText = "ابتسامة جميلة، لكن اثبت لحظة ليتعرف عليك الماسح!",
            isArabic = true,
            enginePackage = VoiceAssistantPlayer.SAMSUNG_TTS_PACKAGE,
            allowSsml = true,
            lexicon = lexicon
        )
        assertFalse(samsungPayload.contains('<'))
        assertEquals("ابْتِسَامَةٌ جَمِيلَةٌ، لَكِنِ اثْبُتْ لَحْظَةً لِيَتَعَرَّفَ عَلَيْكَ الْمَاسِحُ!", samsungPayload)

        val offlineGooglePayload = VoiceAssistantPlayer.prepareSystemTtsPayload(
            rawText = "لا تقلق، اثبت قليلا أمام الكاميرا!",
            isArabic = true,
            enginePackage = VoiceAssistantPlayer.GOOGLE_TTS_PACKAGE,
            allowSsml = false,
            lexicon = lexicon
        )
        assertFalse(offlineGooglePayload.contains('<'))
        assertEquals("لَا تَقْلَقْ، اثْبُتْ قَلِيلًا أَمَامَ الْكَامِيرَا!", offlineGooglePayload)

        // Every Arabic announcement (greeting, already-checked-in, smile/laughing, restlessness)
        // must normalize cleanly without raw XML/SSML tags or isolated single letters for any fallback engine.
        val isolatedArabicLetterRegex = Regex("(?<=^|\\s)[\\u0621-\\u064A][\\u064B-\\u065F\\u0670]?(?=$|\\s|[!?.،؛؟])")
        val allSpokenArabicInputs = listOf(
            VoiceAssistantPlayer.buildGreetingPhrase("إيناس بن علي", "AR"),
            VoiceAssistantPlayer.buildAlreadyCheckedInPhrase("AR"),
            "السلام عليكم، إيناس بن علي، بالصحة و الهنا"
        ) + VoiceAssistantPlayer.ambientLaughingPhrases("AR") + VoiceAssistantPlayer.ambientRestlessPhrases("AR")

        allSpokenArabicInputs.forEach { rawPhrase ->
            listOf(
                VoiceAssistantPlayer.GOOGLE_TTS_PACKAGE,
                VoiceAssistantPlayer.SAMSUNG_TTS_PACKAGE,
                null
            ).forEach { enginePkg ->
                val plainPayload = VoiceAssistantPlayer.prepareSystemTtsPayload(
                    rawText = rawPhrase,
                    isArabic = true,
                    enginePackage = enginePkg,
                    allowSsml = false,
                    lexicon = lexicon
                )
                assertTrue("Expected non-blank Arabic payload for $rawPhrase", plainPayload.isNotBlank())
                assertFalse("Plain payload must have zero XML tags ($plainPayload)", plainPayload.contains('<') || plainPayload.contains('>'))
                assertFalse("Plain payload must have zero tatweel ($plainPayload)", plainPayload.contains('\u0640'))
                assertFalse("Plain payload must not spell single Arabic letters ($plainPayload)", isolatedArabicLetterRegex.containsMatchIn(plainPayload))
            }

            val googleSsmlPayload = VoiceAssistantPlayer.prepareSystemTtsPayload(
                rawText = rawPhrase,
                isArabic = true,
                enginePackage = VoiceAssistantPlayer.GOOGLE_TTS_PACKAGE,
                allowSsml = true,
                lexicon = lexicon
            )
            assertTrue(googleSsmlPayload.startsWith("<speak>") && googleSsmlPayload.endsWith("</speak>"))
            assertFalse(googleSsmlPayload.contains("<phoneme"))
            assertFalse(googleSsmlPayload.contains("<lang"))
            assertFalse(googleSsmlPayload.contains("<sub"))
            assertFalse(googleSsmlPayload.contains("<prosody"))
        }
    }

    @Test
    fun arabicVoiceSelector_prioritizesHighFidelityLocaleAndNetworkWithOfflineFallback() {
        val candidates = listOf(
            VoiceCandidateDescriptor(
                id = "ar-eg-local-normal",
                localeTag = "ar-EG",
                quality = 300,
                latency = 100,
                isNetworkRequired = false,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "ar-sa-local-high",
                localeTag = "ar-SA",
                quality = 400,
                latency = 120,
                isNetworkRequired = false,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "ar-xa-network-very-high",
                localeTag = "ar-XA",
                quality = 500,
                latency = 200,
                isNetworkRequired = true,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "ar-xa-local-high",
                localeTag = "ar-XA",
                quality = 400,
                latency = 110,
                isNetworkRequired = false,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "ar-xa-not-installed",
                localeTag = "ar-XA",
                quality = 500,
                latency = 90,
                isNetworkRequired = false,
                isInstalled = false
            )
        )

        val (onlinePrimary, onlineOfflineFallback) = ArabicPronunciationLexicon.selectPrimaryAndOfflineVoices(
            candidates = candidates,
            langPrefix = "ar",
            preferredTags = ArabicPronunciationLexicon.HIGH_FIDELITY_ARABIC_TAGS,
            networkAvailable = true
        )
        assertEquals("ar-xa-network-very-high", onlinePrimary?.id)
        assertEquals("ar-xa-local-high", onlineOfflineFallback?.id)

        // When device goes offline, transparent fallback picks installed high-quality ar-XA voice
        val (offlinePrimary, offlineBackup) = ArabicPronunciationLexicon.selectPrimaryAndOfflineVoices(
            candidates = candidates,
            langPrefix = "ar",
            preferredTags = ArabicPronunciationLexicon.HIGH_FIDELITY_ARABIC_TAGS,
            networkAvailable = false
        )
        assertEquals("ar-xa-local-high", offlinePrimary?.id)
        assertEquals("ar-xa-local-high", offlineBackup?.id)
    }

    @Test
    fun resolveBackDestination_alwaysKeepsUserInsideAppAcrossAllRoutesAndKioskStates() {
        val allRoutes = listOf(
            AppRoute.CheckIn,
            AppRoute.Meals,
            AppRoute.Dashboard,
            AppRoute.Students,
            AppRoute.Classes,
            AppRoute.History,
            AppRoute.Statistics,
            AppRoute.Settings,
            AppRoute.TvDisplay
        )

        // Kiosk lock always stays on or returns to CheckIn
        allRoutes.forEach { current ->
            allRoutes.forEach { previous ->
                assertEquals(
                    AppRoute.CheckIn,
                    resolveBackDestination(current, previous, isKioskLocked = true)
                )
            }
        }

        // Back from CheckIn stays on CheckIn
        assertEquals(
            AppRoute.CheckIn,
            resolveBackDestination(AppRoute.CheckIn, AppRoute.Dashboard, isKioskLocked = false)
        )

        // Back from secondary screen returns to valid non-TV previous route, otherwise CheckIn
        assertEquals(
            AppRoute.Dashboard,
            resolveBackDestination(AppRoute.Students, AppRoute.Dashboard, isKioskLocked = false)
        )
        assertEquals(
            AppRoute.CheckIn,
            resolveBackDestination(AppRoute.Dashboard, AppRoute.TvDisplay, isKioskLocked = false)
        )
        assertEquals(
            AppRoute.CheckIn,
            resolveBackDestination(AppRoute.Settings, AppRoute.Settings, isKioskLocked = false)
        )
    }

    @Test
    fun frenchFemaleVoiceSelector_prioritizesFemaleVoicesOverMaleVoices() {
        val candidates = listOf(
            VoiceCandidateDescriptor(
                id = "fr-fr-x-frd-network",
                localeTag = "fr-FR",
                quality = 500,
                latency = 100,
                isNetworkRequired = true,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "fr-fr-x-frb-local",
                localeTag = "fr-FR",
                quality = 400,
                latency = 80,
                isNetworkRequired = false,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "fr-fr-x-frc-network",
                localeTag = "fr-FR",
                quality = 500,
                latency = 120,
                isNetworkRequired = true,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "fr-fr-x-fra-local",
                localeTag = "fr-FR",
                quality = 400,
                latency = 100,
                isNetworkRequired = false,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "fr-FR-language",
                localeTag = "fr-FR",
                quality = 400,
                latency = 90,
                isNetworkRequired = false,
                isInstalled = true
            )
        )

        val (onlinePrimary, offlineFallback) = ArabicPronunciationLexicon.selectPrimaryAndOfflineVoices(
            candidates = candidates,
            langPrefix = "fr",
            preferredTags = listOf("fr-fr", "fr-ca", "fr-be", "fr-ch", "fr"),
            networkAvailable = true,
            preferFemale = true
        )
        assertEquals("fr-fr-x-frc-network", onlinePrimary?.id)
        assertEquals("fr-fr-x-fra-local", offlineFallback?.id)

        // Even when only an offline female voice and a higher-quality network male voice exist, female wins
        val mixedCandidates = listOf(
            VoiceCandidateDescriptor(
                id = "fr-fr-x-frd-network",
                localeTag = "fr-FR",
                quality = 500,
                latency = 80,
                isNetworkRequired = true,
                isInstalled = true
            ),
            VoiceCandidateDescriptor(
                id = "samsung-fr-custom",
                localeTag = "fr-FR",
                quality = 400,
                latency = 120,
                isNetworkRequired = false,
                isInstalled = true,
                features = setOf("gender=female")
            )
        )
        val (femaleOnline, femaleOffline) = ArabicPronunciationLexicon.selectPrimaryAndOfflineVoices(
            candidates = mixedCandidates,
            langPrefix = "fr",
            preferredTags = listOf("fr-fr", "fr"),
            networkAvailable = true,
            preferFemale = true
        )
        assertEquals("samsung-fr-custom", femaleOnline?.id)
        assertEquals("samsung-fr-custom", femaleOffline?.id)

        // ISO-639-2 prefix "fra-FRA" without gender hint stays neutral unless explicitly tagged
        assertEquals(
            0,
            ArabicPronunciationLexicon.frenchFemalePreferenceRank(
                VoiceCandidateDescriptor("fra-FRA-default", "fr-FR", 400, 100, false, true)
            )
        )

        // Offline-only mode prefers liveliest installed offline female voice (vlf/frc > fra) and ignores network voices
        val offlinePool = listOf(
            VoiceCandidateDescriptor("fr-fr-x-fra-local", "fr-FR", 400, 100, false, true),
            VoiceCandidateDescriptor("fr-fr-x-frc-local", "fr-FR", 400, 110, false, true),
            VoiceCandidateDescriptor("fr-fr-x-vlf-network", "fr-FR", 500, 90, true, true),
            VoiceCandidateDescriptor("fr-fr-x-frd-local", "fr-FR", 400, 80, false, true)
        )
        val (offlineLivelyPrimary, offlineLivelyFallback) = ArabicPronunciationLexicon.selectPrimaryAndOfflineVoices(
            candidates = offlinePool,
            langPrefix = "fr",
            preferredTags = listOf("fr-fr", "fr"),
            networkAvailable = false,
            preferFemale = true
        )
        assertEquals("fr-fr-x-frc-local", offlineLivelyPrimary?.id)
        assertEquals("fr-fr-x-frc-local", offlineLivelyFallback?.id)
    }

    @Test
    fun unifiedStudentsWithFacesBundle_roundTripsStudentsAndVectorsReadyForCheckIn() {
        val crypto = BiometricCryptoManager(CountingTestKeyProvider())
        val dim = FaceRecognitionEngine.EMBEDDING_DIMENSION
        val vecA = FloatArray(dim) { i -> if (i == 0) 0.92f else if (i == 1) 0.39f else 0f }

        val classes = listOf(
            SchoolClassEntity(id = 1, name = "1AM 1", level = "1AM", teacherName = "Mme Salma", colorHex = 0xFF3B82F6L)
        )
        val uidEnrolled = StudentEntity.generateNumericReferenceId("F", seedIndex = 101)
        val uidNoFace = StudentEntity.generateNumericReferenceId("M", seedIndex = 102)
        val stuEnrolled = StudentEntity(
            id = 101,
            studentUid = uidEnrolled,
            firstName = "Inès",
            lastName = "Benali",
            fullName = "Inès Benali",
            className = "1AM 1",
            gender = "F",
            badgeCode = "HORIZON-$uidEnrolled",
            encryptedFaceEmbedding = crypto.encryptEmbedding(vecA),
            embeddingModelVersion = FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = dim,
            biometricConsent = true,
            faceEnrolledAt = 1_750_000_000L
        )
        val stuWithoutFace = StudentEntity(
            id = 102,
            studentUid = uidNoFace,
            firstName = "Karim",
            lastName = "Mansouri",
            fullName = "Karim Mansouri",
            className = "2AM 1",
            gender = "M",
            badgeCode = "HORIZON-$uidNoFace",
            encryptedFaceEmbedding = null,
            embeddingModelVersion = null,
            embeddingDimension = 0,
            biometricConsent = true,
            faceEnrolledAt = null
        )

        val encoded = VectorBundleStorage.encodeStudentsWithVectorsJson(
            classes = classes,
            students = listOf(stuEnrolled, stuWithoutFace),
            decryptVector = { crypto.decryptEmbedding(it) }
        )

        val (parsedSchool, parsedFaces) = VectorBundleStorage.parseUnifiedJsonBundle(encoded)
        assertNotNull(parsedSchool)
        assertNotNull(parsedFaces)

        // Classes include both explicit class and auto-generated missing class ("2AM 1")
        assertEquals(2, parsedSchool!!.classes.size)
        assertTrue(parsedSchool.classes.any { it.name == "1AM 1" && it.teacherName == "Mme Salma" })
        assertTrue(parsedSchool.classes.any { it.name == "2AM 1" })

        assertEquals(2, parsedSchool.students.size)
        val importedEnrolled = parsedSchool.students.first { it.studentUid == uidEnrolled }
        assertEquals("Inès Benali", importedEnrolled.fullName)
        assertTrue(importedEnrolled.biometricConsent)
        assertEquals(1_750_000_000L, importedEnrolled.faceEnrolledAt)

        // Only the enrolled student has a captured 52-D vector ready to restore & warm up
        assertEquals(1, parsedFaces!!.vectors.size)
        assertEquals(0, parsedFaces.skippedIncompatibleCount)
        val decodedVec = parsedFaces.vectors.first()
        assertEquals(uidEnrolled, decodedVec.studentUid)
        assertEquals(dim, decodedVec.vector.size)
        assertEquals(0.92f, decodedVec.vector[0], 0.0001f)
        assertEquals(0.39f, decodedVec.vector[1], 0.0001f)

        // Calling legacy parseVectorJson on a unified bundle with zero vectors returns null cleanly without false skips
        val noVectorsBundle = VectorBundleStorage.encodeStudentsWithVectorsJson(
            classes = classes,
            students = listOf(stuWithoutFace),
            decryptVector = { crypto.decryptEmbedding(it) }
        )
        assertNull(VectorBundleStorage.parseVectorJson(noVectorsBundle))
        val (onlyStudentsSchool, onlyStudentsFaces) = VectorBundleStorage.parseUnifiedJsonBundle(noVectorsBundle)
        assertNotNull(onlyStudentsSchool)
        assertEquals(1, onlyStudentsSchool!!.students.size)
        assertNull(onlyStudentsFaces)
    }

    @Test
    fun resolveStudentByQrCode_matchesReferenceIdBadgeJsonUrlAndRejectsUnknown() {
        val uid1 = StudentEntity.generateNumericReferenceId("F", seedIndex = 201)
        val uid2 = StudentEntity.generateNumericReferenceId("M", seedIndex = 202)
        val stu1 = StudentEntity(
            id = 201,
            studentUid = uid1,
            firstName = "Lina",
            lastName = "Toumi",
            fullName = "Lina Toumi",
            className = "3AM 1",
            badgeCode = "HORIZON-$uid1"
        )
        val stu2 = StudentEntity(
            id = 202,
            studentUid = uid2,
            firstName = "Adem",
            lastName = "Khelifi",
            fullName = "Adem Khelifi",
            className = "4AM 2",
            badgeCode = "BADGE-CUSTOM-202"
        )
        val roster = listOf(stu1, stu2)

        // 16-digit official Reference ID directly & with prefix
        assertEquals(stu1.id, resolveStudentByQrCode(uid1, roster)?.id)
        assertEquals(stu1.id, resolveStudentByQrCode("HORIZON-$uid1", roster)?.id)
        assertEquals(stu1.id, resolveStudentByQrCode("ID:$uid1", roster)?.id)

        // Custom badgeCode
        assertEquals(stu2.id, resolveStudentByQrCode("BADGE-CUSTOM-202", roster)?.id)
        assertEquals(stu2.id, resolveStudentByQrCode("badge:badge-custom-202", roster)?.id)

        // JSON student card payload
        assertEquals(
            stu1.id,
            resolveStudentByQrCode("{\"studentUid\":\"$uid1\",\"name\":\"Lina\"}", roster)?.id
        )

        // URL query & trailing path payloads
        assertEquals(
            stu2.id,
            resolveStudentByQrCode("https://ecole.local/card?id=$uid2", roster)?.id
        )
        assertEquals(
            stu1.id,
            resolveStudentByQrCode("https://ecole.local/eleve/$uid1", roster)?.id
        )

        // Numeric Room ID fallback
        assertEquals(stu2.id, resolveStudentByQrCode("202", roster)?.id)

        // Blank and unknown codes return null
        assertNull(resolveStudentByQrCode("   ", roster))
        assertNull(resolveStudentByQrCode("UNKNOWN-CARD-999999", roster))
    }
}
