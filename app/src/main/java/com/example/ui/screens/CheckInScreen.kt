package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.BiometricCameraController
import com.example.camera.BoundCameraHandles
import com.example.camera.SmartCameraAnalyzer
import com.example.cast.CastConnectionState
import com.example.data.local.AppSettings
import com.example.data.local.entity.MealPlanEntity
import com.example.data.local.entity.StudentEntity
import com.example.face.AmbientMoodCue
import com.example.face.QualityIssue
import com.example.face.ScannerState
import com.example.face.ScannerUiSnapshot
import com.example.metrics.PerformanceMetricsTracker
import com.example.ui.components.BiometricHolographicOverlay
import com.example.ui.components.CanteenHeaderActionButton
import com.example.ui.components.CanteenSoftColors
import com.example.ui.components.CanteenWaveHeader
import com.example.ui.components.CastStatusButton
import com.example.ui.components.CheckInInputMode
import com.example.ui.components.CheckInModeSelectorBar
import com.example.ui.components.LightScreenBackdrop
import com.example.ui.components.ManualCheckInInlinePanel
import com.example.ui.components.QrLiveViewfinderOverlay
import com.example.ui.components.ResultSunbeamBackdrop
import com.example.ui.components.ResultTone
import com.example.ui.components.StudentAvatar
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.i18n.localizedMessage
import com.example.ui.theme.AcceptedGreenBgSoft
import com.example.ui.theme.AcceptedGreenDark
import com.example.ui.theme.AcceptedGreenMid
import com.example.ui.theme.AppBackgroundLight
import com.example.ui.theme.CyanFrame
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedMid
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.ResponsiveModalDialog
import com.example.ui.theme.SidebarNavyTop
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimaryNavy
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.WarningOrangeBgSoft
import com.example.ui.theme.WarningOrangeDark
import com.example.ui.theme.WarningOrangeMid
import com.example.ui.viewmodel.CheckInScreenState
import com.example.vision.DetectedFaceBox
import com.example.vision.FaceRecognitionEngine
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInScreen(
    checkInState: CheckInScreenState,
    detectedFaceBoxes: List<DetectedFaceBox>,
    scannerSnapshot: ScannerUiSnapshot = ScannerUiSnapshot(),
    isCameraScanningActive: Boolean,
    todayCount: Int,
    shortDate: String,
    currentTime: String,
    settings: AppSettings,
    castState: CastConnectionState,
    students: List<StudentEntity>,
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker = remember { PerformanceMetricsTracker() },
    showInlineCastButton: Boolean = true,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (Boolean) -> Unit = {},
    onSetCameraScanningActive: (Boolean) -> Unit,
    canAcceptLiveFrame: () -> Boolean = { true },
    onLiveCameraFrame: (Bitmap) -> Unit,
    onFaceBoxesUpdated: (List<DetectedFaceBox>) -> Unit,
    onScannerSnapshotUpdated: (ScannerUiSnapshot) -> Unit = {},
    onMarkScannerState: (ScannerState, QualityIssue, String?) -> Unit = { _, _, _ -> },
    onFaceCaptured: (FloatArray, Long) -> Unit,
    onQrScanned: (String) -> Unit,
    onAmbientCueDetected: (AmbientMoodCue) -> Unit = {},
    onManualCheckIn: (StudentEntity, String) -> Unit,
    onTriggerUnknown: () -> Unit,
    onReturnToDetection: () -> Unit,
    onPauseAutoReturn: () -> Unit,
    onOpenCastSheet: () -> Unit,
    weeklyMeals: List<MealPlanEntity> = MealPlanEntity.defaultWeekMeals(),
    todayMealDayIndex: Int = MealPlanEntity.currentSchoolDayIndex(),
    onOpenMealsManager: () -> Unit = {},
    onQuickEditMealDay: (Int) -> Unit = {},
    onIdleBack: () -> Unit = {},
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showSupervisorSheet by remember { mutableStateOf(false) }
    var inputMode by rememberSaveable { mutableStateOf(CheckInInputMode.FACIAL) }
    var qrUseFrontCamera by rememberSaveable { mutableStateOf(false) }
    val activeStudents = remember(students) { students.filter { it.isActive } }

    BackHandler(enabled = true) {
        when {
            showSupervisorSheet -> {
                showSupervisorSheet = false
                if (checkInState is CheckInScreenState.Unknown) {
                    onReturnToDetection()
                }
            }
            checkInState !is CheckInScreenState.Detecting -> onReturnToDetection()
            isFullscreen -> onToggleFullscreen(false)
            else -> onIdleBack()
        }
    }

    val isDetectingState = checkInState is CheckInScreenState.Detecting

    Box(modifier = modifier.fillMaxSize()) {
        DetectingContent(
            isDetectingActive = isDetectingState,
            isCameraPausedForModal = showSupervisorSheet,
            inputMode = inputMode,
            onInputModeChange = { nextMode ->
                inputMode = nextMode
                if (nextMode == CheckInInputMode.MANUAL && isFullscreen) {
                    onToggleFullscreen(false)
                }
            },
            qrUseFrontCamera = qrUseFrontCamera,
            onToggleQrCamera = { qrUseFrontCamera = !qrUseFrontCamera },
            activeStudents = activeStudents,
            onManualStudentSelected = { stu -> onManualCheckIn(stu, "MANUEL") },
            scannerSnapshot = scannerSnapshot,
            isCameraScanningActive = isCameraScanningActive,
            todayCount = todayCount,
            shortDate = shortDate,
            currentTime = currentTime,
            settings = settings,
            castState = castState,
            faceEngine = faceEngine,
            metricsTracker = metricsTracker,
            showInlineCastButton = showInlineCastButton,
            isFullscreen = isFullscreen,
            onToggleFullscreen = onToggleFullscreen,
            onSetCameraScanningActive = onSetCameraScanningActive,
            onScannerSnapshotUpdated = onScannerSnapshotUpdated,
            onMarkScannerState = onMarkScannerState,
            onFaceCaptured = onFaceCaptured,
            onQrScanned = onQrScanned,
            onAmbientCueDetected = onAmbientCueDetected,
            onOpenSupervisorSheet = { showSupervisorSheet = true },
            onOpenCastSheet = onOpenCastSheet,
            weeklyMeals = weeklyMeals,
            todayMealDayIndex = todayMealDayIndex,
            onOpenMealsManager = onOpenMealsManager,
            onQuickEditMealDay = onQuickEditMealDay,
            onOpenMenu = onOpenMenu
        )

        AnimatedContent(
            targetState = checkInState,
            contentKey = { it::class },
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.97f, animationSpec = tween(150)))
                    .togetherWith(fadeOut(tween(120)))
            },
            label = "checkInStateTransition"
        ) { state ->
            when (state) {
                is CheckInScreenState.Detecting -> {
                    Spacer(modifier = Modifier.size(0.dp))
                }

                is CheckInScreenState.Accepted -> {
                    AcceptedResultView(
                        state = state,
                        onDismiss = onReturnToDetection
                    )
                }

                is CheckInScreenState.AlreadyCheckedIn -> {
                    AlreadyCheckedInResultView(
                        state = state,
                        onDismiss = onReturnToDetection
                    )
                }

                is CheckInScreenState.Unknown -> {
                    UnknownResultView(
                        state = state,
                        schoolDisplayName = settings.schoolName.ifBlank { LocalHorizonStrings.current.appName },
                        onCallSupervisor = {
                            onPauseAutoReturn()
                            showSupervisorSheet = true
                        },
                        onDismiss = onReturnToDetection
                    )
                }
            }
        }
    }

    if (showSupervisorSheet) {
        SupervisorVerificationSheet(
            students = students.filter { it.isActive },
            faceEngine = faceEngine,
            metricsTracker = metricsTracker,
            onSelectStudent = { student, method ->
                showSupervisorSheet = false
                onManualCheckIn(student, method)
            },
            onSimulateUnknown = {
                showSupervisorSheet = false
                onTriggerUnknown()
            },
            onDismiss = {
                showSupervisorSheet = false
                if (checkInState is CheckInScreenState.Unknown) {
                    onReturnToDetection()
                }
            }
        )
    }
}

@Composable
private fun DetectingContent(
    isDetectingActive: Boolean,
    isCameraPausedForModal: Boolean,
    inputMode: CheckInInputMode,
    onInputModeChange: (CheckInInputMode) -> Unit,
    qrUseFrontCamera: Boolean,
    onToggleQrCamera: () -> Unit,
    activeStudents: List<StudentEntity>,
    onManualStudentSelected: (StudentEntity) -> Unit,
    scannerSnapshot: ScannerUiSnapshot,
    isCameraScanningActive: Boolean,
    todayCount: Int,
    shortDate: String,
    currentTime: String,
    settings: AppSettings,
    castState: CastConnectionState,
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker,
    showInlineCastButton: Boolean,
    isFullscreen: Boolean,
    onToggleFullscreen: (Boolean) -> Unit,
    onSetCameraScanningActive: (Boolean) -> Unit,
    onScannerSnapshotUpdated: (ScannerUiSnapshot) -> Unit,
    onMarkScannerState: (ScannerState, QualityIssue, String?) -> Unit,
    onFaceCaptured: (FloatArray, Long) -> Unit,
    onQrScanned: (String) -> Unit,
    onAmbientCueDetected: (AmbientMoodCue) -> Unit,
    onOpenSupervisorSheet: () -> Unit,
    onOpenCastSheet: () -> Unit,
    weeklyMeals: List<MealPlanEntity>,
    todayMealDayIndex: Int,
    onOpenMealsManager: () -> Unit,
    onQuickEditMealDay: (Int) -> Unit,
    onOpenMenu: (() -> Unit)? = null
) {
    val strings = LocalHorizonStrings.current
    val context = LocalContext.current
    var qrUnrecognizedCode by remember(inputMode) { mutableStateOf<String?>(null) }
    val analysisExecutor = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "horizon-checkin-analysis").apply { isDaemon = true }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            onSetCameraScanningActive(true)
        }
    }

    val startScanningAction: () -> Unit = {
        cameraError = null
        if (hasCameraPermission) {
            onSetCameraScanningActive(true)
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val effectiveHardwareCameraActive = isCameraScanningActive && !isCameraPausedForModal

    if (isFullscreen) {
        val cameraRunning = effectiveHardwareCameraActive && hasCameraPermission && cameraError == null
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(AppBackgroundLight, SoftLavender)))
        ) {
            CameraViewportBox(
                isCameraScanningActive = effectiveHardwareCameraActive,
                isDetectingActive = isDetectingActive,
                inputMode = if (inputMode == CheckInInputMode.MANUAL) CheckInInputMode.FACIAL else inputMode,
                students = activeStudents,
                qrUseFrontCamera = qrUseFrontCamera,
                onToggleQrCamera = onToggleQrCamera,
                qrUnrecognizedCode = qrUnrecognizedCode,
                onQrUnrecognizedCode = { qrUnrecognizedCode = it },
                hasCameraPermission = hasCameraPermission,
                cameraError = cameraError,
                isFullscreen = true,
                showOverlayControls = false,
                analysisExecutor = analysisExecutor,
                onToggleFullscreen = onToggleFullscreen,
                onCameraError = { err ->
                    cameraError = err
                    if (err != null) onSetCameraScanningActive(false)
                },
                onStartScanning = startScanningAction,
                onStopScanning = { onSetCameraScanningActive(false) },
                scannerSnapshot = scannerSnapshot,
                settings = settings,
                faceEngine = faceEngine,
                metricsTracker = metricsTracker,
                onScannerSnapshotUpdated = onScannerSnapshotUpdated,
                onMarkScannerState = onMarkScannerState,
                onFaceCaptured = onFaceCaptured,
                onQrScanned = onQrScanned,
                onAmbientCueDetected = onAmbientCueDetected,
                modifier = Modifier.fillMaxSize()
            )

            // Floating Top Bar: live count pill on left, Stop + Exit Fullscreen on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (cameraRunning) AcceptedGreenMid else WarningOrangeMid)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format(strings.todayCheckedInPillFmt, todayCount),
                            color = TextPrimaryNavy,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cameraRunning) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, SubtleBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("stop_scanning_button")
                                .clickable { onSetCameraScanningActive(false) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = strings.stopScanningButton,
                                    tint = ErrorRedDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.stopScanningButton,
                                    color = TextPrimaryNavy,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PrimaryViolet.copy(alpha = 0.90f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("exit_scan_fullscreen_button")
                            .clickable { onToggleFullscreen(false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = strings.exitFullscreenButton,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.exitFullscreenButton,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom floating mode switch + camera flip (QR mode)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (inputMode == CheckInInputMode.QR_CODE && cameraRunning) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("qr_flip_camera_fullscreen_button")
                            .clickable(onClick = onToggleQrCamera)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = strings.qrScannerFlipCameraDesc,
                                tint = CanteenSoftColors.OrangePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.qrScannerFlipCameraDesc,
                                color = TextPrimaryNavy,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                CheckInModeSelectorBar(
                    selectedMode = inputMode,
                    onModeSelected = { next ->
                        onInputModeChange(next)
                        if (next == CheckInInputMode.QR_CODE && !isCameraScanningActive) {
                            startScanningAction()
                        }
                    },
                    compact = true,
                    modifier = Modifier.widthIn(max = 460.dp)
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactScreen = maxWidth < 560.dp
        val useScrollFallback = maxHeight < 520.dp
        val isCastConnected = castState.connectedDevice != null

        LightScreenBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            CanteenWaveHeader(
                title = strings.navCheckIn,
                subtitle = "$shortDate · $currentTime",
                icon = Icons.Rounded.FaceRetouchingNatural,
                applyStatusBarPadding = true,
                onIconClick = onOpenMenu,
                iconContentDescription = if (onOpenMenu != null) strings.mainMenuDesc else strings.navCheckIn,
                trailingActions = {
                    if (!isCompactScreen) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = strings.localOfflineBadge,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.localOfflineBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    CanteenHeaderActionButton(
                        icon = if (isCastConnected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                        contentDescription = strings.directorCastToTvButton,
                        onClick = onOpenCastSheet,
                        isActive = isCastConnected,
                        testTag = "checkin_cast_tv_button"
                    )
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .let { if (showInlineCastButton) it.navigationBarsPadding() else it }
                    .let { if (useScrollFallback) it.verticalScroll(rememberScrollState()).navigationBarsPadding() else it }
                    .padding(
                        start = if (isCompactScreen) 12.dp else 20.dp,
                        end = if (isCompactScreen) 12.dp else 20.dp,
                        top = if (isCompactScreen) 4.dp else 8.dp,
                        bottom = when {
                            !showInlineCastButton && useScrollFallback -> 108.dp
                            !showInlineCastButton -> 100.dp
                            else -> 14.dp
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 10.dp else 12.dp)
            ) {
            // Choice of check-in mode: Faciale / Code QR / Manuel
            CheckInModeSelectorBar(
                selectedMode = inputMode,
                onModeSelected = { next ->
                    onInputModeChange(next)
                    if ((next == CheckInInputMode.QR_CODE || next == CheckInInputMode.FACIAL) &&
                        !isCameraScanningActive && hasCameraPermission
                    ) {
                        onSetCameraScanningActive(true)
                    }
                },
                compact = isCompactScreen,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
            )

            // Central Camera / QR / Manual Card expands vertically to fill the pointage screen
            val cameraCardModifier = if (useScrollFallback) {
                Modifier
                    .fillMaxWidth()
                    .height(if (isCompactScreen) 380.dp else 420.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = if (isCompactScreen) 280.dp else 360.dp)
            }

            Surface(
                modifier = cameraCardModifier.testTag("checkin_camera_card"),
                shape = RoundedCornerShape(if (isCompactScreen) 24.dp else 28.dp),
                color = CanteenSoftColors.CardWhite,
                border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
                shadowElevation = 2.dp
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isCompactScreen) 10.dp else 14.dp)
                ) {
                    val isWide = maxWidth >= 560.dp
                    val cameraRunning = effectiveHardwareCameraActive && hasCameraPermission && cameraError == null

                    if (inputMode == CheckInInputMode.MANUAL) {
                        ManualCheckInInlinePanel(
                            students = activeStudents,
                            onSelectStudent = onManualStudentSelected,
                            onSwitchToQr = { onInputModeChange(CheckInInputMode.QR_CODE) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CameraViewportBox(
                                isCameraScanningActive = effectiveHardwareCameraActive,
                                isDetectingActive = isDetectingActive,
                                inputMode = inputMode,
                                students = activeStudents,
                                qrUseFrontCamera = qrUseFrontCamera,
                                onToggleQrCamera = onToggleQrCamera,
                                qrUnrecognizedCode = qrUnrecognizedCode,
                                onQrUnrecognizedCode = { qrUnrecognizedCode = it },
                                hasCameraPermission = hasCameraPermission,
                                cameraError = cameraError,
                                isFullscreen = false,
                                showOverlayControls = true,
                                analysisExecutor = analysisExecutor,
                                onToggleFullscreen = onToggleFullscreen,
                                onCameraError = { err ->
                                    cameraError = err
                                    if (err != null) onSetCameraScanningActive(false)
                                },
                                onStartScanning = startScanningAction,
                                onStopScanning = { onSetCameraScanningActive(false) },
                                scannerSnapshot = scannerSnapshot,
                                settings = settings,
                                faceEngine = faceEngine,
                                metricsTracker = metricsTracker,
                                onScannerSnapshotUpdated = onScannerSnapshotUpdated,
                                onMarkScannerState = onMarkScannerState,
                                onFaceCaptured = onFaceCaptured,
                                onQrScanned = onQrScanned,
                                onAmbientCueDetected = onAmbientCueDetected,
                                modifier = Modifier
                                    .weight(1.42f)
                                    .fillMaxHeight()
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1.12f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                CameraRightInstructionPanel(
                                    isCameraRunning = cameraRunning,
                                    isAutoMode = settings.autoMode,
                                    inputMode = inputMode,
                                    scannerSnapshot = scannerSnapshot,
                                    onOpenSupervisorSheet = onOpenSupervisorSheet,
                                    onSwitchToManual = { onInputModeChange(CheckInInputMode.MANUAL) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CameraViewportBox(
                                isCameraScanningActive = effectiveHardwareCameraActive,
                                isDetectingActive = isDetectingActive,
                                inputMode = inputMode,
                                students = activeStudents,
                                qrUseFrontCamera = qrUseFrontCamera,
                                onToggleQrCamera = onToggleQrCamera,
                                qrUnrecognizedCode = qrUnrecognizedCode,
                                onQrUnrecognizedCode = { qrUnrecognizedCode = it },
                                hasCameraPermission = hasCameraPermission,
                                cameraError = cameraError,
                                isFullscreen = false,
                                showOverlayControls = true,
                                analysisExecutor = analysisExecutor,
                                onToggleFullscreen = onToggleFullscreen,
                                onCameraError = { err ->
                                    cameraError = err
                                    if (err != null) onSetCameraScanningActive(false)
                                },
                                onStartScanning = startScanningAction,
                                onStopScanning = { onSetCameraScanningActive(false) },
                                scannerSnapshot = scannerSnapshot,
                                settings = settings,
                                faceEngine = faceEngine,
                                metricsTracker = metricsTracker,
                                onScannerSnapshotUpdated = onScannerSnapshotUpdated,
                                onMarkScannerState = onMarkScannerState,
                                onFaceCaptured = onFaceCaptured,
                                onQrScanned = onQrScanned,
                                onAmbientCueDetected = onAmbientCueDetected,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )

                            CameraMobileBottomPanel(
                                isCameraRunning = cameraRunning,
                                isAutoMode = settings.autoMode,
                                inputMode = inputMode,
                                scannerSnapshot = scannerSnapshot,
                                onOpenSupervisorSheet = onOpenSupervisorSheet,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Bottom Counter Pill matching prototype ("245 pointés aujourd'hui")
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CanteenSoftColors.CardWhite,
                    border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("today_checkin_counter_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (isCompactScreen) 18.dp else 24.dp,
                            vertical = if (isCompactScreen) 9.dp else 12.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = CanteenSoftColors.OrangePrimary,
                            modifier = Modifier.size(if (isCompactScreen) 20.dp else 22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format(strings.todayCheckedInPillFmt, todayCount),
                            style = if (isCompactScreen) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.TextPrimary
                        )
                    }
                }
            }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraViewportBox(
    isCameraScanningActive: Boolean,
    isDetectingActive: Boolean,
    inputMode: CheckInInputMode,
    students: List<StudentEntity>,
    qrUseFrontCamera: Boolean,
    onToggleQrCamera: () -> Unit,
    qrUnrecognizedCode: String?,
    onQrUnrecognizedCode: (String?) -> Unit,
    hasCameraPermission: Boolean,
    cameraError: String?,
    isFullscreen: Boolean,
    showOverlayControls: Boolean,
    analysisExecutor: java.util.concurrent.ExecutorService,
    onToggleFullscreen: (Boolean) -> Unit,
    onCameraError: (String?) -> Unit,
    onStartScanning: () -> Unit,
    onStopScanning: () -> Unit,
    scannerSnapshot: ScannerUiSnapshot,
    settings: AppSettings,
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker,
    onScannerSnapshotUpdated: (ScannerUiSnapshot) -> Unit,
    onMarkScannerState: (ScannerState, QualityIssue, String?) -> Unit,
    onFaceCaptured: (FloatArray, Long) -> Unit,
    onQrScanned: (String) -> Unit,
    onAmbientCueDetected: (AmbientMoodCue) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val isArabic = strings.languageCode.startsWith("ar", ignoreCase = true)
    val isEnglish = strings.languageCode.startsWith("en", ignoreCase = true)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestAutoMode by rememberUpdatedState(settings.autoMode)
    val latestQrEnabled by rememberUpdatedState(settings.qrFallbackEnabled)
    val latestUseFront by rememberUpdatedState(settings.useFrontCamera)
    val latestAmbientVoiceEnabled by rememberUpdatedState(settings.ambientVoiceEnabled)
    val latestIsDetecting by rememberUpdatedState(isDetectingActive)
    val latestStudents by rememberUpdatedState(students)
    val latestOnQrScanned by rememberUpdatedState(onQrScanned)
    val latestOnUnrecognized by rememberUpdatedState(onQrUnrecognizedCode)
    var boundHandles by remember { mutableStateOf<BoundCameraHandles?>(null) }
    var activeAnalyzer by remember { mutableStateOf<SmartCameraAnalyzer?>(null) }

    val isQrMode = inputMode == CheckInInputMode.QR_CODE
    val qrHint = when {
        isArabic -> "اعرض رمز QR الخاص بالتلميذ"
        isEnglish -> "Present the student's QR code"
        else -> "Présentez le code QR de l'élève"
    }

    LaunchedEffect(isDetectingActive) {
        if (isDetectingActive) {
            activeAnalyzer?.markCaptureCycleFinished()
        }
    }

    val viewportShape = RoundedCornerShape(if (isFullscreen) 0.dp else 22.dp)
    Box(
        modifier = modifier
            .clip(viewportShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFDF9), SoftLavender)
                )
            )
            .then(
                if (isFullscreen) Modifier
                else Modifier.border(1.dp, SubtleBorder, viewportShape)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isCameraScanningActive && hasCameraPermission && cameraError == null) {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(
                isCameraScanningActive,
                isQrMode,
                settings.useFrontCamera,
                qrUseFrontCamera,
                settings.highResolution,
                isFullscreen
            ) {
                var disposed = false
                if (isQrMode) {
                    val isBusy = AtomicBoolean(false)
                    var lastScanAttemptMs = 0L
                    var lastAcceptedMs = 0L
                    val qrOnlyAnalyzer = ImageAnalysis.Analyzer { imageProxy ->
                        val now = System.currentTimeMillis()
                        if (disposed || !latestIsDetecting || (now - lastScanAttemptMs < 110L)) {
                            imageProxy.close()
                            return@Analyzer
                        }
                        if (!isBusy.compareAndSet(false, true)) {
                            imageProxy.close()
                            return@Analyzer
                        }
                        lastScanAttemptMs = now
                        try {
                            val raw = faceEngine.decodeBarcode(imageProxy)
                                ?.trim()
                                ?.takeIf { it.isNotEmpty() }
                            if (raw != null && !disposed && latestIsDetecting) {
                                val matched = resolveStudentByQrCode(raw, latestStudents)
                                if (matched != null) {
                                    if (now - lastAcceptedMs >= 900L) {
                                        lastAcceptedMs = now
                                        latestOnUnrecognized(null)
                                        latestOnQrScanned(raw)
                                    }
                                } else {
                                    latestOnUnrecognized(raw.take(32))
                                }
                            }
                        } finally {
                            isBusy.set(false)
                            imageProxy.close()
                        }
                    }
                    activeAnalyzer = null

                    BiometricCameraController.bind(
                        context = context,
                        lifecycleOwner = lifecycleOwner,
                        previewView = previewView,
                        executor = analysisExecutor,
                        analyzer = qrOnlyAnalyzer,
                        preferFrontCamera = qrUseFrontCamera,
                        highResolution = true,
                        metricsTracker = metricsTracker,
                        includeImageCapture = false,
                        isCancelled = { disposed },
                        onBound = { handles ->
                            if (!disposed) {
                                boundHandles = handles
                                onCameraError(null)
                            } else {
                                BiometricCameraController.unbindIfCurrent(handles)
                            }
                        },
                        onNoCamera = {
                            if (!disposed) {
                                onMarkScannerState(ScannerState.ERROR, QualityIssue.NONE, strings.noCameraDetected)
                                onCameraError(strings.noCameraDetected)
                            }
                        },
                        onError = { err ->
                            Log.e("CheckInQrCamera", "QR camera bind failed", err)
                            if (!disposed) {
                                onMarkScannerState(ScannerState.ERROR, QualityIssue.NONE, strings.cameraUnavailableFallback)
                                onCameraError(strings.cameraUnavailableFallback)
                            }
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
                        engine = faceEngine,
                        metricsTracker = metricsTracker,
                        isAutoMode = { latestAutoMode },
                        isQrEnabled = { latestQrEnabled },
                        isMirrorFront = { boundHandles?.usingFrontCamera ?: latestUseFront },
                        canAcceptAnalysis = { isCameraScanningActive && !disposed && latestIsDetecting },
                        isAmbientVoiceEnabled = { latestAmbientVoiceEnabled },
                        isFrontalEnrollmentMode = { false },
                        requiredStableFrames = 1,
                        captureCooldownMs = 260L,
                        maxCenterDelta = 0.085f,
                        maxScaleDelta = 0.095f,
                        maxAngleDeltaDeg = 12f,
                        callbackExecutor = analysisExecutor,
                        onSnapshotUpdated = { snapshot ->
                            if (!disposed && latestIsDetecting) {
                                onScannerSnapshotUpdated(snapshot)
                            }
                        },
                        onFaceReadyForCapture = { captured ->
                            if (disposed || !latestIsDetecting) {
                                smartAnalyzer.markCaptureCycleFinished()
                                return@SmartCameraAnalyzer
                            }
                            val cycleStartMs = System.currentTimeMillis()
                            // Immediate check-in using stabilized live descriptor (zero still-shutter lag)
                            onFaceCaptured(captured.descriptor, cycleStartMs)
                            smartAnalyzer.markCaptureCycleFinished()
                        },
                        onQrBadgeScanned = { code ->
                            if (!disposed && latestIsDetecting) onQrScanned(code)
                        },
                        onAmbientCueDetected = { cue ->
                            if (!disposed && latestIsDetecting) onAmbientCueDetected(cue)
                        }
                    )
                    smartAnalyzer.markSessionStarted()
                    activeAnalyzer = smartAnalyzer

                    BiometricCameraController.bind(
                        context = context,
                        lifecycleOwner = lifecycleOwner,
                        previewView = previewView,
                        executor = analysisExecutor,
                        analyzer = smartAnalyzer,
                        preferFrontCamera = settings.useFrontCamera,
                        highResolution = settings.highResolution,
                        metricsTracker = metricsTracker,
                        includeImageCapture = false,
                        isCancelled = { disposed },
                        onBound = { handles ->
                            if (!disposed) {
                                boundHandles = handles
                                onCameraError(null)
                            } else {
                                BiometricCameraController.unbindIfCurrent(handles)
                            }
                        },
                        onNoCamera = {
                            if (!disposed) {
                                onMarkScannerState(ScannerState.ERROR, QualityIssue.NONE, strings.noCameraDetected)
                                onCameraError(strings.noCameraDetected)
                            }
                        },
                        onError = { err ->
                            Log.e("CheckInCamera", "Camera bind failed", err)
                            if (!disposed) {
                                onMarkScannerState(ScannerState.ERROR, QualityIssue.NONE, strings.cameraUnavailableFallback)
                                onCameraError(strings.cameraUnavailableFallback)
                            }
                        }
                    )

                    onDispose {
                        disposed = true
                        smartAnalyzer.resetTracker(clearCooldown = false)
                        BiometricCameraController.unbindIfCurrent(boundHandles)
                        boundHandles = null
                        activeAnalyzer = null
                    }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            if (isQrMode) {
                QrLiveViewfinderOverlay(
                    hintText = qrHint,
                    unrecognizedCode = qrUnrecognizedCode,
                    statusPillBottomPadding = if (isFullscreen) 142.dp else 14.dp,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (settings.showDetectionOverlay) {
                // Light holographic biometric scanner overlay (keeps live camera preview bright and clear)
                BiometricHolographicOverlay(
                    snapshot = scannerSnapshot,
                    showStatusPill = true,
                    statusPillBottomPadding = if (isFullscreen) 118.dp else 0.dp,
                    lightMode = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Manual camera start prompt ("Commencer") — camera stays off until user taps
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CanteenSoftColors.PeachSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isQrMode) Icons.Rounded.QrCode2 else Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = cameraError ?: if (!hasCameraPermission && isCameraScanningActive) {
                        strings.cameraPermissionRequiredCheckIn
                    } else if (isQrMode) {
                        qrHint
                    } else {
                        strings.pressStartPrompt
                    },
                    color = TextPrimaryNavy,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onStartScanning,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CanteenSoftColors.OrangePrimary),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("start_scanning_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.startScanningButton,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }

        if (showOverlayControls) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isQrMode && isCameraScanningActive && hasCameraPermission && cameraError == null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("qr_flip_camera_button")
                            .clickable(onClick = onToggleQrCamera)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = strings.qrScannerFlipCameraDesc,
                                tint = CanteenSoftColors.OrangePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                if (isCameraScanningActive && hasCameraPermission && cameraError == null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SubtleBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("stop_scanning_button")
                            .clickable { onStopScanning() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = strings.stopScanningButton,
                                tint = ErrorRedDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.stopScanningButton,
                                color = TextPrimaryNavy,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("scan_fullscreen_button")
                        .clickable { onToggleFullscreen(true) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = strings.fullscreenScanButton,
                            tint = CanteenSoftColors.OrangePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.fullscreenScanButton,
                            color = TextPrimaryNavy,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraRightInstructionPanel(
    isCameraRunning: Boolean,
    isAutoMode: Boolean,
    inputMode: CheckInInputMode,
    scannerSnapshot: ScannerUiSnapshot,
    onOpenSupervisorSheet: () -> Unit,
    onSwitchToManual: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val isQrMode = inputMode == CheckInInputMode.QR_CODE
    val isArabic = strings.languageCode.startsWith("ar", ignoreCase = true)
    val isEnglish = strings.languageCode.startsWith("en", ignoreCase = true)
    val qrTitle = when {
        isArabic -> "ضع رمز QR داخل الإطار"
        isEnglish -> "Place the student QR code inside the frame"
        else -> "Placez le code QR de l'élève dans le cadre"
    }
    Column(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(if (isQrMode) CanteenSoftColors.PeachSoft else SoftLavender),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isQrMode) Icons.Rounded.QrCode2 else Icons.Rounded.PhotoCamera,
                contentDescription = null,
                tint = if (isQrMode) CanteenSoftColors.OrangePrimary else TextPrimaryNavy,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isQrMode) {
                qrTitle
            } else if (isCameraRunning) {
                scannerSnapshot.state.localizedMessage(strings, scannerSnapshot.qualityIssue)
            } else {
                strings.placeFaceInFrame
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = if (isCameraRunning) AcceptedGreenBgSoft else SoftLavender,
            modifier = Modifier.border(
                1.dp,
                if (isCameraRunning) AcceptedGreenMid.copy(alpha = 0.25f) else Color.Transparent,
                RoundedCornerShape(50)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isCameraRunning) AcceptedGreenMid else WarningOrangeMid)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isCameraRunning) strings.cameraActive else strings.cameraStandby,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = if (isQrMode) onSwitchToManual else onOpenSupervisorSheet,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("manual_or_qr_checkin_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isAutoMode) strings.badgeManualButton else strings.checkInStudentButton,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CameraMobileBottomPanel(
    isCameraRunning: Boolean,
    isAutoMode: Boolean,
    inputMode: CheckInInputMode,
    scannerSnapshot: ScannerUiSnapshot,
    onOpenSupervisorSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val isQrMode = inputMode == CheckInInputMode.QR_CODE
    val isArabic = strings.languageCode.startsWith("ar", ignoreCase = true)
    val isEnglish = strings.languageCode.startsWith("en", ignoreCase = true)
    val qrShortPrompt = when {
        isArabic -> "مسح رمز QR للتلميذ"
        isEnglish -> "Scan student QR code"
        else -> "Scannez le code QR de l'élève"
    }
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isQrMode) CanteenSoftColors.PeachSoft else SoftLavender),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isQrMode) Icons.Rounded.QrCode2 else Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = if (isQrMode) CanteenSoftColors.OrangePrimary else TextPrimaryNavy,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isQrMode) {
                        qrShortPrompt
                    } else if (isCameraRunning) {
                        scannerSnapshot.state.localizedMessage(strings, scannerSnapshot.qualityIssue)
                    } else {
                        strings.placeFaceInFrame
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isCameraRunning) AcceptedGreenBgSoft else SoftLavender
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isCameraRunning) AcceptedGreenMid else WarningOrangeMid)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCameraRunning) strings.cameraActiveShort else strings.cameraStandbyShort,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenSupervisorSheet,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("manual_or_qr_checkin_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isAutoMode) strings.badgeManualMobileButton else strings.checkInStudentButton,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AcceptedResultView(
    state: CheckInScreenState.Accepted,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    val isGirl = state.student.gender == "F"
    val presentLabel = if (isGirl) strings.presentFemaleToday else strings.presentMaleToday

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onDismiss() }
            .testTag("result_accepted_screen")
    ) {
        ResultSunbeamBackdrop(ResultTone.ACCEPTED)

        // Small top-right badge matching prototype
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(20.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.90f),
            shadowElevation = 4.dp
        ) {
            Box(modifier = Modifier.padding(10.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = AcceptedGreenDark,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Top glossy green checkmark circle
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .shadow(16.dp, CircleShape, ambientColor = AcceptedGreenDark)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF4ADE80), AcceptedGreenDark))
                    )
                    .border(4.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = strings.checkInAcceptedTitle,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 820.dp)
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        StudentAvatar(
                            student = state.student,
                            size = 164.dp,
                            borderColor = AcceptedGreenMid,
                            borderWidth = 5.dp,
                            modifier = Modifier.shadow(12.dp, CircleShape),
                            instantRender = true
                        )
                        Spacer(modifier = Modifier.width(36.dp))
                        AcceptedTextColumn(
                            student = state.student,
                            presentLabel = presentLabel,
                            isCompact = false
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StudentAvatar(
                            student = state.student,
                            size = 122.dp,
                            borderColor = AcceptedGreenMid,
                            borderWidth = 4.dp,
                            modifier = Modifier.shadow(10.dp, CircleShape),
                            instantRender = true
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        AcceptedTextColumn(
                            student = state.student,
                            presentLabel = presentLabel,
                            isCompact = true
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.HourglassBottom,
                    contentDescription = null,
                    tint = TextPrimaryNavy,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = String.format(strings.autoReturnCountdownFmt, state.countdownSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryNavy,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AcceptedTextColumn(
    student: StudentEntity,
    presentLabel: String,
    isCompact: Boolean = false
) {
    val strings = LocalHorizonStrings.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = strings.checkInAcceptedTitle,
            style = if (isCompact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = AcceptedGreenDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.85f),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 36.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryNavy
                )
                Text(
                    text = student.className,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondarySlate,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = AcceptedGreenMid,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = AcceptedGreenDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = presentLabel,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AlreadyCheckedInResultView(
    state: CheckInScreenState.AlreadyCheckedIn,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onDismiss() }
            .testTag("result_already_checked_in_screen")
    ) {
        ResultSunbeamBackdrop(ResultTone.ALREADY_CHECKED_IN)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Large expressive emoji badge for already checked-in student
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .shadow(16.dp, CircleShape, ambientColor = WarningOrangeDark)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.96f))
                    .border(4.dp, WarningOrangeMid, CircleShape)
                    .testTag("already_checked_in_emoji"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "😝",
                    fontSize = 64.sp,
                    textAlign = TextAlign.Center
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        StudentAvatar(
                            student = state.student,
                            size = 160.dp,
                            borderColor = WarningOrangeMid,
                            borderWidth = 5.dp,
                            modifier = Modifier.shadow(12.dp, CircleShape),
                            instantRender = true
                        )
                        Spacer(modifier = Modifier.width(34.dp))
                        AlreadyCheckedInTextColumn(state, isCompact = false)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StudentAvatar(
                            student = state.student,
                            size = 118.dp,
                            borderColor = WarningOrangeMid,
                            borderWidth = 4.dp,
                            instantRender = true
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        AlreadyCheckedInTextColumn(state, isCompact = true)
                    }
                }
            }

            Text(
                text = String.format(strings.autoReturnCountdownFmt, state.countdownSeconds),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimaryNavy,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AlreadyCheckedInTextColumn(
    state: CheckInScreenState.AlreadyCheckedIn,
    isCompact: Boolean = false
) {
    val strings = LocalHorizonStrings.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = strings.alreadyCheckedInTitle,
            style = if (isCompact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = WarningOrangeDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.85f),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${state.student.fullName} (${state.student.className})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryNavy
                )
                Text(
                    text = strings.thanksForPassing,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondarySlate,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFFFFEDD5),
            shadowElevation = 4.dp,
            modifier = Modifier.border(1.dp, WarningOrangeMid.copy(alpha = 0.35f), RoundedCornerShape(50))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = WarningOrangeDark,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = String.format(strings.checkInRecordedAtFmt, state.existingRecord.timeFormatted),
                    color = TextPrimaryNavy,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UnknownResultView(
    state: CheckInScreenState.Unknown,
    schoolDisplayName: String,
    onCallSupervisor: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("result_unknown_screen")
    ) {
        ResultSunbeamBackdrop(ResultTone.UNKNOWN)

        // Top-left dark navy brand badge matching Middle-Left prototype
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = SidebarNavyTop
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(strings.schoolSubtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                    Text(schoolDisplayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top-right faint warning triangle
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = ErrorRedMid.copy(alpha = 0.25f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(24.dp)
                .size(56.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Spacer(modifier = Modifier.height(52.dp))

            // Large expressive emoji badge for unrecognized student
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .shadow(16.dp, CircleShape, ambientColor = ErrorRedDark)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.96f))
                    .border(4.dp, ErrorRedMid, CircleShape)
                    .testTag("unknown_student_emoji"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "😔",
                    fontSize = 64.sp,
                    textAlign = TextAlign.Center
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 820.dp)
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        UnknownSilhouetteFrame()
                        Spacer(modifier = Modifier.width(36.dp))
                        UnknownTextColumn(onCallSupervisor = onCallSupervisor, isCompact = false)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UnknownSilhouetteFrame(sizeDp = 114)
                        Spacer(modifier = Modifier.height(14.dp))
                        UnknownTextColumn(onCallSupervisor = onCallSupervisor, isCompact = true)
                    }
                }
            }

            TextButton(onClick = onDismiss) {
                Text(
                    text = String.format(strings.returnToCameraFmt, state.countdownSeconds),
                    color = TextPrimaryNavy,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun UnknownSilhouetteFrame(sizeDp: Int = 156) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val w = size.width
            val h = size.height
            val c = w * 0.22f
            val stroke = 5.dp.toPx()
            val frameColor = PrimaryBlue
            drawLine(frameColor, Offset(0f, c), Offset(0f, 0f), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(0f, 0f), Offset(c, 0f), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(w - c, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(w, 0f), Offset(w, c), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(0f, h - c), Offset(0f, h), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(0f, h), Offset(c, h), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(w - c, h), Offset(w, h), stroke, StrokeCap.Round)
            drawLine(frameColor, Offset(w, h), Offset(w, h - c), stroke, StrokeCap.Round)
        }
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = com.example.ui.theme.TextSecondarySlate,
            modifier = Modifier.size((sizeDp * 0.60f).dp)
        )
    }
}

@Composable
private fun UnknownTextColumn(
    onCallSupervisor: () -> Unit,
    isCompact: Boolean = false
) {
    val strings = LocalHorizonStrings.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = strings.unknownStudentTitle,
            style = if (isCompact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = ErrorRedDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = strings.contactSupervisorMessage,
            style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = TextPrimaryNavy,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onCallSupervisor,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = ErrorRedDark),
            modifier = Modifier
                .heightIn(min = 52.dp)
                .testTag("call_supervisor_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SupportAgent,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = strings.callSupervisorButton,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Resolves a student card QR code payload to an enrolled/active [StudentEntity].
 * Supports plain 16-digit Reference IDs, HORIZON-<badge> codes, JSON payloads,
 * or URI/prefixed identifiers representing the student ID.
 */
fun resolveStudentByQrCode(
    rawCode: String,
    students: List<StudentEntity>
): StudentEntity? {
    val trimmed = rawCode.trim()
    if (trimmed.isEmpty() || students.isEmpty()) return null

    val candidates = LinkedHashSet<String>()
    fun addCandidate(value: String?) {
        val clean = value?.trim().orEmpty()
        if (clean.isEmpty()) return
        candidates.add(clean)
        if (clean.startsWith("HORIZON-", ignoreCase = true)) {
            candidates.add(clean.substring("HORIZON-".length).trim())
        } else {
            candidates.add("HORIZON-$clean")
        }
        val normalizedDigits = StudentEntity.normalizeReferenceId(clean)
        if (normalizedDigits.isNotEmpty()) {
            candidates.add(normalizedDigits)
        }
    }

    addCandidate(trimmed)

    // Strip common simple prefixes such as ID:..., REF:..., UID:..., ELEVE:...
    Regex("^(?:id|ref|uid|eleve|badge)\\s*[:=]\\s*(.+)$", RegexOption.IGNORE_CASE)
        .find(trimmed)
        ?.groupValues
        ?.getOrNull(1)
        ?.let { addCandidate(it) }

    // Extract fields if the QR encodes JSON on the student card
    if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
        val jsonFieldRegex = Regex(
            "\"(?:studentUid|referenceId|reference_id|id_eleve|badgeCode|badge_code|uid|id)\"\\s*:\\s*\"?([^\",}\\s]+)\"?",
            RegexOption.IGNORE_CASE
        )
        jsonFieldRegex.findAll(trimmed).forEach { match ->
            addCandidate(match.groupValues[1])
        }
    }

    // Extract query param or trailing segment if the QR encodes a URL/URI
    Regex("[?&](?:id|uid|ref|code)=([^&#\\s]+)", RegexOption.IGNORE_CASE)
        .findAll(trimmed)
        .forEach { match ->
            addCandidate(match.groupValues[1])
        }
    if (trimmed.contains('/')) {
        val lastSeg = trimmed.substringAfterLast('/').substringBefore('?').substringBefore('#')
        addCandidate(lastSeg)
    }

    // Priority 1: Official Reference ID / studentUid
    for (cand in candidates) {
        val norm = StudentEntity.normalizeReferenceId(cand)
        if (norm.isNotEmpty()) {
            val match = students.firstOrNull {
                it.referenceId.equals(norm, ignoreCase = true) ||
                    it.studentUid.equals(norm, ignoreCase = true)
            }
            if (match != null) return match
        }
        val uidExact = students.firstOrNull { it.studentUid.equals(cand, ignoreCase = true) }
        if (uidExact != null) return uidExact
    }

    // Priority 2: Badge code
    for (cand in candidates) {
        val badgeMatch = students.firstOrNull { it.badgeCode.equals(cand, ignoreCase = true) }
        if (badgeMatch != null) return badgeMatch
    }

    // Priority 3: Exact positive numeric Room ID fallback
    for (cand in candidates) {
        val numId = cand.toIntOrNull()
        if (numId != null && numId > 0) {
            val idMatch = students.firstOrNull { it.id == numId }
            if (idMatch != null) return idMatch
        }
    }

    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupervisorVerificationSheet(
    students: List<StudentEntity>,
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker,
    onSelectStudent: (StudentEntity, String) -> Unit,
    onSimulateUnknown: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    var query by remember { mutableStateOf("") }
    var showQrScannerDialog by remember { mutableStateOf(false) }

    val filtered = remember(students, query) {
        if (query.isBlank()) students
        else students.filter {
            it.firstName.contains(query, ignoreCase = true) ||
                it.lastName.contains(query, ignoreCase = true) ||
                it.fullName.contains(query, ignoreCase = true) ||
                it.className.contains(query, ignoreCase = true) ||
                it.badgeCode.contains(query, ignoreCase = true) ||
                it.referenceId.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonSearch,
                        contentDescription = null,
                        tint = PrimaryViolet
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.supervisorSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = strings.closeDesc)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.supervisorSearchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supervisor_search_input")
                )
                FilledTonalIconButton(
                    onClick = { showQrScannerDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = SoftLavender,
                        contentColor = PrimaryViolet
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("supervisor_qr_scan_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = strings.scanStudentQrButtonDesc
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.supervisorSelectStudentPrompt,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onSimulateUnknown) {
                    Text(strings.simulateUnknownButton, color = ErrorRedDark)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { stu ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val trimmedQ = query.trim()
                                val method = if (
                                    trimmedQ.startsWith("HORIZON-", ignoreCase = true) ||
                                    StudentEntity.isOfficialNumericId(trimmedQ)
                                ) {
                                    "QR_BADGE"
                                } else {
                                    "MANUEL"
                                }
                                onSelectStudent(stu, method)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudentAvatar(student = stu, size = 42.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stu.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${stu.className} • ${stu.badgeCode}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PrimaryViolet
                            ) {
                                Text(
                                    text = strings.checkInActionChip,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showQrScannerDialog) {
        QrStudentCardScannerDialog(
            students = students,
            faceEngine = faceEngine,
            metricsTracker = metricsTracker,
            onStudentMatched = { matched ->
                showQrScannerDialog = false
                onSelectStudent(matched, "QR_BADGE")
            },
            onDismiss = { showQrScannerDialog = false }
        )
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun QrStudentCardScannerDialog(
    students: List<StudentEntity>,
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker,
    onStudentMatched: (StudentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestStudents by rememberUpdatedState(students)
    val latestOnMatched by rememberUpdatedState(onStudentMatched)

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var unrecognizedCode by remember { mutableStateOf<String?>(null) }
    var boundHandles by remember { mutableStateOf<BoundCameraHandles?>(null) }

    val qrExecutor = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "horizon-qr-card-scanner").apply { isDaemon = true }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            qrExecutor.shutdown()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    ResponsiveModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        tint = PrimaryViolet
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.qrScannerDialogTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = strings.qrScannerFlipCameraDesc,
                            tint = PrimaryViolet
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeDesc)
                    }
                }
            }

            Text(
                text = strings.qrScannerDialogSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFDF9), SoftLavender)))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !hasPermission -> {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = PrimaryViolet,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = strings.cameraPermissionRequiredCheckIn,
                                color = TextPrimaryNavy,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                            ) {
                                Text(strings.authorizeCameraButton)
                            }
                        }
                    }

                    cameraError != null -> {
                        Text(
                            text = cameraError.orEmpty(),
                            color = TextPrimaryNavy,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }

                    else -> {
                        val previewView = remember {
                            PreviewView(context).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        }

                        DisposableEffect(hasPermission, useFrontCamera) {
                            var disposed = false
                            val isBusy = AtomicBoolean(false)
                            val matchedOnce = AtomicBoolean(false)

                            val qrAnalyzer = ImageAnalysis.Analyzer { imageProxy ->
                                if (disposed || matchedOnce.get()) {
                                    imageProxy.close()
                                    return@Analyzer
                                }
                                if (!isBusy.compareAndSet(false, true)) {
                                    imageProxy.close()
                                    return@Analyzer
                                }

                                try {
                                    val firstRaw = faceEngine.decodeBarcode(imageProxy)
                                        ?.trim()
                                        ?.takeIf { it.isNotEmpty() }
                                    if (firstRaw != null && !disposed && !matchedOnce.get()) {
                                        val matched = resolveStudentByQrCode(firstRaw, latestStudents)
                                        if (matched != null) {
                                            if (matchedOnce.compareAndSet(false, true)) {
                                                unrecognizedCode = null
                                                latestOnMatched(matched)
                                            }
                                        } else {
                                            unrecognizedCode = firstRaw.take(32)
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
                                executor = qrExecutor,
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
                                onNoCamera = {
                                    if (!disposed) cameraError = strings.noCameraDetected
                                },
                                onError = { err ->
                                    Log.e("QrCardScanner", "QR camera bind error", err)
                                    if (!disposed) cameraError = strings.cannotOpenCamera
                                }
                            )

                            onDispose {
                                disposed = true
                                BiometricCameraController.unbindIfCurrent(boundHandles)
                                boundHandles = null
                            }
                        }

                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Corner-bracket QR viewfinder reticle
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val side = size.minDimension * 0.62f
                            val left = (size.width - side) * 0.5f
                            val top = (size.height - side) * 0.5f
                            val right = left + side
                            val bottom = top + side
                            val corner = side * 0.16f
                            val strokeW = 5.dp.toPx()

                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.18f),
                                topLeft = Offset(left, top),
                                size = Size(side, side),
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx())
                            )

                            // Top-left
                            drawLine(CyanFrame, Offset(left, top + corner), Offset(left, top), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(left, top), Offset(left + corner, top), strokeW, StrokeCap.Round)
                            // Top-right
                            drawLine(CyanFrame, Offset(right - corner, top), Offset(right, top), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(right, top), Offset(right, top + corner), strokeW, StrokeCap.Round)
                            // Bottom-left
                            drawLine(CyanFrame, Offset(left, bottom - corner), Offset(left, bottom), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(left, bottom), Offset(left + corner, bottom), strokeW, StrokeCap.Round)
                            // Bottom-right
                            drawLine(CyanFrame, Offset(right - corner, bottom), Offset(right, bottom), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(right, bottom - corner), Offset(right, bottom), strokeW, StrokeCap.Round)
                        }
                    }
                }
            }

            unrecognizedCode?.let { unknown ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningOrangeBgSoft,
                    border = BorderStroke(1.dp, WarningOrangeDark.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = WarningOrangeDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format(strings.qrCodeNotRecognizedFmt, unknown),
                            style = MaterialTheme.typography.labelMedium,
                            color = WarningOrangeDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

