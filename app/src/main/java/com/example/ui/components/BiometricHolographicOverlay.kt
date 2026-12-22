package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.face.ScannerState
import com.example.face.ScannerUiSnapshot
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.i18n.localizedMessage
import com.example.ui.theme.AcceptedGreenDark
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.TextPrimaryNavy
import com.example.ui.theme.WarningOrangeDark

private val TrackerSurfaceDark = Color(0xFF060E1F)
private val TrackerCyan = Color(0xFF00E5FF)
private val TrackerEmerald = Color(0xFF10B981)
private val TrackerAmber = Color(0xFFFBBF24)
private val TrackerCoral = Color(0xFFFF5A5F)

@Composable
fun BiometricHolographicOverlay(
    snapshot: ScannerUiSnapshot,
    showStatusPill: Boolean = true,
    statusPillBottomPadding: Dp = 0.dp,
    lightMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val state = snapshot.state
    val primaryFace = snapshot.faces.firstOrNull()

    val targetAccent = when (state) {
        ScannerState.MULTIPLE_FACES, ScannerState.UNKNOWN, ScannerState.ERROR ->
            if (lightMode) ErrorRedDark else TrackerCoral
        ScannerState.ALIGNING ->
            if (lightMode) WarningOrangeDark else TrackerAmber
        ScannerState.SUCCESS ->
            if (lightMode) AcceptedGreenDark else TrackerEmerald
        ScannerState.STABILIZING, ScannerState.READY, ScannerState.CAPTURING, ScannerState.RECOGNIZING ->
            if (lightMode) PrimaryViolet else TrackerCyan
        ScannerState.NO_FACE ->
            if (lightMode) Color.White.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.55f)
    }

    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 150),
        label = "faceSquareAccent"
    )

    // Smoothly track the detected face position without dots, rings, laser, or pulsing animations
    val targetLeft by animateFloatAsState(
        targetValue = primaryFace?.left ?: 0.25f,
        animationSpec = spring(stiffness = 460f),
        label = "faceLeft"
    )
    val targetTop by animateFloatAsState(
        targetValue = primaryFace?.top ?: 0.18f,
        animationSpec = spring(stiffness = 460f),
        label = "faceTop"
    )
    val targetRight by animateFloatAsState(
        targetValue = primaryFace?.right ?: 0.75f,
        animationSpec = spring(stiffness = 460f),
        label = "faceRight"
    )
    val targetBottom by animateFloatAsState(
        targetValue = primaryFace?.bottom ?: 0.82f,
        animationSpec = spring(stiffness = 460f),
        label = "faceBottom"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokePx = 3.dp.toPx()
            val cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())

            if (primaryFace != null) {
                val rawL = targetLeft * w
                val rawT = targetTop * h
                val rawR = targetRight * w
                val rawB = targetBottom * h
                val cx = (rawL + rawR) * 0.5f
                val cy = (rawT + rawB) * 0.5f
                val side = maxOf(rawR - rawL, rawB - rawT).coerceAtLeast(36f)
                val maxSide = minOf(w, h) * 0.94f
                val clampedSide = side.coerceAtMost(maxSide)
                val half = clampedSide * 0.5f
                val left = (cx - half).coerceIn(6f, (w - clampedSide - 6f).coerceAtLeast(6f))
                val top = (cy - half).coerceIn(6f, (h - clampedSide - 6f).coerceAtLeast(6f))

                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(left, top),
                    size = Size(clampedSide, clampedSide),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = strokePx)
                )
            } else {
                // Subtle centered square guide when no face is in frame yet
                val guideSide = minOf(w, h) * 0.58f
                val left = (w - guideSide) * 0.5f
                val top = (h - guideSide) * 0.48f
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.65f),
                    topLeft = Offset(left, top),
                    size = Size(guideSide, guideSide),
                    cornerRadius = cornerRadius,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Secondary face squares if multiple faces are detected
            if (snapshot.faces.size > 1) {
                val multiColor = if (lightMode) ErrorRedDark else TrackerCoral
                snapshot.faces.drop(1).forEach { extra ->
                    val exL = extra.left * w
                    val exT = extra.top * h
                    val exW = (extra.right - extra.left) * w
                    val exH = (extra.bottom - extra.top) * h
                    val exSide = maxOf(exW, exH).coerceAtLeast(24f)
                    val exCx = exL + exW * 0.5f
                    val exCy = exT + exH * 0.5f
                    val half = exSide * 0.5f
                    drawRoundRect(
                        color = multiColor.copy(alpha = 0.85f),
                        topLeft = Offset((exCx - half).coerceIn(4f, (w - exSide - 4f).coerceAtLeast(4f)), (exCy - half).coerceIn(4f, (h - exSide - 4f).coerceAtLeast(4f))),
                        size = Size(exSide.coerceAtMost(w - 8f), exSide.coerceAtMost(h - 8f)),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        if (showStatusPill) {
            val statusIcon = when (state) {
                ScannerState.MULTIPLE_FACES -> Icons.Rounded.Groups
                ScannerState.ERROR, ScannerState.UNKNOWN -> Icons.Rounded.ErrorOutline
                ScannerState.SUCCESS -> Icons.Rounded.Check
                else -> Icons.Rounded.FaceRetouchingNatural
            }
            val pillReadableAccent = if (lightMode) {
                when (state) {
                    ScannerState.MULTIPLE_FACES, ScannerState.UNKNOWN, ScannerState.ERROR -> ErrorRedDark
                    ScannerState.ALIGNING -> WarningOrangeDark
                    ScannerState.SUCCESS -> AcceptedGreenDark
                    else -> PrimaryViolet
                }
            } else {
                when (state) {
                    ScannerState.NO_FACE -> TrackerCyan
                    else -> accentColor
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (lightMode) Color.White.copy(alpha = 0.92f) else TrackerSurfaceDark.copy(alpha = 0.84f),
                shadowElevation = if (lightMode) 4.dp else 0.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = pillReadableAccent.copy(alpha = if (lightMode) 0.40f else 0.55f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .padding(bottom = statusPillBottomPadding)
                    .testTag("scanner_state_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(pillReadableAccent)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = pillReadableAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = state.localizedMessage(strings, snapshot.qualityIssue),
                        color = if (lightMode) TextPrimaryNavy else Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
