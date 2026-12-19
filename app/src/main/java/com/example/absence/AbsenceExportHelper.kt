package com.example.absence

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.LateRecordEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AbsenceExportHelper {

    fun buildAbsencesCsv(
        records: List<AbsenceRecordEntity>,
        lateRecords: List<LateRecordEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Type;Date;Seance;Niveau;Classe;Eleve;Statut;MinutesRetard;Observation;Responsable")
        for (r in records.sortedWith(compareByDescending<AbsenceRecordEntity> { it.dateKey }.thenBy { it.className })) {
            val line = listOf(
                "APPEL",
                r.dateKey,
                r.sessionId.toString(),
                r.levelCode,
                r.className,
                r.studentName,
                r.status,
                "",
                r.observation.replace(";", ",").replace("\n", " "),
                r.updatedByUserName
            ).joinToString(";") { "\"${it.replace("\"", "\"\"")}\"" }
            sb.appendLine(line)
        }
        for (l in lateRecords.sortedWith(compareByDescending<LateRecordEntity> { it.dateKey }.thenBy { it.className })) {
            val line = listOf(
                "RETARD",
                l.dateKey,
                l.sessionId.toString(),
                l.levelCode,
                l.className,
                l.studentName,
                "LATE",
                l.minutesLate.toString(),
                l.observation.replace(";", ",").replace("\n", " "),
                l.recordedByUserName
            ).joinToString(";") { "\"${it.replace("\"", "\"\"")}\"" }
            sb.appendLine(line)
        }
        return sb.toString()
    }

    fun writeCsvToUri(context: Context, uri: Uri, csv: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            out.write(csv.toByteArray(Charsets.UTF_8))
        } != null
    }.getOrDefault(false)

    fun writeSummaryPdfToUri(
        context: Context,
        uri: Uri,
        schoolName: String,
        periodLabel: String,
        kpis: AbsenceDashboardKpis,
        levelSummaries: List<LevelSummaryStats>,
        atRisk: List<AtRiskStudentItem>
    ): Boolean = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(184, 59, 10)
            textSize = 20f
            isFakeBoldText = true
        }
        val subPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(28, 25, 23)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(55, 65, 81)
            textSize = 10.5f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(254, 215, 170)
            strokeWidth = 1.5f
        }

        var y = 48f
        canvas.drawText(schoolName.ifBlank { "CEM Frères Guénini — Seddouk" }, 36f, y, titlePaint)
        y += 20f
        val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
        canvas.drawText("Rapport d'Absences & Assiduité • Période : $periodLabel • Généré le $nowStr", 36f, y, subPaint)
        y += 12f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 24f

        canvas.drawText("1. Indicateurs clés", 36f, y, headerPaint)
        y += 18f
        val kpiLines = listOf(
            "Élèves inscrits : ${kpis.totalStudents}   |   Taux global de présence : ${kpis.attendanceRatePercent}%",
            "Présents : ${kpis.presentCount}   |   Absents : ${kpis.absentCount}   |   Retards : ${kpis.lateCount}   |   Justifiés : ${kpis.justifiedCount}",
            "Non renseignés (exclus des absents) : ${kpis.unspecifiedCount}   |   Appels validés : ${kpis.completedCallsCount}"
        )
        for (line in kpiLines) {
            canvas.drawText(line, 44f, y, bodyPaint)
            y += 16f
        }
        y += 14f

        canvas.drawText("2. Synthèse par niveau", 36f, y, headerPaint)
        y += 18f
        for (lvl in levelSummaries) {
            if (y > 780f) break
            canvas.drawText(
                "${lvl.levelCode} (${lvl.levelLabel}) : ${lvl.totalClasses} classes | Présents ${lvl.presentCount} | Absents ${lvl.absentCount} | Retards ${lvl.lateCount} | Taux ${lvl.attendanceRatePercent}%",
                44f,
                y,
                bodyPaint
            )
            y += 15f
        }
        y += 16f

        canvas.drawText("3. Élèves à suivre (absences/retards répétés)", 36f, y, headerPaint)
        y += 18f
        if (atRisk.isEmpty()) {
            canvas.drawText("Aucun élève signalé sur la période.", 44f, y, bodyPaint)
        } else {
            for (item in atRisk.take(25)) {
                if (y > 805f) break
                canvas.drawText(
                    "• ${item.student.displayFullName} (${item.student.className}) — ${item.reason}",
                    44f,
                    y,
                    bodyPaint
                )
                y += 14f
            }
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            doc.writeTo(out)
        }
        doc.close()
        true
    }.getOrDefault(false)
}
