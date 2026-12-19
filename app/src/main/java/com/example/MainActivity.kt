package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.cast.CastConnectionState
import com.example.cast.TvCastEvent
import com.example.cast.TvFrameRenderer
import com.example.data.local.entity.CustomMealItemEntity
import com.example.data.local.entity.MealPlanEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.security.ArchiveInspectionResult
import com.example.face.ScannerUiSnapshot
import com.example.licensing.ActivationOutcome
import com.example.licensing.LicenseStatus
import com.example.metrics.PerformanceSnapshot
import com.example.security.AdminPinUpdateResult
import com.example.ui.components.CanteenFloatingBottomBar
import com.example.ui.components.CanteenSoftColors
import com.example.ui.components.CastDevicePickerSheet
import com.example.ui.components.CastStatusButton
import com.example.ui.components.DualDatabaseUploadDialog
import com.example.ui.components.HorizonSidebarItems
import com.example.ui.components.SchoolSidebar
import com.example.ui.i18n.LocalHorizonLanguage
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.AimedCodeLicenseQrScannerDialog
import com.example.ui.screens.ArchiveRestoreConfirmationDialog
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.FaceCaptureDialogScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MealsScreen
import com.example.ui.screens.QuickMealEditSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.absence.AbsenceAnalytics
import com.example.ui.screens.SpaceHubScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TvDisplayScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.absence.AbsenceSpaceHost
import com.example.ui.screens.mapFailureReasonToMessage
import com.example.ui.theme.EcoleHorizonTheme
import com.example.ui.theme.ErrorRedMid
import com.example.ui.theme.HorizonBreakpoints
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.ScreenWidthClass
import com.example.ui.theme.SidebarInactiveText
import com.example.ui.theme.SidebarNavyBottom
import com.example.ui.theme.SidebarNavyTop
import com.example.ui.theme.WarningOrangeBgSoft
import com.example.ui.theme.WarningOrangeDark
import com.example.ui.viewmodel.AbsenceViewModel
import com.example.ui.viewmodel.CheckInScreenState
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.TvStatisticsPayload
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Lowest-priority base back callback: prevents accidental app exit on Back from any screen.
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Intentionally keep the school check-in app open; never call finish() on Back.
                }
            }
        )
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val horizonStrings = remember(settings.language) { stringsForLanguage(settings.language) }
            val layoutDirection = if (settings.language.equals("AR", ignoreCase = true)) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            CompositionLocalProvider(
                LocalHorizonStrings provides horizonStrings,
                LocalHorizonLanguage provides settings.language,
                LocalLayoutDirection provides layoutDirection
            ) {
                EcoleHorizonTheme(themeMode = settings.themeMode) {
                    EcoleHorizonApp(viewModel = viewModel)
                }
            }
        }
    }
}

internal fun resolveBackDestination(
    currentRoute: AppRoute,
    previousRoute: AppRoute,
    isKioskLocked: Boolean
): AppRoute {
    if (isKioskLocked || currentRoute == AppRoute.CheckIn) {
        return AppRoute.CheckIn
    }
    return if (previousRoute != currentRoute && previousRoute != AppRoute.TvDisplay) {
        previousRoute
    } else {
        AppRoute.CheckIn
    }
}

@Composable
fun EcoleHorizonApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val licenseStatus by viewModel.licenseStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshVoiceAvailability()
                viewModel.refreshLicenseStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshLicenseStatus()
        }
    }
    var notificationPrompted by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(licenseStatus) {
        val active = licenseStatus as? LicenseStatus.Active
        if (active != null &&
            active.isExpiringSoon &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPrompted
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPrompted = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var hasClickedEnter by rememberSaveable { mutableStateOf(false) }

    if (!hasClickedEnter) {
        WelcomeScreen(
            schoolName = settings.schoolName,
            currentLanguage = settings.language,
            onSelectLanguage = { lang -> viewModel.setLanguageSilently(lang) },
            onToggleTheme = { isCurrentlyDark ->
                viewModel.setThemeModeSilently(if (isCurrentlyDark) "CLAIR" else "SOMBRE")
            },
            onContinue = {
                viewModel.refreshLicenseStatus()
                hasClickedEnter = true
            }
        )
    } else {
        when (val activeGate = licenseStatus) {
            LicenseStatus.Checking -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }
            is LicenseStatus.Unlicensed -> {
                BackHandler(enabled = true) { hasClickedEnter = false }
                ActivationScreen(
                    licenseStatus = activeGate,
                    currentLanguage = settings.language,
                    faceEngine = viewModel.faceEngine,
                    metricsTracker = viewModel.metricsTracker,
                    onSelectLanguage = { lang -> viewModel.setLanguageSilently(lang) },
                    onBuildActivationRequestQrJson = viewModel::buildActivationRequestQrJson,
                    onSubmitScannedLicenseQr = viewModel::activateWithLicenseQr,
                    onSubmitActivationCode = viewModel::activateWithCode
                )
            }
            is LicenseStatus.Active -> {
                LicensedAppContent(
                    viewModel = viewModel,
                    licenseStatus = activeGate,
                    settings = settings
                )
            }
        }
    }
}

@Composable
private fun LicensedAppContent(
    viewModel: MainViewModel,
    licenseStatus: LicenseStatus.Active,
    settings: com.example.data.local.AppSettings
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val strings = LocalHorizonStrings.current

    val absenceViewModel: AbsenceViewModel = viewModel()
    val absenceAllRecords by absenceViewModel.allRecords.collectAsStateWithLifecycle()
    var activeWorkspace by rememberSaveable { mutableStateOf("HUB") }

    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
    val todayAttendance by viewModel.todayAttendance.collectAsStateWithLifecycle()
    val latestToday by viewModel.latestTodayAttendance.collectAsStateWithLifecycle()
    val currentTime by viewModel.currentTime.collectAsStateWithLifecycle()
    val shortDate by viewModel.currentShortDate.collectAsStateWithLifecycle()
    val fullDate by viewModel.currentFullDate.collectAsStateWithLifecycle()
    val checkInState by viewModel.checkInState.collectAsStateWithLifecycle()
    val isCameraScanningActive by viewModel.isCameraScanningActive.collectAsStateWithLifecycle()
    val detectedFaceBoxes by viewModel.detectedFaceBoxes.collectAsStateWithLifecycle()
    val historySummary by viewModel.historySummary.collectAsStateWithLifecycle()
    val weeklyTrend by viewModel.weeklyTrend.collectAsStateWithLifecycle()
    val classDistribution by viewModel.classDistribution.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val weeklyMeals by viewModel.weeklyMeals.collectAsStateWithLifecycle()
    val customMealItems by viewModel.customMealItems.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val castState by viewModel.castState.collectAsStateWithLifecycle()
    val activeTvOverlayEvent by viewModel.activeTvOverlayEvent.collectAsStateWithLifecycle()
    val remoteLiveStreamUrl by viewModel.remoteLiveStreamUrl.collectAsStateWithLifecycle()
    val remoteTvStatus by viewModel.remoteTvStatus.collectAsStateWithLifecycle()
    val activeTvStatistics by viewModel.activeTvStatistics.collectAsStateWithLifecycle()
    val tvReceiverListening by viewModel.tvReceiverListening.collectAsStateWithLifecycle()
    val zeroPhotosVerified by viewModel.zeroPhotosVerified.collectAsStateWithLifecycle()
    val scannerSnapshot by viewModel.scannerSnapshot.collectAsStateWithLifecycle()
    val performanceSnapshot by viewModel.performanceSnapshot.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()

    val todayMealDayIndex = remember(shortDate) { MealPlanEntity.currentSchoolDayIndex() }
    val isAdminPinConfigured by viewModel.isAdminPinConfigured.collectAsStateWithLifecycle()
    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.CheckIn) }
    var previousRoute by remember { mutableStateOf<AppRoute>(AppRoute.CheckIn) }
    var isKioskLocked by remember { mutableStateOf(false) }
    var isScanFullscreen by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf(false) }
    var showAdminPinDialog by remember { mutableStateOf(false) }
    var lockKioskAfterPinSave by remember { mutableStateOf(false) }
    var showCastPickerSheet by remember { mutableStateOf(false) }
    var homeQuickEditMealDay by remember { mutableStateOf<Int?>(null) }
    var activeCaptureStudent by remember { mutableStateOf<StudentEntity?>(null) }
    val compactDrawerState = rememberDrawerState(DrawerValue.Closed)

    var pendingCsvDateKey by remember { mutableStateOf<String?>(null) }
    var pendingExportPassword by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pendingImportedRawText by remember { mutableStateOf<String?>(null) }
    var confirmedImportPayload by remember { mutableStateOf<ArchiveInspectionResult.Valid?>(null) }
    var importPasswordError by remember { mutableStateOf<String?>(null) }
    var pendingVectorExportStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showStudentsImportDialog by remember { mutableStateOf(false) }
    var showLicenseRenewScanner by remember { mutableStateOf(false) }
    var dismissExpiryBanner by rememberSaveable { mutableStateOf(false) }

    val studentsMultiImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.inspectPickedDualDbUris(uris)
        }
    }

    val encryptedArchiveExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val params = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && params != null) {
            scope.launch {
                val content = viewModel.generateEncryptedArchive(params.first, params.second)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage(strings.archiveExportSuccess)
            }
        }
    }

    val encryptedArchiveImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw != null) {
                importPasswordError = null
                pendingImportedRawText = raw
            } else {
                viewModel.showMessage(strings.fileReadError)
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.generateCsvExport(pendingCsvDateKey)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage(strings.csvExportSuccess)
            }
        }
    }

    val vectorsJsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = viewModel.generateAllVectorsJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage(strings.vectorsJsonExportSuccess)
            }
        }
    }

    val singleStudentVectorExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val stu = pendingVectorExportStudent
        pendingVectorExportStudent = null
        if (uri != null && stu != null) {
            scope.launch {
                val jsonText = viewModel.generateStudentVectorJson(stu)
                if (jsonText != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.showMessage(strings.vectorsJsonExportSuccess)
                } else {
                    viewModel.showMessage(strings.noVectorRecorded)
                }
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    fun navigateTo(route: AppRoute) {
        if (isKioskLocked && route != AppRoute.CheckIn && route != AppRoute.TvDisplay) {
            showUnlockDialog = true
            return
        }
        if (route != currentRoute) {
            previousRoute = currentRoute
            currentRoute = route
        }
        if (route != AppRoute.CheckIn) {
            isScanFullscreen = false
        }
        navController.navigate(route) {
            popUpTo(AppRoute.CheckIn) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun handleSystemBack() {
        when {
            compactDrawerState.isOpen -> scope.launch { compactDrawerState.close() }
            activeCaptureStudent != null -> activeCaptureStudent = null
            showCastPickerSheet -> showCastPickerSheet = false
            homeQuickEditMealDay != null -> homeQuickEditMealDay = null
            confirmedImportPayload != null -> confirmedImportPayload = null
            pendingImportedRawText != null -> pendingImportedRawText = null
            showAdminPinDialog -> {
                showAdminPinDialog = false
                lockKioskAfterPinSave = false
            }
            showUnlockDialog -> showUnlockDialog = false
            currentRoute == AppRoute.CheckIn -> {
                when {
                    checkInState !is CheckInScreenState.Detecting -> viewModel.returnToDetection()
                    isScanFullscreen -> isScanFullscreen = false
                    // Already at CheckIn detection screen: stay open, never quit app.
                }
            }
            currentRoute == AppRoute.TvDisplay -> navigateTo(AppRoute.CheckIn)
            else -> {
                val target = resolveBackDestination(
                    currentRoute = currentRoute,
                    previousRoute = previousRoute,
                    isKioskLocked = isKioskLocked
                )
                navigateTo(target)
            }
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != AppRoute.CheckIn && isCameraScanningActive) {
            viewModel.setCameraScanningActive(false)
        }
    }

    BackHandler(enabled = true) {
        handleSystemBack()
    }

    val activeStudentCount = remember(students) { students.count { it.isActive } }
    val todayPresentCount = todayAttendance.size
    val todayAbsentCount = (activeStudentCount - todayPresentCount).coerceAtLeast(0)
    val todayRatePercent = if (activeStudentCount > 0) {
        ((todayPresentCount * 100f) / activeStudentCount).toInt()
    } else 0

    val hideSidebarForScreen = currentRoute == AppRoute.TvDisplay ||
        (currentRoute == AppRoute.CheckIn && (checkInState !is CheckInScreenState.Detecting || isScanFullscreen)) ||
        isKioskLocked

    val todayDateKey = remember { AbsenceAnalytics.currentDateKey() }
    val todaySchoolAbsences = remember(absenceAllRecords, todayDateKey) {
        absenceAllRecords.count {
            it.dateKey == todayDateKey && it.status == com.example.data.local.entity.absence.AbsenceStatus.ABSENT
        }
    }

    if (activeWorkspace == "HUB") {
        SpaceHubScreen(
            schoolName = settings.schoolName.ifBlank { strings.appName },
            studentCount = activeStudentCount,
            classCount = classes.size,
            todayCanteenPresent = todayPresentCount,
            todayAbsencesCount = todaySchoolAbsences,
            onOpenCanteenSpace = { activeWorkspace = "CANTINE" },
            onOpenAbsencesSpace = { activeWorkspace = "ABSENCES" }
        )
        return
    }

    if (activeWorkspace == "ABSENCES") {
        AbsenceSpaceHost(
            viewModel = absenceViewModel,
            onSwitchSpace = { activeWorkspace = "HUB" }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthClass = HorizonBreakpoints.classifyWidth(maxWidth)
        val isShortLandscapePhone = maxWidth >= 600.dp && maxHeight < 460.dp
        val useTabletSidebarShell = widthClass != ScreenWidthClass.COMPACT && !isShortLandscapePhone

        if (useTabletSidebarShell) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!hideSidebarForScreen) {
                        SchoolSidebar(
                            currentRoute = currentRoute,
                            schoolDisplayName = settings.schoolName.ifBlank { strings.appName },
                            onNavigate = { navigateTo(it) },
                            onKioskToggle = {
                                if (!isAdminPinConfigured) {
                                    lockKioskAfterPinSave = true
                                    showAdminPinDialog = true
                                } else {
                                    isKioskLocked = true
                                    navigateTo(AppRoute.CheckIn)
                                    viewModel.showMessage(strings.kioskLockedSnackbar)
                                }
                            },
                            isKioskLocked = isKioskLocked,
                            castState = castState,
                            onCastToTv = {
                                val connected = viewModel.castDashboardAndMealsNow()
                                if (!connected) {
                                    showCastPickerSheet = true
                                }
                            },
                            isAdminPinConfigured = isAdminPinConfigured,
                            onOpenAdminPinDialog = {
                                lockKioskAfterPinSave = false
                                showAdminPinDialog = true
                            },
                            onSwitchSpace = { activeWorkspace = "HUB" }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        AppNavHost(
                            navController = navController,
                            viewModel = viewModel,
                            settings = settings,
                            licenseStatus = licenseStatus,
                            onOpenLicenseRenewScanner = { showLicenseRenewScanner = true },
                            castState = castState,
                            activeTvOverlayEvent = activeTvOverlayEvent,
                            remoteLiveStreamUrl = remoteLiveStreamUrl,
                            remoteTvStatus = remoteTvStatus,
                            activeTvStatistics = activeTvStatistics,
                            tvReceiverListening = tvReceiverListening,
                            zeroPhotosVerified = zeroPhotosVerified,
                            classes = classes,
                            students = students,
                            allAttendance = allAttendance,
                            todayAttendance = todayAttendance,
                            latestToday = latestToday,
                            currentTime = currentTime,
                            shortDate = shortDate,
                            fullDate = fullDate,
                            checkInState = checkInState,
                            isCameraScanningActive = isCameraScanningActive,
                            detectedFaceBoxes = detectedFaceBoxes,
                            scannerSnapshot = scannerSnapshot,
                            performanceSnapshot = performanceSnapshot,
                            pendingSyncCount = pendingSyncCount,
                            historySummary = historySummary,
                            weeklyTrend = weeklyTrend,
                            classDistribution = classDistribution,
                            backups = backups,
                            weeklyMeals = weeklyMeals,
                            customMealItems = customMealItems,
                            todayMealDayIndex = todayMealDayIndex,
                            todayPresentCount = todayPresentCount,
                            todayAbsentCount = todayAbsentCount,
                            todayRatePercent = todayRatePercent,
                            showInlineCastButton = true,
                            isScanFullscreen = isScanFullscreen,
                            isFaceCaptureActive = activeCaptureStudent != null,
                            isKioskLocked = isKioskLocked,
                            onToggleScanFullscreen = { isScanFullscreen = it },
                            onNavigate = ::navigateTo,
                            onNavigateBack = ::handleSystemBack,
                            onOpenCastSheet = { showCastPickerSheet = true },
                            onQuickEditMealDay = { dayIdx ->
                                if (isKioskLocked) showUnlockDialog = true else homeQuickEditMealDay = dayIdx
                            },
                            onStartFaceCapture = { stu -> activeCaptureStudent = stu },
                            onRequestExportArchive = { pwd, includeAtt ->
                                pendingExportPassword = pwd to includeAtt
                                encryptedArchiveExportLauncher.launch("ecole_profils.ehbackup")
                            },
                            onRequestImportArchive = {
                                encryptedArchiveImportLauncher.launch(arrayOf("*/*"))
                            },
                            onExportCsv = { dateKey ->
                                pendingCsvDateKey = dateKey
                                csvExportLauncher.launch("ecole_pointages.csv")
                            },
                            onExportDualDatabases = { viewModel.exportDualDatabases() },
                            onExportVectorsJson = {
                                vectorsJsonExportLauncher.launch("ecole_eleves_visages.json")
                            },
                            onOpenStudentsImportDialog = {
                                viewModel.prepareDualDbUploadDialog()
                                showStudentsImportDialog = true
                            },
                            onExportStudentVector = { stu ->
                                pendingVectorExportStudent = stu
                                val safeId = StudentEntity.sanitizeReferenceFileKey(stu.referenceId)
                                singleStudentVectorExportLauncher.launch("vecteur_${safeId}.json")
                            }
                        )

                        if (isKioskLocked && currentRoute == AppRoute.CheckIn) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SidebarNavyTop.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(16.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showUnlockDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = strings.unlockAdminDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.adminButtonLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val drawerState = compactDrawerState
            val compactBottomRoutes = remember {
                val order = listOf(
                    AppRoute.CheckIn,
                    AppRoute.Students,
                    AppRoute.Statistics,
                    AppRoute.History,
                    AppRoute.Settings
                )
                val byRoute = HorizonSidebarItems.associateBy { it.route }
                order.mapNotNull { byRoute[it] }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !hideSidebarForScreen,
                drawerContent = {
                    SchoolSidebar(
                        currentRoute = currentRoute,
                        schoolDisplayName = settings.schoolName.ifBlank { strings.appName },
                        onNavigate = { route ->
                            scope.launch { drawerState.close() }
                            navigateTo(route)
                        },
                        onKioskToggle = {
                            scope.launch { drawerState.close() }
                            if (!isAdminPinConfigured) {
                                lockKioskAfterPinSave = true
                                showAdminPinDialog = true
                            } else {
                                isKioskLocked = true
                                navigateTo(AppRoute.CheckIn)
                                viewModel.showMessage(strings.kioskLockedSnackbar)
                            }
                        },
                        isKioskLocked = isKioskLocked,
                        castState = castState,
                        onCastToTv = {
                            scope.launch { drawerState.close() }
                            val connected = viewModel.castDashboardAndMealsNow()
                            if (!connected) {
                                showCastPickerSheet = true
                            }
                        },
                        isAdminPinConfigured = isAdminPinConfigured,
                        onOpenAdminPinDialog = {
                            scope.launch { drawerState.close() }
                            lockKioskAfterPinSave = false
                            showAdminPinDialog = true
                        },
                        onSwitchSpace = {
                            scope.launch { drawerState.close() }
                            activeWorkspace = "HUB"
                        }
                    )
                }
            ) {
                val isSoftWaveHeaderCompact = currentRoute in setOf(
                    AppRoute.Statistics,
                    AppRoute.History,
                    AppRoute.Students,
                    AppRoute.Classes,
                    AppRoute.Meals,
                    AppRoute.Settings
                )
                Scaffold(
                    containerColor = CanteenSoftColors.BackgroundCream,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (!hideSidebarForScreen && !isSoftWaveHeaderCompact) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(listOf(SidebarNavyTop, SidebarNavyBottom))
                                    )
                                    .statusBarsPadding()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (currentRoute != AppRoute.CheckIn) {
                                        IconButton(onClick = { navigateTo(AppRoute.CheckIn) }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.backToCheckInDesc,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = strings.mainMenuDesc,
                                            tint = Color.White
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.School,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = settings.schoolName.ifBlank { strings.appName },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    CastStatusButton(
                                        castState = castState,
                                        onClick = { showCastPickerSheet = true },
                                        compact = true
                                    )
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!hideSidebarForScreen && !isShortLandscapePhone && !isSoftWaveHeaderCompact) {
                            CanteenFloatingBottomBar(
                                items = compactBottomRoutes,
                                currentRoute = currentRoute,
                                strings = strings,
                                onNavigate = ::navigateTo
                            )
                        }
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AppNavHost(
                            navController = navController,
                            viewModel = viewModel,
                            settings = settings,
                            licenseStatus = licenseStatus,
                            onOpenLicenseRenewScanner = { showLicenseRenewScanner = true },
                            castState = castState,
                            activeTvOverlayEvent = activeTvOverlayEvent,
                            remoteLiveStreamUrl = remoteLiveStreamUrl,
                            remoteTvStatus = remoteTvStatus,
                            activeTvStatistics = activeTvStatistics,
                            tvReceiverListening = tvReceiverListening,
                            zeroPhotosVerified = zeroPhotosVerified,
                            classes = classes,
                            students = students,
                            allAttendance = allAttendance,
                            todayAttendance = todayAttendance,
                            latestToday = latestToday,
                            currentTime = currentTime,
                            shortDate = shortDate,
                            fullDate = fullDate,
                            checkInState = checkInState,
                            isCameraScanningActive = isCameraScanningActive,
                            detectedFaceBoxes = detectedFaceBoxes,
                            scannerSnapshot = scannerSnapshot,
                            performanceSnapshot = performanceSnapshot,
                            pendingSyncCount = pendingSyncCount,
                            historySummary = historySummary,
                            weeklyTrend = weeklyTrend,
                            classDistribution = classDistribution,
                            backups = backups,
                            weeklyMeals = weeklyMeals,
                            customMealItems = customMealItems,
                            todayMealDayIndex = todayMealDayIndex,
                            todayPresentCount = todayPresentCount,
                            todayAbsentCount = todayAbsentCount,
                            todayRatePercent = todayRatePercent,
                            showInlineCastButton = false,
                            isScanFullscreen = isScanFullscreen,
                            isFaceCaptureActive = activeCaptureStudent != null,
                            isKioskLocked = isKioskLocked,
                            onToggleScanFullscreen = { isScanFullscreen = it },
                            onNavigate = ::navigateTo,
                            onNavigateBack = ::handleSystemBack,
                            onOpenCastSheet = { showCastPickerSheet = true },
                            onQuickEditMealDay = { dayIdx ->
                                if (isKioskLocked) showUnlockDialog = true else homeQuickEditMealDay = dayIdx
                            },
                            onStartFaceCapture = { stu -> activeCaptureStudent = stu },
                            onRequestExportArchive = { pwd, includeAtt ->
                                pendingExportPassword = pwd to includeAtt
                                encryptedArchiveExportLauncher.launch("ecole_profils.ehbackup")
                            },
                            onRequestImportArchive = {
                                encryptedArchiveImportLauncher.launch(arrayOf("*/*"))
                            },
                            onExportCsv = { dateKey ->
                                pendingCsvDateKey = dateKey
                                csvExportLauncher.launch("ecole_pointages.csv")
                            },
                            onExportDualDatabases = { viewModel.exportDualDatabases() },
                            onExportVectorsJson = {
                                vectorsJsonExportLauncher.launch("ecole_eleves_visages.json")
                            },
                            onOpenStudentsImportDialog = {
                                viewModel.prepareDualDbUploadDialog()
                                showStudentsImportDialog = true
                            },
                            onExportStudentVector = { stu ->
                                pendingVectorExportStudent = stu
                                val safeId = StudentEntity.sanitizeReferenceFileKey(stu.referenceId)
                                singleStudentVectorExportLauncher.launch("vecteur_${safeId}.json")
                            },
                            onOpenCompactMenu = { scope.launch { drawerState.open() } }
                        )

                        if (isSoftWaveHeaderCompact && !hideSidebarForScreen && !isShortLandscapePhone) {
                            CanteenFloatingBottomBar(
                                items = compactBottomRoutes,
                                currentRoute = currentRoute,
                                strings = strings,
                                onNavigate = ::navigateTo,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        if (isKioskLocked && currentRoute == AppRoute.CheckIn) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SidebarNavyTop.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showUnlockDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = strings.unlockAdminDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.adminButtonLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        val activeLicense = licenseStatus
        if (activeLicense.isExpiringSoon &&
            !dismissExpiryBanner &&
            !isKioskLocked &&
            currentRoute != AppRoute.TvDisplay
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarningOrangeBgSoft,
                border = BorderStroke(1.dp, WarningOrangeDark.copy(alpha = 0.45f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 84.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { navigateTo(AppRoute.Settings) }
                    .testTag("license_expiry_warning_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = WarningOrangeDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format(
                                strings.licenseExpiryBannerTitleFmt,
                                (activeLicense.daysRemaining ?: 0L).toInt()
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = WarningOrangeDark
                        )
                        Text(
                            text = strings.licenseExpiryBannerBody,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningOrangeDark.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(
                        onClick = { dismissExpiryBanner = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeDesc,
                            tint = WarningOrangeDark
                        )
                    }
                }
            }
        }
    }

    if (showLicenseRenewScanner) {
        AimedCodeLicenseQrScannerDialog(
            faceEngine = viewModel.faceEngine,
            metricsTracker = viewModel.metricsTracker,
            onQrPayloadScanned = { rawQr ->
                when (val outcome = viewModel.activateWithLicenseQr(rawQr)) {
                    is ActivationOutcome.Success -> {
                        showLicenseRenewScanner = false
                        null
                    }
                    is ActivationOutcome.Failure -> mapFailureReasonToMessage(outcome.reason, strings)
                }
            },
            onDismiss = { showLicenseRenewScanner = false }
        )
    }

    // Dedicated biometric face capture camera modal (also saves portrait as student profile photo)
    activeCaptureStudent?.let { stu ->
        FaceCaptureDialogScreen(
            studentName = stu.fullName,
            studentClass = stu.className,
            useFrontCamera = settings.useFrontCamera,
            faceEngine = viewModel.faceEngine,
            metricsTracker = viewModel.metricsTracker,
            studentReferenceId = stu.referenceId,
            onEmbeddingCaptured = { encryptedEmbedding ->
                viewModel.enrollEncryptedFaceVector(stu.id, encryptedEmbedding)
            },
            onEmbeddingAndPhotoCaptured = { encryptedEmbedding, profilePhotoJpeg ->
                viewModel.enrollEncryptedFaceVector(stu.id, encryptedEmbedding, profilePhotoJpeg)
            },
            onDismiss = { activeCaptureStudent = null }
        )
    }

    // YouTube-style Cast Device Picker Sheet
    if (showCastPickerSheet) {
        CastDevicePickerSheet(
            castState = castState,
            onStartDiscovery = viewModel::startCastDiscovery,
            onStopDiscovery = viewModel::stopCastDiscovery,
            onSelectDevice = viewModel::connectCastDevice,
            onConnectDirectIp = viewModel::connectCastIp,
            onDisconnect = viewModel::disconnectCast,
            onTestBroadcast = viewModel::sendTestTvBroadcast,
            onOpenLocalTvMode = { navigateTo(AppRoute.TvDisplay) },
            onDismiss = { showCastPickerSheet = false }
        )
    }

    // Quick Last-Minute Meal Modification Sheet triggered from Home 3D Card
    homeQuickEditMealDay?.let { targetDay ->
        QuickMealEditSheet(
            meals = weeklyMeals,
            customItems = customMealItems,
            initialDayIndex = targetDay,
            todayDayIndex = todayMealDayIndex,
            onApplyQuickChange = { dayIdx, main, side, dessert, styleKey, mainPhotoUri, sidePhotoUri, dessertPhotoUri ->
                viewModel.saveDayMeal(
                    dayIndex = dayIdx,
                    mainDish = main,
                    sideDish = side,
                    dessert = dessert,
                    dishStyleKey = styleKey,
                    mainPhotoUri = mainPhotoUri,
                    sidePhotoUri = sidePhotoUri,
                    dessertPhotoUri = dessertPhotoUri,
                    isLastMinute = true
                )
                homeQuickEditMealDay = null
            },
            onDismiss = { homeQuickEditMealDay = null }
        )
    }

    // Import Password prompt for SAF .ehbackup file
    pendingImportedRawText?.let { raw ->
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingImportedRawText = null },
            title = { Text(strings.importDialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(strings.importDialogSubtitle)
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            importPasswordError = null
                        },
                        label = { Text(strings.passwordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    importPasswordError?.let {
                        Text(it, color = ErrorRedMid, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (val res = viewModel.inspectArchive(raw, password)) {
                            is ArchiveInspectionResult.Valid -> {
                                pendingImportedRawText = null
                                confirmedImportPayload = res
                            }
                            ArchiveInspectionResult.CorruptedOrWrongPassword ->
                                importPasswordError = strings.wrongPasswordOrCorruptArchive
                            is ArchiveInspectionResult.IncompatibleModel ->
                                importPasswordError = String.format(strings.incompatibleModelFmt, res.found, res.expected)
                            is ArchiveInspectionResult.IncompatibleDimensions ->
                                importPasswordError = String.format(strings.incompatibleDimensionFmt, res.found, res.expected)
                            ArchiveInspectionResult.InvalidFormat ->
                                importPasswordError = strings.invalidArchiveFile
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                ) {
                    Text(strings.verifyArchiveButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportedRawText = null }) { Text(strings.cancelButton) }
            }
        )
    }

    confirmedImportPayload?.let { valid ->
        ArchiveRestoreConfirmationDialog(
            inspection = valid,
            onConfirmRestore = {
                viewModel.applyValidatedArchive(valid.payload)
                confirmedImportPayload = null
            },
            onCancel = { confirmedImportPayload = null }
        )
    }

    if (showStudentsImportDialog) {
        val uploadInspection by viewModel.dualDbUploadState.collectAsStateWithLifecycle()
        DualDatabaseUploadDialog(
            inspection = uploadInspection,
            onPickFiles = { studentsMultiImportLauncher.launch(arrayOf("*/*")) },
            onLoadFromEcoleFolder = viewModel::loadPublicEcoleIntoUploadDialog,
            onChangeImportMode = viewModel::setDualDbImportMode,
            onReassignVector = viewModel::reassignUploadedVector,
            onInspectPendingArchive = viewModel::inspectArchive,
            onApplyPendingArchive = { valid ->
                showStudentsImportDialog = false
                viewModel.clearDualDbUploadState()
                confirmedImportPayload = valid
            },
            onClearPendingArchive = viewModel::clearPendingArchiveInUploadState,
            onConfirmApply = {
                viewModel.confirmApplyDualDbUpload {
                    showStudentsImportDialog = false
                }
            },
            onDismiss = {
                showStudentsImportDialog = false
                viewModel.clearDualDbUploadState()
            }
        )
    }

    if (showUnlockDialog) {
        var pin by remember { mutableStateOf("") }
        var showPinPlain by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showUnlockDialog = false },
            title = { Text(strings.adminAccessTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(strings.adminPinPrompt)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it
                            error = false
                        },
                        label = { Text(strings.adminPinLabel) },
                        visualTransformation = if (showPinPlain) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPinPlain = !showPinPlain }) {
                                Icon(
                                    imageVector = if (showPinPlain) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = strings.adminPinLabel
                                )
                            }
                        },
                        singleLine = true,
                        isError = error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kiosk_unlock_pin_input")
                    )
                    if (error) {
                        Text(strings.adminPinIncorrect, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.verifyAdminPin(pin)) {
                            isKioskLocked = false
                            showUnlockDialog = false
                        } else {
                            error = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                ) {
                    Text(strings.unlockButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockDialog = false }) { Text(strings.cancelButton) }
            }
        )
    }

    if (showAdminPinDialog) {
        var currentPinInput by remember { mutableStateOf("") }
        var newPinInput by remember { mutableStateOf("") }
        var confirmPinInput by remember { mutableStateOf("") }
        var showPinsPlain by remember { mutableStateOf(false) }
        var pinErrorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = {
                showAdminPinDialog = false
                lockKioskAfterPinSave = false
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = PrimaryViolet
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAdminPinConfigured) {
                            strings.adminPinModifyTitle
                        } else {
                            strings.adminPinDefineTitle
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when {
                            lockKioskAfterPinSave && !isAdminPinConfigured -> strings.adminPinDefineBeforeKioskDesc
                            isAdminPinConfigured -> strings.adminPinModifyDesc
                            else -> strings.adminPinDefineDesc
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (isAdminPinConfigured) {
                        OutlinedTextField(
                            value = currentPinInput,
                            onValueChange = {
                                currentPinInput = it
                                pinErrorMsg = null
                            },
                            label = { Text(strings.adminPinCurrentLabel) },
                            visualTransformation = if (showPinsPlain) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showPinsPlain = !showPinsPlain }) {
                                    Icon(
                                        imageVector = if (showPinsPlain) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = strings.adminPinCurrentLabel
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("current_admin_pin_input")
                        )
                    }

                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = {
                            newPinInput = it
                            pinErrorMsg = null
                        },
                        label = { Text(strings.adminPinNewLabel) },
                        visualTransformation = if (showPinsPlain) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPinsPlain = !showPinsPlain }) {
                                Icon(
                                    imageVector = if (showPinsPlain) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = strings.adminPinNewLabel
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_admin_pin_input")
                    )

                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = {
                            confirmPinInput = it
                            pinErrorMsg = null
                        },
                        label = { Text(strings.adminPinConfirmLabel) },
                        visualTransformation = if (showPinsPlain) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_admin_pin_input")
                    )

                    pinErrorMsg?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (
                            viewModel.updateAdminPin(
                                currentPin = currentPinInput,
                                newPin = newPinInput,
                                confirmPin = confirmPinInput
                            )
                        ) {
                            AdminPinUpdateResult.SUCCESS -> {
                                val shouldLock = lockKioskAfterPinSave
                                lockKioskAfterPinSave = false
                                showAdminPinDialog = false
                                if (shouldLock) {
                                    isKioskLocked = true
                                    navigateTo(AppRoute.CheckIn)
                                    viewModel.showMessage(strings.kioskLockedSnackbar)
                                }
                            }
                            AdminPinUpdateResult.WRONG_CURRENT_PIN -> {
                                pinErrorMsg = strings.adminPinCurrentWrongError
                            }
                            AdminPinUpdateResult.TOO_SHORT -> {
                                pinErrorMsg = strings.adminPinTooShortError
                            }
                            AdminPinUpdateResult.MISMATCH -> {
                                pinErrorMsg = strings.adminPinMismatchError
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                    modifier = Modifier.testTag("save_admin_pin_button")
                ) {
                    Text(strings.saveButton, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAdminPinDialog = false
                        lockKioskAfterPinSave = false
                    }
                ) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    if (!settings.schoolSetupCompleted) {
        var setupSchoolName by remember(settings.schoolName) { mutableStateOf(settings.schoolName) }
        var setupLang by remember(settings.language) {
            mutableStateOf(
                when {
                    settings.language.equals("AR", ignoreCase = true) -> "AR"
                    settings.language.equals("EN", ignoreCase = true) -> "EN"
                    else -> "FR"
                }
            )
        }
        val setupStrings = remember(setupLang) { stringsForLanguage(setupLang) }

        AlertDialog(
            onDismissRequest = {},
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = PrimaryViolet
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(setupStrings.schoolSetupTitle, fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = setupSchoolName,
                        onValueChange = { setupSchoolName = it },
                        label = { Text(setupStrings.schoolNameFieldLabel) },
                        placeholder = { Text(setupStrings.schoolNamePlaceholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("FR" to "🇫🇷 FR", "EN" to "🇬🇧 EN", "AR" to "🇸🇦 AR").forEach { (code, label) ->
                            val selected = setupLang.equals(code, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) PrimaryViolet else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("setup_lang_${code.lowercase()}_button")
                                    .clickable { setupLang = code }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveSchoolSetup(
                            schoolName = setupSchoolName,
                            language = setupLang
                        )
                    },
                    enabled = setupSchoolName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                ) {
                    Text(setupStrings.continueButton, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun AppNavHost(
    navController: androidx.navigation.NavHostController,
    viewModel: MainViewModel,
    settings: com.example.data.local.AppSettings,
    licenseStatus: LicenseStatus,
    onOpenLicenseRenewScanner: () -> Unit,
    castState: CastConnectionState,
    activeTvOverlayEvent: TvCastEvent?,
    remoteLiveStreamUrl: String?,
    remoteTvStatus: TvCastEvent?,
    activeTvStatistics: TvStatisticsPayload?,
    tvReceiverListening: Boolean,
    zeroPhotosVerified: Boolean,
    classes: List<com.example.data.local.entity.SchoolClassEntity>,
    students: List<StudentEntity>,
    allAttendance: List<com.example.data.local.entity.AttendanceEntity>,
    todayAttendance: List<com.example.data.local.entity.AttendanceEntity>,
    latestToday: com.example.data.local.entity.AttendanceEntity?,
    currentTime: String,
    shortDate: String,
    fullDate: String,
    checkInState: CheckInScreenState,
    isCameraScanningActive: Boolean,
    detectedFaceBoxes: List<com.example.vision.DetectedFaceBox>,
    scannerSnapshot: ScannerUiSnapshot,
    performanceSnapshot: PerformanceSnapshot,
    pendingSyncCount: Int,
    historySummary: com.example.ui.viewmodel.HistorySummary,
    weeklyTrend: List<com.example.ui.viewmodel.DailyTrendPoint>,
    classDistribution: List<com.example.ui.viewmodel.ClassShareSlice>,
    backups: List<com.example.data.repository.LocalBackupSummary>,
    weeklyMeals: List<MealPlanEntity>,
    customMealItems: List<CustomMealItemEntity>,
    todayMealDayIndex: Int,
    todayPresentCount: Int,
    todayAbsentCount: Int,
    todayRatePercent: Int,
    showInlineCastButton: Boolean,
    isScanFullscreen: Boolean,
    isFaceCaptureActive: Boolean,
    isKioskLocked: Boolean,
    onToggleScanFullscreen: (Boolean) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenCastSheet: () -> Unit,
    onQuickEditMealDay: (Int) -> Unit,
    onStartFaceCapture: (StudentEntity) -> Unit,
    onRequestExportArchive: (String, Boolean) -> Unit,
    onRequestImportArchive: () -> Unit,
    onExportCsv: (String?) -> Unit,
    onExportDualDatabases: () -> Unit,
    onExportVectorsJson: () -> Unit,
    onOpenStudentsImportDialog: () -> Unit,
    onExportStudentVector: (StudentEntity) -> Unit,
    onOpenCompactMenu: (() -> Unit)? = null
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.CheckIn
    ) {
        composable<AppRoute.CheckIn> {
            CheckInScreen(
                checkInState = checkInState,
                detectedFaceBoxes = detectedFaceBoxes,
                scannerSnapshot = scannerSnapshot,
                isCameraScanningActive = isCameraScanningActive,
                todayCount = todayPresentCount,
                shortDate = shortDate,
                currentTime = currentTime,
                settings = settings,
                castState = castState,
                students = students,
                faceEngine = viewModel.faceEngine,
                metricsTracker = viewModel.metricsTracker,
                showInlineCastButton = showInlineCastButton,
                isFullscreen = isScanFullscreen,
                onToggleFullscreen = onToggleScanFullscreen,
                onSetCameraScanningActive = viewModel::setCameraScanningActive,
                canAcceptLiveFrame = viewModel::canAcceptLiveCameraFrame,
                onLiveCameraFrame = viewModel::updateLiveCameraFrame,
                onFaceBoxesUpdated = viewModel::updateDetectedFaceBoxes,
                onScannerSnapshotUpdated = viewModel::updateScannerSnapshot,
                onMarkScannerState = viewModel::markScannerState,
                onFaceCaptured = viewModel::onLiveFaceCaptured,
                onQrScanned = viewModel::onQrBadgeScanned,
                onAmbientCueDetected = viewModel::onAmbientCueDetected,
                onManualCheckIn = viewModel::triggerManualCheckIn,
                onTriggerUnknown = viewModel::triggerUnknownDemo,
                onReturnToDetection = viewModel::returnToDetection,
                onPauseAutoReturn = viewModel::pauseAutoReturn,
                onOpenCastSheet = onOpenCastSheet,
                weeklyMeals = weeklyMeals,
                todayMealDayIndex = todayMealDayIndex,
                onOpenMealsManager = { onNavigate(AppRoute.Meals) },
                onQuickEditMealDay = onQuickEditMealDay,
                onIdleBack = onNavigateBack
            )
        }

        composable<AppRoute.Meals> {
            BackHandler(enabled = true) { onNavigateBack() }
            MealsScreen(
                meals = weeklyMeals,
                customItems = customMealItems,
                todayDayIndex = todayMealDayIndex,
                onSaveMeal = { dayIdx, main, side, dessert, styleKey, mainPhotoUri, sidePhotoUri, dessertPhotoUri, isLastMinute ->
                    viewModel.saveDayMeal(
                        dayIndex = dayIdx,
                        mainDish = main,
                        sideDish = side,
                        dessert = dessert,
                        dishStyleKey = styleKey,
                        mainPhotoUri = mainPhotoUri,
                        sidePhotoUri = sidePhotoUri,
                        dessertPhotoUri = dessertPhotoUri,
                        isLastMinute = isLastMinute
                    )
                },
                onSaveMealPhoto = viewModel::savePickedMealPhoto,
                onAddCustomMealItem = viewModel::saveCustomMealItem,
                onDeleteCustomMealItem = viewModel::deleteCustomMealItem,
                onResetDefaults = viewModel::resetWeeklyMeals,
                onOpenMenu = onOpenCompactMenu
            )
        }

        composable<AppRoute.Dashboard> {
            LaunchedEffect(Unit) {
                onNavigate(AppRoute.CheckIn)
            }
        }

        composable<AppRoute.Students> {
            BackHandler(enabled = true) { onNavigateBack() }
            StudentsScreen(
                students = students,
                classes = classes,
                isFaceCaptureActive = isFaceCaptureActive,
                onSaveStudent = viewModel::saveStudentAndReturnId,
                onSaveProfilePhoto = viewModel::savePickedProfilePhoto,
                onDeleteStudent = viewModel::deleteStudent,
                onClearFaceVector = viewModel::clearStudentFaceVector,
                onStartFaceCapture = onStartFaceCapture,
                onInspectVectorUris = viewModel::inspectVectorPickerUris,
                onAssignVectorRecord = viewModel::assignVectorRecordToStudent,
                onExportStudentVector = onExportStudentVector,
                onExportStudentsWithVectors = onExportVectorsJson,
                onOpenStudentsImportDialog = onOpenStudentsImportDialog,
                onOpenMenu = onOpenCompactMenu
            )
        }

        composable<AppRoute.Classes> {
            BackHandler(enabled = true) { onNavigateBack() }
            ClassesScreen(
                classes = classes,
                students = students,
                todayAttendance = todayAttendance,
                onAddClass = viewModel::addClass,
                onUpdateClass = viewModel::updateClass,
                onDeleteClass = viewModel::deleteClass,
                onOpenMenu = onOpenCompactMenu
            )
        }

        composable<AppRoute.History> {
            BackHandler(enabled = true) { onNavigateBack() }
            HistoryScreen(
                summary = historySummary,
                onDateChanged = viewModel::setHistoryDate,
                onExportCsv = { dateKey -> onExportCsv(dateKey) },
                onToggleAttendance = { row, markPresent ->
                    viewModel.updateHistoryAttendanceStatus(
                        student = row.student,
                        dateKey = historySummary.dateKey,
                        markPresent = markPresent
                    )
                },
                onOpenMenu = onOpenCompactMenu
            )
        }

        composable<AppRoute.Statistics> {
            BackHandler(enabled = true) { onNavigateBack() }
            val statsStrings = LocalHorizonStrings.current
            StatisticsScreen(
                classes = classes,
                students = students,
                allAttendance = allAttendance,
                weeklyMeals = weeklyMeals,
                castState = castState,
                isStatisticsCastActive = activeTvStatistics != null,
                onCastToTv = { payload ->
                    val connected = viewModel.castStatisticsNow(payload)
                    if (!connected) {
                        viewModel.showMessage(statsStrings.tvStatsSelectDeviceHint)
                        onOpenCastSheet()
                    }
                },
                onRefreshCastPayload = { payload ->
                    viewModel.refreshStatisticsSnapshotIfActive(payload)
                },
                onOpenMenu = onOpenCompactMenu
            )
        }

        composable<AppRoute.Settings> {
            BackHandler(enabled = true) { onNavigateBack() }
            val voiceAvailability by viewModel.voiceAvailability.collectAsStateWithLifecycle()
            val dualDbUploadState by viewModel.dualDbUploadState.collectAsStateWithLifecycle()
            SettingsScreen(
                currentSettings = settings,
                backups = backups,
                zeroPhotosVerified = zeroPhotosVerified,
                enrolledFaceCount = students.count { it.hasEnrolledFace },
                studentsCount = students.size,
                classesCount = classes.size,
                attendanceCount = allAttendance.size,
                voiceAvailability = voiceAvailability,
                licenseStatus = licenseStatus,
                onOpenLicenseRenewScanner = onOpenLicenseRenewScanner,
                onSaveSettings = viewModel::saveSettings,
                onTestVoice = viewModel::testVoiceGreeting,
                onSaveLocalSnapshot = viewModel::saveEncryptedLocalSnapshot,
                onRequestExportFile = onRequestExportArchive,
                onRequestImportFile = onRequestImportArchive,
                onInspectLocalBackup = { fileName, pwd ->
                    val raw = viewModel.readLocalBackup(fileName)
                    if (raw == null) ArchiveInspectionResult.InvalidFormat
                    else viewModel.inspectArchive(raw, pwd)
                },
                onInspectRawArchive = viewModel::inspectArchive,
                onApplyValidatedArchive = viewModel::applyValidatedArchive,
                onExportCsv = { onExportCsv(null) },
                onExportDualDatabases = onExportDualDatabases,
                onExportVectorsJson = onExportVectorsJson,
                dualDbUploadState = dualDbUploadState,
                onPrepareDualDbUpload = viewModel::prepareDualDbUploadDialog,
                onInspectPickedDualDbUris = viewModel::inspectPickedDualDbUris,
                onLoadPublicEcoleIntoDialog = viewModel::loadPublicEcoleIntoUploadDialog,
                onChangeDualDbImportMode = viewModel::setDualDbImportMode,
                onReassignUploadedVector = viewModel::reassignUploadedVector,
                onClearPendingArchiveInUploadState = viewModel::clearPendingArchiveInUploadState,
                onConfirmApplyDualDbUpload = viewModel::confirmApplyDualDbUpload,
                onClearDualDbUploadState = viewModel::clearDualDbUploadState,
                onPurgeBiometrics = viewModel::purgeBiometrics,
                onOpenTvDisplay = { onNavigate(AppRoute.TvDisplay) },
                performanceSnapshot = performanceSnapshot,
                pendingSyncCount = pendingSyncCount,
                onOpenMenu = onOpenCompactMenu
            )
        }

        composable<AppRoute.TvDisplay> {
            val localLatestStudent = remember(latestToday, students) {
                latestToday?.let { rec -> students.find { it.id == rec.studentId } }
            }
            val localIp = remember { viewModel.getLocalWifiIpAddress() }
            val effectiveSettings = remember(settings, remoteTvStatus) {
                val remoteSchool = remoteTvStatus?.schoolName?.takeIf { it.isNotBlank() }
                if (settings.schoolName.isBlank() && remoteSchool != null) {
                    settings.copy(schoolName = remoteSchool)
                } else {
                    settings
                }
            }
            val useRemoteStats = students.isEmpty() && remoteTvStatus != null
            val effectivePresentCount = if (useRemoteStats) {
                remoteTvStatus?.presentCount ?: todayPresentCount
            } else {
                todayPresentCount
            }
            val effectiveRemainingCount = if (useRemoteStats) {
                remoteTvStatus?.remainingCount ?: todayAbsentCount
            } else {
                todayAbsentCount
            }
            val effectiveLatestAttendance = remember(latestToday, remoteTvStatus) {
                latestToday ?: remoteTvStatus?.takeIf { it.displayName.isNotBlank() }?.let { ev ->
                    com.example.data.local.entity.AttendanceEntity(
                        studentId = 0,
                        studentName = ev.displayName,
                        className = ev.className,
                        gender = ev.gender.ifBlank { "F" },
                        dateKey = "",
                        timestampMillis = ev.timestampMillis,
                        timeFormatted = ev.timeFormatted
                    )
                }
            }
            val effectiveLatestStudent = remember(localLatestStudent, remoteTvStatus) {
                localLatestStudent ?: remoteTvStatus?.takeIf { it.displayName.isNotBlank() }?.let { ev ->
                    StudentEntity(
                        studentUid = ev.studentUid,
                        fullName = ev.displayName,
                        className = ev.className,
                        badgeCode = "",
                        gender = ev.gender.ifBlank { "F" },
                        profilePhotoUri = ev.profilePhotoUri
                    )
                }
            }
            val effectiveTodayMeal = remember(weeklyMeals, todayMealDayIndex, remoteTvStatus) {
                val localMeal = weeklyMeals.find { it.dayIndex == todayMealDayIndex }
                    ?: MealPlanEntity.defaultWeekMeals()[todayMealDayIndex.coerceIn(0, 4)]
                val remoteMain = remoteTvStatus?.todayMealMainDish?.takeIf { it.isNotBlank() }
                if (remoteMain != null) {
                    val dayIdx = remoteTvStatus.todayMealDayIndex ?: todayMealDayIndex
                    MealPlanEntity(
                        dayIndex = dayIdx,
                        mainDish = remoteMain,
                        sideDish = remoteTvStatus.todayMealSideDish,
                        dessert = remoteTvStatus.todayMealDessert,
                        dishStyleKey = remoteTvStatus.todayMealStyleKey.ifBlank {
                            MealPlanEntity.inferStyleKeyFromDish(remoteMain, dayIdx)
                        },
                        mainPhotoUri = remoteTvStatus.todayMealMainPhotoUri,
                        sidePhotoUri = remoteTvStatus.todayMealSidePhotoUri,
                        dessertPhotoUri = remoteTvStatus.todayMealDessertPhotoUri
                    )
                } else {
                    localMeal
                }
            }
            val remoteStatsPayload = remember(remoteTvStatus) {
                remoteTvStatus?.takeIf { it.castDisplayMode == TvFrameRenderer.MODE_STATISTICS }?.let { ev ->
                    TvStatisticsPayload(
                        periodLabel = ev.statsPeriodLabel,
                        totalMealsServed = ev.statsTotalMealsServed,
                        absentCount = ev.statsAbsentCount,
                        attendanceRate = ev.statsAttendanceRate,
                        activeDaysCount = ev.statsActiveDaysCount,
                        biometricCount = ev.statsBiometricCount,
                        qrBadgeCount = ev.statsQrBadgeCount,
                        manualCount = ev.statsManualCount,
                        classLines = ev.statsClassLines,
                        trendBars = ev.statsTrendBars,
                        topMeals = ev.statsTopMeals
                    )
                }
            }
            val effectiveStatsPayload = remoteStatsPayload ?: activeTvStatistics
            val effectiveCastMode = if (effectiveStatsPayload != null) {
                TvFrameRenderer.MODE_STATISTICS
            } else {
                TvFrameRenderer.MODE_WELCOME
            }
            TvDisplayScreen(
                settings = effectiveSettings,
                fullDate = fullDate,
                currentTime = currentTime,
                presentCount = effectivePresentCount,
                remainingCount = effectiveRemainingCount,
                latestAttendance = effectiveLatestAttendance,
                latestStudent = effectiveLatestStudent,
                activeOverlayEvent = activeTvOverlayEvent,
                remoteLiveStreamUrl = remoteLiveStreamUrl,
                isReceiverListening = tvReceiverListening,
                localIpAddress = localIp,
                onStartReceiver = viewModel::startTvReceiverServer,
                onStopReceiver = viewModel::stopTvReceiverServer,
                onExitTvMode = { onNavigate(AppRoute.CheckIn) },
                todayMeal = effectiveTodayMeal,
                castDisplayMode = effectiveCastMode,
                statisticsPayload = effectiveStatsPayload
            )
        }
    }
}
