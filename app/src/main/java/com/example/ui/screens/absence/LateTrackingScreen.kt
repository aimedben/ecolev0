package com.example.ui.screens.absence

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.absence.AbsenceAnalytics
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.LateRecordEntity
import com.example.data.local.entity.absence.SessionEntity
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LateTrackingScreen(
    selectedDateKey: String,
    sessions: List<SessionEntity>,
    selectedSessionId: Int?,
    classes: List<SchoolClassEntity>,
    students: List<StudentEntity>,
    allRecords: List<AbsenceRecordEntity>,
    allLateRecords: List<LateRecordEntity>,
    toleranceMinutes: Int,
    onDateChange: (String) -> Unit,
    onSessionChange: (Int) -> Unit,
    onRecordLate: (student: StudentEntity, session: SessionEntity, arrivalMinutes: Int, observation: String) -> Unit,
    onOpenStudent: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    var showAddDialog by remember { mutableStateOf(false) }
    var preselectedStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var preselectedSession by remember { mutableStateOf<SessionEntity?>(null) }
    var classFilter by remember { mutableStateOf<String?>(null) }

    val enabledSessions = remember(sessions) { sessions.filter { it.isEnabled }.sortedBy { it.displayOrder } }
    val activeSession = remember(enabledSessions, selectedSessionId) {
        enabledSessions.firstOrNull { it.id == selectedSessionId } ?: enabledSessions.firstOrNull()
    }
    val studentsById = remember(students) { students.associateBy { it.id } }

    val todayLates = remember(allLateRecords, selectedDateKey, classFilter) {
        allLateRecords.filter {
            it.dateKey == selectedDateKey && (classFilter == null || it.className == classFilter)
        }.sortedByDescending { it.recordedAtMillis }
    }
    val weekStart = remember(selectedDateKey) { AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, -6) }
    val monthStart = remember(selectedDateKey) { "${selectedDateKey.take(7)}-01" }
    val weekCount = remember(allLateRecords, weekStart, selectedDateKey) {
        allLateRecords.count { it.dateKey in weekStart..selectedDateKey }
    }
    val monthCount = remember(allLateRecords, monthStart, selectedDateKey) {
        allLateRecords.count { it.dateKey in monthStart..selectedDateKey }
    }

    val absentsTodayForConversion = remember(allRecords, selectedDateKey, activeSession, classFilter) {
        allRecords.filter { rec ->
            rec.dateKey == selectedDateKey &&
                rec.status == AbsenceStatus.ABSENT &&
                (activeSession == null || rec.sessionId == activeSession.id) &&
                (classFilter == null || rec.className == classFilter)
        }.sortedBy { "${it.className}|${it.studentName}" }
    }

    val repeatLateStudents = remember(allLateRecords, studentsById, monthStart, selectedDateKey) {
        allLateRecords
            .filter { it.dateKey in monthStart..selectedDateKey }
            .groupBy { it.studentId }
            .mapNotNull { (stuId, list) ->
                if (list.size >= 2) {
                    val stu = studentsById[stuId]
                    Triple(stuId, stu?.displayFullName ?: list.first().studentName, list)
                } else null
            }
            .sortedByDescending { it.third.size }
    }

    val purpleChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AbsColors.PurplePrimary,
        selectedLabelColor = Color.White,
        selectedLeadingIconColor = Color.White,
        containerColor = AbsColors.CardWhite,
        labelColor = AbsColors.TextPrimary
    )
    val purpleChipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = AbsColors.LavenderBorder,
        selectedBorderColor = AbsColors.PurplePrimary
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(AbsColors.LavenderBg),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    preselectedStudent = null
                    preselectedSession = activeSession
                    showAddDialog = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = AbsColors.PurplePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_late_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = x.lateAddDesc)
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
        AbsPurpleWaveBackdrop(modifier = Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DateStepperCard(
                    dateKey = selectedDateKey,
                    onPreviousDay = { onDateChange(AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, -1)) },
                    onNextDay = { onDateChange(AbsenceAnalytics.dateKeyOffsetDays(selectedDateKey, 1)) },
                    onToday = { onDateChange(AbsenceAnalytics.currentDateKey()) }
                )
            }

            if (enabledSessions.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        enabledSessions.forEach { session ->
                            val isSelected = activeSession?.id == session.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSessionChange(session.id) },
                                label = {
                                    Text(
                                        "${session.code} • ${session.startTimeFormatted}",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = purpleChipColors,
                                border = if (isSelected) null else purpleChipBorder,
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            // KPI Summary row matching the vibrant gradient tiles of the reference dashboard
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LateStatCard(
                        label = x.lateStatToday,
                        value = "${todayLates.size}",
                        icon = Icons.Outlined.Schedule,
                        gradient = AbsColors.OrangeTileGradient,
                        iconTint = AbsColors.OrangeDark,
                        modifier = Modifier.weight(1f)
                    )
                    LateStatCard(
                        label = x.lateStatWeek,
                        value = "$weekCount",
                        icon = Icons.Rounded.CalendarToday,
                        gradient = AbsColors.PurpleTileGradient,
                        iconTint = AbsColors.PurplePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    LateStatCard(
                        label = x.lateStatMonth,
                        value = "$monthCount",
                        icon = Icons.Rounded.Warning,
                        gradient = AbsColors.RedTileGradient,
                        iconTint = AbsColors.RedDark,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Class filter chips
            if (classes.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = classFilter == null,
                            onClick = { classFilter = null },
                            label = { Text(s.allClasses, fontSize = 12.sp) },
                            shape = RoundedCornerShape(50),
                            colors = purpleChipColors,
                            border = if (classFilter == null) null else purpleChipBorder,
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        classes.forEach { cls ->
                            val isSelected = classFilter == cls.name
                            FilterChip(
                                selected = isSelected,
                                onClick = { classFilter = if (isSelected) null else cls.name },
                                label = { Text(cls.name, fontSize = 12.sp) },
                                shape = RoundedCornerShape(50),
                                colors = purpleChipColors,
                                border = if (isSelected) null else purpleChipBorder,
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            // Convert Absent -> Late quick section (Purple Soft UI card, no jarring orange button)
            if (absentsTodayForConversion.isNotEmpty() && activeSession != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AbsColors.LavenderSurface,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(AbsColors.PurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        tint = AbsColors.PurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format(s.locale, x.lateConvertSectionTitleFmt, absentsTodayForConversion.size),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary
                                    )
                                    Text(
                                        text = x.lateConvertSectionSubtitle,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = AbsColors.TextSecondary
                                    )
                                }
                            }
                            absentsTodayForConversion.forEach { rec ->
                                val stu = studentsById[rec.studentId]
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AbsColors.CardWhite,
                                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(AbsColors.RedSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = rec.studentName.take(2).uppercase(),
                                                color = AbsColors.RedDark,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.studentName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AbsColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = rec.className,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AbsColors.TextSecondary
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (stu != null) {
                                                    preselectedStudent = stu
                                                    preselectedSession = activeSession
                                                    showAddDialog = true
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AbsColors.PurplePrimary,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("convert_absent_btn_${rec.studentId}")
                                        ) {
                                            Text(x.lateConvertBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's late list
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(s.locale, x.lateListTitleFmt, s.formatDateKey(selectedDateKey), todayLates.size),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AbsColors.PurpleTint,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder)
                    ) {
                        Text(
                            text = String.format(s.locale, x.lateToleranceBadgeFmt, toleranceMinutes),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AbsColors.PurpleDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (todayLates.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(CircleShape)
                                    .background(AbsColors.LavenderSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(AbsColors.PurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = AbsColors.PurplePrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                text = x.lateEmptyTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AbsColors.TextPrimary
                            )
                            Text(
                                text = x.lateEmptySubtitle,
                                fontSize = 12.sp,
                                color = AbsColors.TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(todayLates, key = { it.id }) { late ->
                    val sessionLabel = sessions.firstOrNull { it.id == late.sessionId }?.code ?: "S${late.sessionId}"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenStudent(late.studentId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AbsColors.OrangeSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${late.minutesLate}'",
                                    color = AbsColors.OrangeDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = late.studentName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(s.locale, x.lateRowMetaFmt, late.className, sessionLabel, late.arrivalTimeFormatted),
                                    fontSize = 12.sp,
                                    color = AbsColors.TextSecondary
                                )
                                if (late.observation.isNotBlank()) {
                                    Text(
                                        text = late.observation,
                                        fontSize = 12.sp,
                                        color = AbsColors.TextPrimary
                                    )
                                }
                                if (late.convertedFromAbsent) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AbsColors.BlueSoft,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = x.lateConvertedBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AbsColors.BlueDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Repeat late students this month
            if (repeatLateStudents.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = AbsColors.RedDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = String.format(s.locale, x.lateRepeatTitleFmt, repeatLateStudents.size),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AbsColors.TextPrimary
                        )
                    }
                }
                items(repeatLateStudents, key = { it.first }) { (stuId, name, records) ->
                    val totalMin = records.sumOf { it.minutesLate }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.RedSolid.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenStudent(stuId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = AbsColors.TextPrimary
                                )
                                Text(
                                    text = records.first().className,
                                    fontSize = 12.sp,
                                    color = AbsColors.TextSecondary
                                )
                            }
                            StatusPillBadge(
                                colors = StatusColors(AbsColors.RedDark, AbsColors.RedSoft, AbsColors.RedSolid, ""),
                                label = String.format(s.locale, x.lateRepeatPillFmt, records.size, totalMin)
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showAddDialog && enabledSessions.isNotEmpty()) {
        RecordLateDialog(
            students = students,
            sessions = enabledSessions,
            initialStudent = preselectedStudent,
            initialSession = preselectedSession ?: enabledSessions.first(),
            toleranceMinutes = toleranceMinutes,
            onDismiss = { showAddDialog = false },
            onConfirm = { stu, ses, arrivalMin, obs ->
                onRecordLate(stu, ses, arrivalMin, obs)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun LateStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    gradient: androidx.compose.ui.graphics.Brush,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 5.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient, RoundedCornerShape(22.dp))
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(19.dp))
                }
                Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordLateDialog(
    students: List<StudentEntity>,
    sessions: List<SessionEntity>,
    initialStudent: StudentEntity?,
    initialSession: SessionEntity,
    toleranceMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (StudentEntity, SessionEntity, Int, String) -> Unit
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val nowCal = remember { Calendar.getInstance() }
    var search by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf(initialStudent) }
    var selectedSession by remember { mutableStateOf(initialSession) }
    var arrivalHour by remember { mutableIntStateOf(nowCal.get(Calendar.HOUR_OF_DAY)) }
    var arrivalMin by remember { mutableIntStateOf(nowCal.get(Calendar.MINUTE)) }
    var observation by remember { mutableStateOf("") }

    val totalArrival = (arrivalHour * 60 + arrivalMin).coerceIn(0, 23 * 60 + 59)
    val computedLate = AbsenceAnalytics.calculateMinutesLate(selectedSession.startMinutes, totalArrival, toleranceMinutes)

    val filteredStudents = remember(students, search) {
        if (search.isBlank()) students.take(20)
        else students.filter {
            it.displayFullName.contains(search, ignoreCase = true) ||
                it.className.contains(search, ignoreCase = true) ||
                it.referenceId.contains(search, ignoreCase = true)
        }.take(20)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbsColors.CardWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(x.lateDialogTitle, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedStudent == null) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(x.searchStudentOrClassPlaceholder, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AbsColors.PurplePrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AbsColors.PurplePrimary,
                            unfocusedBorderColor = AbsColors.LavenderBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredStudents.take(5).forEach { stu ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AbsColors.LavenderBg,
                                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedStudent = stu }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stu.displayFullName,
                                        fontWeight = FontWeight.Bold,
                                        color = AbsColors.TextPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        stu.className,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AbsColors.PurplePrimary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AbsColors.PurpleSoft,
                        border = BorderStroke(1.dp, AbsColors.PurpleLight.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedStudent!!.displayFullName, fontWeight = FontWeight.ExtraBold, color = AbsColors.PurpleDeep)
                                Text(selectedStudent!!.className, fontSize = 12.sp, color = AbsColors.TextSecondary)
                            }
                            if (initialStudent == null) {
                                IconButton(onClick = { selectedStudent = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = x.lateChangeStudentDesc, tint = AbsColors.PurpleDeep)
                                }
                            }
                        }
                    }
                }

                Text(x.lateSessionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sessions.forEach { s ->
                        val isSelected = selectedSession.id == s.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSession = s },
                            label = { Text(s.code, fontSize = 12.sp) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AbsColors.PurplePrimary,
                                selectedLabelColor = Color.White,
                                containerColor = AbsColors.LavenderBg,
                                labelColor = AbsColors.TextPrimary
                            )
                        )
                    }
                }

                Text(
                    text = String.format(s.locale, x.lateArrivalTimeFmt, selectedSession.startTimeFormatted),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbsColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AbsColors.LavenderBg,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { arrivalHour = (arrivalHour + 23) % 24 }) {
                                Text("−", fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                            }
                            Text(String.format(s.locale, x.lateHourFmt, arrivalHour), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AbsColors.TextPrimary)
                            TextButton(onClick = { arrivalHour = (arrivalHour + 1) % 24 }) {
                                Text("+", fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AbsColors.LavenderBg,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { arrivalMin = (arrivalMin + 55) % 60 }) {
                                Text("−", fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                            }
                            Text("%02d".format(arrivalMin), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AbsColors.TextPrimary)
                            TextButton(onClick = { arrivalMin = (arrivalMin + 5) % 60 }) {
                                Text("+", fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (computedLate > 0) AbsColors.PurpleSoft else AbsColors.GreenSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (computedLate > 0) String.format(s.locale, x.lateComputedFmt, computedLate, toleranceMinutes)
                        else String.format(s.locale, x.lateWithinToleranceFmt, toleranceMinutes),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (computedLate > 0) AbsColors.PurpleDeep else AbsColors.GreenDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = observation,
                    onValueChange = { observation = it },
                    label = { Text(x.lateMotifLabel, fontSize = 12.sp) },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AbsColors.PurplePrimary,
                        unfocusedBorderColor = AbsColors.LavenderBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stu = selectedStudent ?: return@Button
                    onConfirm(stu, selectedSession, totalArrival, observation.trim())
                },
                enabled = selectedStudent != null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_late_button")
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(s.cancel, color = AbsColors.TextSecondary)
            }
        }
    )
}
