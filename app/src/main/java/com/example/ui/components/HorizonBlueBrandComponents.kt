package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object HorizonBluePalette {
    val DeepNavy = Color(0xFF071A40)
    val SlateSubtitle = Color(0xFF334E7A)
    val MutedLabel = Color(0xFF627598)
    val RoyalBlueBright = Color(0xFF008CFF)
    val RoyalBlueMid = Color(0xFF0062FF)
    val RoyalBlueDeep = Color(0xFF0040B8)
    val SkySoft = Color(0xFF8CC9FF)
    val SkyMist = Color(0xFFDCEBFF)
    val IceBgTop = Color(0xFFF3F7FE)
    val InputPillBg = Color(0xFFE8EFFA)
    val CardWhite = Color(0xFFFFFFFF)
    val DividerLight = Color(0xFFE3EAF5)
    val GoldStart = Color(0xFFFCD34D)
    val GoldEnd = Color(0xFFF59E0B)
    val CantineStart = Color(0xFF00A2FF)
    val CantineEnd = Color(0xFF0062E3)
    val AbsencesStart = Color(0xFFA85CFF)
    val AbsencesEnd = Color(0xFF6B2FE8)
    val RedBadge = Color(0xFFEF4444)
    val GreenCheck = Color(0xFF16A34A)
    val AmberBolt = Color(0xFFF59E0B)
    val PurpleAccent = Color(0xFF7C3AED)
}

/**
 * Exact royal-blue squircle app icon with white mortarboard cap & golden tassel.
 * Supports the golden orbital swoosh (Welcome screen) and concentric rings (Activation screen).
 */
@Composable
fun HorizonGraduationSquircleIcon(
    iconSize: Dp = 112.dp,
    showGoldenOrbit: Boolean = false,
    showConcentricRings: Boolean = false,
    modifier: Modifier = Modifier
) {
    val containerSize = when {
        showGoldenOrbit -> iconSize + 52.dp
        showConcentricRings -> iconSize + 56.dp
        else -> iconSize
    }
    Box(
        modifier = modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        if (showConcentricRings) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val maxR = size.minDimension * 0.49f
                drawCircle(
                    color = HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.08f),
                    radius = maxR,
                    center = c
                )
                drawCircle(
                    color = HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.22f),
                    radius = maxR * 0.90f,
                    center = c,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = HorizonBluePalette.SkySoft.copy(alpha = 0.45f),
                    radius = maxR * 0.80f,
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
                // Bright diagonal accent arcs
                drawArc(
                    color = HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.55f),
                    startAngle = -55f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(c.x - maxR * 0.80f, c.y - maxR * 0.80f),
                    size = Size(maxR * 1.60f, maxR * 1.60f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = HorizonBluePalette.SkySoft.copy(alpha = 0.70f),
                    startAngle = 125f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(c.x - maxR * 0.90f, c.y - maxR * 0.90f),
                    size = Size(maxR * 1.80f, maxR * 1.80f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if (showGoldenOrbit) {
            // Back half of the golden orbital ring (passes behind the squircle)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                rotate(degrees = -21f, pivot = Offset(w * 0.5f, h * 0.52f)) {
                    drawArc(
                        brush = Brush.horizontalGradient(
                            listOf(
                                HorizonBluePalette.GoldEnd.copy(alpha = 0.75f),
                                HorizonBluePalette.GoldStart,
                                HorizonBluePalette.GoldEnd
                            )
                        ),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.03f, h * 0.36f),
                        size = Size(w * 0.94f, h * 0.31f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        val squircleShape = RoundedCornerShape(iconSize * 0.27f)
        Box(
            modifier = Modifier
                .size(iconSize)
                .shadow(
                    elevation = 18.dp,
                    shape = squircleShape,
                    ambientColor = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.50f),
                    spotColor = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.50f)
                )
                .clip(squircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF007EFF),
                            Color(0xFF0048CC),
                            Color(0xFF002A94)
                        ),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Soft diagonal inner glossy highlight matching mockup squircle
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.20f),
                        radius = size.width * 0.70f
                    )
                )
            }
            Canvas(modifier = Modifier.fillMaxSize(0.76f)) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f

                // Mortarboard top diamond
                val topDiamond = Path().apply {
                    moveTo(cx, h * 0.19f)
                    lineTo(w * 0.93f, h * 0.40f)
                    lineTo(cx, h * 0.61f)
                    lineTo(w * 0.07f, h * 0.40f)
                    close()
                }
                drawPath(topDiamond, color = Color.White)

                // Cap base bowl
                val base = Path().apply {
                    moveTo(w * 0.25f, h * 0.52f)
                    lineTo(w * 0.25f, h * 0.70f)
                    cubicTo(w * 0.34f, h * 0.81f, w * 0.66f, h * 0.81f, w * 0.75f, h * 0.70f)
                    lineTo(w * 0.75f, h * 0.52f)
                    lineTo(cx, h * 0.64f)
                    close()
                }
                drawPath(base, color = Color(0xFFE6EEFF))

                // Golden tassel cord & tip
                val cord = Path().apply {
                    moveTo(w * 0.85f, h * 0.43f)
                    lineTo(w * 0.85f, h * 0.69f)
                }
                drawPath(
                    path = cord,
                    color = HorizonBluePalette.GoldStart,
                    style = Stroke(width = w * 0.048f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = HorizonBluePalette.GoldEnd,
                    radius = w * 0.058f,
                    center = Offset(w * 0.85f, h * 0.72f)
                )
            }
        }

        if (showGoldenOrbit) {
            // Front half of the golden orbital ring (sweeps cleanly in front of the squircle)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                rotate(degrees = -21f, pivot = Offset(w * 0.5f, h * 0.52f)) {
                    drawArc(
                        brush = Brush.horizontalGradient(
                            listOf(
                                HorizonBluePalette.GoldEnd,
                                HorizonBluePalette.GoldStart,
                                HorizonBluePalette.GoldEnd
                            )
                        ),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.03f, h * 0.36f),
                        size = Size(w * 0.94f, h * 0.31f),
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

/**
 * Circular royal-blue app icon badge for the Space Hub top bar.
 */
@Composable
fun HorizonCircularCapBadge(
    badgeSize: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(badgeSize)
            .shadow(6.dp, CircleShape, ambientColor = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.35f))
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF007AFF), Color(0xFF003299))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val topDiamond = Path().apply {
                moveTo(cx, h * 0.22f)
                lineTo(w * 0.92f, h * 0.41f)
                lineTo(cx, h * 0.60f)
                lineTo(w * 0.08f, h * 0.41f)
                close()
            }
            drawPath(topDiamond, color = Color.White)
            val base = Path().apply {
                moveTo(w * 0.27f, h * 0.52f)
                lineTo(w * 0.27f, h * 0.68f)
                cubicTo(w * 0.35f, h * 0.78f, w * 0.65f, h * 0.78f, w * 0.73f, h * 0.68f)
                lineTo(w * 0.73f, h * 0.52f)
                lineTo(cx, h * 0.63f)
                close()
            }
            drawPath(base, color = Color(0xFFEAF1FF))
            drawLine(
                color = HorizonBluePalette.GoldStart,
                start = Offset(w * 0.85f, h * 0.44f),
                end = Offset(w * 0.85f, h * 0.66f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = HorizonBluePalette.GoldEnd,
                radius = 2.2.dp.toPx(),
                center = Offset(w * 0.85f, h * 0.69f)
            )
        }
    }
}

/**
 * Delicate amber-gold brush swoosh underline used under key titles/subtitles.
 */
@Composable
fun HorizonGoldenSwoosh(
    modifier: Modifier = Modifier
        .width(126.dp)
        .height(8.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.75f)
            quadraticTo(w * 0.5f, -h * 0.1f, w, h * 0.55f)
            quadraticTo(w * 0.5f, h * 0.85f, 0f, h * 0.75f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(HorizonBluePalette.GoldStart, HorizonBluePalette.GoldEnd)
            )
        )
    }
}

/**
 * Full-width primary royal-blue pill button with circular arrow badge.
 */
@Composable
fun HorizonPrimaryBluePillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    solidArrowCircle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(
            listOf(HorizonBluePalette.RoyalBlueBright, HorizonBluePalette.RoyalBlueDeep)
        )
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = pillShape,
                ambientColor = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.38f),
                spotColor = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.38f)
            )
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = pillShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = HorizonBluePalette.RoyalBlueMid.copy(alpha = 0.30f)
            ),
            contentPadding = PaddingValues(0.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(bgBrush, pillShape)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (solidArrowCircle) Color.White else Color.White.copy(alpha = 0.25f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (solidArrowCircle) HorizonBluePalette.RoyalBlueDeep else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            }
        }
    }
}

/**
 * Layered soft blue wave accent along the bottom corners of screens.
 */
@Composable
fun HorizonBottomCornerWaves(
    height: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height

        // Left bright wave
        val leftBack = Path().apply {
            moveTo(0f, 0f)
            cubicTo(w * 0.16f, h * 0.10f, w * 0.30f, h * 0.72f, w * 0.48f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = leftBack,
            brush = Brush.horizontalGradient(
                listOf(HorizonBluePalette.RoyalBlueBright, HorizonBluePalette.SkySoft)
            )
        )

        val leftFront = Path().apply {
            moveTo(0f, h * 0.28f)
            cubicTo(w * 0.14f, h * 0.38f, w * 0.24f, h * 0.85f, w * 0.36f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = leftFront,
            color = HorizonBluePalette.RoyalBlueMid
        )

        // Right bright wave
        val rightBack = Path().apply {
            moveTo(w, h * 0.08f)
            cubicTo(w * 0.82f, h * 0.22f, w * 0.70f, h * 0.82f, w * 0.56f, h)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = rightBack,
            brush = Brush.horizontalGradient(
                listOf(HorizonBluePalette.SkySoft, HorizonBluePalette.RoyalBlueBright)
            )
        )

        val rightFront = Path().apply {
            moveTo(w, h * 0.42f)
            cubicTo(w * 0.86f, h * 0.54f, w * 0.78f, h * 0.88f, w * 0.68f, h)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = rightFront,
            color = HorizonBluePalette.RoyalBlueDeep
        )
    }
}

/**
 * Crisp filled lightning bolt icon drawn via Canvas (avoids material-icons-extended).
 */
@Composable
fun HorizonBoltIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.06f)
            lineTo(w * 0.16f, h * 0.55f)
            lineTo(w * 0.48f, h * 0.55f)
            lineTo(w * 0.40f, h * 0.94f)
            lineTo(w * 0.84f, h * 0.42f)
            lineTo(w * 0.52f, h * 0.42f)
            close()
        }
        drawPath(path = bolt, color = tint)
    }
}

