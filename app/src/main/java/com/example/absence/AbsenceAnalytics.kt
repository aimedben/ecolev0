package com.example.absence

import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.AttendanceCallEntity
import com.example.data.local.entity.absence.CallState
import com.example.data.local.entity.absence.LateRecordEntity
import com.example.data.local.entity.absence.LevelEntity
import com.example.data.local.entity.absence.SessionEntity
import com.example.data.local.entity.absence.SmsEventType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AbsenceDashboardKpis(
    val totalStudents: Int,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val justifiedCount: Int,
    val unspecifiedCount: Int,
    val completedCallsCount: Int,
    val pendingCallsCount: Int,
    val attendanceRatePercent: Int
)

data class TrendDayPoint(
    val dateKey: String,
    val shortLabel: String,
    val absentCount: Int,
    val lateCount: Int,
    val presentCount: Int,
    val justifiedCount: Int
)

data class LevelSummaryStats(
    val levelCode: String,
    val levelLabel: String,
    val totalClasses: Int,
    val completedClasses: Int,
    val inProgressClasses: Int,
    val overdueClasses: Int,
    val notStartedClasses: Int,
    val totalStudents: Int,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val justifiedCount: Int,
    val attendanceRatePercent: Int
) {
    val visualState: String
        get() = when {
            totalClasses == 0 -> CallState.NOT_STARTED
            completedClasses == totalClasses -> CallState.COMPLETED
            overdueClasses > 0 -> CallState.OVERDUE
            inProgressClasses > 0 -> CallState.IN_PROGRESS
            else -> CallState.NOT_STARTED
        }
}

data class ClassCallCardUi(
    val schoolClass: SchoolClassEntity,
    val levelCode: String,
    val studentCount: Int,
    val callState: String,
    val call: AttendanceCallEntity?,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val justifiedCount: Int,
    val unspecifiedCount: Int,
    val attendanceRatePercent: Int
)

data class StudentAttendanceSummary(
    val student: StudentEntity,
    val totalRecordedSessions: Int,
    val presentCount: Int,
    val absentCount: Int,
    val justifiedCount: Int,
    val lateCount: Int,
    val unspecifiedCount: Int,
    val attendanceRatePercent: Int,
    val lastAbsenceDate: String?,
    val lastLateDate: String?,
    val totalLateMinutes: Int
)

data class AtRiskStudentItem(
    val student: StudentEntity,
    val absenceCount: Int,
    val lateCount: Int,
    val attendanceRatePercent: Int,
    val reason: String
)

object AbsenceAnalytics {

    fun currentDateKey(calendar: Calendar = Calendar.getInstance()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)

    fun formatDateFrench(dateKey: String): String = formatDate(dateKey, Locale.FRANCE)

    fun formatDate(dateKey: String, locale: Locale = Locale.FRANCE): String {
        return runCatching {
            val sdfIn = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val sdfOut = SimpleDateFormat("dd/MM/yyyy", locale)
            val date = sdfIn.parse(dateKey) ?: return dateKey
            sdfOut.format(date)
        }.getOrDefault(dateKey)
    }

    fun shortDayLabel(dateKey: String, locale: Locale = Locale.FRANCE): String {
        return runCatching {
            val sdfIn = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val sdfOut = SimpleDateFormat("EE dd", locale)
            val date = sdfIn.parse(dateKey) ?: return dateKey.takeLast(5)
            sdfOut.format(date).replace(".", "")
        }.getOrDefault(dateKey.takeLast(5))
    }

    fun minutesFromMidnight(calendar: Calendar = Calendar.getInstance()): Int =
        calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

    fun dateKeyOffsetDays(baseDateKey: String, offsetDays: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        runCatching { cal.time = sdf.parse(baseDateKey)!! }
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return sdf.format(cal.time)
    }

    fun computeLastNDaysKeys(endDateKey: String, days: Int = 7): List<String> =
        (days - 1 downTo 0).map { offset -> dateKeyOffsetDays(endDateKey, -offset) }

    fun calendarDayOfWeek(dateKey: String): Int {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        runCatching { cal.time = sdf.parse(dateKey)!! }
        return cal.get(Calendar.DAY_OF_WEEK)
    }

    /**
     * Mandatory call color-coding rule:
     * - GREEN (COMPLETED): call is validated.
     * - ORANGE (IN_PROGRESS): call started/saved but not validated.
     * - RED (OVERDUE): no call yet, and date is in the past OR today while session started/ended.
     * - GRAY (NOT_STARTED): session has not started yet (future date or today before session start).
     */
    fun resolveCallVisualState(
        existingCall: AttendanceCallEntity?,
        session: SessionEntity?,
        selectedDateKey: String,
        todayDateKey: String,
        nowMinutesFromMidnight: Int
    ): String {
        if (existingCall != null) {
            return if (existingCall.status == CallState.COMPLETED) {
                CallState.COMPLETED
            } else {
                CallState.IN_PROGRESS
            }
        }
        if (session == null) return CallState.NOT_STARTED
        return when {
            selectedDateKey < todayDateKey -> CallState.OVERDUE
            selectedDateKey > todayDateKey -> CallState.NOT_STARTED
            nowMinutesFromMidnight >= session.startMinutes -> CallState.OVERDUE
            else -> CallState.NOT_STARTED
        }
    }

    /**
     * Computes KPI stats strictly from recorded statuses.
     * NEVER counts UNSPECIFIED or uncalled students as absent!
     */
    fun computeDashboardKpis(
        totalStudentsInScope: Int,
        totalClassesInScope: Int,
        recordsInRange: List<AbsenceRecordEntity>,
        callsInRange: List<AttendanceCallEntity>,
        lateRecordsInRange: List<LateRecordEntity>
    ): AbsenceDashboardKpis {
        var present = 0
        var absent = 0
        var late = 0
        var justified = 0
        var unspecified = 0

        for (rec in recordsInRange) {
            when (rec.status) {
                AbsenceStatus.PRESENT -> present++
                AbsenceStatus.ABSENT -> absent++
                AbsenceStatus.LATE -> late++
                AbsenceStatus.JUSTIFIED -> justified++
                else -> unspecified++
            }
        }

        // Also include standalone late records if not already marked LATE in records
        val recordLateKeys = recordsInRange
            .filter { it.status == AbsenceStatus.LATE }
            .map { "${it.studentId}|${it.dateKey}|${it.sessionId}" }
            .toSet()
        val extraLate = lateRecordsInRange.count {
            "${it.studentId}|${it.dateKey}|${it.sessionId}" !in recordLateKeys
        }
        val totalLate = late + extraLate

        // Denominator strictly excludes UNSPECIFIED
        val recordedTotal = present + absent + late + justified
        val attendanceRate = if (recordedTotal > 0) {
            (((present + late) * 100f) / recordedTotal).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val completedCalls = callsInRange.count { it.status == CallState.COMPLETED }
        val completedClassesDistinct = callsInRange
            .filter { it.status == CallState.COMPLETED }
            .map { "${it.className}|${it.dateKey}|${it.sessionId}" }
            .toSet()
            .size
        val pendingCalls = (totalClassesInScope - completedClassesDistinct).coerceAtLeast(0)

        return AbsenceDashboardKpis(
            totalStudents = totalStudentsInScope,
            presentCount = present,
            absentCount = absent,
            lateCount = totalLate,
            justifiedCount = justified,
            unspecifiedCount = unspecified,
            completedCallsCount = completedCalls,
            pendingCallsCount = pendingCalls,
            attendanceRatePercent = attendanceRate
        )
    }

    fun computeTrend(
        dateKeys: List<String>,
        records: List<AbsenceRecordEntity>,
        lateRecords: List<LateRecordEntity>,
        locale: Locale = Locale.FRANCE
    ): List<TrendDayPoint> {
        val byDate = records.groupBy { it.dateKey }
        val lateByDate = lateRecords.groupBy { it.dateKey }
        return dateKeys.map { dk ->
            val recs = byDate[dk].orEmpty()
            val present = recs.count { it.status == AbsenceStatus.PRESENT }
            val absent = recs.count { it.status == AbsenceStatus.ABSENT }
            val justified = recs.count { it.status == AbsenceStatus.JUSTIFIED }
            val recordLateKeys = recs
                .filter { it.status == AbsenceStatus.LATE }
                .map { "${it.studentId}|${it.sessionId}" }
                .toSet()
            val extraLate = lateByDate[dk].orEmpty().count { "${it.studentId}|${it.sessionId}" !in recordLateKeys }
            TrendDayPoint(
                dateKey = dk,
                shortLabel = shortDayLabel(dk, locale),
                absentCount = absent,
                lateCount = recs.count { it.status == AbsenceStatus.LATE } + extraLate,
                presentCount = present,
                justifiedCount = justified
            )
        }
    }

    fun resolveLevelCode(schoolClass: SchoolClassEntity): String =
        schoolClass.level.trim().ifBlank {
            schoolClass.name.substringBefore(" ").trim().ifBlank { "1AM" }
        }

    fun buildClassCallCards(
        classes: List<SchoolClassEntity>,
        students: List<StudentEntity>,
        callsForDateSession: List<AttendanceCallEntity>,
        recordsForDateSession: List<AbsenceRecordEntity>,
        session: SessionEntity?,
        selectedDateKey: String,
        todayDateKey: String,
        nowMinutesFromMidnight: Int
    ): List<ClassCallCardUi> {
        val stuCountByClass = students.groupingBy { it.className }.eachCount()
        val callByClass = callsForDateSession.associateBy { it.className }
        val recsByClass = recordsForDateSession.groupBy { it.className }

        return classes.sortedBy { it.name }.map { cls ->
            val call = callByClass[cls.name]
            val recs = recsByClass[cls.name].orEmpty()
            val stuCount = stuCountByClass[cls.name] ?: 0
            val present = recs.count { it.status == AbsenceStatus.PRESENT }
            val absent = recs.count { it.status == AbsenceStatus.ABSENT }
            val late = recs.count { it.status == AbsenceStatus.LATE }
            val justified = recs.count { it.status == AbsenceStatus.JUSTIFIED }
            val unspecified = if (recs.isNotEmpty()) {
                recs.count { it.status == AbsenceStatus.UNSPECIFIED }
            } else {
                stuCount
            }
            val recorded = present + absent + late + justified
            val rate = if (recorded > 0) (((present + late) * 100f) / recorded).toInt() else 0

            ClassCallCardUi(
                schoolClass = cls,
                levelCode = resolveLevelCode(cls),
                studentCount = stuCount,
                callState = resolveCallVisualState(
                    existingCall = call,
                    session = session,
                    selectedDateKey = selectedDateKey,
                    todayDateKey = todayDateKey,
                    nowMinutesFromMidnight = nowMinutesFromMidnight
                ),
                call = call,
                presentCount = present,
                absentCount = absent,
                lateCount = late,
                justifiedCount = justified,
                unspecifiedCount = unspecified,
                attendanceRatePercent = rate
            )
        }
    }

    fun buildLevelSummaries(
        levels: List<LevelEntity>,
        classCards: List<ClassCallCardUi>
    ): List<LevelSummaryStats> {
        val grouped = classCards.groupBy { it.levelCode }
        val orderedCodes = LinkedHashSet<String>()
        levels.sortedBy { it.displayOrder }.forEach { orderedCodes.add(it.code) }
        grouped.keys.sorted().forEach { orderedCodes.add(it) }

        val labelByCode = levels.associate { it.code to it.label }

        return orderedCodes.map { code ->
            val items = grouped[code].orEmpty()
            val present = items.sumOf { it.presentCount }
            val absent = items.sumOf { it.absentCount }
            val late = items.sumOf { it.lateCount }
            val justified = items.sumOf { it.justifiedCount }
            val recorded = present + absent + late + justified
            val rate = if (recorded > 0) (((present + late) * 100f) / recorded).toInt() else 0

            LevelSummaryStats(
                levelCode = code,
                levelLabel = labelByCode[code] ?: code,
                totalClasses = items.size,
                completedClasses = items.count { it.callState == CallState.COMPLETED },
                inProgressClasses = items.count { it.callState == CallState.IN_PROGRESS },
                overdueClasses = items.count { it.callState == CallState.OVERDUE },
                notStartedClasses = items.count { it.callState == CallState.NOT_STARTED },
                totalStudents = items.sumOf { it.studentCount },
                presentCount = present,
                absentCount = absent,
                lateCount = late,
                justifiedCount = justified,
                attendanceRatePercent = rate
            )
        }
    }

    fun computeStudentSummary(
        student: StudentEntity,
        records: List<AbsenceRecordEntity>,
        lateRecords: List<LateRecordEntity>
    ): StudentAttendanceSummary {
        val stuRecords = records.filter { it.studentId == student.id }
        val stuLates = lateRecords.filter { it.studentId == student.id }
        val present = stuRecords.count { it.status == AbsenceStatus.PRESENT }
        val absent = stuRecords.count { it.status == AbsenceStatus.ABSENT }
        val justified = stuRecords.count { it.status == AbsenceStatus.JUSTIFIED }
        val late = stuRecords.count { it.status == AbsenceStatus.LATE }
        val unspecified = stuRecords.count { it.status == AbsenceStatus.UNSPECIFIED }
        val totalRecorded = present + absent + justified + late
        val rate = if (totalRecorded > 0) {
            (((present + late) * 100f) / totalRecorded).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val lastAbsence = stuRecords
            .filter { it.status == AbsenceStatus.ABSENT || it.status == AbsenceStatus.JUSTIFIED }
            .maxByOrNull { it.dateKey }?.dateKey
        val lastLate = stuLates.maxByOrNull { it.dateKey }?.dateKey
            ?: stuRecords.filter { it.status == AbsenceStatus.LATE }.maxByOrNull { it.dateKey }?.dateKey

        return StudentAttendanceSummary(
            student = student,
            totalRecordedSessions = totalRecorded,
            presentCount = present,
            absentCount = absent,
            justifiedCount = justified,
            lateCount = late,
            unspecifiedCount = unspecified,
            attendanceRatePercent = rate,
            lastAbsenceDate = lastAbsence,
            lastLateDate = lastLate,
            totalLateMinutes = stuLates.sumOf { it.minutesLate }
        )
    }

    fun findAtRiskStudents(
        students: List<StudentEntity>,
        records: List<AbsenceRecordEntity>,
        lateRecords: List<LateRecordEntity>,
        minAbsences: Int = 3,
        minLates: Int = 3,
        isArabic: Boolean = false
    ): List<AtRiskStudentItem> {
        val recsByStudent = records.groupBy { it.studentId }
        val latesByStudent = lateRecords.groupBy { it.studentId }
        val flagged = mutableListOf<AtRiskStudentItem>()
        for (stu in students) {
            val summary = computeStudentSummary(
                student = stu,
                records = recsByStudent[stu.id].orEmpty(),
                lateRecords = latesByStudent[stu.id].orEmpty()
            )
            val reasons = mutableListOf<String>()
            if (summary.absentCount >= minAbsences) {
                reasons.add(
                    if (isArabic) "${summary.absentCount} غيابات غير مبررة"
                    else "${summary.absentCount} absences non justifiées"
                )
            }
            val lateTotal = maxOf(summary.lateCount, latesByStudent[stu.id].orEmpty().size)
            if (lateTotal >= minLates) {
                reasons.add(
                    if (isArabic) "$lateTotal تأخرات"
                    else "$lateTotal retards"
                )
            }
            if (summary.totalRecordedSessions >= 4 && summary.attendanceRatePercent < 80) {
                reasons.add(
                    if (isArabic) "النسبة ${summary.attendanceRatePercent}%"
                    else "Taux ${summary.attendanceRatePercent}%"
                )
            }
            if (reasons.isNotEmpty()) {
                flagged.add(
                    AtRiskStudentItem(
                        student = stu,
                        absenceCount = summary.absentCount,
                        lateCount = lateTotal,
                        attendanceRatePercent = summary.attendanceRatePercent,
                        reason = reasons.joinToString(" • ")
                    )
                )
            }
        }
        return flagged.sortedWith(
            compareByDescending<AtRiskStudentItem> { it.absenceCount }
                .thenByDescending { it.lateCount }
                .thenBy { it.attendanceRatePercent }
        )
    }

    fun calculateMinutesLate(sessionStartMinutes: Int, arrivalMinutes: Int, toleranceMinutes: Int = 0): Int {
        val raw = arrivalMinutes - sessionStartMinutes
        return if (raw <= toleranceMinutes) 0 else raw
    }

    fun renderSmsTemplate(
        templateBody: String,
        studentName: String,
        className: String,
        dateKey: String,
        sessionLabel: String,
        eventType: String,
        isArabic: Boolean = false
    ): String {
        val readableType = if (isArabic) {
            when (eventType) {
                SmsEventType.SINGLE_SESSION -> "غياب (حصة واحدة)"
                SmsEventType.MULTI_SESSION -> "غياب (عدة حصص)"
                SmsEventType.FULL_DAY -> "غياب (يوم كامل)"
                SmsEventType.LATE -> "تأخر"
                else -> eventType
            }
        } else {
            when (eventType) {
                SmsEventType.SINGLE_SESSION -> "Absence (1 séance)"
                SmsEventType.MULTI_SESSION -> "Absence (plusieurs séances)"
                SmsEventType.FULL_DAY -> "Absence (journée complète)"
                SmsEventType.LATE -> "Retard"
                else -> eventType
            }
        }
        val locale = if (isArabic) Locale("ar", "DZ") else Locale.FRANCE
        return templateBody
            .replace("{NOM_ELEVE}", studentName)
            .replace("{CLASSE}", className)
            .replace("{DATE}", formatDate(dateKey, locale))
            .replace("{SEANCE}", sessionLabel)
            .replace("{TYPE_ABSENCE}", readableType)
    }

    fun buildSmsDedupKey(
        studentId: Int,
        dateKey: String,
        sessionScope: String,
        eventType: String
    ): String = "$studentId|$dateKey|$sessionScope|$eventType"
}
