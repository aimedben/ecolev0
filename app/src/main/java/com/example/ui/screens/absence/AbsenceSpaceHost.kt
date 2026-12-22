package com.example.ui.screens.absence

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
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
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.absence.AbsenceAnalytics
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.SmsStatus
import com.example.metrics.PerformanceMetricsTracker
import com.example.ui.viewmodel.AbsenceViewModel
import com.example.vision.FaceRecognitionEngine
import kotlinx.coroutines.launch

enum class AbsenceTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Tableau", Icons.Rounded.BarChart, "abs_nav_dashboard"),
    ROLL_CALL("Appel", Icons.Rounded.EventAvailable, "abs_nav_rollcall"),
    LATE("Retards", Icons.Outlined.Schedule, "abs_nav_late"),
    STUDENTS("Élèves", Icons.Rounded.Groups, "abs_nav_students"),
    STATS("Stats", Icons.Rounded.BarChart, "abs_nav_stats"),
    SMS("SMS", Icons.Rounded.NotificationsActive, "abs_nav_sms"),
    SCHEDULE("Horaires", Icons.Outlined.Schedule, "abs_nav_schedule"),
    SETTINGS("Paramètres", Icons.Rounded.Settings, "abs_nav_settings")
}

@Composable
fun AbsenceSpaceHost(
    viewModel: AbsenceViewModel,
    onSwitchSpace: () -> Unit,
    initialTabName: String? = null,
    initialRollCallClassName: String? = null,
    onInitialTargetConsumed: () -> Unit = {},
    faceEngine: FaceRecognitionEngine? = null,
    metricsTracker: PerformanceMetricsTracker = remember { PerformanceMetricsTracker() }
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val levels by viewModel.levels.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val schoolYears by viewModel.schoolYears.collectAsStateWithLifecycle()
    val allCalls by viewModel.allCalls.collectAsStateWithLifecycle()
    val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
    val allLateRecords by viewModel.allLateRecords.collectAsStateWithLifecycle()
    val allJustifications by viewModel.allJustifications.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val smsNotifications by viewModel.smsNotifications.collectAsStateWithLifecycle()
    val absStrings = remember(settings.language) {
        absenceStringsForLanguage(settings.language)
    }
    val absExtraStrings = remember(settings.language) {
        absenceExtraStringsForLanguage(settings.language)
    }
    val users by viewModel.users.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedSessionId by viewModel.selectedSessionId.collectAsStateWithLifecycle()
    val periodFilter by viewModel.periodFilter.collectAsStateWithLifecycle()
    val levelFilter by viewModel.levelFilter.collectAsStateWithLifecycle()
    val classFilter by viewModel.classFilter.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isSendingSms by viewModel.isSendingSms.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var activeTabName by rememberSaveable { mutableStateOf(AbsenceTab.DASHBOARD.name) }
    val activeTab = remember(activeTabName) { AbsenceTab.valueOf(activeTabName) }
    var activeRollCallClassName by rememberSaveable { mutableStateOf<String?>(null) }
    var activeStudentId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showQuickScanDialog by rememberSaveable { mutableStateOf(false) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsvToUri(uri) }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) viewModel.exportPdfToUri(uri) }

    LaunchedEffect(initialTabName, initialRollCallClassName) {
        if (initialTabName != null || initialRollCallClassName != null) {
            activeStudentId = null
            if (initialTabName != null && runCatching { AbsenceTab.valueOf(initialTabName) }.isSuccess) {
                activeTabName = initialTabName
            }
            if (initialRollCallClassName != null) {
                activeTabName = AbsenceTab.ROLL_CALL.name
                activeRollCallClassName = initialRollCallClassName
            }
            onInitialTargetConsumed()
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = true) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            activeStudentId != null -> activeStudentId = null
            activeRollCallClassName != null -> activeRollCallClassName = null
            activeTab != AbsenceTab.DASHBOARD -> activeTabName = AbsenceTab.DASHBOARD.name
            else -> onSwitchSpace()
        }
    }

    val activeSession = remember(sessions, selectedSessionId) {
        sessions.firstOrNull { it.id == selectedSessionId } ?: sessions.firstOrNull { it.isEnabled }
    }
    val dateRange = remember(selectedDateKey, periodFilter) { viewModel.activeDateRange() }
    val kpis = remember(classes, students, allRecords, allCalls, allLateRecords, dateRange, levelFilter, classFilter) {
        viewModel.computeKpisForCurrentScope(classes, students, allRecords, allCalls, allLateRecords, dateRange, levelFilter, classFilter)
    }
    val trendPoints = remember(selectedDateKey, classes, allRecords, allLateRecords, levelFilter, classFilter, absStrings.languageCode) {
        viewModel.compute7DayTrend(selectedDateKey, classes, allRecords, allLateRecords, levelFilter, classFilter, absStrings.locale)
    }
    val classCards = remember(classes, students, allCalls, allRecords, selectedDateKey, activeSession, currentUser) {
        viewModel.buildClassCardsForSession(classes, students, allCalls, allRecords, selectedDateKey, activeSession, currentUser)
    }
    val levelSummaries = remember(levels, classCards) {
        viewModel.buildLevelSummaries(levels, classCards)
    }
    val atRiskStudents = remember(students, allRecords, allLateRecords, absStrings.isArabic) {
        viewModel.computeAtRiskStudents(students, allRecords, allLateRecords, absStrings.isArabic)
    }
    val pendingSmsCount = remember(smsNotifications) {
        smsNotifications.count { it.status == SmsStatus.PENDING || it.status == SmsStatus.SCHEDULED }
    }

    val contentBody: @Composable (Modifier) -> Unit = { bodyMod ->
        Box(modifier = bodyMod.background(AbsColors.LavenderBg)) {
            val activeStu = activeStudentId?.let { id -> students.firstOrNull { it.id == id } }
            val activeCls = activeRollCallClassName?.let { name -> classes.firstOrNull { it.name == name } }

            when {
                activeStu != null -> {
                    StudentDetailAgendaScreen(
                        student = activeStu,
                        schoolClass = classes.firstOrNull { it.name == activeStu.className },
                        sessions = sessions,
                        allRecords = allRecords,
                        allLateRecords = allLateRecords,
                        allJustifications = allJustifications,
                        onBack = { activeStudentId = null },
                        onUpdateParentContact = { phone, name -> viewModel.updateParentContact(activeStu.id, phone, name) },
                        onJustifyRecord = { rec, reason, docRef -> viewModel.justifyRecord(rec, reason, docRef) }
                    )
                }
                activeCls != null && activeSession != null -> {
                    val classStudents = remember(students, activeCls.name) {
                        students.filter { it.className == activeCls.name && it.isActive }.sortedBy { it.displayFullName }
                    }
                    val existingCall = remember(allCalls, activeCls.name, selectedDateKey, activeSession.id) {
                        allCalls.firstOrNull { it.className == activeCls.name && it.dateKey == selectedDateKey && it.sessionId == activeSession.id }
                    }
                    val existingRecords = remember(allRecords, activeCls.name, selectedDateKey, activeSession.id) {
                        allRecords.filter { it.className == activeCls.name && it.dateKey == selectedDateKey && it.sessionId == activeSession.id }
                    }
                    RollCallSessionScreen(
                        schoolClass = activeCls,
                        dateKey = selectedDateKey,
                        session = activeSession,
                        students = classStudents,
                        allStudents = students.filter { it.isActive },
                        settings = settings,
                        faceEngine = faceEngine,
                        metricsTracker = metricsTracker,
                        existingCall = existingCall,
                        existingRecords = existingRecords,
                        onBack = { activeRollCallClassName = null },
                        onOpenStudentDetail = { stu -> activeStudentId = stu.id },
                        onSaveCall = { statusMap, obsMap, validateNow, notes ->
                            viewModel.saveRollCall(
                                schoolClass = activeCls,
                                dateKey = selectedDateKey,
                                session = activeSession,
                                statusByStudentId = statusMap,
                                observationByStudentId = obsMap,
                                studentsInClass = classStudents,
                                validateNow = validateNow,
                                notes = notes,
                                onSaved = { if (validateNow) activeRollCallClassName = null }
                            )
                        }
                    )
                }
                activeTab == AbsenceTab.DASHBOARD -> {
                    AbsenceDashboardScreen(
                        selectedDateKey = selectedDateKey,
                        periodFilter = periodFilter,
                        dateRange = dateRange,
                        levels = levels,
                        classes = classes,
                        levelFilter = levelFilter,
                        classFilter = classFilter,
                        kpis = kpis,
                        trendPoints = trendPoints,
                        levelSummaries = levelSummaries,
                        classCards = classCards,
                        atRiskStudents = atRiskStudents,
                        onChangePeriod = { viewModel.setPeriodFilter(it) },
                        onChangeLevelFilter = { viewModel.setLevelFilter(it) },
                        onChangeClassFilter = { viewModel.setClassFilter(it) },
                        onPreviousDay = { viewModel.setSelectedDate(AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, -1)) },
                        onNextDay = { viewModel.setSelectedDate(AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, 1)) },
                        onToday = { viewModel.setSelectedDate(AbsenceAnalytics.currentDateKey()) },
                        onQuickOpenRollCall = { activeTabName = AbsenceTab.ROLL_CALL.name },
                        onQuickOpenLate = { activeTabName = AbsenceTab.LATE.name },
                        onQuickOpenSms = { activeTabName = AbsenceTab.SMS.name },
                        onQuickOpenStats = { activeTabName = AbsenceTab.STATS.name },
                        onQuickOpenSettings = { activeTabName = AbsenceTab.SETTINGS.name },
                        onOpenStudent = { stuId -> activeStudentId = stuId }
                    )
                }
                activeTab == AbsenceTab.ROLL_CALL -> {
                    RollCallClassesScreen(
                        selectedDateKey = selectedDateKey,
                        sessions = sessions,
                        selectedSessionId = activeSession?.id,
                        levelSummaries = levelSummaries,
                        classCards = classCards,
                        onPreviousDay = { viewModel.setSelectedDate(AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, -1)) },
                        onNextDay = { viewModel.setSelectedDate(AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, 1)) },
                        onToday = { viewModel.setSelectedDate(AbsenceAnalytics.currentDateKey()) },
                        onSelectSession = { viewModel.setSelectedSessionId(it) },
                        onOpenClassRollCall = { cls -> activeRollCallClassName = cls.name },
                        onOpenQuickScan = if (activeSession != null && students.isNotEmpty()) {
                            { showQuickScanDialog = true }
                        } else null
                    )
                }
                activeTab == AbsenceTab.LATE -> {
                    LateTrackingScreen(
                        selectedDateKey = selectedDateKey,
                        sessions = sessions,
                        selectedSessionId = activeSession?.id,
                        classes = classes,
                        students = students.filter { it.isActive },
                        allRecords = allRecords,
                        allLateRecords = allLateRecords,
                        toleranceMinutes = settings.lateToleranceMinutes,
                        onDateChange = { viewModel.setSelectedDate(it) },
                        onSessionChange = { viewModel.setSelectedSessionId(it) },
                        onRecordLate = { stu, ses, arrivalMin, obs -> viewModel.recordLateArrival(stu, ses, selectedDateKey, arrivalMin, obs) },
                        onOpenStudent = { stuId -> activeStudentId = stuId }
                    )
                }
                activeTab == AbsenceTab.STUDENTS -> {
                    AbsenceStudentsDirectory(students = students.filter { it.isActive }, onOpenStudent = { activeStudentId = it.id })
                }
                activeTab == AbsenceTab.STATS -> {
                    AbsenceStatsScreen(
                        currentUser = currentUser,
                        classes = classes,
                        students = students.filter { it.isActive },
                        allRecords = allRecords,
                        allLateRecords = allLateRecords,
                        levelSummaries = levelSummaries,
                        classCards = classCards,
                        atRiskStudents = atRiskStudents,
                        onExportCsv = { csvExportLauncher.launch("absences_horizon.csv") },
                        onExportPdf = { pdfExportLauncher.launch("rapport_absences_horizon.pdf") },
                        onOpenStudent = { activeStudentId = it }
                    )
                }
                activeTab == AbsenceTab.SMS -> {
                    SmsNotificationsScreen(
                        currentUser = currentUser,
                        settings = settings,
                        selectedDateKey = selectedDateKey,
                        smsNotifications = smsNotifications,
                        templates = templates,
                        isSending = isSendingSms,
                        onUpdateSettings = viewModel::updateSettings,
                        onPrepareGroupedSms = viewModel::prepareGroupedDailySms,
                        onSendBatch = viewModel::sendSmsBatch,
                        onRetrySms = viewModel::retrySms,
                        onCancelSms = viewModel::cancelSms,
                        onSaveTemplate = viewModel::saveTemplate,
                        students = students,
                        classes = classes,
                        onSendCustomSms = { selected, body, eventLabel, sendNow, isArMsg ->
                            viewModel.sendCustomSmsBatch(
                                selectedStudents = selected,
                                messageTemplate = body,
                                eventLabel = eventLabel,
                                sendImmediately = sendNow,
                                dateKey = selectedDateKey,
                                isArabicMessage = isArMsg
                            )
                        }
                    )
                }
                activeTab == AbsenceTab.SCHEDULE -> {
                    AbsenceScheduleScreen(
                        sessions = sessions,
                        onSaveSession = viewModel::saveSession,
                        onDeleteSession = viewModel::deleteSession,
                        onResetDefaultSchedule = viewModel::resetSessionsToDefault
                    )
                }
                activeTab == AbsenceTab.SETTINGS -> {
                    AbsenceSettingsScreen(
                        settings = settings,
                        schoolYears = schoolYears,
                        levels = levels,
                        classes = classes,
                        sessions = sessions,
                        users = users,
                        currentUser = currentUser,
                        auditLogs = auditLogs,
                        onUpdateSettings = viewModel::updateSettings,
                        onSaveSchoolYear = viewModel::saveSchoolYear,
                        onSaveLevel = viewModel::saveLevel,
                        onDeleteLevel = viewModel::deleteLevel,
                        onSaveSession = viewModel::saveSession,
                        onDeleteSession = viewModel::deleteSession,
                        onSaveUser = viewModel::saveUser,
                        onDeleteUser = viewModel::deleteUser,
                        onSwitchUser = { u -> viewModel.updateSettings { it.copy(activeAbsenceUserId = u.id) } },
                        onExportCsv = { csvExportLauncher.launch("absences_horizon.csv") },
                        onExportPdf = { pdfExportLauncher.launch("rapport_absences_horizon.pdf") }
                    )
                }
            }
        }
    }

    androidx.compose.material3.MaterialTheme(
        colorScheme = AbsPurpleLightColorScheme
    ) {
        CompositionLocalProvider(
            LocalAbsenceStrings provides absStrings,
            LocalAbsenceExtraStrings provides absExtraStrings,
            LocalLayoutDirection provides absStrings.layoutDirection
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp

            if (isWide) {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        AbsencePurpleSidebar(
                            schoolName = settings.schoolName.ifBlank { absStrings.appTitle },
                            userName = currentUser.displayName,
                            userRole = currentUser.role,
                            activeTab = activeTab,
                            isArabic = absStrings.isArabic,
                            onToggleLanguage = { next -> viewModel.updateSettings { it.copy(language = next) } },
                            onSelectTab = {
                                activeStudentId = null
                                activeRollCallClassName = null
                                activeTabName = it.name
                            },
                            onSwitchSpace = onSwitchSpace
                        )
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            if (activeStudentId == null && activeRollCallClassName == null) {
                                AbsTopBar(
                                    title = tabTopBarTitle(activeTab, absStrings),
                                    onBack = { if (activeTab != AbsenceTab.DASHBOARD) activeTabName = AbsenceTab.DASHBOARD.name else onSwitchSpace() },
                                    rightIcon = Icons.Rounded.Notifications,
                                    rightContentDescription = absExtraStrings.scheduleNotificationsDesc,
                                    rightTestTag = "abs_topbar_notifications_btn",
                                    rightBadgeCount = pendingSmsCount,
                                    onRightClick = {
                                        activeStudentId = null
                                        activeRollCallClassName = null
                                        activeTabName = AbsenceTab.SMS.name
                                    }
                                )
                            }
                            contentBody(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }
        } else {
            val bottomTabs = remember {
                listOf(AbsenceTab.DASHBOARD, AbsenceTab.ROLL_CALL, AbsenceTab.LATE, AbsenceTab.STUDENTS, AbsenceTab.SMS)
            }
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    AbsencePurpleSidebar(
                        schoolName = settings.schoolName.ifBlank { absStrings.appTitle },
                        userName = currentUser.displayName,
                        userRole = currentUser.role,
                        activeTab = activeTab,
                        isArabic = absStrings.isArabic,
                        onToggleLanguage = { next -> viewModel.updateSettings { it.copy(language = next) } },
                        onSelectTab = {
                            scope.launch { drawerState.close() }
                            activeStudentId = null
                            activeRollCallClassName = null
                            activeTabName = it.name
                        },
                        onSwitchSpace = {
                            scope.launch { drawerState.close() }
                            onSwitchSpace()
                        }
                    )
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        if (activeStudentId == null && activeRollCallClassName == null) {
                            AbsTopBar(
                                title = tabTopBarTitle(activeTab, absStrings),
                                onBack = {
                                    if (activeTab != AbsenceTab.DASHBOARD) activeTabName = AbsenceTab.DASHBOARD.name
                                    else onSwitchSpace()
                                },
                                rightIcon = Icons.Rounded.Notifications,
                                rightContentDescription = absExtraStrings.scheduleNotificationsDesc,
                                rightTestTag = "abs_topbar_notifications_btn",
                                rightBadgeCount = pendingSmsCount,
                                onRightClick = {
                                    activeStudentId = null
                                    activeRollCallClassName = null
                                    activeTabName = AbsenceTab.SMS.name
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (activeStudentId == null && activeRollCallClassName == null && activeTab != AbsenceTab.SETTINGS) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                    color = AbsColors.CardWhite,
                                    shadowElevation = 12.dp,
                                    border = BorderStroke(1.dp, AbsColors.LavenderBorder)
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        // Subtle sweeping purple ribbon at the very bottom edge matching mockup
                                        androidx.compose.foundation.Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(16.dp)
                                                .align(Alignment.BottomCenter)
                                        ) {
                                            val w = size.width
                                            val h = size.height
                                            val wave = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(0f, h * 0.25f)
                                                cubicTo(w * 0.28f, h * 0.95f, w * 0.68f, -h * 0.2f, w, h * 0.45f)
                                                lineTo(w, h)
                                                lineTo(0f, h)
                                                close()
                                            }
                                            drawPath(
                                                path = wave,
                                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                    listOf(AbsColors.PurpleLight.copy(alpha = 0.55f), AbsColors.PurplePrimary.copy(alpha = 0.72f))
                                                )
                                            )
                                        }
                                        NavigationBar(
                                            containerColor = Color.Transparent,
                                            tonalElevation = 0.dp,
                                            modifier = Modifier.navigationBarsPadding()
                                        ) {
                                            bottomTabs.forEach { tab ->
                                                val isSelected = activeTab == tab
                                                NavigationBarItem(
                                                    selected = isSelected,
                                                    onClick = { activeTabName = tab.name },
                                                    icon = {
                                                        Icon(
                                                            tab.icon,
                                                            contentDescription = localizedTabShortLabel(tab, absStrings)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            localizedTabShortLabel(tab, absStrings),
                                                            fontSize = 10.5.sp,
                                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = AbsColors.PurplePrimary,
                                                        selectedTextColor = AbsColors.PurplePrimary,
                                                        unselectedIconColor = AbsColors.TextPrimary.copy(alpha = 0.78f),
                                                        unselectedTextColor = AbsColors.TextSecondary,
                                                        indicatorColor = AbsColors.PurpleSoft
                                                    ),
                                                    modifier = Modifier.testTag(tab.testTag)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    contentBody(Modifier.fillMaxSize().padding(innerPadding))
                }
            }
        }
    }
    }
            if (showQuickScanDialog && activeSession != null) {
                AbsenceQuickScanDialog(
                    dateKey = selectedDateKey,
                    session = activeSession,
                    students = students.filter { it.isActive },
                    settings = settings,
                    faceEngine = faceEngine,
                    metricsTracker = metricsTracker,
                    onMarkStudent = { stu, targetStatus, methodLabel ->
                        viewModel.recordQuickScanAttendance(
                            student = stu,
                            session = activeSession,
                            dateKey = selectedDateKey,
                            targetStatus = targetStatus,
                            methodLabel = methodLabel
                        )
                    },
                    onDismiss = { showQuickScanDialog = false }
                )
            }
    }
}

private fun localizedTabShortLabel(tab: AbsenceTab, s: AbsenceStrings): String = when (tab) {
    AbsenceTab.DASHBOARD -> if (s.isArabic) "الرئيسية" else "Tableau"
    AbsenceTab.ROLL_CALL -> if (s.isArabic) "المناداة" else "Appel"
    AbsenceTab.LATE -> if (s.isArabic) "التأخر" else "Retards"
    AbsenceTab.STUDENTS -> if (s.isArabic) "التلاميذ" else "Élèves"
    AbsenceTab.STATS -> if (s.isArabic) "إحصاء" else "Stats"
    AbsenceTab.SMS -> "SMS"
    AbsenceTab.SCHEDULE -> if (s.isArabic) "التوقيت" else "Horaires"
    AbsenceTab.SETTINGS -> if (s.isArabic) "إعدادات" else "Paramètres"
}

private fun tabTopBarTitle(tab: AbsenceTab, s: AbsenceStrings): String = when (tab) {
    AbsenceTab.DASHBOARD -> s.tabDashboard
    AbsenceTab.ROLL_CALL -> s.tabRollCall
    AbsenceTab.LATE -> s.tabLate
    AbsenceTab.STUDENTS -> s.tabStudents
    AbsenceTab.STATS -> s.tabStats
    AbsenceTab.SMS -> s.tabSms
    AbsenceTab.SCHEDULE -> if (s.isArabic) "التوقيت والحصص" else "Horaires"
    AbsenceTab.SETTINGS -> s.tabSettings
}

@Composable
private fun AbsencePurpleSidebar(
    schoolName: String,
    userName: String,
    userRole: String,
    activeTab: AbsenceTab,
    isArabic: Boolean,
    onToggleLanguage: (String) -> Unit,
    onSelectTab: (AbsenceTab) -> Unit,
    onSwitchSpace: () -> Unit
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    Box(
        modifier = Modifier
            .width(258.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(AbsColors.PurpleDeep, AbsColors.PurpleDark, AbsColors.PurplePrimary)
                )
            )
    ) {
        // Subtle translucent royal-violet wave accents
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val topWave = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.16f)
                cubicTo(w * 0.65f, h * 0.24f, w * 0.35f, h * 0.10f, 0f, h * 0.20f)
                close()
            }
            drawPath(path = topWave, color = Color.White.copy(alpha = 0.08f))
            val bottomWave = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h * 0.88f)
                cubicTo(w * 0.35f, h * 0.82f, w * 0.65f, h * 0.96f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = bottomWave, color = Color.White.copy(alpha = 0.07f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Header card with circular school emblem & user avatar pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.tabDashboard.uppercase(),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            schoolName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // User role pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userName.take(1).uppercase(),
                                color = AbsColors.PurpleDeep,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                userName,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                x.localizedRole(userRole),
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // All 7 navigation sections in exact original order
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AbsenceTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val label = localizedTabShortLabel(tab, s)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) Color.White else Color.Transparent,
                            shadowElevation = if (selected) 5.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectTab(tab) }
                                .testTag(tab.testTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) AbsColors.PurpleSoft else Color.White.copy(alpha = 0.14f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = label,
                                        tint = if (selected) AbsColors.PurplePrimary else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    label,
                                    color = if (selected) AbsColors.PurpleDeep else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(AbsColors.PurplePrimary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // FR / AR segmented toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("FR" to "FR", "AR" to "عربي").forEach { (code, lbl) ->
                            val active = (code == "AR") == isArabic
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) Color.White else Color.Transparent,
                                shadowElevation = if (active) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleLanguage(code) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lbl,
                                        color = if (active) AbsColors.PurpleDeep else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Switch space button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSwitchSpace() }
                        .testTag("absence_switch_space_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = s.switchSpace, tint = Color.White, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.switchSpace, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AbsenceStudentsDirectory(
    students: List<StudentEntity>,
    onOpenStudent: (StudentEntity) -> Unit
) {
    val x = LocalAbsenceExtraStrings.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(students, query) {
        if (query.isBlank()) students
        else students.filter {
            it.displayFullName.contains(query, ignoreCase = true) ||
                it.className.contains(query, ignoreCase = true) ||
                it.referenceId.contains(query, ignoreCase = true)
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(AbsColors.LavenderBg)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(x.searchDirectoryPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AbsColors.PurplePrimary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        )
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { stu ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AbsColors.CardWhite,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenStudent(stu) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(AbsColors.PurpleTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stu.displayFullName.take(2).uppercase(), fontWeight = FontWeight.ExtraBold, color = AbsColors.PurplePrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stu.displayFullName, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
                            Text(
                                text = "${stu.className} • ${if (stu.hasValidParentPhone) stu.normalizedParentPhone else x.missingPhoneShort}",
                                fontSize = 11.sp,
                                color = AbsColors.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (stu.hasValidParentPhone) Icons.Rounded.Phone else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (stu.hasValidParentPhone) AbsColors.GreenSolid else AbsColors.OrangeDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
