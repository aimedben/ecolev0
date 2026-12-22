package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.HorizonBluePalette
import com.example.ui.components.HorizonCircularCapBadge
import com.example.ui.screens.absence.AbsColors
import com.example.ui.screens.absence.LocalAbsenceStrings
import com.example.ui.screens.absence.absenceStringsForLanguage

data class HubPendingTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
    val onClick: () -> Unit
)

private val HubOrangeStart = Color(0xFFFFC926)
private val HubOrangeMid = Color(0xFFFF8E00)
private val HubOrangeEnd = Color(0xFFFF5500)

private val HubBlueStart = Color(0xFF3CC2FF)
private val HubBlueMid = Color(0xFF0A6EFF)
private val HubBlueEnd = Color(0xFF0038B8)

private val HubSkyLight = Color(0xFF8FD0FF)
private val HubSkyMid = Color(0xFF289AFF)
private val HubRoyalMid = Color(0xFF005BF0)
private val HubRoyalDeep = Color(0xFF003DC4)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceHubScreen(
    schoolName: String,
    studentCount: Int,
    classCount: Int,
    todayCanteenPresent: Int,
    todayAbsencesCount: Int,
    pendingCallsCount: Int = 0,
    atRiskCount: Int = 0,
    languageCode: String = "FR",
    onToggleLanguage: ((String) -> Unit)? = null,
    onOpenCanteenSpace: () -> Unit,
    onOpenAbsencesSpace: () -> Unit,
    pendingTasks: List<HubPendingTask> = emptyList()
) {
    val absStrings = absenceStringsForLanguage(languageCode)
    val displaySchool = schoolName.ifBlank { absStrings.appTitle }
    val isArabic = absStrings.isArabic
    var showTasksSheet by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalAbsenceStrings provides absStrings,
        LocalLayoutDirection provides absStrings.layoutDirection
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF6F9FF))
        ) {
            val isWide = maxWidth >= 720.dp
            val screenHeight = maxHeight
            val heroHeight = if (isWide) 256.dp else 224.dp

            Box(modifier = Modifier.fillMaxSize()) {
                // Full-width bottom flowing double blue wave matching the reference image exactly
                HubBottomFlowWaves(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(82.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = screenHeight),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top Hero Zone: School photo seamlessly meeting curved top ribbon header + bottom greeting wave
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(heroHeight + 132.dp)
                            ) {
                                // School building photo positioned under header ribbons and above bottom S-wave
                                Image(
                                    painter = painterResource(id = R.drawable.img_ecole_accueil_1796324527153),
                                    contentDescription = displaySchool,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(heroHeight + 12.dp)
                                        .align(Alignment.TopCenter)
                                        .padding(top = 66.dp)
                                )

                                // Top soft white-to-sky curved header background with flowing left-corner blue ribbons
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .align(Alignment.TopCenter)
                                ) {
                                    val w = size.width
                                    val h = size.height

                                    // Smooth curved white base dipping under the school title & blending into sky
                                    val headerBase = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(w, 0f)
                                        lineTo(w, h * 0.80f)
                                        cubicTo(w * 0.72f, h * 0.86f, w * 0.42f, h * 0.80f, 0f, h * 0.94f)
                                        close()
                                    }
                                    drawPath(
                                        path = headerBase,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFFFFFFFF),
                                                Color(0xFFEFF6FF),
                                                Color(0xFFE2EEFF).copy(alpha = 0.86f)
                                            ),
                                            startY = 0f,
                                            endY = h
                                        )
                                    )

                                    // Outer pale sky-blue curved ribbon from top-left
                                    val paleRibbon = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(w * 0.62f, 0f)
                                        cubicTo(w * 0.46f, h * 0.56f, w * 0.24f, h * 0.82f, 0f, h * 0.86f)
                                        close()
                                    }
                                    drawPath(
                                        path = paleRibbon,
                                        color = HubSkyLight.copy(alpha = 0.34f)
                                    )

                                    // Middle vibrant sky-blue flowing ribbon from top-left
                                    val midRibbon = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(w * 0.48f, 0f)
                                        cubicTo(w * 0.34f, h * 0.48f, w * 0.16f, h * 0.72f, 0f, h * 0.74f)
                                        close()
                                    }
                                    drawPath(
                                        path = midRibbon,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(HubSkyMid, HubSkyLight.copy(alpha = 0.75f)),
                                            startX = 0f,
                                            endX = w * 0.48f
                                        )
                                    )

                                    // Deep royal-blue foreground arc sweeping from top-left edge
                                    val deepRibbon = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(w * 0.36f, 0f)
                                        cubicTo(w * 0.25f, h * 0.40f, w * 0.12f, h * 0.56f, 0f, h * 0.58f)
                                        close()
                                    }
                                    drawPath(
                                        path = deepRibbon,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(HubRoyalDeep, HubRoyalMid, HubSkyMid),
                                            startX = 0f,
                                            endX = w * 0.36f
                                        )
                                    )
                                }

                                // Header Controls in EXACT visual order matching mockup: Bell LEFT, Title+Tagline+Cap RIGHT
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .padding(
                                                horizontal = if (isWide) 28.dp else 18.dp,
                                                vertical = 10.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Circular white notification bell on LEFT with red count badge
                                        Box(contentAlignment = Alignment.Center) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.White,
                                                shadowElevation = 7.dp,
                                                border = BorderStroke(1.dp, Color(0xFFE6EEF9)),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                IconButton(
                                                    onClick = { showTasksSheet = true },
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .testTag("hub_notifications_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Notifications,
                                                        contentDescription = absStrings.hubNotificationsDesc,
                                                        tint = HorizonBluePalette.DeepNavy,
                                                        modifier = Modifier.size(23.dp)
                                                    )
                                                }
                                            }
                                            if (pendingTasks.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                        .padding(1.5.dp)
                                                        .clip(CircleShape)
                                                        .background(HorizonBluePalette.RedBadge),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (pendingTasks.size > 9) "9+" else "${pendingTasks.size}",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        // School title & tagline right-aligned beside circular cap emblem
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = displaySchool,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = HorizonBluePalette.DeepNavy,
                                                textAlign = TextAlign.End,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = absStrings.hubTagline,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HorizonBluePalette.SlateSubtitle,
                                                textAlign = TextAlign.End,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        // Circular royal-blue graduation cap emblem on RIGHT
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .shadow(
                                                    elevation = 8.dp,
                                                    shape = CircleShape,
                                                    ambientColor = HubRoyalDeep.copy(alpha = 0.30f),
                                                    spotColor = HubRoyalDeep.copy(alpha = 0.30f)
                                                )
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .padding(2.5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            HorizonCircularCapBadge(badgeSize = 53.dp)
                                        }
                                    }
                                }

                                // Exact dual-layer sweeping blue greeting wave overlapping bottom of photo
                                // Low across left-center, sweeping HIGH on the right (matching reference curve!)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(144.dp)
                                        .align(Alignment.BottomCenter)
                                ) {
                                    val w = size.width
                                    val h = size.height

                                    // Sky-blue upper crest ribbon peaking high on the right side
                                    val skyCrest = Path().apply {
                                        moveTo(0f, h * 0.25f)
                                        cubicTo(w * 0.26f, h * 0.36f, w * 0.56f, h * 0.52f, w, h * 0.04f)
                                        lineTo(w, h * 0.78f)
                                        lineTo(0f, h * 0.78f)
                                        close()
                                    }
                                    drawPath(
                                        path = skyCrest,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(HubSkyMid, Color(0xFF42A5F5), HubSkyMid)
                                        )
                                    )

                                    // Main deep royal-blue S-wave body
                                    val mainWave = Path().apply {
                                        moveTo(0f, h * 0.32f)
                                        cubicTo(w * 0.24f, h * 0.44f, w * 0.52f, h * 0.60f, w, h * 0.22f)
                                        lineTo(w, h * 0.88f)
                                        cubicTo(w * 0.72f, h * 0.96f, w * 0.34f, h * 0.72f, 0f, h * 0.96f)
                                        close()
                                    }
                                    drawPath(
                                        path = mainWave,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(HubRoyalMid, HubRoyalDeep, Color(0xFF0056DF))
                                        )
                                    )
                                }

                                // Greeting text sitting cleanly inside the right side of the blue wave with waving hand on far right
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .padding(
                                                horizontal = if (isWide) 36.dp else 22.dp,
                                                vertical = 28.dp
                                            ),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                                            ) {
                                                Text(
                                                    text = absStrings.hubGreeting,
                                                    fontSize = if (isWide) 28.sp else 25.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "👋",
                                                fontSize = if (isWide) 26.sp else 24.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Main Content Area — locked to visual LTR order so Orange Canteen is ALWAYS LEFT & Blue Absences is ALWAYS RIGHT
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = if (isWide) 840.dp else 540.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = if (isWide) 28.dp else 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Two bold vibrant side-by-side gradient cards: LEFT = ORANGE (Canteen), RIGHT = BLUE (Absences)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(if (isWide) 20.dp else 14.dp)
                                    ) {
                                        HubVibrantSpaceCard(
                                            title = absStrings.hubCanteenTitle,
                                            isArabic = isArabic,
                                            gradient = Brush.linearGradient(
                                                colors = listOf(HubOrangeStart, HubOrangeMid, HubOrangeEnd),
                                                start = Offset(0f, 0f),
                                                end = Offset(420f, 680f)
                                            ),
                                            accentColor = HubOrangeEnd,
                                            isCanteen = true,
                                            testTag = "hub_space_canteen_card",
                                            onClick = onOpenCanteenSpace,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                        HubVibrantSpaceCard(
                                            title = absStrings.hubAbsencesTitle,
                                            isArabic = isArabic,
                                            gradient = Brush.linearGradient(
                                                colors = listOf(HubBlueStart, HubBlueMid, HubBlueEnd),
                                                start = Offset(0f, 0f),
                                                end = Offset(420f, 680f)
                                            ),
                                            accentColor = HubBlueEnd,
                                            isCanteen = false,
                                            testTag = "hub_space_absences_card",
                                            onClick = onOpenAbsencesSpace,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }

                                    // 2x2 Floating Rounded Pill KPI Cards — exact visual order matching reference image
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // Top-Left: Absences Today + Red X badge on right
                                            HubKpiPillCard(
                                                value = "$todayAbsencesCount",
                                                label = absStrings.hubCrossIndicatorAbsences,
                                                badgeStyle = HubKpiBadgeStyle.RedClose,
                                                isArabic = isArabic,
                                                onClick = onOpenAbsencesSpace,
                                                modifier = Modifier.weight(1f)
                                            )
                                            // Top-Right: Present/Canteen Today + Blue Groups badge on right
                                            HubKpiPillCard(
                                                value = "$todayCanteenPresent",
                                                label = absStrings.hubCrossIndicatorCanteen,
                                                badgeStyle = HubKpiBadgeStyle.BlueGroups,
                                                isArabic = isArabic,
                                                onClick = onOpenCanteenSpace,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // Bottom-Left: Absence Alerts + Purple Warning triangle on right
                                            HubKpiPillCard(
                                                value = "$atRiskCount",
                                                label = absStrings.hubCrossIndicatorAlerts,
                                                badgeStyle = HubKpiBadgeStyle.PurpleAlert,
                                                isArabic = isArabic,
                                                onClick = onOpenAbsencesSpace,
                                                modifier = Modifier.weight(1f)
                                            )
                                            // Bottom-Right: Remaining Calls + Amber Clock ring on right
                                            HubKpiPillCard(
                                                value = "$pendingCallsCount",
                                                label = absStrings.hubCrossIndicatorPendingCalls,
                                                badgeStyle = HubKpiBadgeStyle.AmberClock,
                                                isArabic = isArabic,
                                                onClick = onOpenAbsencesSpace,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Clean airy white spacing above the sweeping bottom blue wave
                        Spacer(
                            modifier = Modifier
                                .height(88.dp)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
        }

        if (showTasksSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showTasksSheet = false },
                sheetState = sheetState,
                containerColor = Color(0xFFF6F8FD),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HorizonBluePalette.SkyMist),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = HorizonBluePalette.RoyalBlueDeep,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isArabic) "المهام المعلقة" else "Tâches manquantes",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HorizonBluePalette.DeepNavy
                                )
                                Text(
                                    text = if (pendingTasks.isEmpty()) {
                                        if (isArabic) "كل شيء محدّث" else "Aucune action urgente"
                                    } else {
                                        if (isArabic) "${pendingTasks.size} نقطة للمراجعة"
                                        else "${pendingTasks.size} point(s) à vérifier"
                                    },
                                    fontSize = 12.sp,
                                    color = HorizonBluePalette.SlateSubtitle
                                )
                            }
                        }
                        IconButton(onClick = { showTasksSheet = false }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = absStrings.close,
                                tint = HorizonBluePalette.SlateSubtitle
                            )
                        }
                    }

                    if (pendingTasks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, HorizonBluePalette.DividerLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(AbsColors.GreenSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AbsColors.GreenSolid,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = if (isArabic) "كل شيء جاهز!" else "Tout est à jour !",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HorizonBluePalette.DeepNavy
                                )
                                Text(
                                    text = if (isArabic) "تم إنجاز جميع المناداة ولا توجد نواقص حالياً."
                                    else "Tous les appels du jour sont faits et aucune tâche urgente n'est en attente.",
                                    fontSize = 12.sp,
                                    color = HorizonBluePalette.SlateSubtitle,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        pendingTasks.forEach { task ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, HorizonBluePalette.DividerLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        showTasksSheet = false
                                        task.onClick()
                                    }
                                    .testTag("hub_task_${task.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(task.iconBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = task.icon,
                                            contentDescription = task.title,
                                            tint = task.iconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = task.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HorizonBluePalette.DeepNavy,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = task.subtitle,
                                            fontSize = 12.sp,
                                            color = HorizonBluePalette.SlateSubtitle,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = task.iconBg
                                    ) {
                                        Text(
                                            text = task.badgeText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = task.iconTint,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = HorizonBluePalette.RoyalBlueMid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HubBottomFlowWaves(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Upper light sky-blue wave band arching smoothly from left edge down toward center-right
        val backWave = Path().apply {
            moveTo(0f, h * 0.22f)
            cubicTo(w * 0.30f, h * 0.08f, w * 0.56f, h * 0.62f, w, h * 0.14f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = backWave,
            brush = Brush.horizontalGradient(
                colors = listOf(HubSkyMid, HubSkyLight, Color(0xFF47B3FF))
            )
        )

        // Foreground deep royal-blue sweeping wave across the bottom edge
        val frontWave = Path().apply {
            moveTo(0f, h * 0.44f)
            cubicTo(w * 0.26f, h * 0.30f, w * 0.52f, h * 0.90f, w, h * 0.42f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontWave,
            brush = Brush.horizontalGradient(
                colors = listOf(HubRoyalMid, HubRoyalDeep, HubSkyMid)
            )
        )
    }
}

@Composable
private fun HubVibrantSpaceCard(
    title: String,
    isArabic: Boolean,
    gradient: Brush,
    accentColor: Color,
    isCanteen: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(30.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        shadowElevation = 10.dp,
        modifier = modifier
            .heightIn(min = 236.dp)
            .shadow(
                elevation = 12.dp,
                shape = cardShape,
                ambientColor = accentColor.copy(alpha = 0.42f),
                spotColor = accentColor.copy(alpha = 0.42f)
            )
            .clip(cardShape)
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
        ) {
            // Glossy top-left sheen & gentle bottom-corner graphic overlay matching mockup
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * 0.20f, h * 0.10f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.20f, h * 0.10f)
                )

                val softCurve = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.28f, h * 0.54f, w * 0.65f, h * 0.88f, w, h * 0.64f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = softCurve, color = Color.White.copy(alpha = 0.10f))

                val rightFacet = Path().apply {
                    moveTo(w * 0.46f, h)
                    lineTo(w, h * 0.34f)
                    lineTo(w, h)
                    close()
                }
                drawPath(path = rightFacet, color = Color.Black.copy(alpha = 0.06f))
            }

            // Bottom-right watermark silhouette (fork & spoon for canteen, groups for absences)
            if (isCanteen) {
                HubCutleryWatermark(
                    modifier = Modifier
                        .size(76.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 6.dp, y = 10.dp)
                        .rotate(-16f)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .size(86.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 12.dp, y = 14.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (isCanteen) {
                    HubClocheIcon(
                        color = Color.White,
                        modifier = Modifier.size(70.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(68.dp)
                    )
                }

                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                // Crisp solid white circular button with right-pointing arrow (→) in ALL languages
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubClocheIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Top handle knob
        drawCircle(
            color = color,
            radius = w * 0.068f,
            center = Offset(cx, h * 0.23f)
        )
        drawRect(
            color = color,
            topLeft = Offset(cx - w * 0.095f, h * 0.26f),
            size = Size(w * 0.19f, h * 0.055f)
        )

        // Serving dome
        val dome = Path().apply {
            moveTo(w * 0.10f, h * 0.67f)
            cubicTo(w * 0.10f, h * 0.25f, w * 0.90f, h * 0.25f, w * 0.90f, h * 0.67f)
            close()
        }
        drawPath(path = dome, color = color)

        // Inner crescent highlight cutout matching serving cloche icon
        val shine = Path().apply {
            moveTo(w * 0.24f, h * 0.59f)
            cubicTo(w * 0.25f, h * 0.44f, w * 0.34f, h * 0.39f, w * 0.42f, h * 0.38f)
        }
        drawPath(
            path = shine,
            color = HubOrangeMid.copy(alpha = 0.70f),
            style = Stroke(width = w * 0.044f, cap = StrokeCap.Round)
        )

        // Serving tray base rim
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.04f, h * 0.72f),
            size = Size(w * 0.92f, h * 0.11f),
            cornerRadius = CornerRadius(h * 0.055f, h * 0.055f)
        )
    }
}

@Composable
private fun HubCutleryWatermark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tint = Color.White.copy(alpha = 0.22f)

        rotate(degrees = 4f, pivot = Offset(w * 0.3f, h * 0.5f)) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.27f, h * 0.36f),
                size = Size(w * 0.08f, h * 0.62f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.18f, h * 0.26f),
                size = Size(w * 0.26f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
            for (i in 0..2) {
                val px = w * (0.19f + i * 0.095f)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(px, h * 0.05f),
                    size = Size(w * 0.055f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
            }
        }

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.66f, h * 0.34f),
            size = Size(w * 0.085f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.56f, h * 0.04f),
            size = Size(w * 0.29f, h * 0.38f)
        )
    }
}

private enum class HubKpiBadgeStyle {
    BlueGroups,
    RedClose,
    AmberClock,
    PurpleAlert
}

@Composable
private fun HubKpiPillCard(
    value: String,
    label: String,
    badgeStyle: HubKpiBadgeStyle,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(30.dp)
    Surface(
        shape = pillShape,
        color = Color(0xFFFDFEFF),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color(0xFFE7EFFA)),
        modifier = modifier
            .heightIn(min = 80.dp)
            .clip(pillShape)
            .clickable(onClick = onClick)
    ) {
        // Explicit visual order: Number + Label on LEFT, circular badge on RIGHT (matching reference)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = value,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HorizonBluePalette.DeepNavy,
                    maxLines = 1
                )
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = HorizonBluePalette.SlateSubtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            when (badgeStyle) {
                HubKpiBadgeStyle.BlueGroups -> {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD8E8FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = label,
                            tint = Color(0xFF0057E7),
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
                HubKpiBadgeStyle.RedClose -> {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFD6D6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = label,
                            tint = Color(0xFFF12D40),
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
                HubKpiBadgeStyle.AmberClock -> {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFFE08A),
                        border = BorderStroke(3.dp, Color(0xFFF59E0B)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = label,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                HubKpiBadgeStyle.PurpleAlert -> {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = label,
                            tint = Color(0xFF6332E2),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }
    }
}
