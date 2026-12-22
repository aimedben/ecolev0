package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StudentEntity
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.theme.WarningOrangeBgSoft
import com.example.ui.theme.WarningOrangeDark

enum class CheckInInputMode {
    FACIAL,
    QR_CODE,
    MANUAL
}

@Composable
fun CheckInModeSelectorBar(
    selectedMode: CheckInInputMode,
    onModeSelected: (CheckInInputMode) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val isArabic = strings.languageCode.startsWith("ar", ignoreCase = true)
    val isEnglish = strings.languageCode.startsWith("en", ignoreCase = true)

    val facialLabel = when {
        isArabic -> "الوجه"
        isEnglish -> "Face"
        else -> "Faciale"
    }
    val qrLabel = when {
        isArabic -> "رمز QR"
        isEnglish -> "QR Code"
        else -> "Code QR"
    }
    val manualLabel = when {
        isArabic -> "يدوي"
        isEnglish -> "Manual"
        else -> "Manuel"
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = CanteenSoftColors.CardWhite,
        border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("checkin_mode_selector_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckInModeChip(
                label = facialLabel,
                icon = Icons.Rounded.FaceRetouchingNatural,
                selected = selectedMode == CheckInInputMode.FACIAL,
                compact = compact,
                onClick = { onModeSelected(CheckInInputMode.FACIAL) },
                testTag = "checkin_mode_facial",
                modifier = Modifier.weight(1f)
            )
            CheckInModeChip(
                label = qrLabel,
                icon = Icons.Rounded.QrCode2,
                selected = selectedMode == CheckInInputMode.QR_CODE,
                compact = compact,
                onClick = { onModeSelected(CheckInInputMode.QR_CODE) },
                testTag = "checkin_mode_qr",
                modifier = Modifier.weight(1f)
            )
            CheckInModeChip(
                label = manualLabel,
                icon = Icons.Rounded.TouchApp,
                selected = selectedMode == CheckInInputMode.MANUAL,
                compact = compact,
                onClick = { onModeSelected(CheckInInputMode.MANUAL) },
                testTag = "checkin_mode_manual",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CheckInModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(CanteenSoftColors.OrangePrimary, CanteenSoftColors.OrangeSecondary))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val contentColor = if (selected) Color.White else CanteenSoftColors.NavInactive

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 14.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(if (compact) 18.dp else 20.dp)
        )
        Spacer(modifier = Modifier.width(if (compact) 5.dp else 7.dp))
        Text(
            text = label,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QrLiveViewfinderOverlay(
    hintText: String,
    unrecognizedCode: String?,
    statusPillBottomPadding: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = (size.minDimension * 0.62f).coerceAtLeast(120f)
            val left = (size.width - side) * 0.5f
            val top = (size.height - side) * 0.48f
            val right = left + side
            val bottom = top + side
            val corner = side * 0.16f
            val strokeW = 5.dp.toPx()
            val accent = CanteenSoftColors.OrangePrimary

            // Subtle dim scrim outside the reticle without hiding the feed
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(left, top),
                size = Size(side, side),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Corner brackets
            drawLine(accent, Offset(left, top + corner), Offset(left, top), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(left, top), Offset(left + corner, top), strokeW, StrokeCap.Round)

            drawLine(accent, Offset(right - corner, top), Offset(right, top), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(right, top), Offset(right, top + corner), strokeW, StrokeCap.Round)

            drawLine(accent, Offset(left, bottom - corner), Offset(left, bottom), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(left, bottom), Offset(left + corner, bottom), strokeW, StrokeCap.Round)

            drawLine(accent, Offset(right - corner, bottom), Offset(right, bottom), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(right, bottom - corner), Offset(right, bottom), strokeW, StrokeCap.Round)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = statusPillBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!unrecognizedCode.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = WarningOrangeBgSoft.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, WarningOrangeDark.copy(alpha = 0.4f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = WarningOrangeDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = String.format(strings.qrCodeNotRecognizedFmt, unrecognizedCode),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = WarningOrangeDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, CanteenSoftColors.PeachLight),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = CanteenSoftColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ManualCheckInInlinePanel(
    students: List<StudentEntity>,
    onSelectStudent: (StudentEntity) -> Unit,
    onSwitchToQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val isArabic = strings.languageCode.startsWith("ar", ignoreCase = true)
    val isEnglish = strings.languageCode.startsWith("en", ignoreCase = true)
    var query by remember { mutableStateOf("") }

    val filtered = remember(students, query) {
        if (query.isBlank()) students
        else students.filter {
            it.firstName.contains(query, ignoreCase = true) ||
                it.lastName.contains(query, ignoreCase = true) ||
                it.fullName.contains(query, ignoreCase = true) ||
                it.className.contains(query, ignoreCase = true) ||
                it.badgeCode.contains(query, ignoreCase = true) ||
                it.referenceId.contains(query, ignoreCase = true)
        }
    }

    val titleText = when {
        isArabic -> "تسجيل يدوي"
        isEnglish -> "Manual check-in"
        else -> "Pointage manuel"
    }
    val countFmt = when {
        isArabic -> "%d تلميذ"
        isEnglish -> "%d students"
        else -> "%d élève(s)"
    }
    val tapHint = when {
        isArabic -> "اضغط على التلميذ لتسجيل حضوره فوراً."
        isEnglish -> "Tap a student to record their check-in immediately."
        else -> "Touchez un élève pour enregistrer son passage immédiatement."
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("manual_inline_checkin_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CanteenSoftColors.PeachSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CanteenSoftColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tapHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = CanteenSoftColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = CanteenSoftColors.PeachSoft
            ) {
                Text(
                    text = String.format(countFmt, filtered.size),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CanteenSoftColors.OrangePrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.supervisorSearchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = CanteenSoftColors.OrangePrimary
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeDesc)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CanteenSoftColors.OrangePrimary,
                    unfocusedBorderColor = CanteenSoftColors.PeachLight,
                    focusedContainerColor = CanteenSoftColors.BackgroundCream,
                    unfocusedContainerColor = CanteenSoftColors.BackgroundCream
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_inline_search_input")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CanteenSoftColors.PeachSoft,
                border = BorderStroke(1.dp, CanteenSoftColors.PeachLight),
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSwitchToQr)
                    .testTag("manual_inline_switch_qr_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = strings.scanStudentQrButtonDesc,
                        tint = CanteenSoftColors.OrangePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noStudentsFound,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CanteenSoftColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(filtered, key = { it.id }) { stu ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectStudent(stu) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("manual_inline_student_${stu.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentAvatar(student = stu, size = 42.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stu.displayFullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CanteenSoftColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stu.className} · ID: ${stu.referenceId.ifBlank { stu.badgeCode }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CanteenSoftColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = CanteenSoftColors.GreenPastel
                        ) {
                            Box(
                                modifier = Modifier.padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "${strings.checkInStudentButton} ${stu.displayFullName}",
                                    tint = CanteenSoftColors.GreenAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = CanteenSoftColors.ChartGrid)
                }
            }
        }
    }
}
