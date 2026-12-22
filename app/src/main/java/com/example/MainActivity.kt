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
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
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
import com.example.ui.screens.AimedCodeLicenseRenewDialog
import com.example.ui.screens.ArchiveRestoreConfirmationDialog
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.FaceCaptureDialogScreen
import com.example.ui.screens.FirstTimeSetupScreen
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
    val quickAccessBypass by viewModel.quickAccessBypass.collectAsStateWithLifecycle()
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
                if (quickAccessBypass) {
                    LicensedAppContent(
                        viewModel = viewModel,
                        licenseStatus = activeGate,
                        settings = settings
                    )
                } else {
                    BackHandler(enabled = true) { hasClickedEnter = false }
                    ActivationScreen(
                        licenseStatus = activeGate,
                        currentLanguage = settings.language,
                        onSelectLanguage = { lang -> viewModel.setLanguageSilently(lang) },
                        onSubmitActivationCode = viewModel::activateWithCode,
                        onQuickAccess = viewModel::enterQuickAccess,
                        onBack = { hasClickedEnter = false }
                    )
                }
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
    licenseStatus: LicenseStatus,
    settings: com.example.data.local.AppSettings
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val strings = LocalHorizonStrings.current

    val absenceViewModel: AbsenceViewModel = viewModel()
    var activeWorkspace by rememberSaveable { mutableStateOf("HUB") }

    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val todayAttendance by viewModel.todayAttendance.collectAsStateWithLifecycle()
    val checkInState by viewModel.checkInState.collectAsStateWithLifecycle()
    val isCameraScanningActive by viewModel.isCameraScanningActive.collectAsStateWithLifecycle()
    val weeklyMeals by viewModel.weeklyMeals.collectAsStateWithLifecycle()
    val customMealItems by viewModel.customMealItems.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val castState by viewModel.castState.collectAsStateWithLifecycle()
    val activeTvStatistics by viewModel.activeTvStatistics.collectAsStateWithLifecycle()

    val todayMealDayIndex = remember { MealPlanEntity.currentSchoolDayIndex() }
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

    var pendingAbsenceTab by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRollCallClassName by rememberSaveable { mutableStateOf<String?>(null) }

    if (!settings.schoolSetupCompleted) {
        val setupUploadInspection by viewModel.dualDbUploadState.collectAsStateWithLifecycle()
        FirstTimeSetupScreen(
            initialSchoolName = settings.schoolName,
            initialDirectorName = settings.directorName,
            initialLanguage = settings.language,
            uploadInspection = setupUploadInspection,
            onInspectPickedFiles = viewModel::inspectPickedDualDbUris,
            onClearUploadedFiles = viewModel::clearDualDbUploadState,
            onCompleteSetup = { schoolName, directorName, adminPin, language ->
                viewModel.completeFirstTimeSetup(
                    schoolName = schoolName,
                    directorName = directorName,
                    adminPin = adminPin,
                    language = language
                )
            }
        )
        return
    }

    if (activeWorkspace == "HUB") {
        val todayDateKey = remember { AbsenceAnalytics.currentDateKey() }
        val absenceAllRecords by absenceViewModel.allRecords.collectAsStateWithLifecycle()
        val absenceAllCalls by absenceViewModel.allCalls.collectAsStateWithLifecycle()
        val absenceAllLateRecords by absenceViewModel.allLateRecords.collectAsStateWithLifecycle()
        val absenceSmsNotifications by absenceViewModel.smsNotifications.collectAsStateWithLifecycle()
        val activeStudents = remember(students) { students.filter { it.isActive } }
        val isArabicHub = settings.language.equals("AR", ignoreCase = true)

        val todaySchoolAbsences = remember(absenceAllRecords, todayDateKey) {
            absenceAllRecords.count {
                it.dateKey == todayDateKey && it.status == com.example.data.local.entity.absence.AbsenceStatus.ABSENT
            }
        }
        val missingCallClasses = remember(classes, absenceAllCalls, todayDateKey) {
            val completed = absenceAllCalls.filter {
                it.dateKey == todayDateKey && it.status == com.example.data.local.entity.absence.CallState.COMPLETED
            }.map { it.className }.toSet()
            classes.filter { it.name !in completed }
        }
        val draftCallCount = remember(absenceAllCalls, todayDateKey) {
            absenceAllCalls.count {
                it.dateKey == todayDateKey && it.status == com.example.data.local.entity.absence.CallState.IN_PROGRESS
            }
        }
        val missingPhoneCount = remember(activeStudents) {
            activeStudents.count { !it.hasValidParentPhone }
        }
        val missingFaceCount = remember(activeStudents) {
            activeStudents.count { !it.hasEnrolledFace }
        }
        val pendingOrFailedSms = remember(absenceSmsNotifications) {
            absenceSmsNotifications.count {
                it.status == com.example.data.local.entity.absence.SmsStatus.PENDING ||
                    it.status == com.example.data.local.entity.absence.SmsStatus.SCHEDULED ||
                    it.status == com.example.data.local.entity.absence.SmsStatus.FAILED
            }
        }
        val hubAtRiskCount = remember(activeStudents, absenceAllRecords, absenceAllLateRecords) {
            AbsenceAnalytics.findAtRiskStudents(
                students = activeStudents,
                records = absenceAllRecords,
                lateRecords = absenceAllLateRecords
            ).size
        }

        val hubPendingTasks = remember(
            missingCallClasses,
            draftCallCount,
            missingPhoneCount,
            missingFaceCount,
            pendingOrFailedSms,
            hubAtRiskCount,
            isArabicHub
        ) {
            val list = mutableListOf<com.example.ui.screens.HubPendingTask>()
            missingCallClasses.take(5).forEach { cls ->
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "call_${cls.name}",
                        title = if (isArabicHub) "القسم ${cls.name}" else "Classe ${cls.name}",
                        subtitle = if (isArabicHub) "لم يتم تسجيل المناداة اليوم بعد" else "Appel du jour non effectué",
                        badgeText = if (isArabicHub) "مناداة" else "Appel",
                        icon = Icons.Rounded.EventAvailable,
                        iconTint = com.example.ui.screens.absence.AbsColors.PurplePrimary,
                        iconBg = com.example.ui.screens.absence.AbsColors.PurpleSoft,
                        onClick = {
                            pendingAbsenceTab = "ROLL_CALL"
                            pendingRollCallClassName = cls.name
                            activeWorkspace = "ABSENCES"
                        }
                    )
                )
            }
            if (missingCallClasses.size > 5) {
                val extra = missingCallClasses.size - 5
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "calls_more",
                        title = if (isArabicHub) "أقسام أخرى بدون مناداة" else "Autres appels restants",
                        subtitle = if (isArabicHub) "$extra أقسام أخرى لم تسجل بعد" else "$extra autre(s) classe(s) à appeler aujourd'hui",
                        badgeText = "+$extra",
                        icon = Icons.Rounded.EventAvailable,
                        iconTint = com.example.ui.screens.absence.AbsColors.PurpleDeep,
                        iconBg = com.example.ui.screens.absence.AbsColors.PurpleSoft,
                        onClick = {
                            pendingAbsenceTab = "ROLL_CALL"
                            pendingRollCallClassName = null
                            activeWorkspace = "ABSENCES"
                        }
                    )
                )
            }
            if (draftCallCount > 0) {
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "draft_calls",
                        title = if (isArabicHub) "مسودات مناداة غير مؤكدة" else "Appels en cours non validés",
                        subtitle = if (isArabicHub) "$draftCallCount قسم بانتظار التأكيد" else "$draftCallCount appel(s) commencé(s) à valider",
                        badgeText = "$draftCallCount",
                        icon = Icons.Outlined.Schedule,
                        iconTint = com.example.ui.screens.absence.AbsColors.BluePrimary,
                        iconBg = com.example.ui.screens.absence.AbsColors.BlueSoft,
                        onClick = {
                            pendingAbsenceTab = "ROLL_CALL"
                            pendingRollCallClassName = null
                            activeWorkspace = "ABSENCES"
                        }
                    )
                )
            }
            if (missingPhoneCount > 0) {
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "missing_phones",
                        title = if (isArabicHub) "أرقام أولياء مفقودة" else "Numéros de tuteur manquants",
                        subtitle = if (isArabicHub) "$missingPhoneCount تلميذ بدون رقم هاتف صالح" else "$missingPhoneCount élève(s) sans numéro de tuteur valide",
                        badgeText = "$missingPhoneCount",
                        icon = Icons.Rounded.Phone,
                        iconTint = com.example.ui.screens.absence.AbsColors.RedDark,
                        iconBg = com.example.ui.screens.absence.AbsColors.RedSoft,
                        onClick = {
                            pendingAbsenceTab = "STUDENTS"
                            pendingRollCallClassName = null
                            activeWorkspace = "ABSENCES"
                        }
                    )
                )
            }
            if (pendingOrFailedSms > 0) {
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "pending_sms",
                        title = if (isArabicHub) "رسائل SMS معلقة" else "SMS en attente ou échoués",
                        subtitle = if (isArabicHub) "$pendingOrFailedSms رسالة تحتاج للإرسال أو الإعادة" else "$pendingOrFailedSms message(s) à envoyer ou relancer",
                        badgeText = "$pendingOrFailedSms",
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = com.example.ui.screens.absence.AbsColors.PurplePrimary,
                        iconBg = com.example.ui.screens.absence.AbsColors.PurpleSoft,
                        onClick = {
                            pendingAbsenceTab = "SMS"
                            pendingRollCallClassName = null
                            activeWorkspace = "ABSENCES"
                        }
                    )
                )
            }
            if (hubAtRiskCount > 0) {
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "at_risk",
                        title = if (isArabicHub) "غيابات متكررة للمتابعة" else "Élèves à surveiller",
                        subtitle = if (isArabicHub) "$hubAtRiskCount تلميذ يتجاوز عتبة الغياب" else "$hubAtRiskCount élève(s) avec absences/retards répétés",
                        badgeText = "$hubAtRiskCount",
                        icon = Icons.Rounded.Warning,
                        iconTint = com.example.ui.screens.absence.AbsColors.RedDark,
                        iconBg = com.example.ui.screens.absence.AbsColors.RedSoft,
                        onClick = {
                            pendingAbsenceTab = "STATS"
                            pendingRollCallClassName = null
                            activeWorkspace = "ABSENCES"
                        }
                    )
                )
            }
            if (missingFaceCount > 0) {
                list.add(
                    com.example.ui.screens.HubPendingTask(
                        id = "missing_face",
                        title = if (isArabicHub) "بصمة الوجه للمطعم" else "Visages Cantine non enregistrés",
                        subtitle = if (isArabicHub) "$missingFaceCount تلميذ بدون صورة وجه مسجلة" else "$missingFaceCount élève(s) sans enrôlement facial",
                        badgeText = "$missingFaceCount",
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        iconTint = com.example.ui.screens.absence.AbsColors.BlueDark,
                        iconBg = com.example.ui.screens.absence.AbsColors.BlueSoft,
                        onClick = {
                            activeWorkspace = "CANTINE"
                            navigateTo(AppRoute.Students)
                        }
                    )
                )
            }
            list
        }

        SpaceHubScreen(
            schoolName = settings.schoolName.ifBlank { strings.appName },
            studentCount = activeStudentCount,
            classCount = classes.size,
            todayCanteenPresent = todayPresentCount,
            todayAbsencesCount = todaySchoolAbsences,
            pendingCallsCount = missingCallClasses.size,
            atRiskCount = hubAtRiskCount,
            languageCode = if (isArabicHub) "AR" else "FR",
            onToggleLanguage = { nextLang ->
                viewModel.saveSettings(settings.copy(language = nextLang))
            },
            onOpenCanteenSpace = { activeWorkspace = "CANTINE" },
            onOpenAbsencesSpace = {
                pendingAbsenceTab = null
                pendingRollCallClassName = null
                activeWorkspace = "ABSENCES"
            },
            pendingTasks = hubPendingTasks
        )
        return
    }

    if (activeWorkspace == "ABSENCES") {
        AbsenceSpaceHost(
            viewModel = absenceViewModel,
            onSwitchSpace = { activeWorkspace = "HUB" },
            initialTabName = pendingAbsenceTab,
            initialRollCallClassName = pendingRollCallClassName,
            onInitialTargetConsumed = {
                pendingAbsenceTab = null
                pendingRollCallClassName = null
            },
            faceEngine = viewModel.faceEngine,
            metricsTracker = viewModel.metricsTracker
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
                            directorName = settings.directorName,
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
                            currentRoute = currentRoute,
                            viewModel = viewModel,
                            settings = settings,
                            licenseStatus = licenseStatus,
                            onOpenLicenseRenewScanner = { showLicenseRenewScanner = true },
                            castState = castState,
                            activeTvStatistics = activeTvStatistics,
                            classes = classes,
                            students = students,
                            todayAttendance = todayAttendance,
                            checkInState = checkInState,
                            isCameraScanningActive = isCameraScanningActive,
                            weeklyMeals = weeklyMeals,
                            customMealItems = customMealItems,
                            todayMealDayIndex = todayMealDayIndex,
                            todayPresentCount = todayPresentCount,
                            todayAbsentCount = todayAbsentCount,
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
                        directorName = settings.directorName,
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
                Scaffold(
                    containerColor = CanteenSoftColors.BackgroundCream,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AppNavHost(
                            currentRoute = currentRoute,
                            viewModel = viewModel,
                            settings = settings,
                            licenseStatus = licenseStatus,
                            onOpenLicenseRenewScanner = { showLicenseRenewScanner = true },
                            castState = castState,
                            activeTvStatistics = activeTvStatistics,
                            classes = classes,
                            students = students,
                            todayAttendance = todayAttendance,
                            checkInState = checkInState,
                            isCameraScanningActive = isCameraScanningActive,
                            weeklyMeals = weeklyMeals,
                            customMealItems = customMealItems,
                            todayMealDayIndex = todayMealDayIndex,
                            todayPresentCount = todayPresentCount,
                            todayAbsentCount = todayAbsentCount,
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

                        if (!hideSidebarForScreen && !isShortLandscapePhone) {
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

        val activeLicense = licenseStatus as? LicenseStatus.Active
        if (activeLicense != null &&
            activeLicense.isExpiringSoon &&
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
        AimedCodeLicenseRenewDialog(
            onSubmitActivationCode = { code -> viewModel.activateWithCode(code) },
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
}

@Composable
private fun AppNavHost(
    currentRoute: AppRoute,
    viewModel: MainViewModel,
    settings: com.example.data.local.AppSettings,
    licenseStatus: LicenseStatus,
    onOpenLicenseRenewScanner: () -> Unit,
    castState: CastConnectionState,
    activeTvStatistics: TvStatisticsPayload?,
    classes: List<com.example.data.local.entity.SchoolClassEntity>,
    students: List<StudentEntity>,
    todayAttendance: List<com.example.data.local.entity.AttendanceEntity>,
    checkInState: CheckInScreenState,
    isCameraScanningActive: Boolean,
    weeklyMeals: List<MealPlanEntity>,
    customMealItems: List<CustomMealItemEntity>,
    todayMealDayIndex: Int,
    todayPresentCount: Int,
    todayAbsentCount: Int,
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
    val effectiveTabRoute = if (currentRoute == AppRoute.Dashboard) AppRoute.CheckIn else currentRoute
    val cachedRoutes = remember { mutableStateListOf<AppRoute>(AppRoute.CheckIn) }
    LaunchedEffect(effectiveTabRoute) {
        if (effectiveTabRoute != AppRoute.TvDisplay && effectiveTabRoute !in cachedRoutes) {
            cachedRoutes.add(effectiveTabRoute)
        }
    }

    if (effectiveTabRoute != AppRoute.TvDisplay) {
        val routesToCompose = if (effectiveTabRoute !in cachedRoutes) {
            cachedRoutes + effectiveTabRoute
        } else {
            cachedRoutes
        }
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                routesToCompose.forEach { route ->
                    key(route) {
                        val isActive = route == effectiveTabRoute
                        Box(modifier = Modifier.layoutId(route)) {
                            when (route) {
                                AppRoute.CheckIn -> {
                                    val detectedFaceBoxes by viewModel.detectedFaceBoxes.collectAsStateWithLifecycle()
                                    val scannerSnapshot by viewModel.scannerSnapshot.collectAsStateWithLifecycle()
                                    val shortDate by viewModel.currentShortDate.collectAsStateWithLifecycle()
                                    val currentTime by viewModel.currentTime.collectAsStateWithLifecycle()
                                    CheckInScreen(
                                        checkInState = checkInState,
                                        detectedFaceBoxes = detectedFaceBoxes,
                                        scannerSnapshot = scannerSnapshot,
                                        isCameraScanningActive = isCameraScanningActive && isActive,
                                        todayCount = todayPresentCount,
                                        shortDate = shortDate,
                                        currentTime = currentTime,
                                        settings = settings,
                                        castState = castState,
                                        students = students,
                                        faceEngine = viewModel.faceEngine,
                                        metricsTracker = viewModel.metricsTracker,
                                        showInlineCastButton = showInlineCastButton,
                                        isFullscreen = isScanFullscreen && isActive,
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
                                        onIdleBack = onNavigateBack,
                                        onOpenMenu = onOpenCompactMenu
                                    )
                                }

                                AppRoute.Meals -> {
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
                                        isTabActive = isActive,
                                        onOpenMenu = onOpenCompactMenu
                                    )
                                }

                                AppRoute.Students -> {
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

                                AppRoute.Classes -> {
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

                                AppRoute.History -> {
                                    val historySummary by viewModel.historySummary.collectAsStateWithLifecycle()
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

                                AppRoute.Statistics -> {
                                    val statsStrings = LocalHorizonStrings.current
                                    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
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
                                        isTabActive = isActive,
                                        onOpenMenu = onOpenCompactMenu
                                    )
                                }

                                AppRoute.Settings -> {
                                    val voiceAvailability by viewModel.voiceAvailability.collectAsStateWithLifecycle()
                                    val dualDbUploadState by viewModel.dualDbUploadState.collectAsStateWithLifecycle()
                                    val backups by viewModel.backups.collectAsStateWithLifecycle()
                                    val zeroPhotosVerified by viewModel.zeroPhotosVerified.collectAsStateWithLifecycle()
                                    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
                                    val performanceSnapshot by viewModel.performanceSnapshot.collectAsStateWithLifecycle()
                                    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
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

                                else -> Unit
                            }
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val activeMeasurable = measurables.firstOrNull { it.layoutId == effectiveTabRoute }
            val placeable = activeMeasurable?.measure(constraints)
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeable?.placeRelative(0, 0)
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            val latestToday by viewModel.latestTodayAttendance.collectAsStateWithLifecycle()
            val activeTvOverlayEvent by viewModel.activeTvOverlayEvent.collectAsStateWithLifecycle()
            val remoteLiveStreamUrl by viewModel.remoteLiveStreamUrl.collectAsStateWithLifecycle()
            val remoteTvStatus by viewModel.remoteTvStatus.collectAsStateWithLifecycle()
            val tvReceiverListening by viewModel.tvReceiverListening.collectAsStateWithLifecycle()
            val fullDate by viewModel.currentFullDate.collectAsStateWithLifecycle()
            val currentTime by viewModel.currentTime.collectAsStateWithLifecycle()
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
                val remoteStatus = remoteTvStatus
                val remoteMain = remoteStatus?.todayMealMainDish?.takeIf { it.isNotBlank() }
                if (remoteStatus != null && remoteMain != null) {
                    val dayIdx = remoteStatus.todayMealDayIndex ?: todayMealDayIndex
                    MealPlanEntity(
                        dayIndex = dayIdx,
                        mainDish = remoteMain,
                        sideDish = remoteStatus.todayMealSideDish,
                        dessert = remoteStatus.todayMealDessert,
                        dishStyleKey = remoteStatus.todayMealStyleKey.ifBlank {
                            MealPlanEntity.inferStyleKeyFromDish(remoteMain, dayIdx)
                        },
                        mainPhotoUri = remoteStatus.todayMealMainPhotoUri,
                        sidePhotoUri = remoteStatus.todayMealSidePhotoUri,
                        dessertPhotoUri = remoteStatus.todayMealDessertPhotoUri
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
