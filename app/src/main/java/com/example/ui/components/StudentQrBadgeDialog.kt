package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StudentEntity
import com.example.licensing.QrCodeGenerator
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.theme.ResponsiveModalDialog

@Composable
fun StudentQrBadgeDialog(
    student: StudentEntity,
    schoolName: String = "",
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    val context = LocalContext.current
    val isArabic = strings.languageCode.startsWith("ar", ignoreCase = true)
    val isEnglish = strings.languageCode.startsWith("en", ignoreCase = true)

    val refId = student.referenceId.trim()
    val badgeId = student.badgeCode.trim()
    val hasDistinctBadge = refId.isNotEmpty() && badgeId.isNotEmpty() && !refId.equals(badgeId, ignoreCase = true)

    // Default to carrying the student's ID (referenceId) as requested.
    var useBadgeInstead by remember(student.id) { mutableStateOf(refId.isEmpty()) }
    val qrPayload = remember(refId, badgeId, useBadgeInstead) {
        when {
            useBadgeInstead && badgeId.isNotEmpty() -> badgeId
            refId.isNotEmpty() -> refId
            badgeId.isNotEmpty() -> badgeId
            else -> student.id.toString()
        }
    }
    val qrBitmap = remember(qrPayload) {
        QrCodeGenerator.generateImageBitmap(content = qrPayload, sizePx = 720)
    }

    val titleText = when {
        isArabic -> "رمز QR للتلميذ"
        isEnglish -> "Student QR Badge"
        else -> "Code QR de l'élève"
    }
    val idTabLabel = when {
        isArabic -> "رقم التعريف"
        isEnglish -> "Student ID"
        else -> "ID élève"
    }
    val badgeTabLabel = when {
        isArabic -> "رمز البطاقة"
        isEnglish -> "Badge"
        else -> "Badge"
    }
    val hintText = when {
        isArabic -> "اعرض هذا الرمز أمام الكاميرا لتسجيل الدخول بسرعة."
        isEnglish -> "Present this QR code in front of the camera for instant check-in."
        else -> "Présentez ce code QR devant la caméra pour pointer rapidement l'élève."
    }
    val copyLabel = when {
        isArabic -> "نسخ المعرّف"
        isEnglish -> "Copy ID"
        else -> "Copier l'ID"
    }
    val copiedToast = when {
        isArabic -> "تم نسخ المعرّف"
        isEnglish -> "ID copied"
        else -> "ID copié"
    }

    ResponsiveModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CanteenSoftColors.BackgroundCream)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("student_qr_badge_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(CanteenSoftColors.OrangePrimary, CanteenSoftColors.OrangeSecondary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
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
                            text = schoolName.ifBlank { strings.appName },
                            style = MaterialTheme.typography.labelSmall,
                            color = CanteenSoftColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("student_qr_header_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeDesc,
                        tint = CanteenSoftColors.TextPrimary
                    )
                }
            }

            // Student identity strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CanteenSoftColors.CardWhite,
                border = BorderStroke(1.dp, CanteenSoftColors.PeachSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudentAvatar(student = student, size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.displayFullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${student.className} · ${student.referenceId.ifBlank { student.badgeCode }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CanteenSoftColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = CanteenSoftColors.PeachSoft
                    ) {
                        Text(
                            text = student.className,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.OrangePrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Optional toggle between student ID and badge code
            if (hasDistinctBadge) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CanteenSoftColors.CardWhite,
                    border = BorderStroke(1.dp, CanteenSoftColors.PeachLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QrPayloadSegment(
                            label = idTabLabel,
                            selected = !useBadgeInstead,
                            onClick = { useBadgeInstead = false },
                            testTag = "qr_payload_id_tab",
                            modifier = Modifier.weight(1f)
                        )
                        QrPayloadSegment(
                            label = badgeTabLabel,
                            selected = useBadgeInstead,
                            onClick = { useBadgeInstead = true },
                            testTag = "qr_payload_badge_tab",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // High-contrast crisp QR Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, CanteenSoftColors.PeachLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(0.86f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "$titleText ${student.displayFullName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = CanteenSoftColors.OrangePrimary,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CanteenSoftColors.PeachSoft
                    ) {
                        Text(
                            text = qrPayload,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = CanteenSoftColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall,
                color = CanteenSoftColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("student_id", qrPayload))
                        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CanteenSoftColors.OrangePrimary.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CanteenSoftColors.OrangePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("student_qr_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Badge,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copyLabel,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CanteenSoftColors.OrangePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("student_qr_close_button")
                ) {
                    Text(
                        text = strings.closeButton,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun QrPayloadSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(CanteenSoftColors.OrangePrimary, CanteenSoftColors.OrangeSecondary))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else CanteenSoftColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
