package com.example.ui.screens.absence

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.ErrorRedBgSoft
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.WarningOrangeBgSoft
import com.example.ui.theme.WarningOrangeDark
import com.example.ui.theme.WarningOrangeMid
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    preselectedStudent = null
                    preselectedSession = activeSession
                    showAddDialog = true
                },
                containerColor = WarningOrangeDark,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_late_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Enregistrer un retard")
            }
        }
    ) { innerPadding ->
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        enabledSessions.forEach { session ->
                            FilterChip(
                                selected = activeSession?.id == session.id,
                                onClick = { onSessionChange(session.id) },
                                label = { Text("${session.code} (${session.startTimeFormatted})") }
                            )
                        }
                    }
                }
            }

            // KPI Summary row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LateStatCard("Aujourd'hui", "${todayLates.size}", WarningOrangeDark, Modifier.weight(1f))
                    LateStatCard("7 jours", "$weekCount", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    LateStatCard("Ce mois", "$monthCount", ErrorRedDark, Modifier.weight(1f))
                }
            }

            // Class filter chips
            if (classes.isNotEmpty()) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = classFilter == null,
                            onClick = { classFilter = null },
                            label = { Text("Toutes classes") }
                        )
                        classes.take(8).forEach { cls ->
                            FilterChip(
                                selected = classFilter == cls.name,
                                onClick = { classFilter = if (classFilter == cls.name) null else cls.name },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                }
            }

            // Convert Absent -> Late quick section
            if (absentsTodayForConversion.isNotEmpty() && activeSession != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ErrorRedBgSoft.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, ErrorRedDark.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = ErrorRedDark,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Absents à convertir en retard (${absentsTodayForConversion.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRedDark
                                )
                            }
                            Text(
                                text = "Convertir met à jour l'appel et annule automatiquement le SMS d'absence en attente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            absentsTodayForConversion.forEach { rec ->
                                val stu = studentsById[rec.studentId]
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.studentName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = rec.className,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            colors = ButtonDefaults.buttonColors(containerColor = WarningOrangeDark),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("convert_absent_btn_${rec.studentId}")
                                        ) {
                                            Text("Absent → Retard", fontSize = 12.sp)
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
                Text(
                    text = "Retards du ${AbsenceAnalytics.formatDateFrench(selectedDateKey)} (${todayLates.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (todayLates.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Aucun retard enregistré ce jour",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Tolérance configurée : $toleranceMinutes min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(todayLates, key = { it.id }) { late ->
                    val sessionLabel = sessions.firstOrNull { it.id == late.sessionId }?.code ?: "S${late.sessionId}"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStudent(late.studentId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(WarningOrangeBgSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${late.minutesLate}'",
                                    color = WarningOrangeDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = late.studentName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${late.className} • Séance $sessionLabel • Arrivée ${late.arrivalTimeFormatted}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (late.observation.isNotBlank()) {
                                    Text(
                                        text = late.observation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (late.convertedFromAbsent) {
                                    Text(
                                        text = "Converti depuis une absence",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WarningOrangeDark
                                    )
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
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = ErrorRedDark, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Retards répétés ce mois (${repeatLateStudents.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(repeatLateStudents, key = { it.first }) { (stuId, name, records) ->
                    val totalMin = records.sumOf { it.minutesLate }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, WarningOrangeMid.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStudent(stuId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = records.first().className,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPillBadge(
                                colors = StatusColors(WarningOrangeDark, WarningOrangeBgSoft, WarningOrangeMid, ""),
                                label = "${records.size} retards ($totalMin min)"
                            )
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
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        title = { Text("Enregistrer un retard", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedStudent == null) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Rechercher élève ou classe...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filteredStudents.take(5).forEach { stu ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedStudent = stu }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stu.displayFullName, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stu.className, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarningOrangeBgSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedStudent!!.displayFullName, fontWeight = FontWeight.Bold, color = WarningOrangeDark)
                                Text(selectedStudent!!.className, style = MaterialTheme.typography.bodySmall)
                            }
                            if (initialStudent == null) {
                                IconButton(onClick = { selectedStudent = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Changer d'élève")
                                }
                            }
                        }
                    }
                }

                Text("Séance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sessions.forEach { s ->
                        FilterChip(
                            selected = selectedSession.id == s.id,
                            onClick = { selectedSession = s },
                            label = { Text(s.code) }
                        )
                    }
                }

                Text(
                    text = "Heure d'arrivée (début ${selectedSession.startTimeFormatted})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { arrivalHour = (arrivalHour + 23) % 24 }) { Text("−") }
                        Text("%02dh".format(arrivalHour), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        TextButton(onClick = { arrivalHour = (arrivalHour + 1) % 24 }) { Text("+") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { arrivalMin = (arrivalMin + 55) % 60 }) { Text("−") }
                        Text("%02d".format(arrivalMin), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        TextButton(onClick = { arrivalMin = (arrivalMin + 5) % 60 }) { Text("+") }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (computedLate > 0) "Retard calculé : $computedLate minutes (tolérance $toleranceMinutes min)"
                        else "Dans la tolérance ($toleranceMinutes min) : 0 min de retard",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (computedLate > 0) WarningOrangeDark else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = observation,
                    onValueChange = { observation = it },
                    label = { Text("Motif / observation (optionnel)") },
                    singleLine = false,
                    maxLines = 2,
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
                modifier = Modifier.testTag("confirm_late_button")
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
