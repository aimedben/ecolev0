package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.i18n.HorizonStrings
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.StatsBarPoint

/**
 * Isolated palette for Espace Cantine — Orange Soft UI Premium.
 * Kept strictly scoped to Cantine screens so SpaceHub and Espace Absences remain untouched.
 */
object CanteenSoftColors {
    val OrangePrimary = Color(0xFFFF6D00)
    val OrangeSecondary = Color(0xFFFF8A3D)
    val OrangeLight = Color(0xFFFFAB66)
    val PeachLight = Color(0xFFFFE1CC)
    val PeachSoft = Color(0xFFFFF0E5)
    val PeachTint = Color(0xFFFFEADF)
    val BackgroundCream = Color(0xFFFFF7F1)
    val CardWhite = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF211D35)
    val TextSecondary = Color(0xFF8B8795)
    val GreenPastel = Color(0xFFE2F7E7)
    val GreenAccent = Color(0xFF1EB854)
    val PurplePastel = Color(0xFFEEE5FF)
    val PurpleAccent = Color(0xFF7B4DFF)
    val ChartGrid = Color(0xFFF0EAE5)
    val NavInactive = Color(0xFF3E3A50)
    val SoftWarmShadow = Color(0x22FF6D00)
    val SubtleNeutralShadow = Color(0x16211D35)
}

/**
 * Warm cream backdrop with soft organic peach/orange waves along corners.
 */
@Composable
fun CanteenSoftBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanteenSoftColors.BackgroundCream)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle upper-left warm wash
            drawCircle(
                color = CanteenSoftColors.PeachLight.copy(alpha = 0.28f),
                radius = w * 0.48f,
                center = Offset(w * 0.08f, h * 0.22f)
            )

            // Bottom-left organic peach sweep
            val bottomLeft = Path().apply {
                moveTo(0f, h * 0.78f)
                cubicTo(w * 0.26f, h * 0.80f, w * 0.40f, h * 0.90f, w * 0.56f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(bottomLeft, color = CanteenSoftColors.PeachLight.copy(alpha = 0.35f))

            // Bottom-right warm orange-peach accent wave
            val bottomRight = Path().apply {
                moveTo(w * 0.52f, h)
                cubicTo(w * 0.70f, h * 0.86f, w * 0.86f, h * 0.84f, w, h * 0.74f)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = bottomRight,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CanteenSoftColors.OrangeSecondary.copy(alpha = 0.38f),
                        CanteenSoftColors.PeachLight.copy(alpha = 0.26f)
                    ),
                    startY = h * 0.74f,
                    endY = h
                )
            )
        }
        content()
    }
}

/**
 * Curved vibrant orange gradient header with white rounded icon badge,
 * bold title + subtitle, circular translucent action buttons, and layered bottom waves.
 */
@Composable
fun CanteenWaveHeader(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.BarChart,
    applyStatusBarPadding: Boolean = true,
    onIconClick: (() -> Unit)? = null,
    iconContentDescription: String? = null,
    trailingActions: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        CanteenSoftColors.OrangePrimary,
                        CanteenSoftColors.OrangeSecondary,
                        Color(0xFFFF9A4D)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 400f)
                )
            )
    ) {
        // Decorative translucent blobs and layered curved waves at the bottom
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Soft glowing circle behind right action area
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = h * 0.72f,
                center = Offset(w * 0.88f, h * 0.22f)
            )
            drawCircle(
                color = CanteenSoftColors.OrangeLight.copy(alpha = 0.35f),
                radius = h * 0.55f,
                center = Offset(w * 0.22f, h * 0.10f)
            )

            // Back translucent white wave
            val backWave = Path().apply {
                moveTo(0f, h * 0.70f)
                cubicTo(w * 0.20f, h * 0.90f, w * 0.42f, h * 0.92f, w * 0.62f, h * 0.74f)
                cubicTo(w * 0.78f, h * 0.60f, w * 0.90f, h * 0.66f, w, h * 0.76f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(backWave, color = Color.White.copy(alpha = 0.32f))

            // Secondary soft peach wave
            val midWave = Path().apply {
                moveTo(0f, h * 0.78f)
                cubicTo(w * 0.24f, h * 0.98f, w * 0.50f, h * 0.90f, w * 0.74f, h * 0.78f)
                cubicTo(w * 0.86f, h * 0.72f, w * 0.94f, h * 0.78f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(midWave, color = CanteenSoftColors.PeachLight.copy(alpha = 0.55f))

            // Front seamless cream wave transitioning into body
            val frontWave = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.28f, h * 1.02f, w * 0.52f, h * 0.92f, w * 0.76f, h * 0.84f)
                cubicTo(w * 0.88f, h * 0.80f, w * 0.95f, h * 0.86f, w, h * 0.90f)
                lineTo(w, h + 2f)
                lineTo(0f, h + 2f)
                close()
            }
            drawPath(frontWave, color = CanteenSoftColors.BackgroundCream)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left white rounded-square icon badge
            Surface(
                shape = RoundedCornerShape(17.dp),
                color = CanteenSoftColors.CardWhite,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(52.dp)
                    .then(
                        if (onIconClick != null) {
                            Modifier
                                .clip(RoundedCornerShape(17.dp))
                                .clickable(onClick = onIconClick)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconContentDescription,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Bold title + subtle subtitle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                trailingActions()
            }
        }
    }
}

/**
 * Translucent circular action button inside [CanteenWaveHeader].
 */
@Composable
fun CanteenHeaderActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isActive: Boolean = false,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (isActive) CanteenSoftColors.GreenPastel else Color.White.copy(alpha = 0.24f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) CanteenSoftColors.GreenAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.42f)
        ),
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) CanteenSoftColors.GreenAccent else Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                modifier = Modifier.size(22.dp)
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CanteenSoftColors.GreenAccent)
                )
            }
        }
    }
}

/**
 * Responsive Soft UI KPI Card with pastel circular icon badge, bold value, label,
 * decorative bottom wave tint, and small pastel trend pill.
 */
@Composable
fun CanteenSoftKpiCard(
    value: String,
    label: String,
    icon: ImageVector,
    pastelBg: Color,
    accentColor: Color,
    trendText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = accentColor.copy(alpha = 0.16f),
                spotColor = accentColor.copy(alpha = 0.20f)
            ),
        shape = RoundedCornerShape(24.dp),
        color = CanteenSoftColors.CardWhite
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle bottom pastel wave wash matching the reference card aesthetic
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val w = size.width
                val h = size.height
                val wave1 = Path().apply {
                    moveTo(0f, h * 0.45f)
                    cubicTo(w * 0.28f, h * 0.05f, w * 0.62f, h * 0.90f, w, h * 0.35f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave1, color = pastelBg.copy(alpha = 0.72f))

                val wave2 = Path().apply {
                    moveTo(0f, h * 0.74f)
                    cubicTo(w * 0.35f, h * 0.32f, w * 0.68f, h * 1.0f, w, h * 0.60f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave2, color = accentColor.copy(alpha = 0.10f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Pastel circular icon badge
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        pastelBg,
                                        accentColor.copy(alpha = 0.18f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accentColor,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = value,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CanteenSoftColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = CanteenSoftColors.TextSecondary,
                            maxLines = 2,
                            lineHeight = 14.sp,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom-right pastel trend pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pastelBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = trendText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modern Orange Soft UI bar chart card with light horizontal gridlines,
 * orange gradient bars, and floating peach/orange value capsules.
 */
@Composable
fun CanteenSoftBarChartCard(
    title: String,
    bars: List<StatsBarPoint>,
    emptyMessage: String,
    isPhone: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = CanteenSoftColors.SoftWarmShadow,
                spotColor = CanteenSoftColors.SoftWarmShadow
            ),
        shape = RoundedCornerShape(26.dp),
        color = CanteenSoftColors.CardWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isPhone) 16.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card header: orange bar icon + bold title + soft peach trend icon square
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = title,
                        fontSize = if (isPhone) 16.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CanteenSoftColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CanteenSoftColors.PeachSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (bars.isEmpty()) {
                Text(
                    text = emptyMessage,
                    fontSize = 13.5.sp,
                    color = CanteenSoftColors.TextSecondary
                )
            } else {
                val maxRaw = (bars.maxOfOrNull { it.count } ?: 0)
                val maxVal = maxRaw.coerceAtLeast(2)
                val midVal = maxVal / 2
                val chartHeight = 136.dp

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Y-axis ticks
                    Column(
                        modifier = Modifier
                            .height(chartHeight + 24.dp)
                            .padding(end = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "$maxVal",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.TextPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "$midVal",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.TextPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "0",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.TextPrimary.copy(alpha = 0.78f)
                        )
                    }

                    // Bars + subtle gridlines
                    Box(modifier = Modifier.weight(1f)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeight)
                                .padding(bottom = 0.dp)
                        ) {
                            val strokeW = 1.dp.toPx()
                            listOf(0f, 0.5f, 1f).forEach { frac ->
                                val y = size.height * frac
                                drawLine(
                                    color = CanteenSoftColors.ChartGrid,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokeW
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (bars.size > 7) 4.dp else 8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            bars.forEach { bar ->
                                val ratio = if (maxRaw == 0) 0f else (bar.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                val barDp = (98f * ratio).coerceAtLeast(if (bar.count > 0) 14f else 4f).dp
                                val hasValue = bar.count > 0

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(chartHeight),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            // Floating value capsule above bar
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (hasValue) CanteenSoftColors.OrangeSecondary
                                                        else CanteenSoftColors.PeachSoft
                                                    )
                                                    .padding(horizontal = if (bars.size > 8) 5.dp else 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${bar.count}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (hasValue) Color.White else CanteenSoftColors.OrangePrimary,
                                                    maxLines = 1
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            // Gradient vertical bar
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(if (bars.size > 8) 0.72f else 0.68f)
                                                    .height(barDp)
                                                    .clip(
                                                        RoundedCornerShape(
                                                            topStart = if (hasValue) 9.dp else 3.dp,
                                                            topEnd = if (hasValue) 9.dp else 3.dp,
                                                            bottomStart = 2.dp,
                                                            bottomEnd = 2.dp
                                                        )
                                                    )
                                                    .background(
                                                        if (hasValue) {
                                                            Brush.verticalGradient(
                                                                colors = listOf(
                                                                    CanteenSoftColors.OrangePrimary,
                                                                    CanteenSoftColors.OrangeSecondary
                                                                )
                                                            )
                                                        } else {
                                                            Brush.horizontalGradient(
                                                                colors = listOf(
                                                                    CanteenSoftColors.OrangeLight.copy(alpha = 0.7f),
                                                                    CanteenSoftColors.PeachLight
                                                                )
                                                            )
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = bar.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = CanteenSoftColors.TextPrimary.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * "Aperçus rapides" insight card with orange lightbulb badge, light peach inner callout,
 * orange star icon, bold headline, gray subtitle, and decorative orange calendar illustration.
 */
@Composable
fun CanteenQuickInsightsCard(
    title: String,
    headline: String,
    description: String,
    isPhone: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = CanteenSoftColors.SoftWarmShadow,
                spotColor = CanteenSoftColors.SoftWarmShadow
            ),
        shape = RoundedCornerShape(26.dp),
        color = CanteenSoftColors.CardWhite
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle warm corner wash
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = CanteenSoftColors.PeachLight.copy(alpha = 0.35f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.94f, size.height * 0.16f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isPhone) 16.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Peach circular lightbulb badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CanteenSoftColors.PeachSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        LightbulbGlyph(modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = title,
                        fontSize = if (isPhone) 16.5.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CanteenSoftColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Inner light-peach sub-card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(CanteenSoftColors.PeachSoft.copy(alpha = 0.82f))
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CanteenSoftColors.PeachLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = CanteenSoftColors.OrangePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = headline,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CanteenSoftColors.TextPrimary,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = description,
                                    fontSize = 12.sp,
                                    color = CanteenSoftColors.TextSecondary,
                                    lineHeight = 15.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Decorative orange calendar + mini bars Canvas illustration
                    MiniCalendarBarsIllustration(
                        modifier = Modifier
                            .size(width = 76.dp, height = 78.dp)
                            .rotate(7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LightbulbGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        // Bulb circle
        drawCircle(
            color = CanteenSoftColors.OrangePrimary,
            radius = w * 0.30f,
            center = Offset(w * 0.50f, h * 0.38f),
            style = stroke
        )
        // Soft inner filament glow
        drawCircle(
            color = CanteenSoftColors.OrangeLight.copy(alpha = 0.25f),
            radius = w * 0.21f,
            center = Offset(w * 0.50f, h * 0.38f)
        )
        // Base lines
        drawLine(
            color = CanteenSoftColors.OrangePrimary,
            start = Offset(w * 0.36f, h * 0.72f),
            end = Offset(w * 0.64f, h * 0.72f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = CanteenSoftColors.OrangePrimary,
            start = Offset(w * 0.40f, h * 0.85f),
            end = Offset(w * 0.60f, h * 0.85f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MiniCalendarBarsIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Subtle sparkle rays at top-right
        drawLine(
            color = CanteenSoftColors.OrangeSecondary,
            start = Offset(w * 0.84f, h * 0.08f),
            end = Offset(w * 0.94f, h * 0.02f),
            strokeWidth = w * 0.04f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = CanteenSoftColors.OrangePrimary,
            start = Offset(w * 0.90f, h * 0.19f),
            end = Offset(w * 0.99f, h * 0.16f),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )

        // Calendar drop shadow
        drawRoundRect(
            color = CanteenSoftColors.OrangePrimary.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.10f, h * 0.24f),
            size = Size(w * 0.74f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        // White calendar body
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.06f, h * 0.20f),
            size = Size(w * 0.74f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.15f, w * 0.15f)
        )

        // Orange outer ring border
        drawRoundRect(
            color = CanteenSoftColors.PeachLight,
            topLeft = Offset(w * 0.06f, h * 0.20f),
            size = Size(w * 0.74f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.15f, w * 0.15f),
            style = Stroke(width = w * 0.035f)
        )

        // Orange top bar
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(CanteenSoftColors.OrangePrimary, CanteenSoftColors.OrangeSecondary)
            ),
            topLeft = Offset(w * 0.06f, h * 0.20f),
            size = Size(w * 0.74f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )

        // Binding rings
        listOf(0.24f, 0.54f).forEach { rx ->
            drawRoundRect(
                color = CanteenSoftColors.OrangePrimary,
                topLeft = Offset(w * rx, h * 0.11f),
                size = Size(w * 0.10f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
            drawRoundRect(
                color = CanteenSoftColors.PeachSoft,
                topLeft = Offset(w * (rx + 0.025f), h * 0.13f),
                size = Size(w * 0.05f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }

        // Cute mini bar chart inside calendar
        val barBaseY = h * 0.74f
        val barSpecs = listOf(
            Triple(0.20f, 0.11f, 0.14f),
            Triple(0.36f, 0.11f, 0.26f),
            Triple(0.52f, 0.11f, 0.20f)
        )
        barSpecs.forEach { (x, bw, bh) ->
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(CanteenSoftColors.OrangePrimary, CanteenSoftColors.OrangeLight)
                ),
                topLeft = Offset(w * x, barBaseY - h * bh),
                size = Size(w * bw, h * bh),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }
    }
}

/**
 * Floating white rounded bottom navigation bar strictly for Espace Cantine compact phones.
 * The active tab rises cleanly into an elevated orange gradient capsule protruding gently upward.
 */
@Composable
fun CanteenFloatingBottomBar(
    items: List<SidebarNavItem>,
    currentRoute: AppRoute,
    strings: HorizonStrings,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep strictly LTR even in Arabic RTL so tabs never mirror
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp)
                .padding(bottom = 8.dp)
                .height(82.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // White floating pill surface
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = CanteenSoftColors.SoftWarmShadow,
                        spotColor = CanteenSoftColors.SubtleNeutralShadow
                    ),
                shape = RoundedCornerShape(30.dp),
                color = CanteenSoftColors.CardWhite
            ) {}

            // Tab items (active pill floats gracefully upward above the bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val itemLabel = item.labelSelector(strings)
                    val shortLabel = when (item.route) {
                        AppRoute.Settings -> strings.navSettingsShort
                        else -> itemLabel
                    }
                    val lift by animateDpAsState(
                        targetValue = if (selected) (-6).dp else 0.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "navLift"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) Color.White else CanteenSoftColors.NavInactive,
                        label = "navIconTint"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) Color.White else CanteenSoftColors.NavInactive,
                        label = "navLabelColor"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .zIndex(if (selected) 2f else 0f)
                            .offset(y = lift)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag(item.testTag)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = false, radius = 32.dp, color = CanteenSoftColors.OrangePrimary),
                                onClick = { onNavigate(item.route) }
                            ),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (selected) {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 66.dp, max = 82.dp)
                                    .height(74.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = RoundedCornerShape(
                                            topStart = 34.dp,
                                            topEnd = 34.dp,
                                            bottomStart = 22.dp,
                                            bottomEnd = 22.dp
                                        ),
                                        ambientColor = CanteenSoftColors.OrangePrimary.copy(alpha = 0.45f),
                                        spotColor = CanteenSoftColors.OrangePrimary.copy(alpha = 0.45f)
                                    )
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 34.dp,
                                            topEnd = 34.dp,
                                            bottomStart = 22.dp,
                                            bottomEnd = 22.dp
                                        )
                                    )
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                CanteenSoftColors.OrangeLight,
                                                CanteenSoftColors.OrangePrimary
                                            )
                                        )
                                    )
                                    .border(
                                        width = 3.dp,
                                        color = Color.White,
                                        shape = RoundedCornerShape(
                                            topStart = 34.dp,
                                            topEnd = 34.dp,
                                            bottomStart = 22.dp,
                                            bottomEnd = 22.dp
                                        )
                                    )
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.selectedIcon,
                                    contentDescription = itemLabel,
                                    tint = iconTint,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = shortLabel,
                                    color = labelColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .height(66.dp)
                                    .padding(horizontal = 2.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.unselectedIcon,
                                    contentDescription = itemLabel,
                                    tint = iconTint,
                                    modifier = Modifier.size(23.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = shortLabel,
                                    color = labelColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
