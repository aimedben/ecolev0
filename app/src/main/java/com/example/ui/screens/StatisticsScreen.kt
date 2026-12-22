package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cast.CastConnectionState
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.CustomMealItemEntity
import com.example.data.local.entity.MealPlanEntity
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.ui.components.CanteenHeaderActionButton
import com.example.ui.components.CanteenQuickInsightsCard
import com.example.ui.components.CanteenSoftBackdrop
import com.example.ui.components.CanteenSoftBarChartCard
import com.example.ui.components.CanteenSoftColors
import com.example.ui.components.CanteenSoftKpiCard
import com.example.ui.components.CanteenWaveHeader
import com.example.ui.components.MealThumbImage
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.theme.HorizonBreakpoints
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.TvStatisticsPayload
import java.util.Calendar
import java.util.Locale

@Composable
fun StatisticsScreen(
    classes: List<SchoolClassEntity>,
    students: List<StudentEntity>,
    allAttendance: List<AttendanceEntity>,
    weeklyMeals: List<MealPlanEntity>,
    castState: CastConnectionState = CastConnectionState(),
    isStatisticsCastActive: Boolean = false,
    onCastToTv: (TvStatisticsPayload) -> Unit = {},
    onRefreshCastPayload: (TvStatisticsPayload) -> Unit = {},
    isTabActive: Boolean = true,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    var latestPayload by remember { mutableStateOf<TvStatisticsPayload?>(null) }
    var openPickerSignal by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isPhone = HorizonBreakpoints.isPhoneWidth(maxWidth)
        val hPad = if (isPhone) 14.dp else 24.dp
        val isCastConnected = castState.connectedDevice != null

        CanteenSoftBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                CanteenWaveHeader(
                    title = strings.statisticsTitle,
                    subtitle = "Suivez votre activité",
                    icon = Icons.Rounded.BarChart,
                    applyStatusBarPadding = true,
                    onIconClick = onOpenMenu,
                    iconContentDescription = if (onOpenMenu != null) strings.mainMenuDesc else strings.statisticsTitle,
                    trailingActions = {
                        CanteenHeaderActionButton(
                            icon = if (isCastConnected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                            contentDescription = if (isCastConnected && isStatisticsCastActive) {
                                strings.directorCastLiveStatus
                            } else {
                                strings.directorCastToTvButton
                            },
                            onClick = { latestPayload?.let { onCastToTv(it) } },
                            enabled = latestPayload != null,
                            isActive = isCastConnected && isStatisticsCastActive,
                            testTag = "statistics_cast_tv_button"
                        )
                        CanteenHeaderActionButton(
                            icon = Icons.Rounded.CalendarMonth,
                            contentDescription = strings.statsPickDateButton,
                            onClick = { openPickerSignal++ }
                        )
                    }
                )

                DetailedStatisticsSection(
                    classes = classes,
                    students = students,
                    allAttendance = allAttendance,
                    weeklyMeals = weeklyMeals,
                    isPhone = isPhone,
                    openPickerSignal = openPickerSignal,
                    onPayloadUpdated = { payload ->
                        latestPayload = payload
                        if (isTabActive && isCastConnected && isStatisticsCastActive) {
                            onRefreshCastPayload(payload)
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = hPad)
                        .padding(top = 2.dp, bottom = if (isPhone) 104.dp else 28.dp)
                        .then(if (isPhone) Modifier else Modifier.navigationBarsPadding())
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailedStatisticsSection(
    classes: List<SchoolClassEntity>,
    students: List<StudentEntity>,
    allAttendance: List<AttendanceEntity>,
    weeklyMeals: List<MealPlanEntity>,
    isPhone: Boolean,
    openPickerSignal: Int = 0,
    onPayloadUpdated: (TvStatisticsPayload) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val locale = remember(strings.languageCode) { MainViewModel.localeForLanguage(strings.languageCode) }

    var selectedFilter by remember { mutableStateOf(StatsPeriodFilter.WEEK) }
    var anchorMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var customStartMillis by remember { mutableStateOf<Long?>(null) }
    var customEndMillis by remember { mutableStateOf<Long?>(null) }
    var showSingleDatePicker by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }
    var selectedMealCategoryTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(openPickerSignal) {
        if (openPickerSignal > 0) {
            if (selectedFilter == StatsPeriodFilter.CUSTOM) {
                showRangePicker = true
            } else {
                showSingleDatePicker = true
            }
        }
    }

    val range = remember(
        selectedFilter,
        anchorMillis,
        customStartMillis,
        customEndMillis,
        locale,
        strings.statsQuarterFmt
    ) {
        StatisticsAggregator.computePeriodRange(
            filter = selectedFilter,
            anchorMillis = anchorMillis,
            customStartMillis = customStartMillis,
            customEndMillis = customEndMillis,
            locale = locale,
            quarterFmt = strings.statsQuarterFmt
        )
    }

    val placeholderStats = remember(range) {
        StatsComputationResult(
            range = range,
            filteredRecords = emptyList(),
            totalCheckIns = 0,
            activeDaysCount = 0,
            averageAttendanceRatePercent = 0,
            facialCount = 0,
            qrCount = 0,
            manualCount = 0,
            dailyBars = emptyList(),
            classConsumption = emptyList(),
            mainDishChoices = emptyList(),
            sideDishChoices = emptyList(),
            dessertChoices = emptyList()
        )
    }
    val stats by produceState(
        initialValue = placeholderStats,
        selectedFilter, range, classes, students, allAttendance, weeklyMeals, locale
    ) {
        value = withContext(Dispatchers.Default) {
            StatisticsAggregator.computeStats(
                filter = selectedFilter,
                range = range,
                classes = classes,
                students = students,
                allAttendance = allAttendance,
                weeklyMeals = weeklyMeals,
                locale = locale
            )
        }
    }

    val activeStudentCount = remember(students) { students.count { it.isActive } }
    val tvStatisticsPayload = remember(range.displayLabel, stats, activeStudentCount) {
        val absentEstimate = if (activeStudentCount > 0 && stats.activeDaysCount <= 1) {
            (activeStudentCount - stats.totalCheckIns).coerceAtLeast(0)
        } else if (activeStudentCount > 0) {
            ((activeStudentCount * (100 - stats.averageAttendanceRatePercent)) / 100).coerceAtLeast(0)
        } else {
            0
        }
        TvStatisticsPayload(
            periodLabel = range.displayLabel,
            totalMealsServed = stats.totalCheckIns,
            absentCount = absentEstimate,
            attendanceRate = stats.averageAttendanceRatePercent,
            activeDaysCount = stats.activeDaysCount,
            biometricCount = stats.facialCount,
            qrBadgeCount = stats.qrCount,
            manualCount = stats.manualCount,
            classLines = stats.classConsumption.take(6).map { cls ->
                "${cls.className}|${cls.servingsCount}|${cls.sharePercent}"
            },
            trendBars = stats.dailyBars.takeLast(10).map { bar ->
                "${bar.label}|${bar.count}"
            },
            topMeals = stats.mainDishChoices.take(4).map { dish ->
                "${dish.name}|${dish.count}|${dish.percentage}"
            }
        )
    }

    LaunchedEffect(tvStatisticsPayload) {
        onPayloadUpdated(tvStatisticsPayload)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isPhone) 14.dp else 18.dp)
    ) {
        // 1. Capsule Period Filter Bar (Jour / Semaine / Mois / Trimestre / Année / Personnalisé)
        val filterItems = listOf(
            Triple(StatsPeriodFilter.DAY, strings.statsFilterDay, Icons.Rounded.CalendarMonth),
            Triple(StatsPeriodFilter.WEEK, strings.statsFilterWeek, Icons.Rounded.DateRange),
            Triple(StatsPeriodFilter.MONTH, strings.statsFilterMonth, Icons.Rounded.BarChart),
            Triple(StatsPeriodFilter.QUARTER, strings.statsFilterQuarter, Icons.Rounded.EventAvailable),
            Triple(StatsPeriodFilter.YEAR, strings.statsFilterYear, Icons.AutoMirrored.Rounded.TrendingUp),
            Triple(StatsPeriodFilter.CUSTOM, strings.statsFilterCustom, Icons.Rounded.DateRange)
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CanteenSoftColors.CardWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterItems.forEach { (filter, label, icon) ->
                    val isSelected = selectedFilter == filter
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else CanteenSoftColors.TextPrimary,
                        label = "filterText"
                    )
                    val bgModifier = if (isSelected) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(CanteenSoftColors.OrangePrimary, CanteenSoftColors.OrangeSecondary)
                            )
                        )
                    } else {
                        Modifier.background(Color.Transparent)
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .then(bgModifier)
                            .testTag("stats_filter_${filter.name.lowercase(Locale.US)}")
                            .clickable {
                                selectedFilter = filter
                                if (filter == StatsPeriodFilter.CUSTOM && customStartMillis == null) {
                                    showRangePicker = true
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 2. Centered Pill Date Navigator (<  [cal] Du 01/12 au 07/12/2026  >)
        Surface(
            shape = RoundedCornerShape(50),
            color = CanteenSoftColors.CardWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (selectedFilter != StatsPeriodFilter.CUSTOM) {
                    IconButton(
                        onClick = {
                            anchorMillis = StatisticsAggregator.shiftPeriodAnchor(selectedFilter, anchorMillis, -1)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stats_prev_period")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CanteenSoftColors.PeachSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = strings.statsPrevPeriodDesc,
                                tint = CanteenSoftColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("stats_pick_period_button")
                        .clickable {
                            if (selectedFilter == StatsPeriodFilter.CUSTOM) {
                                showRangePicker = true
                            } else {
                                showSingleDatePicker = true
                            }
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selectedFilter == StatsPeriodFilter.CUSTOM) {
                            Icons.Rounded.DateRange
                        } else {
                            Icons.Rounded.CalendarMonth
                        },
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = range.displayLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CanteenSoftColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selectedFilter != StatsPeriodFilter.CUSTOM) {
                    IconButton(
                        onClick = {
                            anchorMillis = StatisticsAggregator.shiftPeriodAnchor(selectedFilter, anchorMillis, +1)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stats_next_period")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CanteenSoftColors.PeachSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = strings.statsNextPeriodDesc,
                                tint = CanteenSoftColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(10.dp))
                }
            }
        }

        // Quick Quarter pills when Trimestre is active
        if (selectedFilter == StatsPeriodFilter.QUARTER) {
            val anchorCal = remember(anchorMillis) {
                Calendar.getInstance().apply { timeInMillis = anchorMillis }
            }
            val currentYear = anchorCal.get(Calendar.YEAR)
            val activeQ = (anchorCal.get(Calendar.MONTH) / 3) + 1
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..4).forEach { q ->
                    val isQSelected = q == activeQ
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isQSelected) CanteenSoftColors.OrangePrimary else CanteenSoftColors.CardWhite,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                val nextCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, currentYear)
                                    set(Calendar.MONTH, (q - 1) * 3)
                                    set(Calendar.DAY_OF_MONTH, 1)
                                }
                                anchorMillis = nextCal.timeInMillis
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(locale, strings.statsQuarterFmt, q, currentYear),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isQSelected) Color.White else CanteenSoftColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3. Responsive Soft UI KPI Grid (2 cols on mobile, 4 cols on wide/desktop)
        val totalPeriodRecords = stats.totalCheckIns.coerceAtLeast(1)
        val facialPct = if (stats.totalCheckIns == 0) 0 else (stats.facialCount * 100) / totalPeriodRecords
        val qrPct = if (stats.totalCheckIns == 0) 0 else (stats.qrCount * 100) / totalPeriodRecords
        val manualPct = if (stats.totalCheckIns == 0) 0 else (stats.manualCount * 100) / totalPeriodRecords

        val kpiMealsTrend = if (stats.totalCheckIns > 0) "↑ +${stats.totalCheckIns}" else "→ 0%"
        val kpiRateTrend = if (stats.averageAttendanceRatePercent > 0) "↑ ${stats.averageAttendanceRatePercent}%" else "→ 0%"
        val kpiDaysTrend = if (stats.activeDaysCount > 0) "↑ +${stats.activeDaysCount}j" else "→ 0%"
        val kpiFaceTrend = if (facialPct > 0) "↑ $facialPct%" else "→ 0%"

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideGrid = maxWidth >= 640.dp
            if (isWideGrid) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CanteenSoftKpiCard(
                        value = "${stats.totalCheckIns}",
                        label = strings.statsTotalMealsServedLabel,
                        icon = Icons.Rounded.Restaurant,
                        pastelBg = CanteenSoftColors.PeachLight,
                        accentColor = CanteenSoftColors.OrangePrimary,
                        trendText = kpiMealsTrend,
                        modifier = Modifier.weight(1f)
                    )
                    CanteenSoftKpiCard(
                        value = "${stats.averageAttendanceRatePercent}%",
                        label = strings.statsAverageRateLabel,
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        pastelBg = CanteenSoftColors.GreenPastel,
                        accentColor = CanteenSoftColors.GreenAccent,
                        trendText = kpiRateTrend,
                        modifier = Modifier.weight(1f)
                    )
                    CanteenSoftKpiCard(
                        value = "${stats.activeDaysCount}",
                        label = String.format(locale, strings.statsActiveDaysFmt, stats.activeDaysCount),
                        icon = Icons.Rounded.EventAvailable,
                        pastelBg = CanteenSoftColors.PeachLight,
                        accentColor = CanteenSoftColors.OrangeSecondary,
                        trendText = kpiDaysTrend,
                        modifier = Modifier.weight(1f)
                    )
                    CanteenSoftKpiCard(
                        value = "${stats.facialCount} ($facialPct%)",
                        label = strings.methodStatFacial,
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        pastelBg = CanteenSoftColors.PurplePastel,
                        accentColor = CanteenSoftColors.PurpleAccent,
                        trendText = kpiFaceTrend,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CanteenSoftKpiCard(
                            value = "${stats.totalCheckIns}",
                            label = strings.statsTotalMealsServedLabel,
                            icon = Icons.Rounded.Restaurant,
                            pastelBg = CanteenSoftColors.PeachLight,
                            accentColor = CanteenSoftColors.OrangePrimary,
                            trendText = kpiMealsTrend,
                            modifier = Modifier.weight(1f)
                        )
                        CanteenSoftKpiCard(
                            value = "${stats.averageAttendanceRatePercent}%",
                            label = strings.statsAverageRateLabel,
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            pastelBg = CanteenSoftColors.GreenPastel,
                            accentColor = CanteenSoftColors.GreenAccent,
                            trendText = kpiRateTrend,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CanteenSoftKpiCard(
                            value = "${stats.activeDaysCount}",
                            label = String.format(locale, strings.statsActiveDaysFmt, stats.activeDaysCount),
                            icon = Icons.Rounded.EventAvailable,
                            pastelBg = CanteenSoftColors.PeachLight,
                            accentColor = CanteenSoftColors.OrangeSecondary,
                            trendText = kpiDaysTrend,
                            modifier = Modifier.weight(1f)
                        )
                        CanteenSoftKpiCard(
                            value = "${stats.facialCount} ($facialPct%)",
                            label = strings.methodStatFacial,
                            icon = Icons.Rounded.FaceRetouchingNatural,
                            pastelBg = CanteenSoftColors.PurplePastel,
                            accentColor = CanteenSoftColors.PurpleAccent,
                            trendText = kpiFaceTrend,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4–6. Adaptive single-column (phone) vs two-column (tablet) Soft UI dashboard panels
        if (!isPhone) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                CanteenSoftBarChartCard(
                    title = strings.statsDailyBreakdownTitle,
                    bars = stats.dailyBars,
                    emptyMessage = strings.statsNoPeriodRecords,
                    isPhone = false,
                    modifier = Modifier.weight(1.45f)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val topBar = stats.dailyBars.maxByOrNull { it.count }?.takeIf { it.count > 0 }
                    val topClass = stats.classConsumption.maxByOrNull { it.servingsCount }?.takeIf { it.servingsCount > 0 }
                    val insightHeadline = if (stats.totalCheckIns == 0) {
                        "Aucune activité notable cette période"
                    } else if (topBar != null) {
                        "Pic le ${topBar.label} (${topBar.count} repas)"
                    } else {
                        "${stats.totalCheckIns} repas servis sur la période"
                    }
                    val insightDescription = if (stats.totalCheckIns == 0) {
                        "Commencez à utiliser l'application pour voir vos statistiques !"
                    } else if (topClass != null) {
                        "Classe la plus active : ${topClass.className} (${topClass.sharePercent}%). Taux moyen : ${stats.averageAttendanceRatePercent}%."
                    } else {
                        "Taux moyen de fréquentation : ${stats.averageAttendanceRatePercent}% sur ${stats.activeDaysCount} jour(s) actif(s)."
                    }
                    CanteenQuickInsightsCard(
                        title = "Aperçus rapides",
                        headline = insightHeadline,
                        description = insightDescription,
                        isPhone = false
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CanteenSoftKpiCard(
                            value = "${stats.qrCount}",
                            label = strings.methodStatQr,
                            icon = Icons.Rounded.QrCode2,
                            pastelBg = CanteenSoftColors.GreenPastel,
                            accentColor = CanteenSoftColors.GreenAccent,
                            trendText = "→ $qrPct%",
                            modifier = Modifier.weight(1f)
                        )
                        CanteenSoftKpiCard(
                            value = "${stats.manualCount}",
                            label = strings.methodStatManual,
                            icon = Icons.Rounded.TouchApp,
                            pastelBg = CanteenSoftColors.PeachSoft,
                            accentColor = CanteenSoftColors.OrangeSecondary,
                            trendText = "→ $manualPct%",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            CanteenSoftBarChartCard(
                title = strings.statsDailyBreakdownTitle,
                bars = stats.dailyBars,
                emptyMessage = strings.statsNoPeriodRecords,
                isPhone = true
            )

            val topBar = stats.dailyBars.maxByOrNull { it.count }?.takeIf { it.count > 0 }
            val topClass = stats.classConsumption.maxByOrNull { it.servingsCount }?.takeIf { it.servingsCount > 0 }
            val insightHeadline = if (stats.totalCheckIns == 0) {
                "Aucune activité notable cette période"
            } else if (topBar != null) {
                "Pic le ${topBar.label} (${topBar.count} repas)"
            } else {
                "${stats.totalCheckIns} repas servis sur la période"
            }
            val insightDescription = if (stats.totalCheckIns == 0) {
                "Commencez à utiliser l'application pour voir vos statistiques !"
            } else if (topClass != null) {
                "Classe la plus active : ${topClass.className} (${topClass.sharePercent}%). Taux moyen : ${stats.averageAttendanceRatePercent}%."
            } else {
                "Taux moyen de fréquentation : ${stats.averageAttendanceRatePercent}% sur ${stats.activeDaysCount} jour(s) actif(s)."
            }

            CanteenQuickInsightsCard(
                title = "Aperçus rapides",
                headline = insightHeadline,
                description = insightDescription,
                isPhone = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CanteenSoftKpiCard(
                    value = "${stats.qrCount}",
                    label = strings.methodStatQr,
                    icon = Icons.Rounded.QrCode2,
                    pastelBg = CanteenSoftColors.GreenPastel,
                    accentColor = CanteenSoftColors.GreenAccent,
                    trendText = "→ $qrPct%",
                    modifier = Modifier.weight(1f)
                )
                CanteenSoftKpiCard(
                    value = "${stats.manualCount}",
                    label = strings.methodStatManual,
                    icon = Icons.Rounded.TouchApp,
                    pastelBg = CanteenSoftColors.PeachSoft,
                    accentColor = CanteenSoftColors.OrangeSecondary,
                    trendText = "→ $manualPct%",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7. Consommation par classe Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CanteenSoftColors.CardWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(if (isPhone) 16.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CanteenSoftColors.PeachSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = CanteenSoftColors.OrangePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = strings.statsClassConsumptionTitle,
                        fontSize = if (isPhone) 16.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CanteenSoftColors.TextPrimary
                    )
                }

                if (stats.classConsumption.isEmpty()) {
                    Text(
                        text = strings.statsNoPeriodRecords,
                        fontSize = 13.5.sp,
                        color = CanteenSoftColors.TextSecondary
                    )
                } else {
                    stats.classConsumption.forEach { clsStat ->
                        val teacherSuffix = clsStat.teacherName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${clsStat.className}$teacherSuffix",
                                    fontWeight = FontWeight.SemiBold,
                                    color = CanteenSoftColors.TextPrimary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(CanteenSoftColors.PeachSoft)
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = String.format(
                                            locale,
                                            strings.statsClassMealsCountFmt,
                                            clsStat.servingsCount,
                                            clsStat.sharePercent
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = CanteenSoftColors.OrangePrimary,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (clsStat.sharePercent / 100f).coerceIn(0f, 1f) },
                                color = CanteenSoftColors.OrangePrimary,
                                trackColor = CanteenSoftColors.PeachLight.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }

        // 8. Choix des repas servis Card (Plats principaux / 2èmes plats / Desserts)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CanteenSoftColors.CardWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(if (isPhone) 16.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CanteenSoftColors.PeachSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestaurantMenu,
                            contentDescription = null,
                            tint = CanteenSoftColors.OrangePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = strings.statsMealChoicesTitle,
                        fontSize = if (isPhone) 16.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CanteenSoftColors.TextPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val courseTabs = listOf(
                        strings.statsMainDishesSection,
                        strings.statsSidesSection,
                        strings.statsDessertsSection
                    )
                    courseTabs.forEachIndexed { idx, tabLabel ->
                        val selected = selectedMealCategoryTab == idx
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) CanteenSoftColors.OrangePrimary
                                    else CanteenSoftColors.PeachSoft
                                )
                                .testTag("stats_meals_tab_$idx")
                                .clickable { selectedMealCategoryTab = idx }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else CanteenSoftColors.TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                HorizontalDivider(color = CanteenSoftColors.ChartGrid)

                val activeChoices = when (selectedMealCategoryTab) {
                    1 -> stats.sideDishChoices
                    2 -> stats.dessertChoices
                    else -> stats.mainDishChoices
                }

                if (activeChoices.isEmpty()) {
                    Text(
                        text = strings.statsNoPeriodRecords,
                        fontSize = 13.5.sp,
                        color = CanteenSoftColors.TextSecondary
                    )
                } else {
                    activeChoices.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MealThumbImage(
                                photoUri = item.photoUri,
                                styleKey = item.styleKey,
                                contentDescription = item.name,
                                size = 46.dp,
                                isDessert = item.category == CustomMealItemEntity.CATEGORY_DESSERT,
                                dessertKeyOrName = item.name,
                                isSide = item.category == CustomMealItemEntity.CATEGORY_SIDE,
                                sideKeyOrName = item.name
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CanteenSoftColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${String.format(locale, strings.statsServingsCountFmt, item.count)} (${item.percentage}%)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CanteenSoftColors.OrangePrimary,
                                        maxLines = 1
                                    )
                                }
                                val barColor = when (item.category) {
                                    CustomMealItemEntity.CATEGORY_SIDE -> CanteenSoftColors.GreenAccent
                                    CustomMealItemEntity.CATEGORY_DESSERT -> CanteenSoftColors.PurpleAccent
                                    else -> CanteenSoftColors.OrangePrimary
                                }
                                val trackColor = when (item.category) {
                                    CustomMealItemEntity.CATEGORY_SIDE -> CanteenSoftColors.GreenPastel
                                    CustomMealItemEntity.CATEGORY_DESSERT -> CanteenSoftColors.PurplePastel
                                    else -> CanteenSoftColors.PeachLight.copy(alpha = 0.7f)
                                }
                                LinearProgressIndicator(
                                    progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                                    color = barColor,
                                    trackColor = trackColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSingleDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = anchorMillis)
        DatePickerDialog(
            onDismissRequest = { showSingleDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { anchorMillis = it }
                        showSingleDatePicker = false
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        strings.statsApplyRangeButton,
                        fontWeight = FontWeight.Bold,
                        color = CanteenSoftColors.OrangePrimary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSingleDatePicker = false }) {
                    Text(strings.cancelButton, color = CanteenSoftColors.TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showRangePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartMillis ?: range.startMillis,
            initialSelectedEndDateMillis = customEndMillis ?: range.endMillis
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null) {
                            customStartMillis = s
                            customEndMillis = e
                            selectedFilter = StatsPeriodFilter.CUSTOM
                        }
                        showRangePicker = false
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        strings.statsApplyRangeButton,
                        fontWeight = FontWeight.Bold,
                        color = CanteenSoftColors.OrangePrimary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) {
                    Text(strings.cancelButton, color = CanteenSoftColors.TextSecondary)
                }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        text = strings.statsCustomRangeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                },
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}
