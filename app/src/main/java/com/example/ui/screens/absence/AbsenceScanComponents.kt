package com.example.ui.screens.absence

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.BiometricCameraController
import com.example.camera.BoundCameraHandles
import com.example.camera.SmartCameraAnalyzer
import com.example.data.local.AppSettings
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.SessionEntity
import com.example.face.CheckInConsensusOutcome
import com.example.face.CheckInFrameConsensus
import com.example.face.ScannerState
import com.example.face.ScannerUiSnapshot
import com.example.metrics.PerformanceMetricsTracker
import com.example.ui.components.BiometricHolographicOverlay
import com.example.ui.components.CheckInInputMode
import com.example.ui.components.StudentAvatar
import com.example.ui.screens.resolveStudentByQrCode
import com.example.vision.FaceRecognitionEngine
import com.example.vision.SoundFeedbackPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class AbsenceRecentScanItem(
    val studentId: Int,
    val studentName: String,
    val className: String,
    val statusCode: String,
    val methodLabel: String,
    val timeText: String
)

private enum class ScanFeedbackTone { SUCCESS, WARNING, ERROR }

private data class ScanFeedbackBanner(
    val message: String,
    val tone: ScanFeedbackTone
)

/**
 * Royal Purple Soft UI 3-mode selector bar for Espace Absences:
 * Faciale / Code QR / Manuel (localized FR & AR RTL).
 */
@Composable
fun AbsenceModeSelectorBar(
    selectedMode: CheckInInputMode,
    onModeSelected: (CheckInInputMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val x = LocalAbsenceExtraStrings.current

    Surface(
        shape = RoundedCornerShape(50),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("abs_mode_selector_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AbsenceModeChip(
                label = x.scanModeFacial,
                icon = Icons.Rounded.FaceRetouchingNatural,
                selected = selectedMode == CheckInInputMode.FACIAL,
                onClick = { onModeSelected(CheckInInputMode.FACIAL) },
                testTag = "abs_mode_facial",
                modifier = Modifier.weight(1f)
            )
            AbsenceModeChip(
                label = x.scanModeQr,
                icon = Icons.Rounded.QrCode2,
                selected = selectedMode == CheckInInputMode.QR_CODE,
                onClick = { onModeSelected(CheckInInputMode.QR_CODE) },
                testTag = "abs_mode_qr",
                modifier = Modifier.weight(1f)
            )
            AbsenceModeChip(
                label = x.scanModeManual,
                icon = Icons.Rounded.TouchApp,
                selected = selectedMode == CheckInInputMode.MANUAL,
                onClick = { onModeSelected(CheckInInputMode.MANUAL) },
                testTag = "abs_mode_manual",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AbsenceModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(AbsColors.PurplePrimary, AbsColors.PurpleLight))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val contentColor = if (selected) Color.White else AbsColors.TextSecondary

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgBrush)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Live CameraX scanner panel supporting both offline ZXing QR decoding and
 * on-device ML Kit facial recognition for Espace Absences.
 */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun AbsenceScannerPanel(
    mode: CheckInInputMode,
    candidateStudents: List<StudentEntity>,
    allStudents: List<StudentEntity>,
    targetStatus: String,
    onTargetStatusChange: (String) -> Unit,
    settings: AppSettings,
    faceEngine: FaceRecognitionEngine?,
    metricsTracker: PerformanceMetricsTracker,
    restrictedClassName: String? = null,
    currentStatusProvider: (Int) -> String,
    onStudentMarked: (student: StudentEntity, statusCode: String, methodLabel: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val isQrMode = mode == CheckInInputMode.QR_CODE
    val effectiveFaceEngine = faceEngine ?: remember { FaceRecognitionEngine() }
    val ownsFaceEngine = faceEngine == null
    DisposableEffect(ownsFaceEngine) {
        onDispose {
            if (ownsFaceEngine) effectiveFaceEngine.close()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var isScanningActive by remember(mode) { mutableStateOf(true) }
    var useFrontCamera by rememberSaveable(mode) {
        mutableStateOf(if (mode == CheckInInputMode.FACIAL) settings.useFrontCamera else false)
    }
    var cameraError by remember(mode) { mutableStateOf<String?>(null) }
    var scannerSnapshot by remember { mutableStateOf(ScannerUiSnapshot()) }
    var feedbackBanner by remember(mode) { mutableStateOf<ScanFeedbackBanner?>(null) }
    var lastScanStudentId by remember { mutableStateOf<Int?>(null) }
    var lastScanAtMs by remember { mutableLongStateOf(0L) }
    val recentScans = remember { mutableStateListOf<AbsenceRecentScanItem>() }
    val faceConsensus = remember(mode) {
        CheckInFrameConsensus(
            unknownStreakThreshold = 2,
            strongMarginDelta = 0.18f,
            minStrongMarginOverRunnerUp = 0.10f,
            maxGapBetweenFramesMs = 2_000L
        )
    }

    val analysisExecutor = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "horizon-absence-scan").apply { isDaemon = true }
        }
    }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    val latestStudents by rememberUpdatedState(allStudents.ifEmpty { candidateStudents })
    val latestCandidates by rememberUpdatedState(candidateStudents)
    val latestTargetStatus by rememberUpdatedState(targetStatus)
    val latestRestrictedClass by rememberUpdatedState(restrictedClassName)
    val latestCurrentStatus by rememberUpdatedState(currentStatusProvider)
    val latestOnMarked by rememberUpdatedState(onStudentMarked)
    val latestSoundOn by rememberUpdatedState(settings.soundEnabled)
    val latestThreshold by rememberUpdatedState(settings.confidenceThreshold)
    val latestRequireConsent by rememberUpdatedState(settings.requireParentalConsent)
    val latestScanningActive by rememberUpdatedState(isScanningActive)
    val latestStrings by rememberUpdatedState(s)
    val latestExtra by rememberUpdatedState(x)

    val enrolledFaceCount = remember(candidateStudents) {
        candidateStudents.count { it.hasEnrolledFace }
    }

    fun handleRecognizedStudent(student: StudentEntity, methodLabel: String) {
        val now = System.currentTimeMillis()
        if (lastScanStudentId == student.id && (now - lastScanAtMs) < 1800L) return
        val restricted = latestRestrictedClass
        if (restricted != null && !student.className.equals(restricted, ignoreCase = true)) {
            lastScanStudentId = student.id
            lastScanAtMs = now
            SoundFeedbackPlayer.playUnknown(latestSoundOn)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            feedbackBanner = ScanFeedbackBanner(
                message = String.format(latestStrings.locale, latestExtra.scanWrongClassFmt, student.displayFullName, student.className, restricted),
                tone = ScanFeedbackTone.WARNING
            )
            return
        }

        val statusToApply = latestTargetStatus
        val statusLabel = if (statusToApply == AbsenceStatus.LATE) latestStrings.statusLate else latestStrings.statusPresent
        val existingStatus = latestCurrentStatus(student.id)
        lastScanStudentId = student.id
        lastScanAtMs = now

        if (existingStatus == statusToApply) {
            SoundFeedbackPlayer.playAlreadyCheckedIn(latestSoundOn)
            feedbackBanner = ScanFeedbackBanner(
                message = String.format(latestStrings.locale, latestExtra.scanAlreadyMarkedFmt, student.displayFullName, statusLabel),
                tone = ScanFeedbackTone.WARNING
            )
            return
        }

        SoundFeedbackPlayer.playAccepted(latestSoundOn)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnMarked(student, statusToApply, methodLabel)
        val timeText = SimpleDateFormat("HH:mm", latestStrings.locale).format(Date(now))
        recentScans.add(
            0,
            AbsenceRecentScanItem(
                studentId = student.id,
                studentName = student.displayFullName,
                className = student.className,
                statusCode = statusToApply,
                methodLabel = methodLabel,
                timeText = timeText
            )
        )
        if (recentScans.size > 15) {
            recentScans.removeAt(recentScans.lastIndex)
        }
        feedbackBanner = ScanFeedbackBanner(
            message = String.format(latestStrings.locale, latestExtra.scanMarkedSuccessFmt, student.displayFullName, statusLabel, methodLabel),
            tone = ScanFeedbackTone.SUCCESS
        )
    }

    val isFaceMatchBusy = remember { AtomicBoolean(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Target status selector: Présent / Retard
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AbsColors.CardWhite,
            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = x.scanMarkAsLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbsColors.TextSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                listOf(
                    Triple(AbsenceStatus.PRESENT, s.statusPresent, AbsColors.GreenSolid),
                    Triple(AbsenceStatus.LATE, s.statusLate, AbsColors.OrangeSolid)
                ).forEach { (code, lbl, color) ->
                    val active = targetStatus == code
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) color else AbsColors.LavenderBg,
                        border = if (active) null else BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("abs_scan_target_$code")
                            .clickable(role = Role.RadioButton) { onTargetStatusChange(code) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (code == AbsenceStatus.PRESENT) Icons.Rounded.CheckCircle else Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (active) Color.White else color,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = lbl,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color.White else AbsColors.TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Camera Viewport Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AbsColors.CardWhite,
            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
        ) {
            when {
                !hasCameraPermission -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AbsColors.LavenderSurface)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(AbsColors.PurpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = AbsColors.PurplePrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = x.scanCameraPermissionTitle,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = AbsColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = x.scanCameraPermissionBody,
                            fontSize = 12.sp,
                            color = AbsColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("abs_request_camera_btn")
                        ) {
                            Text(x.scanCameraPermissionBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                cameraError != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AbsColors.LavenderSurface)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = AbsColors.OrangeDark,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = cameraError.orEmpty(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AbsColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val previewView = remember {
                            PreviewView(context).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        }
                        var boundHandles by remember { mutableStateOf<BoundCameraHandles?>(null) }

                        DisposableEffect(isScanningActive, isQrMode, useFrontCamera, settings.highResolution) {
                            var disposed = false
                            if (!isScanningActive) {
                                return@DisposableEffect onDispose { disposed = true }
                            }
                            if (isQrMode) {
                                val isBusy = AtomicBoolean(false)
                                var lastAttemptMs = 0L
                                val qrAnalyzer = ImageAnalysis.Analyzer { imageProxy ->
                                    val now = System.currentTimeMillis()
                                    if (disposed || !latestScanningActive || (now - lastAttemptMs < 110L)) {
                                        imageProxy.close()
                                        return@Analyzer
                                    }
                                    if (!isBusy.compareAndSet(false, true)) {
                                        imageProxy.close()
                                        return@Analyzer
                                    }
                                    lastAttemptMs = now
                                    try {
                                        val raw = effectiveFaceEngine.decodeBarcode(imageProxy)
                                            ?.trim()
                                            ?.takeIf { it.isNotEmpty() }
                                        if (raw != null && !disposed) {
                                            val matched = resolveStudentByQrCode(raw, latestStudents)
                                            scope.launch(Dispatchers.Main) {
                                                if (disposed) return@launch
                                                if (matched != null) {
                                                    handleRecognizedStudent(matched, latestExtra.scanMethodQr)
                                                } else {
                                                    SoundFeedbackPlayer.playUnknown(latestSoundOn)
                                                    feedbackBanner = ScanFeedbackBanner(
                                                        message = String.format(latestStrings.locale, latestExtra.scanUnrecognizedQrFmt, raw.take(28)),
                                                        tone = ScanFeedbackTone.ERROR
                                                    )
                                                }
                                            }
                                        }
                                    } finally {
                                        isBusy.set(false)
                                        imageProxy.close()
                                    }
                                }

                                BiometricCameraController.bind(
                                    context = context,
                                    lifecycleOwner = lifecycleOwner,
                                    previewView = previewView,
                                    executor = analysisExecutor,
                                    analyzer = qrAnalyzer,
                                    preferFrontCamera = useFrontCamera,
                                    highResolution = true,
                                    metricsTracker = metricsTracker,
                                    includeImageCapture = false,
                                    isCancelled = { disposed },
                                    onBound = { handles ->
                                        if (!disposed) {
                                            boundHandles = handles
                                            cameraError = null
                                        } else {
                                            BiometricCameraController.unbindIfCurrent(handles)
                                        }
                                    },
                                    onNoCamera = { if (!disposed) cameraError = latestExtra.scanNoCamera },
                                    onError = { err ->
                                        Log.e("AbsenceQrCamera", "QR bind failed", err)
                                        if (!disposed) cameraError = latestExtra.scanCameraError
                                    }
                                )

                                onDispose {
                                    disposed = true
                                    BiometricCameraController.unbindIfCurrent(boundHandles)
                                    boundHandles = null
                                }
                            } else {
                                lateinit var smartAnalyzer: SmartCameraAnalyzer
                                smartAnalyzer = SmartCameraAnalyzer(
                                    engine = effectiveFaceEngine,
                                    metricsTracker = metricsTracker,
                                    isAutoMode = { true },
                                    isQrEnabled = { false },
                                    isMirrorFront = { boundHandles?.usingFrontCamera ?: useFrontCamera },
                                    canAcceptAnalysis = { latestScanningActive && !disposed },
                                    isAmbientVoiceEnabled = { false },
                                    isFrontalEnrollmentMode = { false },
                                    requiredStableFrames = 1,
                                    captureCooldownMs = 280L,
                                    maxCenterDelta = 0.085f,
                                    maxScaleDelta = 0.095f,
                                    maxAngleDeltaDeg = 12f,
                                    callbackExecutor = analysisExecutor,
                                    onSnapshotUpdated = { snap ->
                                        if (!disposed) scannerSnapshot = snap
                                    },
                                    onFaceReadyForCapture = { captured ->
                                        if (disposed || !isFaceMatchBusy.compareAndSet(false, true)) {
                                            smartAnalyzer.markCaptureCycleFinished()
                                            return@SmartCameraAnalyzer
                                        }
                                        scope.launch {
                                            try {
                                                val pool = latestStudents.ifEmpty { latestCandidates }
                                                val decision = withContext(Dispatchers.Default) {
                                                    effectiveFaceEngine.matchWithDecision(
                                                        probe = captured.descriptor,
                                                        students = pool,
                                                        threshold = latestThreshold,
                                                        requireConsent = latestRequireConsent
                                                    )
                                                }
                                                if (!disposed) {
                                                    when (val consensus = faceConsensus.evaluate(decision, latestThreshold)) {
                                                        is CheckInConsensusOutcome.Confirmed -> {
                                                            scannerSnapshot = scannerSnapshot.copy(
                                                                state = ScannerState.SUCCESS,
                                                                confidenceScore = consensus.confidence
                                                            )
                                                            handleRecognizedStudent(consensus.student, latestExtra.scanMethodFacial)
                                                        }
                                                        is CheckInConsensusOutcome.AwaitingSecondFrame -> {
                                                            scannerSnapshot = scannerSnapshot.copy(
                                                                state = ScannerState.RECOGNIZING,
                                                                confidenceScore = consensus.confidence
                                                            )
                                                        }
                                                        CheckInConsensusOutcome.RejectedUnknown -> {
                                                            scannerSnapshot = scannerSnapshot.copy(
                                                                state = ScannerState.UNKNOWN
                                                            )
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastScanAtMs > 1800L) {
                                                                lastScanAtMs = now
                                                                feedbackBanner = ScanFeedbackBanner(
                                                                    message = latestExtra.scanUnrecognizedFace,
                                                                    tone = ScanFeedbackTone.WARNING
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } finally {
                                                isFaceMatchBusy.set(false)
                                                smartAnalyzer.markCaptureCycleFinished()
                                            }
                                        }
                                    },
                                    onQrBadgeScanned = {},
                                    onAmbientCueDetected = {}
                                )
                                smartAnalyzer.markSessionStarted()

                                BiometricCameraController.bind(
                                    context = context,
                                    lifecycleOwner = lifecycleOwner,
                                    previewView = previewView,
                                    executor = analysisExecutor,
                                    analyzer = smartAnalyzer,
                                    preferFrontCamera = useFrontCamera,
                                    highResolution = settings.highResolution,
                                    metricsTracker = metricsTracker,
                                    includeImageCapture = false,
                                    isCancelled = { disposed },
                                    onBound = { handles ->
                                        if (!disposed) {
                                            boundHandles = handles
                                            cameraError = null
                                        } else {
                                            BiometricCameraController.unbindIfCurrent(handles)
                                        }
                                    },
                                    onNoCamera = { if (!disposed) cameraError = latestExtra.scanNoCamera },
                                    onError = { err ->
                                        Log.e("AbsenceFaceCamera", "Face bind failed", err)
                                        if (!disposed) cameraError = latestExtra.scanCameraError
                                    }
                                )

                                onDispose {
                                    disposed = true
                                    faceConsensus.reset()
                                    smartAnalyzer.resetTracker(clearCooldown = false)
                                    BiometricCameraController.unbindIfCurrent(boundHandles)
                                    boundHandles = null
                                }
                            }
                        }

                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isQrMode) {
                            PurpleQrReticleOverlay(
                                hintText = x.scanQrHint,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            BiometricHolographicOverlay(
                                snapshot = scannerSnapshot,
                                showStatusPill = true,
                                statusPillBottomPadding = 8.dp,
                                lightMode = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Floating camera controls (flip & pause/resume)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.90f),
                                shadowElevation = 2.dp
                            ) {
                                IconButton(
                                    onClick = { isScanningActive = !isScanningActive },
                                    modifier = Modifier.testTag("abs_scan_toggle_pause")
                                ) {
                                    Icon(
                                        imageVector = if (isScanningActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isScanningActive) x.scanPauseBtn else x.scanResumeBtn,
                                        tint = AbsColors.PurplePrimary
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.90f),
                                shadowElevation = 2.dp
                            ) {
                                IconButton(
                                    onClick = { useFrontCamera = !useFrontCamera },
                                    modifier = Modifier.testTag("abs_scan_flip_camera")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = x.scanFlipCameraDesc,
                                        tint = AbsColors.PurplePrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Helpful hint if facial mode has no enrolled students in current class
        if (!isQrMode && enrolledFaceCount == 0 && restrictedClassName != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AbsColors.OrangeSoft,
                border = BorderStroke(1.dp, AbsColors.OrangeSolid.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = AbsColors.OrangeDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = x.scanNoFaceEnrolledHint,
                        fontSize = 11.sp,
                        color = AbsColors.OrangeDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Last scan feedback banner
        feedbackBanner?.let { banner ->
            val targetBg = when (banner.tone) {
                ScanFeedbackTone.SUCCESS -> AbsColors.GreenSoft
                ScanFeedbackTone.WARNING -> AbsColors.OrangeSoft
                ScanFeedbackTone.ERROR -> AbsColors.RedSoft
            }
            val targetFg = when (banner.tone) {
                ScanFeedbackTone.SUCCESS -> AbsColors.GreenDark
                ScanFeedbackTone.WARNING -> AbsColors.OrangeDark
                ScanFeedbackTone.ERROR -> AbsColors.RedDark
            }
            val bg by animateColorAsState(targetBg, tween(160), label = "scan_banner_bg")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.dp, targetFg.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("abs_scan_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (banner.tone == ScanFeedbackTone.SUCCESS) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = targetFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = banner.message,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = targetFg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent scans mini log
        if (recentScans.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = x.scanRecentTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.TextPrimary
                    )
                    recentScans.take(5).forEach { item ->
                        val isLate = item.statusCode == AbsenceStatus.LATE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isLate) AbsColors.OrangeSolid else AbsColors.GreenSolid)
                            )
                            Text(
                                text = item.studentName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AbsColors.TextPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.className} • ${item.methodLabel} • ${item.timeText}",
                                fontSize = 10.sp,
                                color = AbsColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = x.scanEmptyRecent,
                fontSize = 11.sp,
                color = AbsColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PurpleQrReticleOverlay(
    hintText: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = (size.minDimension * 0.62f).coerceAtLeast(110f)
            val left = (size.width - side) * 0.5f
            val top = (size.height - side) * 0.46f
            val right = left + side
            val bottom = top + side
            val corner = side * 0.18f
            val strokeW = 4.5.dp.toPx()
            val accent = AbsColors.PurplePrimary

            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(left, top),
                size = Size(side, side),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawLine(accent, Offset(left, top + corner), Offset(left, top), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(left, top), Offset(left + corner, top), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(right - corner, top), Offset(right, top), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(right, top), Offset(right, top + corner), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(left, bottom - corner), Offset(left, bottom), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(left, bottom), Offset(left + corner, bottom), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(right - corner, bottom), Offset(right, bottom), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(right, bottom - corner), Offset(right, bottom), strokeW, StrokeCap.Round)
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = AbsColors.PurplePrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = hintText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbsColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Full-screen dialog launched from RollCallClassesScreen allowing cross-class rapid
 * attendance marking using Facial recognition, QR code (student ID), or Manual search.
 */
@Composable
fun AbsenceQuickScanDialog(
    dateKey: String,
    session: SessionEntity,
    students: List<StudentEntity>,
    settings: AppSettings,
    faceEngine: FaceRecognitionEngine?,
    metricsTracker: PerformanceMetricsTracker,
    onMarkStudent: (student: StudentEntity, targetStatus: String, methodLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    var selectedMode by rememberSaveable { mutableStateOf(CheckInInputMode.QR_CODE) }
    var targetStatus by rememberSaveable { mutableStateOf(AbsenceStatus.PRESENT) }
    val sessionMarkedMap = remember { mutableStateMapOf<Int, String>() }
    var manualQuery by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AbsColors.LavenderBg,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .heightIn(max = 720.dp)
                .testTag("abs_quick_scan_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AbsColors.PurpleSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedMode == CheckInInputMode.QR_CODE) Icons.Rounded.QrCode2 else Icons.Rounded.FaceRetouchingNatural,
                            contentDescription = null,
                            tint = AbsColors.PurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = x.scanQuickDialogTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AbsColors.TextPrimary
                        )
                        Text(
                            text = String.format(s.locale, x.scanQuickDialogSubtitleFmt, session.code, s.formatDateKey(dateKey)),
                            fontSize = 11.sp,
                            color = AbsColors.TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("abs_quick_scan_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = x.closeDesc, tint = AbsColors.TextPrimary)
                    }
                }

                // 3-mode selector bar: Faciale / Code QR / Manuel
                AbsenceModeSelectorBar(
                    selectedMode = selectedMode,
                    onModeSelected = { selectedMode = it }
                )

                if (selectedMode == CheckInInputMode.MANUAL) {
                    androidx.compose.material3.OutlinedTextField(
                        value = manualQuery,
                        onValueChange = { manualQuery = it },
                        placeholder = { Text(x.searchStudentOrClassPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val filtered = remember(students, manualQuery) {
                        if (manualQuery.isBlank()) students.take(30)
                        else students.filter {
                            it.displayFullName.contains(manualQuery, ignoreCase = true) ||
                                it.className.contains(manualQuery, ignoreCase = true) ||
                                it.referenceId.contains(manualQuery, ignoreCase = true) ||
                                it.badgeCode.contains(manualQuery, ignoreCase = true)
                        }.take(30)
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 360.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.id }) { stu ->
                            val marked = sessionMarkedMap[stu.id]
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AbsColors.CardWhite,
                                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        sessionMarkedMap[stu.id] = targetStatus
                                        onMarkStudent(stu, targetStatus, x.scanModeManual)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudentAvatar(student = stu, size = 38.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stu.displayFullName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${stu.className} • ${stu.referenceId.ifBlank { stu.badgeCode }}", fontSize = 11.sp, color = AbsColors.TextSecondary, maxLines = 1)
                                    }
                                    if (marked != null) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AbsColors.GreenSolid, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    AbsenceScannerPanel(
                        mode = selectedMode,
                        candidateStudents = students,
                        allStudents = students,
                        targetStatus = targetStatus,
                        onTargetStatusChange = { targetStatus = it },
                        settings = settings,
                        faceEngine = faceEngine,
                        metricsTracker = metricsTracker,
                        restrictedClassName = null,
                        currentStatusProvider = { id -> sessionMarkedMap[id] ?: AbsenceStatus.UNSPECIFIED },
                        onStudentMarked = { stu, status, method ->
                            sessionMarkedMap[stu.id] = status
                            onMarkStudent(stu, status, method)
                        }
                    )
                }
            }
        }
    }
}
