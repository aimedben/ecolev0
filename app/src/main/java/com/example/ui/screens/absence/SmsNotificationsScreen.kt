package com.example.ui.screens.absence

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.absence.AbsenceAnalytics
import com.example.absence.SmsDispatchManager
import com.example.data.local.AppSettings
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AppUserEntity
import com.example.data.local.entity.absence.NotificationTemplateEntity
import com.example.data.local.entity.absence.SmsMode
import com.example.data.local.entity.absence.SmsNotificationEntity
import com.example.data.local.entity.absence.SmsStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsNotificationsScreen(
    currentUser: AppUserEntity,
    settings: AppSettings,
    selectedDateKey: String,
    smsNotifications: List<SmsNotificationEntity>,
    templates: List<NotificationTemplateEntity>,
    isSending: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPrepareGroupedSms: (String) -> Unit,
    onSendBatch: (List<SmsNotificationEntity>) -> Unit,
    onRetrySms: (SmsNotificationEntity) -> Unit,
    onCancelSms: (SmsNotificationEntity) -> Unit,
    onSaveTemplate: (NotificationTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasSmsPermission = granted }
    val isSimReady = remember { SmsDispatchManager(context).isTelephonyReady().first }

    var statusFilter by remember { mutableStateOf<String?>(null) }
    var previewBatch by remember { mutableStateOf<List<SmsNotificationEntity>?>(null) }
    var editingTemplate by remember { mutableStateOf<NotificationTemplateEntity?>(null) }

    val filtered = remember(smsNotifications, statusFilter) {
        if (statusFilter == null) smsNotifications else smsNotifications.filter { it.status == statusFilter }
    }
    val readyToSend = remember(smsNotifications) {
        smsNotifications.filter { it.status == SmsStatus.PENDING || it.status == SmsStatus.SCHEDULED }
    }
    val concernedParentsCount = remember(smsNotifications, selectedDateKey) {
        smsNotifications.filter { it.dateKey == selectedDateKey }.map { it.studentId }.distinct().size
    }
    val samplePreview = remember(smsNotifications, templates, selectedDateKey) {
        smsNotifications.firstOrNull { it.dateKey == selectedDateKey }?.messageBody
            ?: templates.firstOrNull()?.body
                ?.replace("{NOM_ELEVE}", "Amrani Yacine")
                ?.replace("{CLASSE}", "1AM 1")
                ?.replace("{DATE}", AbsenceAnalytics.formatDateFrench(selectedDateKey))
                ?.replace("{SEANCE}", "M1 (08:00 - 09:00)")
                ?.replace("{TYPE_ABSENCE}", "Absence")
            ?: "Chers parents, votre enfant a été signalé absent."
    }

    Column(modifier = modifier.fillMaxSize().background(AbsColors.LavenderBg)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero lavender header card matching screenshot #7 ("X Parents concernés / Absences du jour")
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AbsColors.LavenderSurface,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(AbsColors.BlueSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AbsColors.BluePrimary, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$concernedParentsCount Parent(s) concerné(s)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AbsColors.TextPrimary
                            )
                            Text(
                                text = "Absences du ${AbsenceAnalytics.formatDateFrench(selectedDateKey)}",
                                fontSize = 12.sp,
                                color = AbsColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Real permission / SIM banner (honest status, never simulated)
            if (!hasSmsPermission || !isSimReady) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!hasSmsPermission) AbsColors.OrangeSoft else AbsColors.RedSoft,
                        border = BorderStroke(1.dp, (if (!hasSmsPermission) AbsColors.OrangeSolid else AbsColors.RedSolid).copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = if (!hasSmsPermission) AbsColors.OrangeDark else AbsColors.RedDark)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!hasSmsPermission) "Permission SEND_SMS requise" else "Carte SIM absente",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AbsColors.TextPrimary
                                )
                                Text(
                                    text = if (!hasSmsPermission) "Autorisez l'envoi SMS Android réel." else "Aucun réseau mobile/SIM détecté sur cet appareil.",
                                    fontSize = 11.sp,
                                    color = AbsColors.TextSecondary
                                )
                            }
                            if (!hasSmsPermission) {
                                Button(
                                    onClick = { smsPermissionLauncher.launch(Manifest.permission.SEND_SMS) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                                    modifier = Modifier.heightIn(min = 40.dp).testTag("request_sms_permission_btn")
                                ) { Text("Autoriser", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }

            // "Aperçu du message" card matching screenshot #7
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aperçu du message", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AbsColors.LavenderSurface,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = samplePreview,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = AbsColors.TextPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // Settings rows matching screenshot #7 (Mode d'envoi, Regroupement, Confirmation Switch)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AbsColors.CardWhite,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = AbsColors.BluePrimary)
                            Text("Mode d'envoi", fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary, modifier = Modifier.weight(1f))
                            Text(
                                text = when (settings.smsMode) {
                                    SmsMode.AUTO_DELAY -> "Auto (${settings.smsAutoDelayMinutes}m)"
                                    SmsMode.GROUPED_EOD -> "Groupé fin journée"
                                    else -> "Manuel"
                                },
                                fontSize = 12.sp,
                                color = AbsColors.PurplePrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(SmsMode.MANUAL to "Manuel", SmsMode.AUTO_DELAY to "Automatique", SmsMode.GROUPED_EOD to "Groupé").forEach { (m, lbl) ->
                                FilterChip(
                                    selected = settings.smsMode == m,
                                    onClick = { onUpdateSettings { it.copy(smsMode = m) } },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = AbsColors.BluePrimary)
                            Text("Regroupement", fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary, modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { onPrepareGroupedSms(selectedDateKey) },
                                modifier = Modifier.heightIn(min = 38.dp).testTag("generate_grouped_sms_btn")
                            ) { Text("Générer", fontSize = 12.sp) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(AbsColors.BlueSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AbsColors.BluePrimary, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Confirmation", fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
                                Text("Avant envoi", fontSize = 11.sp, color = AbsColors.TextSecondary)
                            }
                            Switch(
                                checked = settings.smsConfirmBeforeSend,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(smsConfirmBeforeSend = v) } },
                                colors = SwitchDefaults.colors(checkedTrackColor = AbsColors.PurplePrimary)
                            )
                        }
                    }
                }
            }

            // Templates
            item {
                Text("Modèles SMS", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
            }
            items(templates, key = { "tpl_${it.id}" }) { tpl ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AbsColors.CardWhite,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier.fillMaxWidth().clickable { editingTemplate = tpl }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary, fontSize = 13.sp)
                            Text(tpl.body, fontSize = 11.sp, color = AbsColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier", tint = AbsColors.PurplePrimary)
                    }
                }
            }

            // Queue & History
            item {
                Text("Historique & File (${filtered.size})", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
                Spacer(Modifier.size(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("Tous") })
                    listOf(SmsStatus.PENDING to "En attente", SmsStatus.SENT to "Envoyés", SmsStatus.FAILED to "Échoués").forEach { (c, l) ->
                        FilterChip(selected = statusFilter == c, onClick = { statusFilter = if (statusFilter == c) null else c }, label = { Text(l) })
                    }
                }
            }
            items(filtered, key = { it.id }) { sms ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AbsColors.CardWhite,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${sms.studentName} (${sms.className})", fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
                                Text(sms.parentPhone.ifBlank { "Numéro manquant" }, fontSize = 11.sp, color = AbsColors.TextSecondary)
                            }
                            StatusPillBadge(smsStatusColors(sms.status))
                        }
                        if (sms.errorMessage.isNotBlank()) {
                            Text(sms.errorMessage, fontSize = 11.sp, color = AbsColors.RedDark)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (sms.status != SmsStatus.SENT && sms.status != SmsStatus.CANCELLED) {
                                TextButton(onClick = { onRetrySms(sms) }, enabled = currentUser.canSendSms && !isSending) {
                                    Text(if (sms.status == SmsStatus.FAILED) "Réessayer" else "Envoyer")
                                }
                                TextButton(onClick = { onCancelSms(sms) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = AbsColors.RedDark)
                                    Text("Annuler", color = AbsColors.RedDark)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky royal purple bottom button matching screenshot #7
        Surface(color = AbsColors.CardWhite, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp)) {
                Button(
                    onClick = {
                        if (readyToSend.isNotEmpty()) previewBatch = readyToSend
                        else onPrepareGroupedSms(selectedDateKey)
                    },
                    enabled = currentUser.canSendSms && !isSending,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("preview_send_sms_btn")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (readyToSend.isNotEmpty()) "Programmer l'envoi (${readyToSend.size})" else "Générer & programmer",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }

    previewBatch?.let { batch ->
        val missing = batch.count { !StudentEntity.isValidParentPhone(it.parentPhone) }
        AlertDialog(
            onDismissRequest = { previewBatch = null },
            title = { Text("Confirmation d'envoi SMS") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${batch.size} SMS prêt(s) à envoyer via SmsManager.")
                    if (missing > 0) Text("⚠ $missing numéro(s) manquant(s) ou invalide(s).", color = AbsColors.RedDark, fontSize = 12.sp)
                    batch.take(5).forEach { Text("• ${it.studentName} (${it.parentPhone.ifBlank { "—" }})", fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(onClick = { onSendBatch(batch); previewBatch = null }, colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary)) {
                    Text("Confirmer l'envoi")
                }
            },
            dismissButton = { TextButton(onClick = { previewBatch = null }) { Text("Annuler") } }
        )
    }

    editingTemplate?.let { tpl ->
        var title by remember { mutableStateOf(tpl.title) }
        var body by remember { mutableStateOf(tpl.body) }
        AlertDialog(
            onDismissRequest = { editingTemplate = null },
            title = { Text("Modifier le modèle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Text("{NOM_ELEVE}, {CLASSE}, {DATE}, {SEANCE}, {TYPE_ABSENCE}", fontSize = 10.sp, color = AbsColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(onClick = { onSaveTemplate(tpl.copy(title = title.trim(), body = body.trim())); editingTemplate = null }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { editingTemplate = null }) { Text("Annuler") } }
        )
    }
}
