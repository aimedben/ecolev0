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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.absence.SessionEntity

@Composable
fun AbsenceScheduleScreen(
    sessions: List<SessionEntity>,
    onSaveSession: (SessionEntity) -> Unit,
    onDeleteSession: (SessionEntity) -> Unit,
    onResetDefaultSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current

    var editingSession by remember { mutableStateOf<SessionEntity?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val morningSessions = remember(sessions) {
        sessions.filter { it.period == "MATIN" }.sortedWith(compareBy({ it.startMinutes }, { it.displayOrder }))
    }
    val afternoonSessions = remember(sessions) {
        sessions.filter { it.period != "MATIN" }.sortedWith(compareBy({ it.startMinutes }, { it.displayOrder }))
    }

    val morningRange = remember(morningSessions) {
        val active = morningSessions.filter { it.isEnabled }.ifEmpty { morningSessions }
        if (active.isEmpty()) "08:00" to "12:00"
        else SessionEntity.formatMinutes(active.minOf { it.startMinutes }) to
            SessionEntity.formatMinutes(active.maxOf { it.endMinutes })
    }
    val afternoonRange = remember(afternoonSessions) {
        val active = afternoonSessions.filter { it.isEnabled }.ifEmpty { afternoonSessions }
        if (active.isEmpty()) "13:30" to "17:30"
        else SessionEntity.formatMinutes(active.minOf { it.startMinutes }) to
            SessionEntity.formatMinutes(active.maxOf { it.endMinutes })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AbsColors.LavenderBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Overview summary card showing Morning & Afternoon spans
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AbsColors.CardWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AbsColors.PurpleSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = AbsColors.PurplePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = x.scheduleTitle,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AbsColors.TextPrimary
                                )
                                Text(
                                    text = x.scheduleSubtitle,
                                    fontSize = 12.sp,
                                    color = AbsColors.TextSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScheduleBlockTile(
                                title = x.scheduleMorningHeader,
                                range = "${morningRange.first} – ${morningRange.second}",
                                countLabel = String.format(s.locale, x.scheduleSessionCountFmt, morningSessions.count { it.isEnabled }),
                                gradient = AbsColors.OrangeTileGradient,
                                modifier = Modifier.weight(1f)
                            )
                            ScheduleBlockTile(
                                title = x.scheduleAfternoonHeader,
                                range = "${afternoonRange.first} – ${afternoonRange.second}",
                                countLabel = String.format(s.locale, x.scheduleSessionCountFmt, afternoonSessions.count { it.isEnabled }),
                                gradient = AbsColors.PurpleTileGradient,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.2.dp, AbsColors.PurpleLight.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsColors.PurplePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("reset_default_schedule_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = x.scheduleResetDefaultBtn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Morning Sessions Section
            item {
                ScheduleSectionHeader(
                    title = x.scheduleMorningHeader,
                    subtitle = String.format(
                        s.locale,
                        x.scheduleBlockRangeFmt,
                        morningRange.first,
                        morningRange.second,
                        morningSessions.size
                    ),
                    accentColor = AbsColors.OrangeDark,
                    accentBg = AbsColors.OrangeSoft,
                    onAdd = {
                        val lastEnd = morningSessions.maxOfOrNull { it.endMinutes } ?: (8 * 60)
                        val start = lastEnd.coerceAtMost(11 * 60)
                        val end = (start + 60).coerceAtMost(12 * 60 + 30)
                        editingSession = SessionEntity(
                            code = "M${morningSessions.size + 1}",
                            label = "${morningSessions.size + 1}ème séance (${x.scheduleMorningHeader})",
                            period = "MATIN",
                            startMinutes = start,
                            endMinutes = end,
                            activeDaysCsv = "1,2,3,4,5",
                            displayOrder = sessions.size + 1
                        )
                    }
                )
            }
            if (morningSessions.isEmpty()) {
                item { EmptyScheduleBlockCard(x.scheduleEmptyBlock) }
            } else {
                items(morningSessions, key = { "ses_m_${it.id}" }) { ses ->
                    ScheduleSessionCard(
                        session = ses,
                        accentColor = AbsColors.OrangeDark,
                        accentBg = AbsColors.OrangeSoft,
                        dayLabels = x.scheduleDayShortLabels,
                        onEdit = { editingSession = ses },
                        onToggleEnabled = { enabled -> onSaveSession(ses.copy(isEnabled = enabled)) }
                    )
                }
            }

            // Afternoon Sessions Section
            item {
                ScheduleSectionHeader(
                    title = x.scheduleAfternoonHeader,
                    subtitle = String.format(
                        s.locale,
                        x.scheduleBlockRangeFmt,
                        afternoonRange.first,
                        afternoonRange.second,
                        afternoonSessions.size
                    ),
                    accentColor = AbsColors.PurplePrimary,
                    accentBg = AbsColors.PurpleSoft,
                    onAdd = {
                        val lastEnd = afternoonSessions.maxOfOrNull { it.endMinutes } ?: (13 * 60 + 30)
                        val start = lastEnd.coerceAtMost(21 * 60)
                        val end = (start + 60).coerceAtMost(22 * 60 + 30)
                        editingSession = SessionEntity(
                            code = "A${afternoonSessions.size + 1}",
                            label = "${afternoonSessions.size + 1}ème séance (${x.scheduleAfternoonHeader})",
                            period = "APRES_MIDI",
                            startMinutes = start,
                            endMinutes = end,
                            activeDaysCsv = "1,2,3,4,5",
                            displayOrder = sessions.size + 1
                        )
                    }
                )
            }
            if (afternoonSessions.isEmpty()) {
                item { EmptyScheduleBlockCard(x.scheduleEmptyBlock) }
            } else {
                items(afternoonSessions, key = { "ses_a_${it.id}" }) { ses ->
                    ScheduleSessionCard(
                        session = ses,
                        accentColor = AbsColors.PurplePrimary,
                        accentBg = AbsColors.PurpleSoft,
                        dayLabels = x.scheduleDayShortLabels,
                        onEdit = { editingSession = ses },
                        onToggleEnabled = { enabled -> onSaveSession(ses.copy(isEnabled = enabled)) }
                    )
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        // Bottom Add Session Gradient Pill CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AbsColors.LavenderBg)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Button(
                onClick = {
                    val lastEnd = afternoonSessions.maxOfOrNull { it.endMinutes } ?: (13 * 60 + 30)
                    val start = lastEnd.coerceAtMost(21 * 60)
                    val end = (start + 60).coerceAtMost(22 * 60 + 30)
                    editingSession = SessionEntity(
                        code = "S${sessions.size + 1}",
                        label = x.settingsNewSessionLabel,
                        period = if (start < 12 * 60 + 30) "MATIN" else "APRES_MIDI",
                        startMinutes = start,
                        endMinutes = end,
                        activeDaysCsv = "1,2,3,4,5",
                        displayOrder = sessions.size + 1
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("add_schedule_session_btn")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(AbsColors.PurpleDeep, AbsColors.PurplePrimary, AbsColors.PurpleBright)
                            ),
                            shape = RoundedCornerShape(50)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = x.scheduleAddSessionBtn,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = AbsColors.CardWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text(x.scheduleResetDialogTitle, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary) },
            text = { Text(x.scheduleResetDialogBody, color = AbsColors.TextSecondary, fontSize = 13.5.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDefaultSchedule()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary)
                ) { Text(x.rcConfirmBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) }
            }
        )
    }

    editingSession?.let { ses ->
        SessionEditorDialog(
            session = ses,
            onDismiss = { editingSession = null },
            onSave = { updated ->
                onSaveSession(updated)
                editingSession = null
            },
            onDelete = if (ses.id != 0) {
                {
                    onDeleteSession(ses)
                    editingSession = null
                }
            } else null
        )
    }
}

@Composable
private fun ScheduleBlockTile(
    title: String,
    range: String,
    countLabel: String,
    gradient: Brush,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = range,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = countLabel,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ScheduleSectionHeader(
    title: String,
    subtitle: String,
    accentColor: Color,
    accentBg: Color,
    onAdd: () -> Unit
) {
    val x = LocalAbsenceExtraStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Column {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AbsColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = AbsColors.TextSecondary
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = accentBg,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onAdd)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = x.scheduleAddSessionBtn, tint = accentColor, modifier = Modifier.size(16.dp))
                Text(text = x.settingsAddBtn, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = accentColor)
            }
        }
    }
}

@Composable
private fun EmptyScheduleBlockCard(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            fontSize = 12.5.sp,
            color = AbsColors.TextSecondary,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun ScheduleSessionCard(
    session: SessionEntity,
    accentColor: Color,
    accentBg: Color,
    dayLabels: List<String>,
    onEdit: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val activeDayNames = remember(session.activeDaysCsv, dayLabels) {
        session.activeDaysCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .sorted()
            .joinToString(" • ") { dayLabels[it - 1] }
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AbsColors.CardWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("schedule_session_card_${session.code}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (session.isEnabled) accentBg else AbsColors.GraySoft
            ) {
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = session.code,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (session.isEnabled) accentColor else AbsColors.GrayDark
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = session.timeRangeFormatted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (session.isEnabled) AbsColors.TextPrimary else AbsColors.TextSecondary
                )
                Text(
                    text = session.label,
                    fontSize = 12.sp,
                    color = AbsColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeDayNames.isNotBlank()) {
                    Text(
                        text = activeDayNames,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = LocalAbsenceExtraStrings.current.editDesc,
                    tint = AbsColors.PurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Switch(
                checked = session.isEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = AbsColors.PurplePrimary,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = AbsColors.LavenderSurface,
                    uncheckedBorderColor = AbsColors.LavenderBorder
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionEditorDialog(
    session: SessionEntity,
    onDismiss: () -> Unit,
    onSave: (SessionEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current

    var code by remember(session.id, session.code) { mutableStateOf(session.code) }
    var label by remember(session.id, session.label) { mutableStateOf(session.label) }
    var period by remember(session.id, session.period) { mutableStateOf(session.period) }
    var startHour by remember(session.id, session.startMinutes) { mutableIntStateOf(session.startMinutes / 60) }
    var startMin by remember(session.id, session.startMinutes) { mutableIntStateOf(session.startMinutes % 60) }
    var endHour by remember(session.id, session.endMinutes) { mutableIntStateOf(session.endMinutes / 60) }
    var endMin by remember(session.id, session.endMinutes) { mutableIntStateOf(session.endMinutes % 60) }
    var selectedDays by remember(session.id, session.activeDaysCsv) {
        mutableStateOf(
            session.activeDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
        )
    }

    val startTotal = startHour * 60 + startMin
    val endTotal = endHour * 60 + endMin
    val isValidRange = endTotal > startTotal && code.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbsColors.CardWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = x.scheduleEditSessionTitle,
                fontWeight = FontWeight.ExtraBold,
                color = AbsColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(x.settingsCodeField) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AbsColors.PurplePrimary,
                        unfocusedBorderColor = AbsColors.LavenderBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(x.settingsLabelField) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AbsColors.PurplePrimary,
                        unfocusedBorderColor = AbsColors.LavenderBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(x.schedulePeriodLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AbsColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("MATIN" to x.scheduleMorningHeader, "APRES_MIDI" to x.scheduleAfternoonHeader).forEach { (pCode, pLbl) ->
                        val active = period == pCode
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) AbsColors.PurplePrimary else AbsColors.LavenderSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { period = pCode }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = pLbl,
                                    color = if (active) Color.White else AbsColors.TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = AbsColors.LavenderBorder.copy(alpha = 0.7f))

                TimeStepperRow(
                    label = x.scheduleStartLabel,
                    hour = startHour,
                    minute = startMin,
                    onHourChange = { startHour = it },
                    onMinuteChange = { startMin = it }
                )

                TimeStepperRow(
                    label = x.scheduleEndLabel,
                    hour = endHour,
                    minute = endMin,
                    onHourChange = { endHour = it },
                    onMinuteChange = { endMin = it }
                )

                if (endTotal <= startTotal) {
                    Text(
                        text = x.scheduleInvalidRangeError,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AbsColors.RedDark
                    )
                }

                HorizontalDivider(color = AbsColors.LavenderBorder.copy(alpha = 0.7f))

                Text(x.scheduleDaysLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AbsColors.TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..7).forEach { dayNum ->
                        val active = dayNum in selectedDays
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) AbsColors.PurplePrimary else AbsColors.LavenderSurface,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedDays = if (active && selectedDays.size > 1) {
                                        selectedDays - dayNum
                                    } else {
                                        selectedDays + dayNum
                                    }
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = x.scheduleDayShortLabels[dayNum - 1],
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) Color.White else AbsColors.TextSecondary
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
                    val safeDays = selectedDays.sorted().ifEmpty { listOf(1, 2, 3, 4, 5) }.joinToString(",")
                    onSave(
                        session.copy(
                            code = code.trim(),
                            label = label.trim().ifBlank { code.trim() },
                            period = period,
                            startMinutes = startTotal,
                            endMinutes = endTotal,
                            activeDaysCsv = safeDays
                        )
                    )
                },
                enabled = isValidRange,
                colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary)
            ) { Text(s.save) }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = x.deleteDesc, tint = AbsColors.RedDark)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

@Composable
private fun TimeStepperRow(
    label: String,
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AbsColors.PurpleSoft,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onHourChange((hour + 23) % 24) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("−", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.PurplePrimary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbsColors.LavenderSurface,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder)
                ) {
                    Text(
                        text = "%02d:%02d".format(hour, minute),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.PurpleDeep,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = AbsColors.PurpleSoft,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onHourChange((hour + 1) % 24) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.PurplePrimary)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 15, 30, 45).forEach { m ->
                val selected = minute == m
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) AbsColors.PurplePrimary else AbsColors.CardWhite,
                    border = if (selected) null else BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onMinuteChange(m) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ":%02d".format(m),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) Color.White else AbsColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
