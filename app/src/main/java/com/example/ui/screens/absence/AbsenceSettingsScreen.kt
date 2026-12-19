package com.example.ui.screens.absence

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.absence.AppUserEntity
import com.example.data.local.entity.absence.AuditLogEntity
import com.example.data.local.entity.absence.LevelEntity
import com.example.data.local.entity.absence.SchoolYearEntity
import com.example.data.local.entity.absence.SessionEntity
import com.example.data.local.entity.absence.UserRole

@Composable
fun AbsenceSettingsScreen(
    settings: AppSettings,
    schoolYears: List<SchoolYearEntity>,
    levels: List<LevelEntity>,
    classes: List<SchoolClassEntity>,
    sessions: List<SessionEntity>,
    users: List<AppUserEntity>,
    currentUser: AppUserEntity,
    auditLogs: List<AuditLogEntity>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSaveSchoolYear: (SchoolYearEntity) -> Unit,
    onSaveLevel: (LevelEntity) -> Unit,
    onDeleteLevel: (LevelEntity) -> Unit,
    onSaveSession: (SessionEntity) -> Unit,
    onDeleteSession: (SessionEntity) -> Unit,
    onSaveUser: (AppUserEntity) -> Unit,
    onDeleteUser: (AppUserEntity) -> Unit,
    onSwitchUser: (AppUserEntity) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var showAddLevel by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<SessionEntity?>(null) }
    var showAddUser by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().background(AbsColors.LavenderBg)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Séances & Horaires
            item {
                SettingsRowCard(
                    title = "Séances & Horaires",
                    subtitle = "Configurer les séances (${sessions.count { it.isEnabled }} actives)",
                    icon = Icons.Outlined.Schedule,
                    circleBg = AbsColors.BlueSoft,
                    iconTint = AbsColors.BluePrimary,
                    expanded = expandedKey == "sessions",
                    onToggle = { expandedKey = if (expandedKey == "sessions") null else "sessions" }
                ) {
                    sessions.sortedBy { it.displayOrder }.forEach { ses ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { editingSession = ses }.padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ses.code} — ${ses.label}", fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary, fontSize = 13.sp)
                                Text(ses.timeRangeFormatted, fontSize = 11.sp, color = AbsColors.TextSecondary)
                            }
                            Switch(
                                checked = ses.isEnabled,
                                onCheckedChange = { onSaveSession(ses.copy(isEnabled = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = AbsColors.PurplePrimary)
                            )
                        }
                    }
                    OutlinedButton(onClick = {
                        editingSession = SessionEntity(code = "S${sessions.size + 1}", label = "Nouvelle séance", period = "MATIN", startMinutes = 11 * 60, endMinutes = 12 * 60, displayOrder = sessions.size + 1)
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ajouter une séance")
                    }
                }
            }

            // 2. Notifications SMS
            item {
                SettingsRowCard(
                    title = "Notifications SMS",
                    subtitle = "Mode, délai et modèles",
                    icon = Icons.Rounded.NotificationsActive,
                    circleBg = AbsColors.PurpleTint,
                    iconTint = AbsColors.PurplePrimary,
                    expanded = expandedKey == "sms",
                    onToggle = { expandedKey = if (expandedKey == "sms") null else "sms" }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Délai auto SMS", fontSize = 13.sp, color = AbsColors.TextPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onUpdateSettings { it.copy(smsAutoDelayMinutes = (it.smsAutoDelayMinutes - 5).coerceAtLeast(5)) } }) { Text("−") }
                            Text("${settings.smsAutoDelayMinutes} min", fontWeight = FontWeight.Bold, color = AbsColors.PurplePrimary)
                            TextButton(onClick = { onUpdateSettings { it.copy(smsAutoDelayMinutes = (it.smsAutoDelayMinutes + 5).coerceAtMost(120)) } }) { Text("+") }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Inclure les retards", fontSize = 13.sp, color = AbsColors.TextPrimary)
                        Switch(checked = settings.smsIncludeLateNotifications, onCheckedChange = { v -> onUpdateSettings { it.copy(smsIncludeLateNotifications = v) } })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Confirmer avant envoi", fontSize = 13.sp, color = AbsColors.TextPrimary)
                        Switch(checked = settings.smsConfirmBeforeSend, onCheckedChange = { v -> onUpdateSettings { it.copy(smsConfirmBeforeSend = v) } })
                    }
                }
            }

            // 3. Gestion des Classes
            item {
                SettingsRowCard(
                    title = "Gestion des Classes",
                    subtitle = "Niveaux et classes (${classes.size} partagées)",
                    icon = Icons.Rounded.School,
                    circleBg = AbsColors.PurpleTint,
                    iconTint = AbsColors.PurpleDark,
                    expanded = expandedKey == "classes",
                    onToggle = { expandedKey = if (expandedKey == "classes") null else "classes" }
                ) {
                    levels.sortedBy { it.displayOrder }.forEach { lvl ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lvl.code, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary)
                                Text(lvl.label, fontSize = 11.sp, color = AbsColors.TextSecondary)
                            }
                            IconButton(onClick = { onDeleteLevel(lvl) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = AbsColors.RedDark)
                            }
                        }
                    }
                    OutlinedButton(onClick = { showAddLevel = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ajouter un niveau")
                    }
                }
            }

            // 4. Règles de Retard
            item {
                SettingsRowCard(
                    title = "Règles de Retard",
                    subtitle = "Tolérance et gestion (${settings.lateToleranceMinutes} min)",
                    icon = Icons.Rounded.Star,
                    circleBg = AbsColors.TealSoft,
                    iconTint = AbsColors.TealDark,
                    expanded = expandedKey == "late",
                    onToggle = { expandedKey = if (expandedKey == "late") null else "late" }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tolérance avant retard", fontSize = 13.sp, color = AbsColors.TextPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onUpdateSettings { it.copy(lateToleranceMinutes = (it.lateToleranceMinutes - 1).coerceAtLeast(0)) } }) { Text("−") }
                            Text("${settings.lateToleranceMinutes} min", fontWeight = FontWeight.Bold, color = AbsColors.TealDark)
                            TextButton(onClick = { onUpdateSettings { it.copy(lateToleranceMinutes = (it.lateToleranceMinutes + 1).coerceAtMost(30)) } }) { Text("+") }
                        }
                    }
                }
            }

            // 5. Utilisateurs
            item {
                SettingsRowCard(
                    title = "Utilisateurs",
                    subtitle = "Droits et permissions (${currentUser.displayName})",
                    icon = Icons.Rounded.Groups,
                    circleBg = AbsColors.PurpleTint,
                    iconTint = AbsColors.PurplePrimary,
                    expanded = expandedKey == "users",
                    onToggle = { expandedKey = if (expandedKey == "users") null else "users" }
                ) {
                    users.forEach { user ->
                        val active = user.id == currentUser.id
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, fontWeight = FontWeight.Bold, color = AbsColors.TextPrimary, fontSize = 13.sp)
                                Text("${user.role} • Stats:${if (user.canViewDirectorStats) "Oui" else "Non"}", fontSize = 11.sp, color = AbsColors.TextSecondary)
                            }
                            if (!active) TextButton(onClick = { onSwitchUser(user) }) { Text("Activer") }
                            if (user.id != 1) {
                                IconButton(onClick = { onDeleteUser(user) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = AbsColors.RedDark)
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { showAddUser = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ajouter un utilisateur")
                    }
                }
            }

            // 6. Sauvegarde & Export
            item {
                SettingsRowCard(
                    title = "Sauvegarde & Export",
                    subtitle = "Exporter vos données (CSV / PDF)",
                    icon = Icons.Outlined.FileDownload,
                    circleBg = AbsColors.BlueSoft,
                    iconTint = AbsColors.PurplePrimary,
                    expanded = expandedKey == "export",
                    onToggle = { expandedKey = if (expandedKey == "export") null else "export" }
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = AbsColors.PurplePrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Rapport PDF") }
                        OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Export CSV")
                        }
                    }
                }
            }
        }

        // Signature Royal Purple Curved Wave Footer matching screenshot #8
        AbsBottomWaveFooter(schoolName = settings.schoolName)
    }

    if (showAddLevel) {
        var code by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLevel = false },
            title = { Text("Ajouter un niveau") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (ex: 4AM)") })
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Libellé") })
                }
            },
            confirmButton = {
                Button(onClick = { onSaveLevel(LevelEntity(code = code.trim().uppercase(), label = label.trim().ifBlank { code.trim() }, displayOrder = levels.size + 1)); showAddLevel = false }, enabled = code.isNotBlank()) { Text("Ajouter") }
            },
            dismissButton = { TextButton(onClick = { showAddLevel = false }) { Text("Annuler") } }
        )
    }

    editingSession?.let { ses ->
        var code by remember { mutableStateOf(ses.code) }
        var label by remember { mutableStateOf(ses.label) }
        var startH by remember { mutableIntStateOf(ses.startMinutes / 60) }
        var endH by remember { mutableIntStateOf(ses.endMinutes / 60) }
        AlertDialog(
            onDismissRequest = { editingSession = null },
            title = { Text("Configurer la séance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, singleLine = true)
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Libellé") }, singleLine = true)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Début : %02d:00".format(startH))
                        Row {
                            TextButton(onClick = { startH = (startH + 23) % 24 }) { Text("−1h") }
                            TextButton(onClick = { startH = (startH + 1) % 24 }) { Text("+1h") }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Fin : %02d:00".format(endH))
                        Row {
                            TextButton(onClick = { endH = (endH + 23) % 24 }) { Text("−1h") }
                            TextButton(onClick = { endH = (endH + 1) % 24 }) { Text("+1h") }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSession(ses.copy(code = code.trim(), label = label.trim(), period = if (startH < 12) "MATIN" else "APRES_MIDI", startMinutes = startH * 60, endMinutes = endH * 60))
                    editingSession = null
                }) { Text("Enregistrer") }
            },
            dismissButton = {
                Row {
                    if (ses.id != 0) TextButton(onClick = { onDeleteSession(ses); editingSession = null }) { Text("Supprimer", color = AbsColors.RedDark) }
                    TextButton(onClick = { editingSession = null }) { Text("Annuler") }
                }
            }
        )
    }

    if (showAddUser) {
        var displayName by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.SURVEILLANT) }
        var canStats by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddUser = false },
            title = { Text("Nouvel utilisateur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Nom affiché") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Identifiant") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = role == UserRole.SURVEILLANT, onClick = { role = UserRole.SURVEILLANT }, label = { Text("Surveillant") })
                        FilterChip(selected = role == UserRole.DIRECTEUR, onClick = { role = UserRole.DIRECTEUR; canStats = true }, label = { Text("Directeur") })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveUser(AppUserEntity(displayName = displayName.trim(), username = username.trim().lowercase().ifBlank { displayName.trim().lowercase().replace(" ", "_") }, role = role, canViewDirectorStats = canStats || role == UserRole.DIRECTEUR, canSendSms = true))
                        showAddUser = false
                    },
                    enabled = displayName.isNotBlank()
                ) { Text("Créer") }
            },
            dismissButton = { TextButton(onClick = { showAddUser = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun SettingsRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    circleBg: Color,
    iconTint: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AbsColors.CardWhite,
        border = BorderStroke(1.dp, AbsColors.LavenderBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(circleBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AbsColors.TextPrimary)
                    Text(subtitle, fontSize = 12.sp, color = AbsColors.TextSecondary)
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = AbsColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    content()
                }
            }
        }
    }
}
