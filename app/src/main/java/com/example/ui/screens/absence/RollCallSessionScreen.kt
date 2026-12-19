package com.example.ui.screens.absence

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.local.entity.absence.AttendanceCallEntity
import com.example.data.local.entity.absence.CallState
import com.example.data.local.entity.absence.SessionEntity
import com.example.ui.components.StudentAvatar

@Composable
fun RollCallSessionScreen(
    schoolClass: SchoolClassEntity,
    dateKey: String,
    session: SessionEntity,
    students: List<StudentEntity>,
    existingCall: AttendanceCallEntity?,
    existingRecords: List<AbsenceRecordEntity>,
    onBack: () -> Unit,
    onOpenStudentDetail: (StudentEntity) -> Unit,
    onSaveCall: (
        statusByStudentId: Map<Int, String>,
        observationByStudentId: Map<Int, String>,
        validateNow: Boolean,
        notes: String
    ) -> Unit
) {
    val existingRecMap = remember(existingRecords) { existingRecords.associateBy { it.studentId } }
    val statusMap = remember(schoolClass.name, dateKey, session.id, existingRecords) {
        mutableStateMapOf<Int, String>().apply {
            students.forEach { stu ->
                put(stu.id, existingRecMap[stu.id]?.status ?: AbsenceStatus.UNSPECIFIED)
            }
        }
    }
    val obsMap = remember(schoolClass.name, dateKey, session.id, existingRecords) {
        mutableStateMapOf<Int, String>().apply {
            students.forEach { stu ->
                put(stu.id, existingRecMap[stu.id]?.observation.orEmpty())
            }
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var expandedStudentId by remember { mutableStateOf<Int?>(null) }
    var callNotes by remember(existingCall?.id) { mutableStateOf(existingCall?.notes.orEmpty()) }
    var showValidateDialog by remember { mutableStateOf(false) }
    var obsDialogStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val filteredStudents = remember(students, searchQuery) {
        if (searchQuery.isBlank()) students.sortedBy { it.displayFullName }
        else students.filter {
            it.displayFullName.contains(searchQuery, ignoreCase = true) ||
                it.referenceId.contains(searchQuery, ignoreCase = true)
        }.sortedBy { it.displayFullName }
    }

    val presentCount = students.count { statusMap[it.id] == AbsenceStatus.PRESENT }
    val absentCount = students.count { statusMap[it.id] == AbsenceStatus.ABSENT }
    val lateCount = students.count { statusMap[it.id] == AbsenceStatus.LATE }
    val unspecifiedCount = students.count { (statusMap[it.id] ?: AbsenceStatus.UNSPECIFIED) == AbsenceStatus.UNSPECIFIED }
    val isValidated = existingCall?.status == CallState.COMPLETED

    Box(modifier = Modifier.fillMaxSize().background(AbsColors.LavenderBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Royal Purple Top Bar matching screenshot
            AbsTopBar(
                title = "Classe : ${schoolClass.name}",
                onBack = onBack,
                rightIcon = Icons.Rounded.Home,
                rightContentDescription = "Accueil Absences",
                onRightClick = onBack
            )

            // Summary strip with 4 mini tinted badges
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = AbsColors.PurpleDeep, modifier = Modifier.size(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RollCallMiniBadge("${students.size}", "Élèves", AbsColors.BlueSoft, AbsColors.TextPrimary, Modifier.weight(1f))
                        RollCallMiniBadge("$presentCount", "Présents", AbsColors.GreenSoft, AbsColors.GreenDark, Modifier.weight(1f))
                        RollCallMiniBadge("$absentCount", "Absents", AbsColors.RedSoft, AbsColors.RedDark, Modifier.weight(1f))
                        RollCallMiniBadge("$lateCount", "Retard", AbsColors.OrangeSoft, AbsColors.OrangeDark, Modifier.weight(1f))
                    }
                }
            }

            // Status Banner matching screenshot ("Appel en cours / Depuis 08:15")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isValidated) AbsColors.BlueSoft else AbsColors.GreenSoft,
                border = BorderStroke(1.dp, (if (isValidated) AbsColors.BluePrimary else AbsColors.GreenSolid).copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = "Rechercher", tint = AbsColors.GreenDark, modifier = Modifier.size(18.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (isValidated) Icons.Rounded.CheckCircle else Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (isValidated) AbsColors.BlueDark else AbsColors.GreenDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isValidated) "Appel validé" else "Appel en cours",
                                color = if (isValidated) AbsColors.BlueDark else AbsColors.GreenDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = "${AbsenceAnalytics.formatDateFrench(dateKey)} • ${session.code} (${session.timeRangeFormatted})",
                            fontSize = 10.sp,
                            color = AbsColors.TextSecondary
                        )
                    }
                    TextButton(
                        onClick = { students.forEach { stu -> statusMap[stu.id] = AbsenceStatus.PRESENT } },
                        modifier = Modifier.testTag("mark_all_present_button")
                    ) {
                        Text("Tous P", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.GreenDark)
                    }
                }
            }

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher un élève...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Student list matching screenshot
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredStudents, key = { it.id }) { stu ->
                    val currentStatus = statusMap[stu.id] ?: AbsenceStatus.UNSPECIFIED
                    val obs = obsMap[stu.id].orEmpty()
                    val isExpanded = expandedStudentId == stu.id
                    RollCallCleanRow(
                        student = stu,
                        status = currentStatus,
                        observation = obs,
                        expanded = isExpanded,
                        onToggleExpand = {
                            expandedStudentId = if (isExpanded) null else stu.id
                        },
                        onSelectStatus = { newStatus ->
                            statusMap[stu.id] = newStatus
                            expandedStudentId = null
                        },
                        onOpenProfile = { onOpenStudentDetail(stu) },
                        onOpenObservation = { obsDialogStudent = stu }
                    )
                }

                item {
                    OutlinedTextField(
                        value = callNotes,
                        onValueChange = { callNotes = it },
                        label = { Text("Note de séance (optionnel)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }
            }

            // Full-width sticky royal purple Validate button matching screenshot
            Surface(
                color = AbsColors.CardWhite,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showValidateDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("validate_roll_call_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isValidated) "Mettre à jour l'appel" else "Valider l'appel",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showValidateDialog) {
        AlertDialog(
            onDismissRequest = { showValidateDialog = false },
            title = { Text("Valider l'appel — ${schoolClass.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Présents : $presentCount • Absents : $absentCount • Retards : $lateCount")
                    if (unspecifiedCount > 0) {
                        Text(
                            text = "⚠ $unspecifiedCount élève(s) sont encore 'Non renseigné'. Ils ne seront PAS comptés comme absents.",
                            color = AbsColors.OrangeDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showValidateDialog = false
                        onSaveCall(statusMap.toMap(), obsMap.toMap(), true, callNotes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary)
                ) { Text("Confirmer") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showValidateDialog = false
                    onSaveCall(statusMap.toMap(), obsMap.toMap(), false, callNotes)
                }) { Text("Brouillon") }
            }
        )
    }

    obsDialogStudent?.let { stu ->
        var draftObs by remember(stu.id) { mutableStateOf(obsMap[stu.id].orEmpty()) }
        AlertDialog(
            onDismissRequest = { obsDialogStudent = null },
            title = { Text("Observation — ${stu.displayFullName}") },
            text = {
                OutlinedTextField(
                    value = draftObs,
                    onValueChange = { draftObs = it },
                    label = { Text("Observation") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    obsMap[stu.id] = draftObs.trim()
                    obsDialogStudent = null
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { obsDialogStudent = null }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun RollCallMiniBadge(
    value: String,
    label: String,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = fgColor)
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = fgColor, maxLines = 1)
        }
    }
}

@Composable
private fun RollCallCleanRow(
    student: StudentEntity,
    status: String,
    observation: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectStatus: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenObservation: () -> Unit
) {
    val (bg, fg, icon, shortText) = when (status) {
        AbsenceStatus.PRESENT -> Tuple4(AbsColors.GreenSoft, AbsColors.GreenDark, Icons.Rounded.CheckCircle, "Présent")
        AbsenceStatus.ABSENT -> Tuple4(AbsColors.RedSoft, AbsColors.RedDark, Icons.Rounded.Close, "Absent")
        AbsenceStatus.LATE -> Tuple4(AbsColors.OrangeSoft, AbsColors.OrangeDark, Icons.Outlined.Schedule, "Retard")
        AbsenceStatus.JUSTIFIED -> Tuple4(AbsColors.BlueSoft, AbsColors.BlueDark, Icons.Rounded.CheckCircle, "Justifié")
        else -> Tuple4(AbsColors.GraySoft, AbsColors.GrayDark, null, "Non renseigné")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.clickable(onClick = onOpenProfile)) {
                    StudentAvatar(student = student, size = 44.dp)
                }
                Column(modifier = Modifier.weight(1f).clickable(onClick = onToggleExpand)) {
                    Text(
                        text = student.displayFullName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbsColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (observation.isNotBlank()) {
                        Text(
                            text = observation,
                            fontSize = 11.sp,
                            color = AbsColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = bg,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("status_pill_${student.id}")
                        .clickable(onClick = onToggleExpand)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (icon != null) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
                        }
                        Text(shortText, color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Fiche élève",
                    tint = AbsColors.TextSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onOpenProfile)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(
                        Triple(AbsenceStatus.PRESENT, "P", AbsColors.GreenSolid),
                        Triple(AbsenceStatus.ABSENT, "A", AbsColors.RedSolid),
                        Triple(AbsenceStatus.LATE, "R", AbsColors.OrangeSolid),
                        Triple(AbsenceStatus.JUSTIFIED, "J", AbsColors.BluePrimary),
                        Triple(AbsenceStatus.UNSPECIFIED, "NR", AbsColors.GraySolid)
                    ).forEach { (code, lbl, color) ->
                        val active = status == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) color else color.copy(alpha = 0.14f),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectStatus(code) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lbl, color = if (active) Color.White else color, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    }
                    IconButton(onClick = onOpenObservation) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Observation", tint = AbsColors.PurplePrimary)
                    }
                }
            }
        }
    }
}

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
