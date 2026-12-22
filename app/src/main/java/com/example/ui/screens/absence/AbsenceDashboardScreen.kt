package com.example.ui.screens.absence

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.absence.AbsenceAnalytics
import com.example.absence.AbsenceDashboardKpis
import com.example.absence.AtRiskStudentItem
import com.example.absence.ClassCallCardUi
import com.example.absence.LevelSummaryStats
import com.example.absence.TrendDayPoint
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.absence.LevelEntity
import com.example.ui.viewmodel.AbsencePeriodFilter
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AbsenceDashboardScreen(
    selectedDateKey: String,
    periodFilter: AbsencePeriodFilter,
    dateRange: Pair<String, String>,
    levels: List<LevelEntity>,
    classes: List<SchoolClassEntity>,
    levelFilter: String?,
    classFilter: String?,
    kpis: AbsenceDashboardKpis,
    trendPoints: List<TrendDayPoint>,
    levelSummaries: List<LevelSummaryStats>,
    classCards: List<ClassCallCardUi>,
    atRiskStudents: List<AtRiskStudentItem> = emptyList(),
    onChangePeriod: (AbsencePeriodFilter) -> Unit,
    onChangeLevelFilter: (String?) -> Unit,
    onChangeClassFilter: (String?) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onQuickOpenRollCall: () -> Unit,
    onQuickOpenLate: () -> Unit,
    onQuickOpenSms: () -> Unit,
    onQuickOpenStats: () -> Unit = onQuickOpenLate,
    onQuickOpenSettings: () -> Unit = onQuickOpenSms,
    onOpenStudent: (Int) -> Unit = {}
) {
    val s = LocalAbsenceStrings.current
    var showFilters by remember { mutableStateOf(false) }
    var showCharts by remember { mutableStateOf(false) }

    val formattedDayLabel = remember(selectedDateKey, s.languageCode) {
        s.formatShortDay(selectedDateKey)
    }
    val totalClasses = (kpis.completedCallsCount + kpis.pendingCallsCount).coerceAtLeast(classes.size)
    val topAbsentClasses = remember(classCards) {
        classCards.filter { it.absentCount > 0 }.sortedByDescending { it.absentCount }.take(5)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AbsPurpleWaveBackdrop(modifier = Modifier.fillMaxSize())

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (isWide) 24.dp else 14.dp,
                    vertical = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Crisp white single-line pill date selector matching mockup
                item {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .clickable { showFilters = !showFilters }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = onPreviousDay) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.prevDay, tint = AbsColors.PurpleDark)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AbsColors.PurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = AbsColors.PurplePrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = s.formatDateKey(selectedDateKey),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AbsColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onNextDay) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.nextDay, tint = AbsColors.PurpleDark)
                            }
                        }
                    }
                }

                // Expandable period / level / class filters
                item {
                    AnimatedVisibility(visible = showFilters) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AbsencePeriodFilter.entries.forEach { pf ->
                                    FilterChip(
                                        selected = periodFilter == pf,
                                        onClick = { onChangePeriod(pf) },
                                        label = { Text(pf.localizedLabel(s.isArabic)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AbsColors.PurplePrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = levelFilter == null,
                                    onClick = { onChangeLevelFilter(null) },
                                    label = { Text(s.allLevels) }
                                )
                                levels.forEach { lvl ->
                                    FilterChip(
                                        selected = levelFilter == lvl.code,
                                        onClick = { onChangeLevelFilter(if (levelFilter == lvl.code) null else lvl.code) },
                                        label = { Text(lvl.code) }
                                    )
                                }
                            }
                            val filteredClasses = if (levelFilter == null) classes else classes.filter {
                                AbsenceAnalytics.resolveLevelCode(it) == levelFilter
                            }
                            if (filteredClasses.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = classFilter == null,
                                        onClick = { onChangeClassFilter(null) },
                                        label = { Text(s.allClasses) }
                                    )
                                    filteredClasses.forEach { cls ->
                                        FilterChip(
                                            selected = classFilter == cls.name,
                                            onClick = { onChangeClassFilter(if (classFilter == cls.name) null else cls.name) },
                                            label = { Text(cls.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Exact 3x2 Vibrant Solid KPI Tiles matching reference mockup
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SolidKpiTile(
                                value = "${kpis.totalStudents}",
                                label = s.kpiStudents,
                                subLabel = null,
                                icon = Icons.Rounded.Groups,
                                gradient = Brush.verticalGradient(listOf(Color(0xFFFFB23F), Color(0xFFF27B08))),
                                useWhiteCircleBadge = false,
                                iconTint = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.presentCount}",
                                label = s.kpiPresent,
                                subLabel = if (kpis.attendanceRatePercent > 0) "(${kpis.attendanceRatePercent}%)" else null,
                                icon = Icons.Rounded.CheckCircle,
                                gradient = Brush.verticalGradient(listOf(Color(0xFF4AD35B), Color(0xFF169D3F))),
                                useWhiteCircleBadge = true,
                                iconTint = Color(0xFF1FA643),
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.absentCount}",
                                label = s.kpiAbsent,
                                subLabel = null,
                                icon = Icons.Rounded.Close,
                                gradient = Brush.verticalGradient(listOf(Color(0xFFFF595E), Color(0xFFDF2935))),
                                useWhiteCircleBadge = true,
                                iconTint = Color(0xFFDF2935),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SolidKpiTile(
                                value = "${kpis.justifiedCount}",
                                label = s.kpiJustified,
                                subLabel = null,
                                icon = Icons.Outlined.Schedule,
                                gradient = Brush.verticalGradient(listOf(Color(0xFFCDE128), Color(0xFF81B61A))),
                                useWhiteCircleBadge = false,
                                iconTint = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.lateCount}",
                                label = s.kpiLate,
                                subLabel = null,
                                icon = Icons.Rounded.Groups,
                                gradient = Brush.verticalGradient(listOf(Color(0xFF2ED4DC), Color(0xFF0A93AC))),
                                useWhiteCircleBadge = false,
                                iconTint = Color.White,
                                onClick = onQuickOpenLate,
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.completedCallsCount}/$totalClasses",
                                label = s.kpiClassesOk,
                                subLabel = null,
                                icon = Icons.Rounded.School,
                                gradient = Brush.verticalGradient(listOf(Color(0xFF8E55FF), Color(0xFF5323CC))),
                                useWhiteCircleBadge = false,
                                iconTint = Color.White,
                                onClick = onQuickOpenRollCall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Alert Banner: Pending calls
                if (kpis.pendingCallsCount > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AbsColors.RedSoft,
                            border = BorderStroke(1.dp, AbsColors.RedSolid.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onQuickOpenRollCall)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = AbsColors.RedSolid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = String.format(s.locale, s.pendingCallsAlert, kpis.pendingCallsCount),
                                    color = AbsColors.RedDark,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Automatic repeated-absence alerts card
                if (atRiskStudents.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AbsColors.OrangeSoft,
                            border = BorderStroke(1.dp, AbsColors.OrangeSolid.copy(alpha = 0.38f)),
                            modifier = Modifier.fillMaxWidth().testTag("dashboard_repeat_alerts_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(AbsColors.OrangeSolid),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.repeatAlertsTitle,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = AbsColors.TextPrimary
                                        )
                                        Text(
                                            text = String.format(s.locale, s.repeatAlertsSubtitle, atRiskStudents.size),
                                            fontSize = 11.sp,
                                            color = AbsColors.OrangeDark,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                atRiskStudents.take(4).forEach { alert ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AbsColors.CardWhite,
                                        border = BorderStroke(1.dp, AbsColors.OrangeSolid.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenStudent(alert.student.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${alert.student.displayFullName} (${alert.student.className})",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = AbsColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = alert.reason,
                                                    fontSize = 11.sp,
                                                    color = AbsColors.RedDark,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = s.repeatAlertViewStudent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = AbsColors.PurplePrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // "Vue d'ensemble" Donut Card (exact match to screenshot)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AbsColors.CardWhite,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = null,
                                        tint = AbsColors.PurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = s.overviewTitle,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary
                                    )
                                }
                                IconButton(onClick = { showCharts = !showCharts }) {
                                    Icon(
                                        imageVector = if (showCharts) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = s.chartDetailsDesc,
                                        tint = AbsColors.PurplePrimary
                                    )
                                }
                            }

                            DonutBreakdownChart(
                                slices = listOf(
                                    Triple(s.kpiPresent, kpis.presentCount, AbsColors.GreenSolid),
                                    Triple(s.kpiAbsent, kpis.absentCount, AbsColors.RedSolid),
                                    Triple(s.kpiLate, kpis.lateCount, AbsColors.OrangeSolid)
                                ),
                                centerLabel = s.attendanceCenterLabel,
                                centerValue = "${kpis.attendanceRatePercent}%"
                            )

                            AnimatedVisibility(visible = showCharts) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = s.absencesTrend7Days,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AbsColors.TextPrimary
                                    )
                                    SimpleBarTrendChart(
                                        labels = trendPoints.map { it.shortLabel },
                                        values = trendPoints.map { it.absentCount },
                                        barColor = AbsColors.RedSolid
                                    )
                                    Text(
                                        text = s.lateTrendTitle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AbsColors.TextPrimary
                                    )
                                    SimpleLineChart(
                                        labels = trendPoints.map { it.shortLabel },
                                        values = trendPoints.map { it.lateCount },
                                        lineColor = AbsColors.OrangeSolid
                                    )
                                }
                            }
                        }
                    }
                }

                // 3 Bottom Quick Action Tiles matching screenshot
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardBottomTile(
                            label = s.actionRollCall,
                            icon = Icons.Rounded.EventAvailable,
                            tint = AbsColors.PurplePrimary,
                            testTag = "dash_go_call",
                            onClick = onQuickOpenRollCall,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardBottomTile(
                            label = s.actionStats,
                            icon = Icons.Rounded.BarChart,
                            tint = AbsColors.BluePrimary,
                            testTag = "dash_go_stats",
                            onClick = onQuickOpenStats,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardBottomTile(
                            label = s.actionSettings,
                            icon = Icons.Rounded.Settings,
                            tint = AbsColors.GrayDark,
                            testTag = "dash_go_settings",
                            onClick = onQuickOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Optional top absent classes card if data exists
                if (topAbsentClasses.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AbsColors.CardWhite,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = s.topAbsentClasses,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsColors.TextPrimary,
                                    fontSize = 14.sp
                                )
                                topAbsentClasses.forEach { card ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = card.schoolClass.name,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AbsColors.TextPrimary
                                        )
                                        Text(
                                            text = String.format(s.locale, s.absentUnit, card.absentCount),
                                            color = AbsColors.RedDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    if (dateRange.first != dateRange.second) {
                        Text(
                            text = String.format(s.locale, s.periodExcludedNote, s.formatDateKey(dateRange.first), s.formatDateKey(dateRange.second)),
                            fontSize = 11.sp,
                            color = AbsColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun SolidKpiTile(
    value: String,
    label: String,
    subLabel: String?,
    icon: ImageVector,
    gradient: Brush,
    useWhiteCircleBadge: Boolean = false,
    iconTint: Color = Color.White,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        shadowElevation = 5.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (useWhiteCircleBadge) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = value,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.96f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DashboardBottomTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(18.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(25.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = AbsColors.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
