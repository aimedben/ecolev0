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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.screens.absence.AbsColors
import com.example.ui.screens.absence.AbsDarkWaveBottomStrip

@Composable
fun SpaceHubScreen(
    schoolName: String,
    studentCount: Int,
    classCount: Int,
    todayCanteenPresent: Int,
    todayAbsencesCount: Int,
    onOpenCanteenSpace: () -> Unit,
    onOpenAbsencesSpace: () -> Unit
) {
    val displaySchool = schoolName.ifBlank { "CEM des Frères Guénini Seddouk" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Header matching reference mockup
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular school crest emblem
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFEFF6FF), Color(0xFFECFDF3))
                            )
                        )
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.dp, AbsColors.GreenSolid.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = displaySchool,
                                tint = AbsColors.BluePrimary,
                                modifier = Modifier.size(30.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 5.dp)
                                    .size(12.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displaySchool,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AbsColors.TextSecondary,
                        maxLines = 2,
                        lineHeight = 13.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "École Horizon",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.PurpleDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Gestion intelligente de votre établissement",
                        fontSize = 10.sp,
                        color = AbsColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onOpenAbsencesSpace) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Notifications",
                        tint = AbsColors.PurpleDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Hero school photo with curved purple/white wave overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ecole_accueil_1796324527153),
                    contentDescription = displaySchool,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val w = size.width
                    val h = size.height
                    val purpleAccentWave = Path().apply {
                        moveTo(0f, h * 0.25f)
                        cubicTo(w * 0.30f, h * 0.85f, w * 0.65f, h * 0.05f, w, h * 0.50f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = purpleAccentWave,
                        brush = Brush.horizontalGradient(
                            listOf(AbsColors.PurplePrimary, AbsColors.BluePrimary.copy(alpha = 0.88f))
                        )
                    )
                    val whiteCutWave = Path().apply {
                        moveTo(0f, h * 0.72f)
                        cubicTo(w * 0.32f, h * 0.96f, w * 0.64f, h * 0.38f, w, h * 0.78f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = whiteCutWave, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Greeting
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "Bonjour, Bienvenue ! \uD83D\uDC4B",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AbsColors.PurpleDeep,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choisissez l'espace auquel vous souhaitez accéder.",
                    fontSize = 13.sp,
                    color = AbsColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Two vibrant side-by-side gradient cards (exact match to screenshot)
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HubGradientSpaceCard(
                        title = "Espace\nCantine",
                        subtitle = "Pointage par\nreconnaissance faciale",
                        badge = "$todayCanteenPresent présent(s)",
                        icon = Icons.Rounded.Restaurant,
                        gradient = AbsColors.CanteenCardGradient,
                        accentTextColor = AbsColors.BlueDark,
                        testTag = "hub_space_canteen_card",
                        onClick = onOpenCanteenSpace,
                        modifier = Modifier.weight(1f)
                    )
                    HubGradientSpaceCard(
                        title = "Espace\nAbsences",
                        subtitle = "Appel des classes et\nsuivi des absences",
                        badge = "$studentCount él. • $classCount cl.",
                        icon = Icons.Rounded.Groups,
                        gradient = AbsColors.AbsencesCardGradient,
                        accentTextColor = AbsColors.PurpleDark,
                        testTag = "hub_space_absences_card",
                        onClick = onOpenAbsencesSpace,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live discreet shared DB indicator
            Surface(
                shape = RoundedCornerShape(50),
                color = AbsColors.PurpleTint,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder)
            ) {
                Text(
                    text = "$studentCount élèves • $classCount classes partagées • $todayAbsencesCount abs. auj.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AbsColors.PurpleDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Spacer(modifier = Modifier.weight(1f, fill = true))

            AbsDarkWaveBottomStrip(
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun HubGradientSpaceCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    gradient: Brush,
    accentTextColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp,
        color = Color.Transparent,
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = accentTextColor.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(24.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.20f)
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Accéder",
                        color = accentTextColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = accentTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
