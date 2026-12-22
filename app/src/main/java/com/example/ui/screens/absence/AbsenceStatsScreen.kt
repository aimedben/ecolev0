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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    val s = LocalAbsenceStrings.current
    val x = LocalAbsenceExtraStrings.current
    if (!currentUser.canViewDirectorStats) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(AbsColors.LavenderBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = AbsColors.PurplePrimary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = x.statsAccessDeniedTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.TextPrimary
                    )
                    Text(
                        text = String.format(s.locale, x.statsAccessDeniedBodyFmt, currentUser.displayName),
                        fontSize = 12.sp,
                        color = AbsColors.TextSecondary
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
    val trend7 = remember(last7Keys, allRecords, allLateRecords, s.locale) {
        AbsenceAnalytics.computeTrend(last7Keys, allRecords, allLateRecords, s.locale)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AbsColors.LavenderBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Export actions
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = x.statsExportsTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.TextPrimary
                    )
                    Text(
                        text = x.statsExportsSubtitle,
                        fontSize = 12.sp,
                        color = AbsColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportPdf,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AbsColors.PurplePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(x.statsExportPdfBtn, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AbsColors.PurplePrimary.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsColors.PurplePrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(x.statsExportCsvBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 7-day trend
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = AbsColors.PurplePrimary)
                        Text(
                            x.statsTrendTitle,
                            fontWeight = FontWeight.ExtraBold,
                            color = AbsColors.TextPrimary,
                            fontSize = 14.sp
                        )
                    }
                    SimpleBarTrendChart(
                        labels = trend7.map { it.shortLabel },
                        values = trend7.map { it.absentCount },
                        barColor = AbsColors.PurplePrimary
                    )
                }
            }
        }

        // Level comparison
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        x.statsLevelCompareTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AbsColors.TextPrimary
                    )
                    levelSummaries.forEach { lvl ->
                        val barColor = when {
                            lvl.attendanceRatePercent >= 85 -> AbsColors.GreenSolid
                            lvl.attendanceRatePercent >= 70 -> AbsColors.PurplePrimary
                            else -> AbsColors.RedSolid
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${lvl.levelCode} — ${lvl.levelLabel}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AbsColors.TextPrimary
                                )
                                Text(
                                    "${lvl.attendanceRatePercent}%",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { lvl.attendanceRatePercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = barColor,
                                trackColor = AbsColors.PurpleSoft
                            )
                            Text(
                                text = String.format(s.locale, x.statsLevelMetaFmt, lvl.totalClasses, lvl.absentCount, lvl.lateCount),
                                fontSize = 11.sp,
                                color = AbsColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Class ranking
        item {
            Text(
                text = x.statsClassRankingTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AbsColors.TextPrimary
            )
        }
        items(classRankings, key = { it.first }) { (className, rate, counts) ->
            val (badgeBg, badgeFg) = when {
                rate >= 85 -> AbsColors.GreenSoft to AbsColors.GreenDark
                rate >= 70 -> AbsColors.PurpleSoft to AbsColors.PurpleDeep
                else -> AbsColors.RedSoft to AbsColors.RedDark
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AbsColors.CardWhite,
                border = BorderStroke(1.dp, AbsColors.LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(className, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AbsColors.TextPrimary)
                        Text(
                            text = String.format(s.locale, x.statsClassMetaFmt, counts.first, counts.second, counts.third),
                            fontSize = 12.sp,
                            color = AbsColors.TextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(badgeBg)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$rate%",
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeFg
                        )
                    }
                }
            }
        }

        // At-risk students
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = AbsColors.RedDark)
                Text(
                    text = String.format(s.locale, x.statsAtRiskTitleFmt, atRiskStudents.size),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AbsColors.TextPrimary
                )
            }
        }
        if (atRiskStudents.isEmpty()) {
            item {
                Text(
                    text = x.statsAtRiskEmpty,
                    fontSize = 12.sp,
                    color = AbsColors.TextSecondary
                )
            }
        } else {
            items(atRiskStudents, key = { it.student.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AbsColors.RedSoft.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, AbsColors.RedSolid.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenStudent(item.student.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.student.displayFullName,
                                fontWeight = FontWeight.Bold,
                                color = AbsColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.student.className} • ${item.reason}",
                                fontSize = 12.sp,
                                color = AbsColors.RedDark
                            )
                        }
                        Text(
                            text = "${item.attendanceRatePercent}%",
                            fontWeight = FontWeight.ExtraBold,
                            color = AbsColors.RedDark
                        )
                    }
                }
            }
        }
    }
}
