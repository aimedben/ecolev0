package com.example.ui.screens.absence

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.absence.AbsenceAnalytics
import com.example.data.local.JustificationPhotoStorage
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceJustificationEntity
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.LateRecordEntity
import com.example.data.local.entity.absence.SessionEntity
import com.example.ui.components.StudentAvatar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StudentDetailAgendaScreen(
    student: StudentEntity,
    schoolClass: SchoolClassEntity?,
    sessions: List<SessionEntity>,
    allRecords: List<AbsenceRecordEntity>,
    allLateRecords: List<LateRecordEntity>,
    allJustifications: List<AbsenceJustificationEntity> = emptyList(),
    onBack: () -> Unit,
    onUpdateParentContact: (phone: String, name: String) -> Unit,
    onJustifyRecord: (record: AbsenceRecordEntity, reason: String, docRef: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayCal = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(AbsenceAnalytics.currentDateKey()) }
    var showDetailDayMode by remember { mutableStateOf(false) }
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Agenda, 1 = Historique
    var showPhoneDialog by remember { mutableStateOf(false) }
    var justifyingRecord by remember { mutableStateOf<AbsenceRecordEntity?>(null) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }

    val studentRecords = remember(allRecords, student.id) {
        allRecords.filter { it.studentId == student.id }.sortedByDescending { "${it.dateKey}|${it.sessionId}" }
    }
    val studentLates = remember(allLateRecords, student.id) {
        allLateRecords.filter { it.studentId == student.id }.sortedByDescending { "${it.dateKey}|${it.sessionId}" }
    }
    val justificationByRecordId = remember(allJustifications, student.id) {
        allJustifications.filter { it.studentId == student.id }.associateBy { it.recordId }
    }
    val summary = remember(student, studentRecords, studentLates) {
        AbsenceAnalytics.computeStudentSummary(student, studentRecords, studentLates)
    }
    val recordsByDate = remember(studentRecords) { studentRecords.groupBy { it.dateKey } }
    val sessionById = remember(sessions) { sessions.associateBy { it.id } }
    val monthLabel = remember(displayedYear, displayedMonth, s.languageCode) {
        val cal = Calendar.getInstance().apply { set(displayedYear, displayedMonth, 1) }
        SimpleDateFormat("MMMM yyyy", s.locale).format(cal.time).replaceFirstChar { it.uppercase() }
    }
    val monthDays = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply { set(displayedYear, displayedMonth, 1) }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
        buildList<String?> {
            repeat(firstDayOffset) { add(null) }
            for (d in 1..maxDay) add("%04d-%02d-%02d".format(displayedYear, displayedMonth + 1, d))
        }
    }
    val selectedDayRecords = remember(recordsByDate, selectedDateKey) {
        recordsByDate[selectedDateKey].orEmpty().sortedBy { it.sessionId }
    }
    val selectedDayFormatted = remember(selectedDateKey, s.languageCode) {
        s.formatLongDay(selectedDateKey)
    }

    Column(modifier = modifier.fillMaxSize().background(AbsColors.LavenderBg)) {
        AbsTopBar(
            title = if (showDetailDayMode) s.agendaDetailTitle else s.studentDetailTitle,
            onBack = { if (showDetailDayMode) showDetailDayMode = false else onBack() },
            rightIcon = if (showDetailDayMode) Icons.Rounded.CalendarMonth else Icons.Rounded.Edit,
            rightContentDescription = if (showDetailDayMode) s.calendarDesc else s.editParentDesc,
            onRightClick = { if (showDetailDayMode) showDetailDayMode = false else showPhoneDialog = true }
        )

        if (showDetailDayMode) {
            // Dedicated Agenda Détail screen matching screenshot #6
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AbsColors.LavenderSurface,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = selectedDayFormatted,
                                fontWeight = FontWeight.ExtraBold,
                                color = AbsColors.TextPrimary,
                                fontSize = 14.sp
                            )
                            Surface(shape = RoundedCornerShape(50), color = AbsColors.PurpleTint) {
                                Text(
                                    text = s.oneDayBadge,
                                    color = AbsColors.PurplePrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedDayRecords.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AbsColors.CardWhite,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.noCallsForDay,
                                color = AbsColors.TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(selectedDayRecords, key = { "det_${it.id}" }) { rec ->
                        val ses = sessionById[rec.sessionId]
                        val justif = justificationByRecordId[rec.id]
                        val hasPhoto = justif != null && JustificationPhotoStorage.isLocalPhotoPath(justif.documentRef)
                        val (fg, statusIcon, statusLabel) = when (rec.status) {
                            AbsenceStatus.PRESENT -> Triple(AbsColors.GreenSolid, Icons.Rounded.CheckCircle, s.statusPresent)
                            AbsenceStatus.ABSENT -> Triple(AbsColors.RedSolid, Icons.Rounded.Close, s.statusAbsent)
                            AbsenceStatus.LATE -> Triple(AbsColors.OrangeSolid, Icons.Outlined.Schedule, s.statusLate)
                            AbsenceStatus.JUSTIFIED -> Triple(AbsColors.BluePrimary, Icons.Rounded.CheckCircle, s.statusJustified)
                            else -> Triple(AbsColors.GraySolid, Icons.Outlined.Schedule, s.statusUnspecified)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AbsColors.CardWhite,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = rec.status == AbsenceStatus.ABSENT) { justifyingRecord = rec }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = AbsColors.PurpleDeep, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ses?.timeRangeFormatted ?: "${x.sessionPrefix} ${rec.sessionId}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = AbsColors.TextPrimary
                                        )
                                        Text(
                                            text = if (rec.observation.isNotBlank()) "$statusLabel (${rec.observation})" else statusLabel,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = fg
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(fg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(statusIcon, contentDescription = statusLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (hasPhoto && justif != null) {
                                    val thumbBmp = remember(justif.documentRef) {
                                        JustificationPhotoStorage.loadBitmap(justif.documentRef)?.asImageBitmap()
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AbsColors.BlueSoft,
                                        border = BorderStroke(1.dp, AbsColors.BluePrimary.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { previewPhotoPath = justif.documentRef }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (thumbBmp != null) {
                                                Image(
                                                    bitmap = thumbBmp,
                                                    contentDescription = s.justifyPhotoAttached,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                                )
                                            } else {
                                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = AbsColors.BluePrimary)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.justifyPhotoAttached, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AbsColors.BlueDark)
                                                if (justif.reason.isNotBlank()) {
                                                    Text(justif.reason, fontSize = 11.sp, color = AbsColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Icon(Icons.Rounded.PhotoCamera, contentDescription = s.justifyPhotoPreviewTitle, tint = AbsColors.BluePrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom soft blue justification info card
                item {
                    val hasJustified = selectedDayRecords.any { it.status == AbsenceStatus.JUSTIFIED }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AbsColors.BlueSoft,
                        border = BorderStroke(1.dp, AbsColors.BluePrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(AbsColors.BluePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = if (hasJustified) s.justificationSavedNote else s.justificationEmptyNote,
                                fontSize = 12.sp,
                                color = AbsColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
            // Fiche Élève screen matching screenshot #5
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card with avatar + name + class pill
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AbsColors.PurpleTint,
                                    modifier = Modifier.size(74.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        StudentAvatar(student = student, size = 66.dp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = student.displayFullName,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary
                                    )
                                    Text(
                                        text = "${x.numberPrefix} : ${student.referenceId.take(12)}",
                                        fontSize = 12.sp,
                                        color = AbsColors.TextSecondary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AbsColors.LavenderSurface,
                                        border = BorderStroke(1.dp, AbsColors.PurpleLight.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = student.className,
                                            color = AbsColors.PurpleDark,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Soft lavender parent phone row
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AbsColors.PurpleTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showPhoneDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, tint = AbsColors.PurplePrimary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = student.parentName.ifBlank { s.parentPhoneLabel },
                                            fontSize = 11.sp,
                                            color = AbsColors.TextSecondary
                                        )
                                        Text(
                                            text = if (student.parentPhone.isNotBlank()) student.normalizedParentPhone else s.parentPhoneMissing,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = if (student.hasValidParentPhone) AbsColors.TextPrimary else AbsColors.OrangeDark
                                        )
                                    }
                                    Icon(Icons.Rounded.Edit, contentDescription = x.editDesc, tint = AbsColors.BluePrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // 3 Tinted Mini Stat Cards + horizontal Attendance Rate Donut
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.statsSectionTitle, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = AbsColors.TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TintedMiniKpi("${summary.presentCount}", s.presencesLabel, AbsColors.GreenSoft, AbsColors.GreenSolid, Modifier.weight(1f))
                            TintedMiniKpi("${summary.absentCount}", s.absencesLabel, AbsColors.RedSoft, AbsColors.RedSolid, Modifier.weight(1f))
                            TintedMiniKpi("${summary.lateCount}", s.lateLabel, AbsColors.OrangeSoft, AbsColors.OrangeSolid, Modifier.weight(1f))
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AbsColors.CardWhite,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.size(52.dp)) {
                                        val sw = 7.dp.toPx()
                                        val arcSize = Size(size.width - sw, size.height - sw)
                                        val tl = Offset(sw / 2f, sw / 2f)
                                        drawArc(color = AbsColors.GraySoft, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = arcSize, style = Stroke(sw))
                                        drawArc(color = AbsColors.GreenSolid, startAngle = -90f, sweepAngle = (summary.attendanceRatePercent / 100f) * 360f, useCenter = false, topLeft = tl, size = arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                                    }
                                    Text("${summary.attendanceRatePercent}%", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(s.attendanceRateTitle, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary, fontSize = 14.sp)
                                    Text(String.format(s.locale, s.unspecifiedExcluded, summary.unspecifiedCount), fontSize = 11.sp, color = AbsColors.TextSecondary)
                                }
                            }
                        }
                    }
                }

                // Segmented Purple Toggle ("Agenda" | "Historique")
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AbsColors.LavenderSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf(s.subTabAgenda, s.subTabHistory).forEachIndexed { idx, lbl ->
                                val sel = activeSubTab == idx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) AbsColors.PurplePrimary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeSubTab = idx }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            color = if (sel) Color.White else AbsColors.TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeSubTab == 0) {
                    // Monthly Calendar matching screenshot #5
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AbsColors.CardWhite,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(onClick = {
                                        if (displayedMonth == 0) { displayedMonth = 11; displayedYear-- } else displayedMonth--
                                    }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.prevMonthDesc, tint = AbsColors.PurpleDark) }
                                    Text(monthLabel, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
                                    IconButton(onClick = {
                                        if (displayedMonth == 11) { displayedMonth = 0; displayedYear++ } else displayedMonth++
                                    }) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.nextMonthDesc, tint = AbsColors.PurpleDark) }
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    s.weekdayLabels.forEach { d ->
                                        Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AbsColors.TextSecondary)
                                    }
                                }
                                monthDays.chunked(7).forEach { week ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        for (i in 0 until 7) {
                                            val dk = week.getOrNull(i)
                                            if (dk == null) {
                                                Box(modifier = Modifier.weight(1f).height(40.dp))
                                            } else {
                                                val dayRecs = recordsByDate[dk].orEmpty()
                                                val isSel = dk == selectedDateKey
                                                val chipBg = when {
                                                    isSel -> AbsColors.PurplePrimary
                                                    dayRecs.any { it.status == AbsenceStatus.ABSENT } -> AbsColors.RedSoft
                                                    dayRecs.any { it.status == AbsenceStatus.LATE } -> AbsColors.OrangeSoft
                                                    dayRecs.any { it.status == AbsenceStatus.JUSTIFIED } -> AbsColors.BlueSoft
                                                    dayRecs.any { it.status == AbsenceStatus.PRESENT } -> AbsColors.GreenSoft
                                                    else -> Color.Transparent
                                                }
                                                val chipFg = when {
                                                    isSel -> Color.White
                                                    dayRecs.any { it.status == AbsenceStatus.ABSENT } -> AbsColors.RedDark
                                                    dayRecs.any { it.status == AbsenceStatus.LATE } -> AbsColors.OrangeDark
                                                    dayRecs.any { it.status == AbsenceStatus.JUSTIFIED } -> AbsColors.BlueDark
                                                    dayRecs.any { it.status == AbsenceStatus.PRESENT } -> AbsColors.GreenDark
                                                    else -> AbsColors.TextPrimary
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(40.dp)
                                                        .padding(3.dp)
                                                        .clip(CircleShape)
                                                        .background(chipBg)
                                                        .clickable {
                                                            selectedDateKey = dk
                                                            showDetailDayMode = true
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = dk.takeLast(2).trimStart('0').ifEmpty { "0" },
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSel || dayRecs.isNotEmpty()) FontWeight.ExtraBold else FontWeight.Medium,
                                                        color = chipFg
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = { showDetailDayMode = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurpleTint, contentColor = AbsColors.PurpleDark),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(String.format(s.locale, s.seeDayDetail, s.formatDateKey(selectedDateKey)), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(studentRecords.take(30), key = { "hist_${it.id}" }) { rec ->
                        val sesCode = sessionById[rec.sessionId]?.code ?: "S${rec.sessionId}"
                        val justif = justificationByRecordId[rec.id]
                        val hasPhoto = justif != null && JustificationPhotoStorage.isLocalPhotoPath(justif.documentRef)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AbsColors.CardWhite,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = hasPhoto) { if (justif != null) previewPhotoPath = justif.documentRef }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${s.formatDateKey(rec.dateKey)} — $sesCode", fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
                                    if (rec.observation.isNotBlank()) {
                                        Text(rec.observation, fontSize = 11.sp, color = AbsColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (hasPhoto) {
                                        Text("📷 ${s.justifyPhotoAttached}", fontSize = 10.sp, color = AbsColors.BlueDark, fontWeight = FontWeight.Bold)
                                    }
                                }
                                StatusPillBadge(absenceStatusColors(rec.status, s))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPhoneDialog) {
        var phone by remember { mutableStateOf(student.parentPhone) }
        var name by remember { mutableStateOf(student.parentName) }
        val isValid = phone.isBlank() || StudentEntity.isValidParentPhone(phone)
        AlertDialog(
            onDismissRequest = { showPhoneDialog = false },
            title = { Text(s.parentDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.guardianNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(s.parentPhoneFieldLabel) },
                        isError = !isValid,
                        supportingText = { Text(if (!isValid) s.invalidPhoneFormat else s.parentPhoneHelper) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onUpdateParentContact(phone, name); showPhoneDialog = false }, enabled = isValid) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showPhoneDialog = false }) { Text(s.cancel) } }
        )
    }

    justifyingRecord?.let { rec ->
        var reason by remember { mutableStateOf("") }
        var docRef by remember { mutableStateOf("") }
        var attachedPhotoPath by remember { mutableStateOf<String?>(null) }
        var isSavingPhoto by remember { mutableStateOf(false) }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                isSavingPhoto = true
                scope.launch {
                    val saved = JustificationPhotoStorage.saveJustificationPhoto(
                        context = context,
                        sourceUri = uri,
                        studentId = student.id,
                        recordId = rec.id
                    )
                    attachedPhotoPath = saved
                    isSavingPhoto = false
                }
            }
        }

        val attachedBmp = remember(attachedPhotoPath) {
            attachedPhotoPath?.let { JustificationPhotoStorage.loadBitmap(it)?.asImageBitmap() }
        }

        AlertDialog(
            onDismissRequest = { justifyingRecord = null },
            title = { Text(s.justifyTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(s.justifyReasonLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = docRef, onValueChange = { docRef = it }, label = { Text(s.justifyRefLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    if (attachedBmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AbsColors.LavenderSurface)
                        ) {
                            Image(
                                bitmap = attachedBmp,
                                contentDescription = s.justifyPhotoAttached,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { attachedPhotoPath = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = s.justifyRemovePhoto, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSavingPhoto,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("attach_justification_photo_btn")
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (attachedPhotoPath != null) s.justifyChangePhoto else s.justifyAttachPhoto)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalDocRef = attachedPhotoPath?.takeIf { it.isNotBlank() } ?: docRef
                        onJustifyRecord(rec, reason.ifBlank { s.justifyDefaultReason }, finalDocRef)
                        justifyingRecord = null
                    },
                    enabled = !isSavingPhoto
                ) { Text(s.validate) }
            },
            dismissButton = { TextButton(onClick = { justifyingRecord = null }) { Text(s.cancel) } }
        )
    }

    previewPhotoPath?.let { path ->
        val fullBmp = remember(path) { JustificationPhotoStorage.loadBitmap(path)?.asImageBitmap() }
        AlertDialog(
            onDismissRequest = { previewPhotoPath = null },
            title = { Text(s.justifyPhotoPreviewTitle) },
            text = {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp,
                        contentDescription = s.justifyPhotoPreviewTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text(s.justificationEmptyNote)
                }
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoPath = null }) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun TintedMiniKpi(
    value: String,
    label: String,
    bgColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(14.dp), color = bgColor, modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AbsColors.TextPrimary)
            Text(label, fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Bold)
        }
    }
}
