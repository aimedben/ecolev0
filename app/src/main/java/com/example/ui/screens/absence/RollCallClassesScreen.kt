package com.example.ui.screens.absence

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.absence.ClassCallCardUi
import com.example.absence.LevelSummaryStats
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.absence.CallState
import com.example.data.local.entity.absence.SessionEntity

@Composable
fun RollCallClassesScreen(
    selectedDateKey: String,
    sessions: List<SessionEntity>,
    selectedSessionId: Int?,
    levelSummaries: List<LevelSummaryStats>,
    classCards: List<ClassCallCardUi>,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onSelectSession: (Int) -> Unit,
    onOpenClassRollCall: (SchoolClassEntity) -> Unit,
    onOpenQuickScan: (() -> Unit)? = null
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val activeDayOfWeek = remember(selectedDateKey) { AbsenceAnalytics.calendarDayOfWeek(selectedDateKey) }
    val daySessions = remember(sessions, activeDayOfWeek) {
        sessions.filter { it.isActiveOnCalendarDay(activeDayOfWeek) }.ifEmpty { sessions.filter { it.isEnabled } }
    }
    var selectedLevelCode by rememberSaveable { mutableStateOf<String?>(null) }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredClasses = remember(classCards, selectedLevelCode, statusFilter) {
        classCards.filter { card ->
            (selectedLevelCode == null || card.levelCode == selectedLevelCode) &&
                (statusFilter == null || card.callState == statusFilter)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AbsPurpleWaveBackdrop(modifier = Modifier.fillMaxSize())

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = if (isWide) 24.dp else 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick cross-class scan banner (Facial / QR Code)
                if (onOpenQuickScan != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                            shadowElevation = 5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .testTag("abs_quick_scan_banner")
                                .clickable(onClick = onOpenQuickScan)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AbsColors.HeaderGradient)
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = x.scanModeQr,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = x.scanQuickBannerTitle,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = x.scanQuickBannerSubtitle,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.90f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FaceRetouchingNatural,
                                        contentDescription = x.scanModeFacial,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Segmented Status Filter Bar matching the reference mockup top tabs
                item {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AbsSegmentPill(x.rcFilterAll, statusFilter == null, { statusFilter = null })
                            AbsSegmentPill(x.rcFilterCompleted, statusFilter == CallState.COMPLETED, {
                                statusFilter = if (statusFilter == CallState.COMPLETED) null else CallState.COMPLETED
                            })
                            AbsSegmentPill(x.rcFilterInProgress, statusFilter == CallState.IN_PROGRESS, {
                                statusFilter = if (statusFilter == CallState.IN_PROGRESS) null else CallState.IN_PROGRESS
                            })
                            AbsSegmentPill(x.rcFilterOverdue, statusFilter == CallState.OVERDUE, {
                                statusFilter = if (statusFilter == CallState.OVERDUE) null else CallState.OVERDUE
                            })
                        }
                    }
                }

                // Compact Date & Session selector card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateStepperCard(
                                dateKey = selectedDateKey,
                                onPreviousDay = onPreviousDay,
                                onNextDay = onNextDay,
                                onToday = onToday
                            )
                            if (daySessions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    daySessions.forEach { ses ->
                                        val isSel = ses.id == selectedSessionId
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSel) AbsColors.PurplePrimary else AbsColors.PurpleTint,
                                            modifier = Modifier
                                                .heightIn(min = 42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .testTag("session_chip_${ses.code}")
                                                .clickable { onSelectSession(ses.id) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = ses.code,
                                                    color = if (isSel) Color.White else AbsColors.PurpleDark,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    text = ses.timeRangeFormatted,
                                                    color = if (isSel) Color.White.copy(alpha = 0.85f) else AbsColors.TextSecondary,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tinted Level Cards matching mockup
                if (selectedLevelCode == null && statusFilter == null) {
                    if (levelSummaries.isEmpty()) {
                        item {
                            EmptyHintCard(x.rcEmptyClassesHint)
                        }
                    } else {
                        items(levelSummaries.indices.toList()) { idx ->
                            val lvl = levelSummaries[idx]
                            val palette = levelTintPalette(idx)
                            TintedLevelCard(
                                summary = lvl,
                                bgColor = palette.first,
                                accentColor = palette.second,
                                onClick = { selectedLevelCode = lvl.levelCode }
                            )
                        }
                    }
                } else {
                    if (selectedLevelCode != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AbsColors.PurpleTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedLevelCode = null }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = AbsColors.PurpleDark, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = String.format(s.locale, x.rcLevelBackFmt, selectedLevelCode, filteredClasses.size),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.PurpleDark
                                    )
                                }
                            }
                        }
                    }

                    if (filteredClasses.isEmpty()) {
                        item {
                            EmptyHintCard(x.rcNoClassMatch)
                        }
                    } else {
                        items(filteredClasses, key = { it.schoolClass.name }) { card ->
                            StyledClassCallCard(
                                card = card,
                                onClick = { onOpenClassRollCall(card.schoolClass) }
                            )
                        }
                    }
                }

                // Modernized status legend card
                item {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            LegendDotItem(x.rcLegendCompleted, AbsColors.GreenSolid)
                            LegendDotItem(x.rcLegendInProgress, AbsColors.OrangeSolid)
                            LegendDotItem(x.rcLegendOverdue, AbsColors.RedSolid)
                            LegendDotItem(x.rcLegendNotStarted, AbsColors.GraySolid)
                        }
                    }
                }
            }
        }
    }
}

private fun levelTintPalette(index: Int): Pair<Color, Color> = when (index % 4) {
    0 -> AbsColors.BlueSoft to AbsColors.BluePrimary
    1 -> AbsColors.GreenSoft to AbsColors.GreenSolid
    2 -> AbsColors.PurpleTint to AbsColors.RedSolid
    else -> AbsColors.OrangeSoft to AbsColors.OrangeSolid
}

@Composable
private fun AbsSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) AbsColors.PurplePrimary else Color.Transparent,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else AbsColors.TextSecondary,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TintedLevelCard(
    summary: LevelSummaryStats,
    bgColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val progress = if (summary.totalClasses > 0) summary.completedClasses.toFloat() / summary.totalClasses else 0f
    val barColor = when {
        summary.totalClasses > 0 && summary.completedClasses == summary.totalClasses -> AbsColors.GreenSolid
        summary.overdueClasses > 0 -> AbsColors.RedSolid
        summary.inProgressClasses > 0 -> AbsColors.OrangeSolid
        else -> accentColor
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.18f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .testTag("level_card_${summary.levelCode}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = summary.levelLabel,
                tint = accentColor,
                modifier = Modifier.size(34.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = summary.levelLabel.ifBlank { summary.levelCode },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AbsColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format(s.locale, x.rcClassesProgressFmt, summary.completedClasses, summary.totalClasses),
                    fontSize = 12.sp,
                    color = AbsColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = barColor,
                    trackColor = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = x.openDesc,
                tint = AbsColors.TextPrimary.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StyledClassCallCard(
    card: ClassCallCardUi,
    onClick: () -> Unit
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val colors = callStateColors(card.callState, s)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .testTag("class_call_card_${card.schoolClass.name}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.dot)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = card.schoolClass.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AbsColors.TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(14.dp), tint = AbsColors.TextSecondary)
                    Text(
                        text = String.format(s.locale, x.rcClassMetaFmt, card.studentCount, card.presentCount, card.absentCount, card.lateCount),
                        fontSize = 11.sp,
                        color = AbsColors.TextSecondary
                    )
                }
            }
            StatusPillBadge(colors = colors)
        }
    }
}

@Composable
private fun LegendDotItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, color = AbsColors.TextSecondary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyHintCard(text: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AbsColors.PurpleSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = AbsColors.PurplePrimary, modifier = Modifier.size(22.dp))
            }
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AbsColors.TextSecondary, modifier = Modifier.weight(1f))
        }
    }
}
