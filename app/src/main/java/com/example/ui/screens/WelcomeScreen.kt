package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.theme.AcceptedGreenDark
import com.example.ui.theme.AcceptedGreenMid
import com.example.ui.theme.CyanFrame
import com.example.ui.theme.PacificoScriptFamily
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimaryNavy
import com.example.ui.theme.TextSecondarySlate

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

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        contentVisible = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "welcomeAmbientMotion")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloPulse"
    )
    val iconFloatY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconFloatY"
    )
    val ringOrbit by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringOrbit"
    )

    val bgBaseTop = if (isDarkTheme) MaterialTheme.colorScheme.background else Color(0xFFFFFCF8)
    val bgBaseBottom = if (isDarkTheme) MaterialTheme.colorScheme.surface else Color(0xFFFFF1E4)
    val titleColor = if (isDarkTheme) MaterialTheme.colorScheme.onBackground else TextPrimaryNavy
    val subtitleColor = if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else TextSecondarySlate
    val pillBg = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f)
    val pillBorder = if (isDarkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else SubtleBorder

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("welcome_screen")
    ) {
        // Luminous editorial Canvas backdrop with warm organic waves and subtle sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(bgBaseTop, bgBaseBottom)
                )
            )

            // Soft radial glow behind hero icon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4C3AE3).copy(alpha = if (isDarkTheme) 0.24f else 0.11f),
                        PrimaryBlue.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.34f),
                    radius = maxOf(w, h) * 0.42f
                ),
                center = Offset(w * 0.50f, h * 0.34f),
                radius = maxOf(w, h) * 0.42f
            )

            // Top-left cyan-gold aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanFrame.copy(alpha = if (isDarkTheme) 0.12f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.10f, h * 0.12f),
                    radius = w * 0.38f
                ),
                center = Offset(w * 0.10f, h * 0.12f),
                radius = w * 0.38f
            )

            // Sweeping warm translucent wave 1 at bottom
            val waveBack = Path().apply {
                moveTo(0f, h * 0.83f)
                cubicTo(w * 0.28f, h * 0.74f, w * 0.65f, h * 0.90f, w, h * 0.78f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = waveBack,
                brush = Brush.linearGradient(
                    colors = listOf(
                        PrimaryViolet.copy(alpha = if (isDarkTheme) 0.18f else 0.12f),
                        CyanFrame.copy(alpha = if (isDarkTheme) 0.12f else 0.15f)
                    ),
                    start = Offset(0f, h * 0.75f),
                    end = Offset(w, h)
                )
            )

            // Sweeping warm translucent wave 2
            val waveFront = Path().apply {
                moveTo(0f, h * 0.90f)
                cubicTo(w * 0.36f, h * 0.96f, w * 0.72f, h * 0.82f, w, h * 0.89f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = waveFront,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4C3AE3).copy(alpha = if (isDarkTheme) 0.16f else 0.08f),
                        PrimaryBlue.copy(alpha = if (isDarkTheme) 0.16f else 0.12f)
                    ),
                    start = Offset(0f, h * 0.85f),
                    end = Offset(w, h)
                )
            )

            // Delicate floating diamond sparkles
            val sparkles = listOf(
                Triple(Offset(w * 0.16f, h * 0.24f), 14f, CyanFrame),
                Triple(Offset(w * 0.84f, h * 0.20f), 16f, Color(0xFF22D3EE)),
                Triple(Offset(w * 0.14f, h * 0.60f), 11f, PrimaryBlue),
                Triple(Offset(w * 0.86f, h * 0.56f), 13f, Color(0xFF4C3AE3))
            )
            sparkles.forEach { (pos, sz, col) ->
                rotate(45f + ringOrbit * 0.05f, pivot = pos) {
                    drawRoundRect(
                        color = col.copy(alpha = 0.28f),
                        topLeft = Offset(pos.x - sz / 2f, pos.y - sz / 2f),
                        size = Size(sz, sz),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isCompact = maxWidth < 560.dp
            val isShortScreen = maxHeight < 640.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isCompact) 20.dp else 32.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar: Single cycling language button (FR -> AR -> EN) + Light/Dark theme toggle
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

                // Keep top-right controls pinned in LTR so tapping FR -> AR -> EN stays under the thumb
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Ltr
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Single clickable language cycle button (FR -> AR -> EN)
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = BorderStroke(1.dp, pillBorder),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .testTag("welcome_lang_cycle_button")
                                .clickable { onSelectLanguage(nextLanguage) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = strings.languageLabel,
                                    tint = if (isDarkTheme) CyanFrame else PrimaryViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                AnimatedContent(
                                    targetState = displayedLangLabel,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f)) togetherWith
                                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.85f))
                                    },
                                    label = "welcomeLangLabel"
                                ) { label ->
                                    Text(
                                        text = label,
                                        color = titleColor,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // Light / Dark theme toggle button (sun / moon)
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = BorderStroke(1.dp, pillBorder),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("welcome_theme_toggle_button")
                                .clickable { onToggleTheme(isDarkTheme) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = isDarkTheme,
                                    transitionSpec = {
                                        (fadeIn(tween(200)) + scaleIn(initialScale = 0.78f)) togetherWith
                                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.78f))
                                    },
                                    label = "welcomeThemeIcon"
                                ) { dark ->
                                    Icon(
                                        imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (dark) strings.themeLight else strings.themeDark,
                                        tint = if (dark) Color(0xFFFBBF24) else PrimaryViolet,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isShortScreen) 14.dp else 24.dp))

                // Center Hero Section: Animated App Icon + Typography + Feature Pills
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(420)) +
                        scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) +
                        slideInVertically(tween(420)) { it / 10 }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Concentric glowing rings + exact app launcher icon centerpiece
                        val iconBoxSize = if (isShortScreen) 108.dp else 130.dp
                        Box(
                            modifier = Modifier
                                .size(iconBoxSize + 54.dp)
                                .offset(y = iconFloatY.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(haloPulse)
                            ) {
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                val rOuter = size.minDimension * 0.48f
                                val rInner = size.minDimension * 0.41f

                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF4C3AE3).copy(alpha = 0.20f),
                                            Color(0xFF22D3EE).copy(alpha = 0.12f),
                                            Color.Transparent
                                        ),
                                        center = c,
                                        radius = rOuter
                                    ),
                                    radius = rOuter,
                                    center = c
                                )

                                rotate(ringOrbit, pivot = c) {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                Color(0xFF22D3EE).copy(alpha = 0.65f),
                                                CyanFrame.copy(alpha = 0.55f),
                                                PrimaryViolet.copy(alpha = 0.45f),
                                                Color(0xFF22D3EE).copy(alpha = 0.65f)
                                            ),
                                            center = c
                                        ),
                                        radius = rInner,
                                        center = c,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }

                            // Squircle App Icon Card (Adaptive vector background + foreground rendered cleanly)
                            val squircleShape = RoundedCornerShape(32.dp)
                            Surface(
                                shape = squircleShape,
                                shadowElevation = 18.dp,
                                border = BorderStroke(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.90f),
                                            Color(0xFF22D3EE).copy(alpha = 0.65f),
                                            CyanFrame.copy(alpha = 0.75f)
                                        )
                                    )
                                ),
                                modifier = Modifier
                                    .size(iconBoxSize)
                                    .shadow(
                                        elevation = 20.dp,
                                        shape = squircleShape,
                                        ambientColor = Color(0xFF4C3AE3),
                                        spotColor = PrimaryViolet
                                    )
                                    .testTag("welcome_app_icon")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_background),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentDescription = strings.appName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .scale(1.22f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isShortScreen) 10.dp else 18.dp))

                        // Decorative Welcome Eyebrow
                        Text(
                            text = strings.welcomeEyebrow,
                            fontFamily = if (strings.languageCode == "AR") {
                                MaterialTheme.typography.headlineSmall.fontFamily
                            } else {
                                PacificoScriptFamily
                            },
                            fontSize = if (isCompact) 26.sp else 32.sp,
                            fontWeight = if (strings.languageCode == "AR") FontWeight.Bold else FontWeight.Normal,
                            color = PrimaryViolet,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Main School / App Title
                        Text(
                            text = schoolName.ifBlank { strings.appName },
                            style = if (isCompact) {
                                MaterialTheme.typography.headlineLarge
                            } else {
                                MaterialTheme.typography.displayMedium
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Canteen Tagline Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else SoftLavender,
                            border = BorderStroke(1.dp, pillBorder)
                        ) {
                            Text(
                                text = strings.schoolSubtitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) CyanFrame else PrimaryViolet,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Crisp Value Proposition Subtitle
                        Text(
                            text = strings.welcomeSubtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = subtitleColor,
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp,
                            modifier = Modifier.widthIn(max = 460.dp)
                        )

                        Spacer(modifier = Modifier.height(if (isShortScreen) 16.dp else 24.dp))

                        // 3 Feature Highlights: 2 cards side-by-side on row 1, 3rd card centered underneath
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WelcomeFeaturePill(
                                    icon = Icons.Rounded.FaceRetouchingNatural,
                                    label = strings.welcomeFeatureFace,
                                    accent = PrimaryViolet,
                                    bgColor = pillBg,
                                    borderColor = pillBorder,
                                    textColor = titleColor,
                                    isCompact = isCompact,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("welcome_feature_face_card")
                                )
                                WelcomeFeaturePill(
                                    icon = Icons.Outlined.QrCodeScanner,
                                    label = strings.welcomeFeatureQr,
                                    accent = Color(0xFF4C3AE3),
                                    bgColor = pillBg,
                                    borderColor = pillBorder,
                                    textColor = titleColor,
                                    isCompact = isCompact,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("welcome_feature_qr_card")
                                )
                            }

                            WelcomeFeaturePill(
                                icon = Icons.Rounded.VerifiedUser,
                                label = strings.welcomeFeatureLocal,
                                accent = if (isDarkTheme) AcceptedGreenMid else AcceptedGreenDark,
                                bgColor = pillBg,
                                borderColor = pillBorder,
                                textColor = titleColor,
                                isCompact = isCompact,
                                modifier = Modifier
                                    .widthIn(min = if (isCompact) 190.dp else 220.dp)
                                    .testTag("welcome_feature_local_card")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isShortScreen) 18.dp else 28.dp))

                // Bottom Primary Gradient CTA Button
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(520, delayMillis = 120)) +
                        slideInVertically(tween(520, delayMillis = 120)) { it / 4 }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = onContinue,
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(0.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 3.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("welcome_continue_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(PrimaryViolet, PrimaryBlue)
                                        ),
                                        shape = RoundedCornerShape(28.dp)
                                    )
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = strings.welcomeGetStartedButton,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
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
}

@Composable
private fun WelcomeFeaturePill(
    icon: ImageVector,
    label: String,
    accent: Color,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isCompact) 10.dp else 14.dp,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 9.dp, Alignment.CenterHorizontally)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 26.dp else 28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = if (isCompact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
