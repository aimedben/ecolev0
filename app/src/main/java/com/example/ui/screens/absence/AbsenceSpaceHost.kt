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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.absence.AbsenceAnalytics
import com.example.data.local.entity.StudentEntity
import com.example.ui.viewmodel.AbsenceViewModel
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
    SETTINGS("Paramètres", Icons.Rounded.Settings, "abs_nav_settings")
}

@Composable
fun AbsenceSpaceHost(
    viewModel: AbsenceViewModel,
    onSwitchSpace: () -> Unit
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
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val smsNotifications by viewModel.smsNotifications.collectAsStateWithLifecycle()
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

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsvToUri(uri) }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) viewModel.exportPdfToUri(uri) }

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
    val trendPoints = remember(selectedDateKey, classes, allRecords, allLateRecords, levelFilter, classFilter) {
        viewModel.compute7DayTrend(selectedDateKey, classes, allRecords, allLateRecords, levelFilter, classFilter)
    }
    val classCards = remember(classes, students, allCalls, allRecords, selectedDateKey, activeSession, currentUser) {
        viewModel.buildClassCardsForSession(classes, students, allCalls, allRecords, selectedDateKey, activeSession, currentUser)
    }
    val levelSummaries = remember(levels, classCards) {
        viewModel.buildLevelSummaries(levels, classCards)
    }
    val atRiskStudents = remember(students, allRecords, allLateRecords) {
        viewModel.computeAtRiskStudents(students, allRecords, allLateRecords)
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
                        onQuickOpenSettings = { activeTabName = AbsenceTab.SETTINGS.name }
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
                        onOpenClassRollCall = { cls -> activeRollCallClassName = cls.name }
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
                        onSaveTemplate = viewModel::saveTemplate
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    AbsencePurpleSidebar(
                        schoolName = settings.schoolName.ifBlank { "École Horizon" },
                        userName = currentUser.displayName,
                        userRole = currentUser.role,
                        activeTab = activeTab,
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
                                title = tabTopBarTitle(activeTab),
                                onBack = { if (activeTab != AbsenceTab.DASHBOARD) activeTabName = AbsenceTab.DASHBOARD.name else onSwitchSpace() },
                                rightIcon = tabRightIcon(activeTab),
                                onRightClick = {
                                    activeTabName = when (activeTab) {
                                        AbsenceTab.DASHBOARD -> AbsenceTab.STATS.name
                                        AbsenceTab.SMS -> AbsenceTab.SETTINGS.name
                                        else -> AbsenceTab.DASHBOARD.name
                                    }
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
                        schoolName = settings.schoolName.ifBlank { "École Horizon" },
                        userName = currentUser.displayName,
                        userRole = currentUser.role,
                        activeTab = activeTab,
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
                                title = tabTopBarTitle(activeTab),
                                onBack = {
                                    if (activeTab != AbsenceTab.DASHBOARD) activeTabName = AbsenceTab.DASHBOARD.name
                                    else onSwitchSpace()
                                },
                                rightIcon = tabRightIcon(activeTab),
                                rightTestTag = "switch_space_topbar_btn",
                                onRightClick = {
                                    when (activeTab) {
                                        AbsenceTab.DASHBOARD -> activeTabName = AbsenceTab.STATS.name
                                        AbsenceTab.ROLL_CALL -> activeTabName = AbsenceTab.DASHBOARD.name
                                        else -> onSwitchSpace()
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (activeStudentId == null && activeRollCallClassName == null && activeTab != AbsenceTab.SETTINGS) {
                            Surface(
                                color = AbsColors.CardWhite,
                                shadowElevation = 10.dp,
                                border = BorderStroke(1.dp, AbsColors.LavenderBorder)
                            ) {
                                NavigationBar(
                                    containerColor = AbsColors.CardWhite,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.navigationBarsPadding()
                                ) {
                                    bottomTabs.forEach { tab ->
                                        NavigationBarItem(
                                            selected = activeTab == tab,
                                            onClick = { activeTabName = tab.name },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = AbsColors.PurplePrimary,
                                                selectedTextColor = AbsColors.PurplePrimary,
                                                unselectedIconColor = AbsColors.TextSecondary,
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
                ) { innerPadding ->
                    contentBody(Modifier.fillMaxSize().padding(innerPadding))
                }
            }
        }
    }
}

private fun tabTopBarTitle(tab: AbsenceTab): String = when (tab) {
    AbsenceTab.DASHBOARD -> "Espace Absences"
    AbsenceTab.ROLL_CALL -> "Faire l'appel"
    AbsenceTab.LATE -> "Retards"
    AbsenceTab.STUDENTS -> "Élèves"
    AbsenceTab.STATS -> "Statistiques"
    AbsenceTab.SMS -> "Notifications SMS"
    AbsenceTab.SETTINGS -> "Paramètres"
}

private fun tabRightIcon(tab: AbsenceTab): ImageVector = when (tab) {
    AbsenceTab.DASHBOARD -> Icons.Rounded.BarChart
    AbsenceTab.ROLL_CALL -> Icons.Rounded.Home
    AbsenceTab.SMS -> Icons.Rounded.Send
    AbsenceTab.SETTINGS -> Icons.Rounded.Settings
    else -> Icons.Rounded.SwapHoriz
}

@Composable
private fun AbsencePurpleSidebar(
    schoolName: String,
    userName: String,
    userRole: String,
    activeTab: AbsenceTab,
    onSelectTab: (AbsenceTab) -> Unit,
    onSwitchSpace: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(238.dp)
            .fillMaxHeight()
            .background(Brush.verticalGradient(listOf(AbsColors.PurpleDeep, AbsColors.PurplePrimary)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("ESPACE ABSENCES", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(schoolName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text("$userName ($userRole)", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AbsenceTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag(tab.testTag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(tab.label, color = Color.White, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSwitchSpace() }
                .testTag("absence_switch_space_btn")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Changer d'espace", tint = Color.White)
                Spacer(Modifier.width(10.dp))
                Text("Changer d'espace", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AbsenceStudentsDirectory(
    students: List<StudentEntity>,
    onOpenStudent: (StudentEntity) -> Unit
) {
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
            placeholder = { Text("Rechercher un élève, classe ou matricule...") },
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
                                text = "${stu.className} • ${if (stu.hasValidParentPhone) stu.normalizedParentPhone else "Tél. parent manquant"}",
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
