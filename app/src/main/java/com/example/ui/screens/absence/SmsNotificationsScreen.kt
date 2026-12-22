package com.example.ui.screens.absence

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.absence.SmsDispatchManager
import com.example.data.local.AppSettings
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AppUserEntity
import com.example.data.local.entity.absence.NotificationTemplateEntity
import com.example.data.local.entity.absence.SmsEventType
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
    students: List<StudentEntity> = emptyList(),
    classes: List<SchoolClassEntity> = emptyList(),
    onSendCustomSms: ((List<StudentEntity>, String, String, Boolean, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    val context = LocalContext.current
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasSmsPermission = granted }
    val isSimReady = remember(s.isArabic) { SmsDispatchManager(context).isTelephonyReady(s.isArabic).first }

    // 0 = Envoi, 1 = Historique, 2 = Modèles & Réglages
    var activeSubTab by remember { mutableIntStateOf(0) }
    var showCustomComposer by remember { mutableStateOf(false) }

    var statusFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var previewBatch by remember { mutableStateOf<List<SmsNotificationEntity>?>(null) }
    var editingTemplate by remember { mutableStateOf<NotificationTemplateEntity?>(null) }

    val statusCounts = remember(smsNotifications) {
        smsNotifications.groupingBy { it.status }.eachCount()
    }
    val filtered = remember(smsNotifications, statusFilter, searchQuery) {
        smsNotifications.filter { sms ->
            val matchStatus = statusFilter == null || sms.status == statusFilter
            val matchQuery = searchQuery.isBlank() ||
                sms.studentName.contains(searchQuery, ignoreCase = true) ||
                sms.className.contains(searchQuery, ignoreCase = true) ||
                sms.parentPhone.contains(searchQuery, ignoreCase = true) ||
                sms.messageBody.contains(searchQuery, ignoreCase = true)
            matchStatus && matchQuery
        }
    }
    val readyToSend = remember(smsNotifications) {
        smsNotifications.filter { it.status == SmsStatus.PENDING || it.status == SmsStatus.SCHEDULED }
    }
    val sentCount = statusCounts[SmsStatus.SENT] ?: 0
    val failedCount = statusCounts[SmsStatus.FAILED] ?: 0
    val concernedParentsCount = remember(smsNotifications, selectedDateKey) {
        smsNotifications.filter { it.dateKey == selectedDateKey }.map { it.studentId }.distinct().size
    }
    val samplePreview = remember(smsNotifications, templates, selectedDateKey, s.languageCode) {
        val defaultTpl = templates.firstOrNull()?.localizedBody(s.isArabic)
            ?: NotificationTemplateEntity.defaultTemplatesForLanguage(s.isArabic).firstOrNull()?.body
        val existingToday = smsNotifications.firstOrNull { it.dateKey == selectedDateKey }?.messageBody
        existingToday
            ?: defaultTpl
                ?.replace("{NOM_ELEVE}", x.smsSampleStudentName)
                ?.replace("{CLASSE}", "1AM 1")
                ?.replace("{DATE}", s.formatDateKey(selectedDateKey))
                ?.replace("{SEANCE}", "M1 (08:00 - 09:00)")
                ?.replace("{TYPE_ABSENCE}", s.statusAbsent)
            ?: x.smsSampleFallbackBody
    }

    val purpleChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AbsColors.PurplePrimary,
        selectedLabelColor = Color.White,
        containerColor = AbsColors.CardWhite,
        labelColor = AbsColors.TextPrimary
    )
    val purpleChipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = AbsColors.LavenderBorder,
        selectedBorderColor = AbsColors.PurplePrimary
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AbsColors.LavenderBg)
    ) {
        // Segmented pill tabs matching mockup Panels 2 & 3
        Surface(
            color = AbsColors.CardWhite,
            border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.8f)),
            shadowElevation = 3.dp,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    0 to String.format(s.locale, x.smsSubTabSendFmt, readyToSend.size),
                    1 to x.smsSubTabHistory,
                    2 to x.smsSubTabTemplates
                ).forEach { (tabIdx, label) ->
                    val active = activeSubTab == tabIdx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) AbsColors.PurplePrimary else Color.Transparent,
                        shadowElevation = if (active) 3.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeSubTab = tabIdx }
                            .testTag("sms_subtab_$tabIdx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = if (active) Color.White else AbsColors.TextSecondary,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Permission / SIM warning banner matching mockup (crisp white card + purple triangle + purple button)
            if (!hasSmsPermission || !isSimReady) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AbsColors.CardWhite,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (!hasSmsPermission) AbsColors.PurplePrimary else AbsColors.RedDark,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!hasSmsPermission) s.smsPermissionRequired else s.smsSimMissing,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = AbsColors.TextPrimary
                                )
                                Text(
                                    text = if (!hasSmsPermission) s.smsPermissionDesc else s.smsSimMissingDesc,
                                    fontSize = 11.sp,
                                    color = AbsColors.TextSecondary
                                )
                            }
                            if (!hasSmsPermission) {
                                Button(
                                    onClick = { smsPermissionLauncher.launch(Manifest.permission.SEND_SMS) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("request_sms_permission_btn")
                                ) { Text(s.smsAllowBtn, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                        }
                    }
                }
            }

            when (activeSubTab) {
                0 -> {
                    // KPI Summary Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SmsKpiPill(x.smsKpiPending, "${readyToSend.size}", AbsColors.PurplePrimary, AbsColors.PurpleSoft, Modifier.weight(1f))
                            SmsKpiPill(x.smsKpiSent, "$sentCount", AbsColors.GreenDark, AbsColors.GreenSoft, Modifier.weight(1f))
                            SmsKpiPill(x.smsKpiFailed, "$failedCount", AbsColors.RedDark, AbsColors.RedSoft, Modifier.weight(1f))
                        }
                    }

                    // Prominent Custom Event SMS Card
                    if (onSendCustomSms != null && students.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(enabled = currentUser.canSendSms && !isSending) {
                                        showCustomComposer = true
                                    }
                                    .testTag("open_custom_sms_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(AbsColors.PurpleDeep, AbsColors.PurplePrimary, AbsColors.PurpleBright)
                                            )
                                        )
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = x.smsCustomCardTitle,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = x.smsCustomCardSubtitle,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = x.openDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Absences of the day card + Message preview card matching mockup Panel 2
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AbsColors.CardWhite,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = AbsColors.PurplePrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = String.format(s.locale, s.smsParentsConcerned, concernedParentsCount),
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary
                                    )
                                    Text(
                                        text = String.format(s.locale, s.smsAbsencesOfDay, s.formatDateKey(selectedDateKey)),
                                        fontSize = 12.sp,
                                        color = AbsColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AbsColors.CardWhite,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = s.smsMessagePreview,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AbsColors.TextPrimary
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AbsColors.PurpleSoft.copy(alpha = 0.85f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = samplePreview,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AbsColors.PurpleDeep,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onPrepareGroupedSms(selectedDateKey) },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.2.dp, AbsColors.PurpleLight.copy(alpha = 0.8f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsColors.PurplePrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("generate_grouped_sms_btn")
                                ) {
                                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(x.smsGenerateGroupedBtn, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                }
                            }
                        }
                    }

                    // Quick view of pending queue (max 5)
                    if (readyToSend.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    String.format(s.locale, x.smsQueueTitleFmt, readyToSend.size),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AbsColors.TextPrimary
                                )
                                TextButton(
                                    onClick = { activeSubTab = 1 },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(x.smsSeeAllBtn, color = AbsColors.PurplePrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        items(readyToSend.take(5), key = { "queue_${it.id}" }) { sms ->
                            SmsNotificationCard(
                                sms = sms,
                                s = s,
                                x = x,
                                canSendSms = currentUser.canSendSms,
                                isSending = isSending,
                                onRetry = { onRetrySms(sms) },
                                onCancel = { onCancelSms(sms) }
                            )
                        }
                    }
                }

                1 -> {
                    // Search + Filter Chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                String.format(s.locale, s.smsHistoryTitle, filtered.size),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AbsColors.TextPrimary
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(s.smsSearchPlaceholder, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AbsColors.PurplePrimary) },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AbsColors.PurplePrimary,
                                    unfocusedBorderColor = AbsColors.LavenderBorder,
                                    focusedContainerColor = AbsColors.CardWhite,
                                    unfocusedContainerColor = AbsColors.CardWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sms_history_search_field")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = statusFilter == null,
                                    onClick = { statusFilter = null },
                                    label = { Text("${s.smsFilterAll} (${smsNotifications.size})", fontSize = 12.sp) },
                                    shape = RoundedCornerShape(50),
                                    colors = purpleChipColors,
                                    border = if (statusFilter == null) null else purpleChipBorder,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                listOf(
                                    SmsStatus.PENDING to s.smsFilterPending,
                                    SmsStatus.SCHEDULED to s.smsFilterScheduled,
                                    SmsStatus.SENT to s.smsFilterSent,
                                    SmsStatus.FAILED to s.smsFilterFailed,
                                    SmsStatus.CANCELLED to s.smsFilterCancelled
                                ).forEach { (code, lbl) ->
                                    val cnt = statusCounts[code] ?: 0
                                    val selected = statusFilter == code
                                    FilterChip(
                                        selected = selected,
                                        onClick = { statusFilter = if (selected) null else code },
                                        label = { Text("$lbl ($cnt)", fontSize = 12.sp) },
                                        shape = RoundedCornerShape(50),
                                        colors = purpleChipColors,
                                        border = if (selected) null else purpleChipBorder,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AbsColors.CardWhite,
                                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.smsNoHistoryMatch,
                                    fontSize = 13.sp,
                                    color = AbsColors.TextSecondary,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { sms ->
                        SmsNotificationCard(
                            sms = sms,
                            s = s,
                            x = x,
                            canSendSms = currentUser.canSendSms,
                            isSending = isSending,
                            onRetry = { onRetrySms(sms) },
                            onCancel = { onCancelSms(sms) }
                        )
                    }
                }

                2 -> {
                    // Separate elevated SMS Language card matching mockup Panel 3
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AbsColors.CardWhite,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(AbsColors.PurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = AbsColors.PurplePrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        x.smsLanguageLabel,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        x.smsLanguageSubtitle,
                                        fontSize = 11.sp,
                                        color = AbsColors.TextSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = AbsColors.LavenderSurface,
                                    border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.7f))
                                ) {
                                    Row(modifier = Modifier.padding(3.dp)) {
                                        listOf("FR" to "FR", "AR" to "عربي").forEach { (code, lbl) ->
                                            val sel = (code == "AR") == s.isArabic
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (sel) AbsColors.PurplePrimary else Color.Transparent,
                                                shadowElevation = if (sel) 2.dp else 0.dp,
                                                modifier = Modifier
                                                    .heightIn(min = 42.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { onUpdateSettings { it.copy(language = code) } }
                                                    .testTag("sms_lang_toggle_$code")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = lbl,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (sel) Color.White else AbsColors.TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Separate elevated Send Mode + Auto/Confirm card matching mockup Panel 3
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AbsColors.CardWhite,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(AbsColors.PurpleSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = AbsColors.PurplePrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Text(
                                        s.smsSendMode,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AbsColors.TextPrimary,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = when (settings.smsMode) {
                                            SmsMode.AUTO_DELAY -> String.format(s.locale, x.smsModeAutoFmt, settings.smsAutoDelayMinutes)
                                            SmsMode.GROUPED_EOD -> x.smsModeGroupedEod
                                            else -> s.smsModeManual
                                        },
                                        fontSize = 12.sp,
                                        color = AbsColors.PurplePrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        SmsMode.MANUAL to s.smsModeManual,
                                        SmsMode.AUTO_DELAY to s.smsModeAuto,
                                        SmsMode.GROUPED_EOD to s.smsModeGrouped
                                    ).forEach { (m, lbl) ->
                                        val selected = settings.smsMode == m
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) AbsColors.PurplePrimary else AbsColors.CardWhite,
                                            shadowElevation = if (selected) 2.dp else 0.dp,
                                            border = if (selected) null else BorderStroke(1.dp, AbsColors.LavenderBorder),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onUpdateSettings { it.copy(smsMode = m) } }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (selected) Color.White else AbsColors.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = AbsColors.LavenderBorder.copy(alpha = 0.7f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(AbsColors.PurpleSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = AbsColors.PurplePrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            s.smsConfirmTitle,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = AbsColors.TextPrimary,
                                            fontSize = 13.5.sp
                                        )
                                        Text(
                                            s.smsConfirmSubtitle,
                                            fontSize = 11.sp,
                                            color = AbsColors.TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = settings.smsConfirmBeforeSend,
                                        onCheckedChange = { v -> onUpdateSettings { it.copy(smsConfirmBeforeSend = v) } },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = AbsColors.PurplePrimary,
                                            checkedThumbColor = Color.White,
                                            uncheckedTrackColor = AbsColors.LavenderSurface,
                                            uncheckedBorderColor = AbsColors.LavenderBorder
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Templates list styled cleanly as elevated white cards with purple edit icon (Panel 3)
                    item {
                        Text(
                            s.smsTemplatesTitle,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AbsColors.TextPrimary
                        )
                    }
                    items(templates, key = { "tpl_${it.id}" }) { tpl ->
                        val displayTitle = tpl.localizedTitle(s.isArabic)
                        val displayBody = tpl.localizedBody(s.isArabic)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AbsColors.CardWhite,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, AbsColors.LavenderBorder.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { editingTemplate = tpl }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(displayTitle, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary, fontSize = 14.sp)
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = AbsColors.PurpleTint
                                        ) {
                                            Text(
                                                text = x.eventTypeLabel(tpl.templateKey),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AbsColors.PurpleDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(displayBody, fontSize = 12.sp, color = AbsColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.Edit, contentDescription = x.editDesc, tint = AbsColors.PurplePrimary)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        // Floating full-width Royal Purple gradient pill CTA matching Panels 2 & 3
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AbsColors.LavenderBg)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Button(
                onClick = {
                    if (readyToSend.isNotEmpty()) previewBatch = readyToSend
                    else onPrepareGroupedSms(selectedDateKey)
                },
                enabled = currentUser.canSendSms && !isSending,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("preview_send_sms_btn")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(AbsColors.PurpleDeep, AbsColors.PurplePrimary, AbsColors.PurpleBright)
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSending) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (readyToSend.isNotEmpty()) String.format(s.locale, s.smsProgramSendBtn, readyToSend.size) else s.smsGenerateAndProgramBtn,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCustomComposer && onSendCustomSms != null) {
        CustomSmsComposerDialog(
            students = students,
            classes = classes,
            selectedDateKey = selectedDateKey,
            canSendSms = currentUser.canSendSms,
            isSending = isSending,
            onDismiss = { showCustomComposer = false },
            onSubmit = { selected, body, eventLabel, sendNow, isArMsg ->
                onSendCustomSms(selected, body, eventLabel, sendNow, isArMsg)
                showCustomComposer = false
            }
        )
    }

    previewBatch?.let { batch ->
        val missing = batch.count { !StudentEntity.isValidParentPhone(it.parentPhone) }
        AlertDialog(
            onDismissRequest = { previewBatch = null },
            containerColor = AbsColors.CardWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text(s.smsConfirmDialogTitle, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(String.format(s.locale, x.smsConfirmReadyFmt, batch.size), color = AbsColors.TextPrimary)
                    if (missing > 0) Text(String.format(s.locale, x.smsConfirmMissingWarnFmt, missing), color = AbsColors.RedDark, fontSize = 12.sp)
                    batch.take(5).forEach { Text("• ${it.studentName} (${it.parentPhone.ifBlank { "—" }})", fontSize = 12.sp, color = AbsColors.TextSecondary) }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSendBatch(batch); previewBatch = null },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary)
                ) {
                    Text(s.smsConfirmSendBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { previewBatch = null }) { Text(s.cancel, color = AbsColors.TextSecondary) }
            }
        )
    }

    editingTemplate?.let { tpl ->
        var title by remember(tpl.id, s.isArabic) { mutableStateOf(tpl.localizedTitle(s.isArabic)) }
        var body by remember(tpl.id, s.isArabic) { mutableStateOf(tpl.localizedBody(s.isArabic)) }
        val defaultForLang = remember(tpl.templateKey, s.isArabic) {
            NotificationTemplateEntity.defaultTemplatesForLanguage(s.isArabic).firstOrNull { it.templateKey == tpl.templateKey }
        }
        AlertDialog(
            onDismissRequest = { editingTemplate = null },
            containerColor = AbsColors.CardWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text(s.smsEditTemplateTitle, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(s.smsTemplateTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text(s.smsTemplateBodyLabel) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(x.smsTokenHintHeader, fontSize = 10.sp, color = AbsColors.TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "{NOM_ELEVE}" to x.smsTokenNameDesc,
                            "{CLASSE}" to x.smsTokenClassDesc,
                            "{DATE}" to x.smsTokenDateDesc,
                            "{SEANCE}" to x.smsTokenSessionDesc,
                            "{TYPE_ABSENCE}" to x.smsTokenTypeDesc
                        ).forEach { (token, desc) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AbsColors.PurpleSoft,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        body = if (body.isBlank()) token else "$body $token"
                                    }
                            ) {
                                Text(
                                    text = "+ $desc",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsColors.PurpleDeep,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    if (defaultForLang != null) {
                        TextButton(
                            onClick = {
                                title = defaultForLang.title
                                body = defaultForLang.body
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = AbsColors.PurplePrimary)
                            Spacer(Modifier.width(4.dp))
                            Text(x.smsTemplateResetToDefault, fontSize = 12.sp, color = AbsColors.PurplePrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSaveTemplate(tpl.copy(title = title.trim(), body = body.trim())); editingTemplate = null },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary)
                ) { Text(s.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingTemplate = null }) { Text(s.cancel, color = AbsColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun SmsKpiPill(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = accent)
            }
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AbsColors.TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun SmsNotificationCard(
    sms: SmsNotificationEntity,
    s: AbsenceStrings,
    x: AbsenceExtraStrings,
    canSendSms: Boolean,
    isSending: Boolean,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${sms.studentName} (${sms.className})",
                            fontWeight = FontWeight.Bold,
                            color = AbsColors.TextPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (sms.eventType.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (sms.eventType == SmsEventType.CUSTOM) AbsColors.PurpleSoft else AbsColors.LavenderSurface
                            ) {
                                Text(
                                    text = x.eventTypeLabel(sms.eventType),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsColors.PurpleDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "${sms.parentPhone.ifBlank { s.smsMissingPhone }} • ${s.formatDateKey(sms.dateKey)}",
                        fontSize = 11.sp,
                        color = AbsColors.TextSecondary
                    )
                }
                StatusPillBadge(smsStatusColors(sms.status, s))
            }
            Text(
                text = sms.messageBody,
                fontSize = 12.sp,
                color = AbsColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (sms.errorMessage.isNotBlank()) {
                Text(sms.errorMessage, fontSize = 11.sp, color = AbsColors.RedDark)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val actionLabel = when (sms.status) {
                    SmsStatus.FAILED -> s.smsRetryBtn
                    SmsStatus.SENT, SmsStatus.CANCELLED -> s.smsResendBtn
                    else -> s.smsSendNowBtn
                }
                TextButton(
                    onClick = onRetry,
                    enabled = canSendSms && !isSending,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sms_resend_btn_${sms.id}")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = AbsColors.PurplePrimary)
                    Spacer(Modifier.width(4.dp))
                    Text(actionLabel, fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                }
                if (sms.status != SmsStatus.SENT && sms.status != SmsStatus.CANCELLED) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = AbsColors.RedDark)
                        Text(s.smsCancelBtn, color = AbsColors.RedDark)
                    }
                }
            }
        }
    }
}
