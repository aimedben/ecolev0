package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cast.StudentPhotoMemoryCache
import com.example.data.local.entity.StudentEntity

/**
 * Renders the student's explicit profile photo from preloaded RAM cache immediately on frame 0
 * when available (eliminating progressive decoding or crossfade flicker), falling back seamlessly
 * to Coil AsyncImage or the privacy-preserving illustrated vector avatar.
 */
@Composable
fun StudentAvatar(
    student: StudentEntity?,
    size: Dp = 44.dp,
    borderColor: Color = Color.White,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier,
    overridePhotoUri: String? = student?.profilePhotoUri,
    studentUid: String? = student?.studentUid,
    instantRender: Boolean = false
) {
    val baseColor = remember(student?.avatarColorHex) {
        student?.let { Color(it.avatarColorHex) } ?: Color(0xFFF97316)
    }
    val isGirl = student?.gender == "F"
    val preloadedImageBitmap = remember(studentUid, overridePhotoUri) {
        StudentPhotoMemoryCache.getImageBitmap(
            studentUid = studentUid,
            photoUri = overridePhotoUri
        )
    }
    val ringBgBrush = remember(baseColor) {
        Brush.linearGradient(
            colors = listOf(baseColor.copy(alpha = 0.22f), baseColor.copy(alpha = 0.45f))
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape)
            .background(ringBgBrush),
        contentAlignment = Alignment.Center
    ) {
        if (preloadedImageBitmap != null) {
            Image(
                bitmap = preloadedImageBitmap,
                contentDescription = student?.fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = this.size.width
                        val h = this.size.height
                        val radialBg = Brush.radialGradient(
                            colors = listOf(Color(0xFFF8FAFC), baseColor.copy(alpha = 0.30f))
                        )
                        val hairColor = Color(0xFF3E2723)
                        val bangsColor = Color(0xFF3B231E)
                        val skinColor = Color(0xFFF3C6A5)
                        val eyeColor = Color(0xFF1E293B)
                        val cheekColor = Color(0xFFF472B6).copy(alpha = 0.28f)
                        val smileColor = Color(0xFF9A3412)
                        val smileStroke = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
                        onDrawBehind {
                            drawCircle(brush = radialBg)
                            if (isGirl) {
                                drawOval(
                                    color = hairColor,
                                    topLeft = Offset(w * 0.20f, h * 0.14f),
                                    size = Size(w * 0.60f, h * 0.56f)
                                )
                            }
                            drawArc(
                                color = baseColor,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(w * 0.12f, h * 0.64f),
                                size = Size(w * 0.76f, h * 0.66f)
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = 200f,
                                sweepAngle = 140f,
                                useCenter = true,
                                topLeft = Offset(w * 0.34f, h * 0.63f),
                                size = Size(w * 0.32f, h * 0.20f)
                            )
                            drawCircle(
                                color = skinColor,
                                radius = w * 0.21f,
                                center = Offset(w * 0.5f, h * 0.43f)
                            )
                            drawArc(
                                color = bangsColor,
                                startAngle = 185f,
                                sweepAngle = 170f,
                                useCenter = true,
                                topLeft = Offset(w * 0.27f, h * 0.17f),
                                size = Size(w * 0.46f, h * 0.28f)
                            )
                            drawCircle(eyeColor, w * 0.028f, Offset(w * 0.41f, h * 0.43f))
                            drawCircle(eyeColor, w * 0.028f, Offset(w * 0.59f, h * 0.43f))
                            drawCircle(cheekColor, w * 0.04f, Offset(w * 0.36f, h * 0.49f))
                            drawCircle(cheekColor, w * 0.04f, Offset(w * 0.64f, h * 0.49f))
                            drawArc(
                                color = smileColor,
                                startAngle = 20f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(w * 0.42f, h * 0.45f),
                                size = Size(w * 0.16f, h * 0.11f),
                                style = smileStroke
                            )
                        }
                    }
            )

            if (!overridePhotoUri.isNullOrBlank()) {
                LocalUriImage(
                    uriString = overridePhotoUri,
                    contentDescription = student?.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
        }
    }
}
