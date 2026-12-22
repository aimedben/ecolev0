package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.example.ui.components.HorizonBoltIcon
import com.example.ui.components.HorizonGoldenSwoosh
import com.example.ui.components.HorizonGraduationSquircleIcon
import com.example.ui.components.HorizonPrimaryBluePillButton
import com.example.ui.i18n.LocalHorizonStrings

@Composable
fun WelcomeScreen(
    schoolName: String,
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: (isCurrentlyDark: Boolean) -> Unit = {},
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f
    val normalizedLang = currentLanguage.uppercase()
    val nextLanguage = when (normalizedLang) {
        "FR" -> "AR"
        "AR" -> "EN"
        else -> "FR"
    }
    val displayedLangLabel = when (normalizedLang) {
        "AR" -> "AR"
        "EN" -> "EN"
        else -> "FR"
    }
    val enterLabel = when (normalizedLang) {
        "AR" -> "دخول"
        "EN" -> "Enter"
        else -> "Entrer"
    }
    val taglineLabel = when (normalizedLang) {
        "AR" -> "تعلّم • انمُ • انجح"
        "EN" -> "Learn • Grow • Succeed"
        else -> "Apprendre • Grandir • Réussir"
    }

    val bgColor = if (isDarkTheme) Color(0xFF0A1224) else Color.White
    val titleColor = if (isDarkTheme) Color.White else HorizonBluePalette.DeepNavy
    val subtitleColor = if (isDarkTheme) Color(0xFFCBD5E1) else HorizonBluePalette.SlateSubtitle
    val pillBg = if (isDarkTheme) Color(0xFF15223E) else Color.White.copy(alpha = 0.96f)
    val pillBorder = if (isDarkTheme) Color.White.copy(alpha = 0.10f) else Color(0xFFE6EDF8)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("welcome_screen")
    ) {
        // Organic top-left sky-blue ribbons
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topRibbonBack = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.44f, 0f)
                cubicTo(w * 0.28f, h * 0.06f, w * 0.13f, h * 0.12f, 0f, h * 0.27f)
                close()
            }
            drawPath(
                path = topRibbonBack,
                brush = Brush.verticalGradient(
                    listOf(
                        HorizonBluePalette.RoyalBlueBright.copy(alpha = if (isDarkTheme) 0.42f else 0.78f),
                        HorizonBluePalette.SkySoft.copy(alpha = if (isDarkTheme) 0.22f else 0.50f)
                    )
                )
            )

            val topRibbonSoft = Path().apply {
                moveTo(0f, h * 0.07f)
                cubicTo(w * 0.18f, h * 0.02f, w * 0.30f, h * 0.10f, w * 0.12f, h * 0.20f)
                cubicTo(w * 0.06f, h * 0.24f, w * 0.02f, h * 0.30f, 0f, h * 0.36f)
                close()
            }
            drawPath(
                path = topRibbonSoft,
                color = HorizonBluePalette.SkyMist.copy(alpha = if (isDarkTheme) 0.12f else 0.70f)
            )
        }

        // Bottom-half bright school building photo merging smoothly into white sky above and white footer below
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 560.dp
            val screenHeight = maxHeight
            val photoHeight = (maxHeight * 0.34f).coerceIn(210.dp, 340.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(photoHeight)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (maxHeight * 0.21f).coerceAtLeast(168.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ecole_accueil_1796324527153),
                    contentDescription = schoolName.ifBlank { strings.appName },
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterEnd,
                    modifier = Modifier.fillMaxSize()
                )
                // Soft sky blend at top & clean fade at bottom matching mockup
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to bgColor,
                                0.24f to bgColor.copy(alpha = if (isDarkTheme) 0.55f else 0.25f),
                                0.55f to Color.Transparent,
                                0.86f to bgColor.copy(alpha = 0.65f),
                                1.0f to bgColor
                            )
                        )
                )
            }

            // Bottom waves matching Screen 1 (soft sky bottom-left + vibrant royal-blue bottom-right)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val w = size.width
                val h = size.height

                val leftSoftWave = Path().apply {
                    moveTo(0f, h * 0.60f)
                    cubicTo(w * 0.12f, h * 0.64f, w * 0.22f, h * 0.88f, w * 0.34f, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = leftSoftWave,
                    color = HorizonBluePalette.SkyMist.copy(alpha = if (isDarkTheme) 0.14f else 0.85f)
                )

                val waveBack = Path().apply {
                    moveTo(w * 0.34f, h)
                    cubicTo(w * 0.54f, h * 0.44f, w * 0.82f, h * 0.26f, w, h * 0.04f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = waveBack,
                    brush = Brush.linearGradient(
                        listOf(HorizonBluePalette.RoyalBlueBright, HorizonBluePalette.RoyalBlueDeep)
                    )
                )
                val waveFront = Path().apply {
                    moveTo(w * 0.56f, h)
                    cubicTo(w * 0.70f, h * 0.72f, w * 0.86f, h * 0.56f, w, h * 0.42f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = waveFront,
                    color = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.78f)
                )
            }

            // Foreground Content: guarantees pills & CTA anchor at bottom on all screen heights
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = screenHeight)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = if (isCompact) 20.dp else 32.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                // Upper group anchored cleanly at top (controls + logo + title + tagline)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Top-right minimalist language & theme controls
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("welcome_lang_cycle_button")
                                .clickable { onSelectLanguage(nextLanguage) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = strings.languageLabel,
                                tint = if (isDarkTheme) HorizonBluePalette.SkySoft else HorizonBluePalette.DeepNavy,
                                modifier = Modifier.size(20.dp)
                            )
                            AnimatedContent(
                                targetState = displayedLangLabel,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.88f)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.88f))
                                },
                                label = "welcomeLangLabel"
                            ) { label ->
                                Text(
                                    text = label,
                                    color = titleColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleTheme(isDarkTheme) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("welcome_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) strings.themeLight else strings.themeDark,
                                tint = if (isDarkTheme) HorizonBluePalette.GoldStart else HorizonBluePalette.DeepNavy,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Hero Brand Mark + Title + Golden Swoosh Tagline
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizonGraduationSquircleIcon(
                        iconSize = if (isCompact) 108.dp else 124.dp,
                        showGoldenOrbit = true,
                        modifier = Modifier.testTag("welcome_app_icon")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = schoolName.ifBlank { strings.appName },
                        fontSize = if (isCompact) 40.sp else 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = (-0.8).sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = taglineLabel,
                        fontSize = if (isCompact) 15.sp else 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizonGoldenSwoosh(
                        modifier = Modifier
                            .width(124.dp)
                            .height(7.dp)
                    )
                }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Lower Section: 3 floating white feature pills + vibrant blue CTA button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .padding(bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        WelcomeCompactPill(
                            label = strings.welcomeFeatureFace,
                            bgColor = pillBg,
                            borderColor = pillBorder,
                            textColor = titleColor,
                            leadingIcon = {
                                HorizonBoltIcon(
                                    tint = HorizonBluePalette.AmberBolt,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("welcome_feature_face_card")
                        )
                        WelcomeCompactPill(
                            icon = Icons.Outlined.QrCode2,
                            label = strings.welcomeFeatureQr,
                            accent = HorizonBluePalette.RoyalBlueMid,
                            bgColor = pillBg,
                            borderColor = pillBorder,
                            textColor = titleColor,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("welcome_feature_qr_card")
                        )
                    }

                    WelcomeCompactPill(
                        icon = Icons.Rounded.VerifiedUser,
                        label = strings.welcomeFeatureLocal,
                        accent = HorizonBluePalette.GreenCheck,
                        bgColor = pillBg,
                        borderColor = pillBorder,
                        textColor = titleColor,
                        modifier = Modifier.testTag("welcome_feature_local_card")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    HorizonPrimaryBluePillButton(
                        text = enterLabel,
                        onClick = onContinue,
                        solidArrowCircle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_continue_button")
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun WelcomeCompactPill(
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = Color.Unspecified,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 5.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
