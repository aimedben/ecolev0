package com.example.ui.screens.absence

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.absence.AbsenceAnalytics
import com.example.absence.AtRiskStudentItem
import com.example.absence.ClassCallCardUi
import com.example.absence.LevelSummaryStats
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.AppUserEntity
import com.example.data.local.entity.absence.LateRecordEntity
import com.example.ui.theme.AcceptedGreenDark
import com.example.ui.theme.ErrorRedBgSoft
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.WarningOrangeDark

@Composable
fun AbsenceStatsScreen(
    currentUser: AppUserEntity,
    classes: List<SchoolClassEntity>,
    students: List<StudentEntity>,
    allRecords: List<AbsenceRecordEntity>,
    allLateRecords: List<LateRecordEntity>,
    levelSummaries: List<LevelSummaryStats>,
    classCards: List<ClassCallCardUi>,
    atRiskStudents: List<AtRiskStudentItem>,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenStudent: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!currentUser.canViewDirectorStats) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Accès réservé au Directeur",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Votre compte (${currentUser.displayName}) n'a pas la permission de consulter les statistiques avancées et exports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val classRankings = remember(classes, students, allRecords, allLateRecords) {
        classes.map { cls ->
            val recs = allRecords.filter { it.className == cls.name }
            val present = recs.count { it.status == AbsenceStatus.PRESENT }
            val absent = recs.count { it.status == AbsenceStatus.ABSENT }
            val late = recs.count { it.status == AbsenceStatus.LATE }
            val justified = recs.count { it.status == AbsenceStatus.JUSTIFIED }
            val recorded = present + absent + late + justified
            val rate = if (recorded > 0) (((present + late) * 100f) / recorded).toInt() else 0
            Triple(cls.name, rate, Triple(absent, justified, late))
        }.sortedByDescending { it.second }
    }

    val last7Keys = remember { AbsenceAnalytics.computeLastNDaysKeys(AbsenceAnalytics.currentDateKey(), 7) }
    val trend7 = remember(last7Keys, allRecords, allLateRecords) {
        AbsenceAnalytics.computeTrend(last7Keys, allRecords, allLateRecords)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Export actions
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Exports Direction",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Exportez les absences, retards et synthèses par niveau sans aucune permission de stockage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportPdf,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rapport PDF")
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                    }
                }
            }
        }

        // 7-day trend
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = ErrorRedDark)
                        Text("Évolution des absences (7 derniers jours)", fontWeight = FontWeight.Bold)
                    }
                    SimpleBarTrendChart(
                        labels = trend7.map { it.shortLabel },
                        values = trend7.map { it.absentCount },
                        barColor = ErrorRedDark
                    )
                }
            }
        }

        // Level comparison
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Comparaison par niveau", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    levelSummaries.forEach { lvl ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${lvl.levelCode} — ${lvl.levelLabel}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("${lvl.attendanceRatePercent}%", fontWeight = FontWeight.Bold, color = AcceptedGreenDark)
                            }
                            LinearProgressIndicator(
                                progress = { lvl.attendanceRatePercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (lvl.attendanceRatePercent >= 85) AcceptedGreenDark else WarningOrangeDark
                            )
                            Text(
                                text = "${lvl.totalClasses} classes • ${lvl.absentCount} absents • ${lvl.lateCount} retards",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Class ranking
        item {
            Text(
                text = "Classement des classes (taux de présence)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(classRankings, key = { it.first }) { (className, rate, counts) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(className, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${counts.first} non just. • ${counts.second} just. • ${counts.third} retards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$rate%",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (rate >= 85) AcceptedGreenDark else if (rate >= 70) WarningOrangeDark else ErrorRedDark
                        )
                    }
                }
            }
        }

        // At-risk students
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = ErrorRedDark)
                Text(
                    text = "Élèves à surveiller (${atRiskStudents.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (atRiskStudents.isEmpty()) {
            item {
                Text(
                    text = "Aucun élève en alerte pour le moment (seuil : 3 absences ou 3 retards ou taux < 80%).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(atRiskStudents, key = { it.student.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorRedBgSoft.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, ErrorRedDark.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStudent(item.student.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.student.displayFullName,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.student.className} • ${item.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRedDark
                            )
                        }
                        Text(
                            text = "${item.attendanceRatePercent}%",
                            fontWeight = FontWeight.ExtraBold,
                            color = ErrorRedDark
                        )
                    }
                }
            }
        }
    }
}
