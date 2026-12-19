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
    onQuickOpenSettings: () -> Unit = onQuickOpenSms
) {
    var showFilters by remember { mutableStateOf(false) }
    var showCharts by remember { mutableStateOf(false) }

    val formattedDayLabel = remember(selectedDateKey) {
        runCatching {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDateKey)!!
            SimpleDateFormat("EEE d MMM yyyy", Locale.FRANCE).format(d).replaceFirstChar { it.uppercase() }
        }.getOrDefault(AbsenceAnalytics.formatDateFrench(selectedDateKey))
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
                // Soft lavender date selector pill matching mockup
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AbsColors.LavenderSurface,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFilters = !showFilters }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(onClick = onPreviousDay) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Jour précédent", tint = AbsColors.PurpleDark)
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AbsColors.PurpleBright.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = AbsColors.PurplePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedDateKey == AbsenceAnalytics.currentDateKey()) "Aujourd'hui" else periodFilter.label,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AbsColors.TextPrimary
                                )
                                Text(
                                    text = formattedDayLabel,
                                    fontSize = 12.sp,
                                    color = AbsColors.TextSecondary
                                )
                            }
                            IconButton(onClick = onNextDay) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Jour suivant", tint = AbsColors.PurpleDark)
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
                                        label = { Text(pf.label) },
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
                                    label = { Text("Tous niveaux") }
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
                                        label = { Text("Toutes classes") }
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

                // Exact 3x2 Vibrant Solid KPI Tiles (matching screenshot)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SolidKpiTile(
                                value = "${kpis.totalStudents}",
                                label = "Élèves",
                                subLabel = null,
                                icon = Icons.Rounded.Groups,
                                gradient = Brush.verticalGradient(listOf(Color(0xFF2196F3), AbsColors.BlueDark)),
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.presentCount}",
                                label = "Présents",
                                subLabel = "(${kpis.attendanceRatePercent}%)",
                                icon = Icons.Rounded.CheckCircle,
                                gradient = Brush.verticalGradient(listOf(Color(0xFF22C55E), AbsColors.GreenDark)),
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.absentCount}",
                                label = "Absents",
                                subLabel = null,
                                icon = Icons.Rounded.Close,
                                gradient = Brush.verticalGradient(listOf(Color(0xFFEF5350), AbsColors.RedDark)),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SolidKpiTile(
                                value = "${kpis.lateCount}",
                                label = "Retards",
                                subLabel = null,
                                icon = Icons.Outlined.Schedule,
                                gradient = Brush.verticalGradient(listOf(Color(0xFFFFA726), AbsColors.OrangeDark)),
                                onClick = onQuickOpenLate,
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.justifiedCount}",
                                label = "Justifiés",
                                subLabel = null,
                                icon = Icons.Rounded.Shield,
                                gradient = Brush.verticalGradient(listOf(Color(0xFF26C6DA), AbsColors.TealDark)),
                                modifier = Modifier.weight(1f)
                            )
                            SolidKpiTile(
                                value = "${kpis.completedCallsCount}/$totalClasses",
                                label = "Classes OK",
                                subLabel = null,
                                icon = Icons.Rounded.School,
                                gradient = Brush.verticalGradient(listOf(AbsColors.PurpleBright, AbsColors.PurpleDark)),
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
                                    text = "${kpis.pendingCallsCount} classe(s) n'ont pas encore fait l'appel",
                                    color = AbsColors.RedDark,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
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
                                        text = "Vue d'ensemble",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary
                                    )
                                }
                                IconButton(onClick = { showCharts = !showCharts }) {
                                    Icon(
                                        imageVector = if (showCharts) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Détails graphiques",
                                        tint = AbsColors.PurplePrimary
                                    )
                                }
                            }

                            DonutBreakdownChart(
                                slices = listOf(
                                    Triple("Présents", kpis.presentCount, AbsColors.GreenSolid),
                                    Triple("Absents", kpis.absentCount, AbsColors.RedSolid),
                                    Triple("Retards", kpis.lateCount, AbsColors.OrangeSolid)
                                ),
                                centerLabel = "Présence",
                                centerValue = "${kpis.attendanceRatePercent}%"
                            )

                            AnimatedVisibility(visible = showCharts) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "Évolution des absences (7 derniers jours)",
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
                                        text = "Évolution des retards",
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
                            label = "Faire l'appel",
                            icon = Icons.Rounded.EventAvailable,
                            tint = AbsColors.PurplePrimary,
                            testTag = "dash_go_call",
                            onClick = onQuickOpenRollCall,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardBottomTile(
                            label = "Statistiques",
                            icon = Icons.Rounded.BarChart,
                            tint = AbsColors.BluePrimary,
                            testTag = "dash_go_stats",
                            onClick = onQuickOpenStats,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardBottomTile(
                            label = "Paramètres",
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
                                    text = "Classes avec le plus d'absences",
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
                                            text = "${card.absentCount} absent(s)",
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
                            text = "Période : ${AbsenceAnalytics.formatDateFrench(dateRange.first)} – ${AbsenceAnalytics.formatDateFrench(dateRange.second)} • Non renseignés exclus des taux.",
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
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.sp,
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
        color = AbsColors.LavenderSurface,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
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
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = AbsColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
