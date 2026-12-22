package com.example.ui.screens.absence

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.absence.AbsenceAnalytics
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity

private data class EventSmsPreset(
    val label: String,
    val body: String
)

private val DefaultEventPresets = listOf(
    EventSmsPreset(
        label = "Réunion parents",
        body = "Chers parents de {NOM_ELEVE} ({CLASSE}), vous êtes conviés à une réunion d'information le {DATE}. Votre présence est souhaitée. L'administration."
    ),
    EventSmsPreset(
        label = "Événement / Sortie",
        body = "Chers parents de {NOM_ELEVE} ({CLASSE}), une sortie scolaire est prévue le {DATE}. Merci de contacter l'administration pour confirmation."
    ),
    EventSmsPreset(
        label = "Convocation",
        body = "Chers parents de {NOM_ELEVE} ({CLASSE}), merci de vous présenter à l'administration concernant votre enfant dès le {DATE}."
    ),
    EventSmsPreset(
        label = "Rappel",
        body = "Information importante concernant {NOM_ELEVE} ({CLASSE}) en date du {DATE}. Merci de vérifier le cahier de liaison."
    ),
    EventSmsPreset(
        label = "Message libre",
        body = ""
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomSmsComposerDialog(
    students: List<StudentEntity>,
    classes: List<SchoolClassEntity>,
    selectedDateKey: String,
    canSendSms: Boolean,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (selectedStudents: List<StudentEntity>, messageTemplate: String, eventLabel: String, sendImmediately: Boolean, isArabicMessage: Boolean) -> Unit
) {
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current

    var messageIsArabic by remember(s.isArabic) { mutableStateOf(s.isArabic) }
    val msgX = remember(messageIsArabic) {
        if (messageIsArabic) ArabicAbsenceExtraStrings else FrenchAbsenceExtraStrings
    }
    val msgLocale = remember(messageIsArabic) {
        if (messageIsArabic) java.util.Locale("ar", "DZ") else java.util.Locale.FRANCE
    }

    var step by remember { mutableIntStateOf(0) } // 0 = Destinataires, 1 = Message
    var classFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<Int>()) }
    var selectedPresetKey by remember { mutableStateOf(msgX.customSmsPresets.first().key) }
    var messageBody by remember { mutableStateOf(msgX.customSmsPresets.first().body) }

    val activePreset = remember(msgX, selectedPresetKey) {
        msgX.customSmsPresets.firstOrNull { it.key == selectedPresetKey } ?: msgX.customSmsPresets.first()
    }

    val sortedStudents = remember(students) {
        students.filter { it.isActive }.sortedBy { "${it.className}|${it.displayFullName}" }
    }
    val filteredStudents = remember(sortedStudents, classFilter, searchQuery) {
        sortedStudents.filter { stu ->
            val matchClass = classFilter == null || stu.className == classFilter
            val matchQuery = searchQuery.isBlank() ||
                stu.displayFullName.contains(searchQuery, ignoreCase = true) ||
                stu.className.contains(searchQuery, ignoreCase = true) ||
                stu.referenceId.contains(searchQuery, ignoreCase = true)
            matchClass && matchQuery
        }
    }
    val selectedStudents = remember(sortedStudents, selectedIds) {
        sortedStudents.filter { it.id in selectedIds }
    }
    val validPhoneCount = remember(selectedStudents) {
        selectedStudents.count { it.hasValidParentPhone }
    }
    val missingPhoneCount = selectedStudents.size - validPhoneCount

    val previewText = remember(messageBody, selectedStudents, selectedDateKey, messageIsArabic) {
        val sample = selectedStudents.firstOrNull()
        val sampleName = sample?.displayFullName ?: msgX.customSmsSampleName
        val sampleClass = sample?.className ?: "1AM 1"
        messageBody.trim()
            .replace("{NOM_ELEVE}", sampleName)
            .replace("{CLASSE}", sampleClass)
            .replace("{DATE}", AbsenceAnalytics.formatDate(selectedDateKey, msgLocale))
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AbsColors.PurplePrimary,
        selectedLabelColor = Color.White,
        containerColor = AbsColors.CardWhite,
        labelColor = AbsColors.TextPrimary
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AbsColors.LavenderBg,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Purple header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AbsColors.HeaderGradient)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("custom_sms_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = x.closeDesc, tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = x.customSmsTitle,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = String.format(s.locale, x.customSmsSubtitleFmt, selectedStudents.size, validPhoneCount),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "${selectedStudents.size}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Step switcher
                Surface(
                    color = AbsColors.CardWhite,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            0 to String.format(s.locale, x.customSmsStepStudentsFmt, selectedStudents.size),
                            1 to x.customSmsStepMessage
                        ).forEach { (idx, lbl) ->
                            val active = step == idx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) AbsColors.PurplePrimary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { step = idx }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lbl,
                                        color = if (active) Color.White else AbsColors.TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (step == 0) {
                    // Student selector
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(x.searchStudentOrClassPlaceholder, fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AbsColors.PurplePrimary) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AbsColors.PurplePrimary,
                                unfocusedBorderColor = AbsColors.LavenderBorder,
                                focusedContainerColor = AbsColors.CardWhite,
                                unfocusedContainerColor = AbsColors.CardWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .testTag("custom_sms_search_field")
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = classFilter == null,
                                onClick = { classFilter = null },
                                label = { Text(s.allClasses, fontSize = 12.sp) },
                                shape = RoundedCornerShape(50),
                                colors = chipColors,
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            classes.forEach { cls ->
                                val active = classFilter == cls.name
                                FilterChip(
                                    selected = active,
                                    onClick = { classFilter = if (active) null else cls.name },
                                    label = { Text(cls.name, fontSize = 12.sp) },
                                    shape = RoundedCornerShape(50),
                                    colors = chipColors,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(s.locale, x.customSmsShownCountFmt, filteredStudents.size),
                                fontSize = 12.sp,
                                color = AbsColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row {
                                TextButton(
                                    onClick = {
                                        selectedIds = selectedIds + filteredStudents.map { it.id }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(x.selectAllShort, fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                                }
                                TextButton(
                                    onClick = {
                                        selectedIds = selectedIds - filteredStudents.map { it.id }.toSet()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(x.noneShort, color = AbsColors.TextSecondary)
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredStudents, key = { it.id }) { stu ->
                                val isChecked = stu.id in selectedIds
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isChecked) AbsColors.PurpleSoft else AbsColors.CardWhite,
                                    border = BorderStroke(
                                        width = if (isChecked) 1.5.dp else 1.dp,
                                        color = if (isChecked) AbsColors.PurplePrimary else AbsColors.LavenderBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            selectedIds = if (isChecked) selectedIds - stu.id else selectedIds + stu.id
                                        }
                                        .testTag("custom_sms_student_${stu.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isChecked) AbsColors.PurplePrimary else AbsColors.LavenderSurface
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isChecked) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = x.customSmsSelectedDesc,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stu.displayFullName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = AbsColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${stu.className} • ${if (stu.hasValidParentPhone) stu.normalizedParentPhone else x.missingGuardianPhone}",
                                                fontSize = 11.sp,
                                                color = if (stu.hasValidParentPhone) AbsColors.TextSecondary else AbsColors.RedDark
                                            )
                                        }
                                        Icon(
                                            imageVector = if (stu.hasValidParentPhone) Icons.Rounded.Phone else Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = if (stu.hasValidParentPhone) AbsColors.GreenSolid else AbsColors.RedDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Message composer
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (missingPhoneCount > 0) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AbsColors.RedSoft,
                                    border = BorderStroke(1.dp, AbsColors.RedSolid.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = AbsColors.RedDark, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = String.format(s.locale, x.customSmsMissingBannerFmt, missingPhoneCount),
                                            fontSize = 12.sp,
                                            color = AbsColors.RedDark,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Message Language Selector (FR / العربية)
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AbsColors.CardWhite,
                                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = x.customSmsMsgLangLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AbsColors.TextPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AbsColors.LavenderSurface
                                    ) {
                                        Row(modifier = Modifier.padding(3.dp)) {
                                            listOf(false to "FR", true to "العربية").forEach { (isAr, lbl) ->
                                                val sel = messageIsArabic == isAr
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (sel) AbsColors.PurplePrimary else Color.Transparent,
                                                    modifier = Modifier
                                                        .heightIn(min = 36.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable {
                                                            if (messageIsArabic != isAr) {
                                                                val oldPreset = msgX.customSmsPresets.firstOrNull { it.key == selectedPresetKey }
                                                                val wasDefault = oldPreset != null && messageBody.trim() == oldPreset.body.trim()
                                                                messageIsArabic = isAr
                                                                val nextX = if (isAr) ArabicAbsenceExtraStrings else FrenchAbsenceExtraStrings
                                                                if (wasDefault || messageBody.isBlank()) {
                                                                    val nextPreset = nextX.customSmsPresets.firstOrNull { it.key == selectedPresetKey }
                                                                    if (nextPreset != null) messageBody = nextPreset.body
                                                                }
                                                            }
                                                        }
                                                        .testTag(if (isAr) "custom_sms_lang_ar" else "custom_sms_lang_fr")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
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

                        item {
                            Text(
                                x.customSmsPresetTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AbsColors.TextPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                msgX.customSmsPresets.forEach { preset ->
                                    val active = selectedPresetKey == preset.key
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            selectedPresetKey = preset.key
                                            if (preset.body.isNotEmpty()) {
                                                messageBody = preset.body
                                            }
                                        },
                                        label = { Text(preset.label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(50),
                                        colors = chipColors,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                x.customSmsMessageLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AbsColors.TextPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = messageBody,
                                onValueChange = { messageBody = it },
                                placeholder = { Text(msgX.customSmsMessagePlaceholder) },
                                minLines = 4,
                                maxLines = 7,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AbsColors.PurplePrimary,
                                    unfocusedBorderColor = AbsColors.LavenderBorder,
                                    focusedContainerColor = AbsColors.CardWhite,
                                    unfocusedContainerColor = AbsColors.CardWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_sms_message_field")
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = x.smsTokenHintHeader,
                                fontSize = 11.sp,
                                color = AbsColors.TextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    "{NOM_ELEVE}" to x.smsTokenNameDesc,
                                    "{CLASSE}" to x.smsTokenClassDesc,
                                    "{DATE}" to x.smsTokenDateDesc
                                ).forEach { (token, desc) ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AbsColors.PurpleSoft,
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                messageBody = if (messageBody.isBlank()) token else "$messageBody $token"
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "+ $desc",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AbsColors.PurpleDeep
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (previewText.isNotBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = AbsColors.LavenderSurface,
                                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = String.format(
                                                s.locale,
                                                x.customSmsPreviewHeaderFmt,
                                                selectedStudents.firstOrNull()?.displayFullName ?: x.customSmsExampleLabel
                                            ),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AbsColors.PurpleDeep
                                        )
                                        Text(
                                            text = previewText,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = AbsColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom action bar
                Surface(
                    color = AbsColors.CardWhite,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step == 0) {
                            Button(
                                onClick = { step = 1 },
                                enabled = selectedStudents.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("custom_sms_next_btn")
                            ) {
                                Text(
                                    text = String.format(s.locale, x.customSmsNextBtnFmt, selectedStudents.size),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onSubmit(selectedStudents, messageBody, activePreset.label, false, messageIsArabic)
                                },
                                enabled = selectedStudents.isNotEmpty() && messageBody.isNotBlank() && !isSending,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AbsColors.PurplePrimary.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsColors.PurplePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("custom_sms_queue_btn")
                            ) {
                                Text(x.customSmsQueueBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = {
                                    onSubmit(selectedStudents, messageBody, activePreset.label, true, messageIsArabic)
                                },
                                enabled = canSendSms && selectedStudents.isNotEmpty() && messageBody.isNotBlank() && !isSending,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 50.dp)
                                    .testTag("custom_sms_send_btn")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(String.format(s.locale, x.customSmsSendBtnFmt, selectedStudents.size), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
