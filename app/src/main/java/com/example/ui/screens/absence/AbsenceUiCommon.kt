package com.example.ui.screens.absence

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.absence.AbsenceAnalytics
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.CallState
import com.example.data.local.entity.absence.SmsStatus
import com.example.ui.theme.AcceptedGreenBgSoft
import com.example.ui.theme.AcceptedGreenDark
import com.example.ui.theme.AcceptedGreenMid
import com.example.ui.theme.ErrorRedBgSoft
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedMid
import com.example.ui.theme.InfoBlueBgSoft
import com.example.ui.theme.InfoBlueDark
import com.example.ui.theme.InfoBlueMid
import com.example.ui.theme.NeutralGrayBgSoft
import com.example.ui.theme.NeutralGrayDark
import com.example.ui.theme.NeutralGrayMid
import com.example.ui.theme.WarningOrangeBgSoft
import com.example.ui.theme.WarningOrangeDark
import com.example.ui.theme.WarningOrangeMid

data class StatusColors(
    val fg: Color,
    val bg: Color,
    val dot: Color,
    val label: String
)

fun callStateColors(state: String): StatusColors = when (state) {
    CallState.COMPLETED -> StatusColors(AbsColors.GreenDark, AbsColors.GreenSoft, AbsColors.GreenSolid, "Appel validé")
    CallState.IN_PROGRESS -> StatusColors(AbsColors.OrangeDark, AbsColors.OrangeSoft, AbsColors.OrangeSolid, "En cours")
    CallState.OVERDUE -> StatusColors(AbsColors.RedDark, AbsColors.RedSoft, AbsColors.RedSolid, "Non fait")
    else -> StatusColors(AbsColors.GrayDark, AbsColors.GraySoft, AbsColors.GraySolid, "Non commencé")
}

fun absenceStatusColors(status: String): StatusColors = when (status) {
    AbsenceStatus.PRESENT -> StatusColors(AbsColors.GreenDark, AbsColors.GreenSoft, AbsColors.GreenSolid, "Présent")
    AbsenceStatus.ABSENT -> StatusColors(AbsColors.RedDark, AbsColors.RedSoft, AbsColors.RedSolid, "Absent")
    AbsenceStatus.LATE -> StatusColors(AbsColors.OrangeDark, AbsColors.OrangeSoft, AbsColors.OrangeSolid, "Retard")
    AbsenceStatus.JUSTIFIED -> StatusColors(AbsColors.BlueDark, AbsColors.BlueSoft, AbsColors.BluePrimary, "Justifié")
    else -> StatusColors(AbsColors.GrayDark, AbsColors.GraySoft, AbsColors.GraySolid, "Non renseigné")
}

fun smsStatusColors(status: String): StatusColors = when (status) {
    SmsStatus.SENT -> StatusColors(AbsColors.GreenDark, AbsColors.GreenSoft, AbsColors.GreenSolid, "Envoyé")
    SmsStatus.SCHEDULED -> StatusColors(AbsColors.BlueDark, AbsColors.BlueSoft, AbsColors.BluePrimary, "Programmé")
    SmsStatus.PENDING -> StatusColors(AbsColors.PurpleDark, AbsColors.PurpleSoft, AbsColors.PurplePrimary, "En attente")
    SmsStatus.FAILED -> StatusColors(AbsColors.RedDark, AbsColors.RedSoft, AbsColors.RedSolid, "Échoué")
    else -> StatusColors(AbsColors.GrayDark, AbsColors.GraySoft, AbsColors.GraySolid, "Annulé")
}

@Composable
fun StatusPillBadge(
    colors: StatusColors,
    label: String = colors.label,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.bg,
        border = BorderStroke(1.dp, colors.dot.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.dot)
            )
            Text(
                text = label,
                color = colors.fg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallStateLegendBar(modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusPillBadge(callStateColors(CallState.COMPLETED))
        StatusPillBadge(callStateColors(CallState.IN_PROGRESS))
        StatusPillBadge(callStateColors(CallState.OVERDUE))
        StatusPillBadge(callStateColors(CallState.NOT_STARTED))
    }
}

@Composable
fun DateStepperCard(
    dateKey: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AbsColors.LavenderSurface,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousDay) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Jour précédent", tint = AbsColors.PurpleDark)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = AbsColors.PurplePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = AbsenceAnalytics.formatDateFrench(dateKey),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = AbsColors.TextPrimary
                )
                if (dateKey != AbsenceAnalytics.currentDateKey()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AbsColors.PurplePrimary.copy(alpha = 0.14f),
                        onClick = onToday
                    ) {
                        Text(
                            text = "Auj.",
                            color = AbsColors.PurplePrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onNextDay) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Jour suivant", tint = AbsColors.PurpleDark)
            }
        }
    }
}

@Composable
fun SimpleBarTrendChart(
    labels: List<String>,
    values: List<Int>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val slotW = size.width / values.size
            val barW = (slotW * 0.56f).coerceAtMost(36.dp.toPx())
            values.forEachIndexed { i, v ->
                val frac = v.toFloat() / maxVal.toFloat()
                val barH = (size.height - 6.dp.toPx()) * frac
                val x = i * slotW + (slotW - barW) / 2f
                val y = size.height - barH
                drawRoundRect(
                    color = barColor.copy(alpha = 0.13f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (v > 0) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH.coerceAtLeast(4.dp.toPx())),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEachIndexed { idx, lbl ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = values.getOrElse(idx) { 0 }.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (values.getOrElse(idx) { 0 } > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = lbl,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleLineChart(
    labels: List<String>,
    values: List<Int>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (values.size < 2) return@Canvas
            val stepX = size.width / (values.size - 1)
            val path = Path()
            values.forEachIndexed { i, v ->
                val x = i * stepX
                val y = size.height - (v.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx())
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            values.forEachIndexed { i, v ->
                val x = i * stepX
                val y = size.height - (v.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx())
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(x, y))
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(x, y))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, lbl ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = values.getOrElse(idx) { 0 }.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = lineColor
                    )
                    Text(
                        text = lbl,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun DonutBreakdownChart(
    slices: List<Triple<String, Int, Color>>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.second }.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val strokeWidth = 18.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                if (slices.all { it.second == 0 }) {
                    drawArc(
                        color = NeutralGrayBgSoft,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeWidth)
                    )
                } else {
                    var start = -90f
                    slices.forEach { (_, value, color) ->
                        if (value > 0) {
                            val sweep = (value.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = color,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(strokeWidth, cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerValue, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text(centerLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { (label, value, color) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
            }
        }
    }
}
