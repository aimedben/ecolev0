package com.example.ui.screens.absence

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dedicated Royal Purple / Indigo visual palette for Espace Absences & Hub,
 * matching the reference mockups while keeping Espace Cantine untouched.
 */
object AbsColors {
    val PurpleDeep = Color(0xFF3E1DA8)
    val PurpleDark = Color(0xFF4F26C6)
    val PurplePrimary = Color(0xFF6332E2)
    val PurpleBright = Color(0xFF7C4DFF)
    val PurpleLight = Color(0xFFA78BFA)
    val PurpleSoft = Color(0xFFEDE9FE)
    val PurpleTint = Color(0xFFF3EFFF)

    val LavenderBg = Color(0xFFF7F5FF)
    val LavenderSurface = Color(0xFFECE8FF)
    val LavenderBorder = Color(0xFFDCD5FE)
    val CardWhite = Color(0xFFFFFFFF)

    val BluePrimary = Color(0xFF1A7DF4)
    val BlueDark = Color(0xFF0E62D0)
    val BlueSoft = Color(0xFFEEF4FF)
    val BlueTint = Color(0xFFDBEAFE)

    val GreenSolid = Color(0xFF14B457)
    val GreenDark = Color(0xFF0B8A42)
    val GreenSoft = Color(0xFFE7F9EE)

    val RedSolid = Color(0xFFF14336)
    val RedDark = Color(0xFFD32F2F)
    val RedSoft = Color(0xFFFFEAEA)

    val OrangeSolid = Color(0xFFFB9214)
    val OrangeDark = Color(0xFFE06D06)
    val OrangeSoft = Color(0xFFFFF3E4)

    val TealSolid = Color(0xFF1ABCB0)
    val TealDark = Color(0xFF0F9289)
    val TealSoft = Color(0xFFE4FAF8)

    val GraySolid = Color(0xFF94A3B8)
    val GrayDark = Color(0xFF475569)
    val GraySoft = Color(0xFFF1F5F9)

    val TextPrimary = Color(0xFF1B1638)
    val TextSecondary = Color(0xFF645D80)

    val HeaderGradient = Brush.horizontalGradient(listOf(PurpleDark, PurplePrimary, PurpleBright))
    val OrangeTileGradient = Brush.verticalGradient(listOf(Color(0xFFFFB23F), Color(0xFFF27B08)))
    val PurpleTileGradient = Brush.verticalGradient(listOf(Color(0xFF8C54FF), Color(0xFF5625D1)))
    val RedTileGradient = Brush.verticalGradient(listOf(Color(0xFFFF6161), Color(0xFFE02B2B)))
    val GreenTileGradient = Brush.verticalGradient(listOf(Color(0xFF34D058), Color(0xFF159B3E)))
    val CanteenCardGradient = Brush.verticalGradient(listOf(Color(0xFF2196F3), Color(0xFF1465D8)))
    val AbsencesCardGradient = Brush.verticalGradient(listOf(Color(0xFF8B47F6), Color(0xFF5C24D6)))
}

/**
 * Dedicated Material 3 color scheme scoped to Espace Absences so default M3
 * Buttons, Chips, Dialogs, and ProgressIndicators use Royal Purple instead of
 * Espace Cantine's orange primary.
 */
val AbsPurpleLightColorScheme = lightColorScheme(
    primary = AbsColors.PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = AbsColors.PurpleSoft,
    onPrimaryContainer = AbsColors.PurpleDeep,
    secondary = AbsColors.BluePrimary,
    onSecondary = Color.White,
    secondaryContainer = AbsColors.BlueSoft,
    onSecondaryContainer = AbsColors.BlueDark,
    tertiary = AbsColors.TealSolid,
    onTertiary = Color.White,
    background = AbsColors.LavenderBg,
    onBackground = AbsColors.TextPrimary,
    surface = AbsColors.CardWhite,
    onSurface = AbsColors.TextPrimary,
    surfaceVariant = AbsColors.LavenderSurface,
    onSurfaceVariant = AbsColors.TextSecondary,
    outline = AbsColors.PurpleLight,
    outlineVariant = AbsColors.LavenderBorder,
    error = AbsColors.RedSolid,
    onError = Color.White,
    errorContainer = AbsColors.RedSoft,
    onErrorContainer = AbsColors.RedDark
)

@Composable
fun AbsTopBar(
    title: String,
    onBack: (() -> Unit)?,
    rightIcon: ImageVector? = null,
    rightContentDescription: String? = null,
    rightTestTag: String = "abs_topbar_action",
    rightBadgeCount: Int = 0,
    onRightClick: (() -> Unit)? = null,
    showStatusBarPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    val headerShape = androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(headerShape)
            .background(AbsColors.HeaderGradient)
    ) {
        // Subtle wavy translucent highlight ribbons matching the reference mockup header
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waveLeft = Path().apply {
                moveTo(0f, h * 0.15f)
                cubicTo(w * 0.25f, h * 0.90f, w * 0.48f, -h * 0.15f, w * 0.72f, h * 0.45f)
                lineTo(w * 0.72f, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(path = waveLeft, color = Color.White.copy(alpha = 0.08f))
            val waveRight = Path().apply {
                moveTo(w * 0.55f, h)
                cubicTo(w * 0.72f, h * 0.25f, w * 0.88f, h * 0.65f, w, h * 0.12f)
                lineTo(w, h)
                close()
            }
            drawPath(path = waveRight, color = Color.White.copy(alpha = 0.10f))
        }

        val rowMod = Modifier
            .fillMaxWidth()
            .let { if (showStatusBarPadding) it.statusBarsPadding() else it }
            .padding(horizontal = 8.dp, vertical = 11.dp)

        Row(
            modifier = rowMod,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("abs_topbar_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }

            Text(
                text = title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )

            if (rightIcon != null && onRightClick != null) {
                IconButton(
                    onClick = onRightClick,
                    modifier = Modifier.testTag(rightTestTag)
                ) {
                    Box(modifier = Modifier.size(42.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = rightIcon,
                                contentDescription = rightContentDescription ?: title,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        if (rightBadgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(AbsColors.RedSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (rightBadgeCount > 9) "9+" else "$rightBadgeCount",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
fun AbsPurpleWaveBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = AbsColors.LavenderBg)
        val w = size.width
        val h = size.height

        // Subtle top-right glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AbsColors.PurpleLight.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.9f, h * 0.06f),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(w * 0.9f, h * 0.06f)
        )
    }
}

@Composable
fun AbsBottomWaveFooter(
    schoolName: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val softWave = Path().apply {
                moveTo(0f, h * 0.28f)
                cubicTo(w * 0.32f, h * 0.0f, w * 0.68f, h * 0.55f, w, h * 0.14f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = softWave, color = AbsColors.PurpleLight.copy(alpha = 0.45f))

            val mainWave = Path().apply {
                moveTo(0f, h * 0.36f)
                cubicTo(w * 0.35f, h * 0.08f, w * 0.72f, h * 0.62f, w, h * 0.22f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = mainWave,
                brush = Brush.horizontalGradient(listOf(AbsColors.PurpleDeep, AbsColors.PurplePrimary))
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "École Horizon",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = schoolName.ifBlank { "CEM des Frères Guénini - Seddouk" },
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun AbsDarkWaveBottomStrip(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        val w = size.width
        val h = size.height
        val wave1 = Path().apply {
            moveTo(0f, h * 0.42f)
            cubicTo(w * 0.30f, h * 0.05f, w * 0.70f, h * 0.78f, w, h * 0.18f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = wave1, color = AbsColors.PurpleBright.copy(alpha = 0.55f))
        val wave2 = Path().apply {
            moveTo(0f, h * 0.55f)
            cubicTo(w * 0.36f, h * 0.18f, w * 0.68f, h * 0.90f, w, h * 0.34f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = wave2,
            brush = Brush.horizontalGradient(listOf(AbsColors.PurpleDeep, AbsColors.PurpleDark))
        )
    }
}
