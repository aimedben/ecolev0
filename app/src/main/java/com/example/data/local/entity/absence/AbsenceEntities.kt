package com.example.data.local.entity.absence

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

object AbsenceStatus {
    const val PRESENT = "PRESENT"
    const val ABSENT = "ABSENT"
    const val LATE = "LATE"
    const val JUSTIFIED = "JUSTIFIED"
    const val UNSPECIFIED = "UNSPECIFIED"

    val ALL = listOf(PRESENT, ABSENT, LATE, JUSTIFIED, UNSPECIFIED)
}

object CallState {
    const val NOT_STARTED = "NOT_STARTED"   // Gris: séance pas encore commencée
    const val OVERDUE = "OVERDUE"           // Rouge: appel non fait pendant ou après la séance
    const val IN_PROGRESS = "IN_PROGRESS"   // Orange: appel démarré ou incomplet
    const val COMPLETED = "COMPLETED"       // Vert: appel validé
}

object SmsStatus {
    const val SCHEDULED = "SCHEDULED"
    const val PENDING = "PENDING"
    const val SENT = "SENT"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
}

object SmsMode {
    const val AUTO_DELAY = "AUTO_DELAY"
    const val MANUAL = "MANUAL"
    const val GROUPED_EOD = "GROUPED_EOD"
}

object SmsEventType {
    const val SINGLE_SESSION = "SINGLE_SESSION"
    const val MULTI_SESSION = "MULTI_SESSION"
    const val FULL_DAY = "FULL_DAY"
    const val LATE = "LATE"
    const val CUSTOM = "CUSTOM"
}

object UserRole {
    const val DIRECTEUR = "DIRECTEUR"
    const val SURVEILLANT = "SURVEILLANT"
}

@Serializable
@Entity(tableName = "absence_school_years")
data class SchoolYearEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,              // e.g. "2026-2027"
    val startDateKey: String,       // "2026-09-01"
    val endDateKey: String,         // "2027-07-05"
    val isActive: Boolean = true
)

@Serializable
@Entity(
    tableName = "absence_levels",
    indices = [Index(value = ["code"], unique = true)]
)
data class LevelEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,               // e.g. "1AM", "2AM", "3AM", "4AM"
    val label: String,              // e.g. "1ère Année Moyenne"
    val displayOrder: Int = 0,
    val colorHex: Long = 0xFFEA580C
)

@Serializable
@Entity(
    tableName = "absence_sessions",
    indices = [Index(value = ["displayOrder"])]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,               // e.g. "M1", "M2", "M3", "A1", "A2", "A3"
    val label: String,              // e.g. "Matin 08h00 - 09h00"
    val period: String = "MATIN",   // "MATIN" or "APRES_MIDI"
    val startMinutes: Int,          // Minutes from midnight (e.g. 480 for 08:00)
    val endMinutes: Int,            // Minutes from midnight (e.g. 540 for 09:00)
    // Comma-separated ISO/Calendar day numbers: 1=Dim,2=Lun,3=Mar,4=Mer,5=Jeu,6=Ven,7=Sam (Algerian school week Sun-Thu)
    val activeDaysCsv: String = "1,2,3,4,5",
    val isEnabled: Boolean = true,
    val displayOrder: Int = 0
) {
    val startTimeFormatted: String get() = formatMinutes(startMinutes)
    val endTimeFormatted: String get() = formatMinutes(endMinutes)
    val timeRangeFormatted: String get() = "$startTimeFormatted - $endTimeFormatted"

    fun isActiveOnCalendarDay(calendarDayOfWeek: Int): Boolean {
        if (!isEnabled) return false
        return activeDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.contains(calendarDayOfWeek)
    }

    companion object {
        fun formatMinutes(totalMinutes: Int): String {
            val safe = totalMinutes.coerceIn(0, 23 * 60 + 59)
            return "%02d:%02d".format(safe / 60, safe % 60)
        }

        fun defaultSessions(): List<SessionEntity> = listOf(
            SessionEntity(id = 1, code = "M1", label = "1ère séance (Matin)", period = "MATIN", startMinutes = 8 * 60, endMinutes = 9 * 60, activeDaysCsv = "1,2,3,4,5", displayOrder = 1),
            SessionEntity(id = 2, code = "M2", label = "2ème séance (Matin)", period = "MATIN", startMinutes = 9 * 60, endMinutes = 10 * 60, activeDaysCsv = "1,2,3,4,5", displayOrder = 2),
            SessionEntity(id = 3, code = "M3", label = "3ème séance (Matin)", period = "MATIN", startMinutes = 10 * 60, endMinutes = 11 * 60, activeDaysCsv = "1,2,3,4,5", displayOrder = 3),
            SessionEntity(id = 7, code = "M4", label = "4ème séance (Matin)", period = "MATIN", startMinutes = 11 * 60, endMinutes = 12 * 60, activeDaysCsv = "1,2,3,4,5", displayOrder = 4),
            SessionEntity(id = 4, code = "A1", label = "1ère séance (Après-midi)", period = "APRES_MIDI", startMinutes = 13 * 60 + 30, endMinutes = 14 * 60 + 30, activeDaysCsv = "1,2,3,4,5", displayOrder = 5),
            SessionEntity(id = 5, code = "A2", label = "2ème séance (Après-midi)", period = "APRES_MIDI", startMinutes = 14 * 60 + 30, endMinutes = 15 * 60 + 30, activeDaysCsv = "1,2,3,4,5", displayOrder = 6),
            SessionEntity(id = 6, code = "A3", label = "3ème séance (Après-midi)", period = "APRES_MIDI", startMinutes = 15 * 60 + 30, endMinutes = 16 * 60 + 30, activeDaysCsv = "1,2,3,4,5", displayOrder = 7),
            SessionEntity(id = 8, code = "A4", label = "4ème séance (Après-midi)", period = "APRES_MIDI", startMinutes = 16 * 60 + 30, endMinutes = 17 * 60 + 30, activeDaysCsv = "1,2,3,4,5", displayOrder = 8)
        )

        fun isLegacyDefaultSchedule(sessions: List<SessionEntity>): Boolean {
            if (sessions.size != 6) return false
            val byId = sessions.associateBy { it.id }
            val expected = listOf(
                Triple(1, 8 * 60, 9 * 60),
                Triple(2, 9 * 60, 10 * 60),
                Triple(3, 10 * 60, 11 * 60),
                Triple(4, 13 * 60, 14 * 60),
                Triple(5, 14 * 60, 15 * 60),
                Triple(6, 15 * 60, 16 * 60)
            )
            return expected.all { (id, s, e) ->
                val ses = byId[id] ?: return@all false
                ses.startMinutes == s && ses.endMinutes == e
            }
        }
    }
}

@Serializable
@Entity(
    tableName = "absence_calls",
    indices = [
        Index(value = ["className", "dateKey", "sessionId"], unique = true),
        Index(value = ["dateKey", "sessionId"]),
        Index(value = ["status"])
    ]
)
data class AttendanceCallEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val className: String,
    val levelCode: String,
    val dateKey: String,            // yyyy-MM-dd
    val sessionId: Int,
    val status: String = CallState.IN_PROGRESS, // IN_PROGRESS or COMPLETED
    val startedAtMillis: Long = System.currentTimeMillis(),
    val validatedAtMillis: Long? = null,
    val responsibleUserId: Int = 1,
    val responsibleUserName: String = "Directeur",
    val totalStudents: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val justifiedCount: Int = 0,
    val unspecifiedCount: Int = 0,
    val notes: String = "",
    val lastModifiedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "absence_records",
    indices = [
        Index(value = ["callId", "studentId"], unique = true),
        Index(value = ["dateKey", "sessionId"]),
        Index(value = ["studentId", "dateKey"]),
        Index(value = ["className", "dateKey"]),
        Index(value = ["status"])
    ]
)
data class AbsenceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val callId: Int,
    val studentId: Int,
    val studentUid: String = "",
    val studentName: String,
    val className: String,
    val levelCode: String,
    val dateKey: String,            // yyyy-MM-dd
    val sessionId: Int,
    val status: String = AbsenceStatus.UNSPECIFIED,
    val observation: String = "",
    val updatedByUserId: Int = 1,
    val updatedByUserName: String = "Directeur",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "absence_justifications",
    indices = [
        Index(value = ["studentId", "dateKey"]),
        Index(value = ["recordId"])
    ]
)
data class AbsenceJustificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val recordId: Int,
    val studentId: Int,
    val dateKey: String,
    val reason: String,
    val documentRef: String = "",
    val approvedByUserId: Int = 1,
    val approvedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "absence_late_records",
    indices = [
        Index(value = ["studentId", "dateKey", "sessionId"], unique = true),
        Index(value = ["dateKey"]),
        Index(value = ["className", "dateKey"])
    ]
)
data class LateRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val studentName: String,
    val className: String,
    val levelCode: String,
    val dateKey: String,
    val sessionId: Int,
    val sessionStartMinutes: Int,
    val arrivalMinutes: Int,        // Minutes from midnight
    val minutesLate: Int,
    val observation: String = "",
    val convertedFromAbsent: Boolean = false,
    val recordedByUserId: Int = 1,
    val recordedByUserName: String = "Directeur",
    val recordedAtMillis: Long = System.currentTimeMillis()
) {
    val arrivalTimeFormatted: String get() = SessionEntity.formatMinutes(arrivalMinutes)
}

@Serializable
@Entity(
    tableName = "absence_notification_templates",
    indices = [Index(value = ["templateKey"], unique = true)]
)
data class NotificationTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val templateKey: String,        // SINGLE_SESSION, MULTI_SESSION, FULL_DAY, LATE
    val title: String,
    val body: String,
    val isActive: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun isUnmodifiedFrenchDefault(): Boolean =
        companionDefaultFrenchBodies[templateKey] == body.trim()

    fun isUnmodifiedArabicDefault(): Boolean =
        companionDefaultArabicBodies[templateKey] == body.trim()

    fun localizedTitle(isArabic: Boolean): String {
        val defaultFrTitle = defaultTemplates().firstOrNull { it.templateKey == templateKey }?.title
        val defaultArTitle = defaultTemplatesArabic().firstOrNull { it.templateKey == templateKey }?.title
        return when {
            isArabic && (title.trim() == defaultFrTitle || title.isBlank()) -> defaultArTitle ?: title
            !isArabic && (title.trim() == defaultArTitle || title.isBlank()) -> defaultFrTitle ?: title
            else -> title
        }
    }

    fun localizedBody(isArabic: Boolean): String = when {
        isArabic && isUnmodifiedFrenchDefault() -> companionDefaultArabicBodies[templateKey] ?: body
        !isArabic && isUnmodifiedArabicDefault() -> companionDefaultFrenchBodies[templateKey] ?: body
        else -> body
    }

    companion object {
        private val companionDefaultFrenchBodies: Map<String, String> by lazy {
            defaultTemplates().associate { it.templateKey to it.body.trim() }
        }
        private val companionDefaultArabicBodies: Map<String, String> by lazy {
            defaultTemplatesArabic().associate { it.templateKey to it.body.trim() }
        }

        fun defaultTemplates(): List<NotificationTemplateEntity> = listOf(
            NotificationTemplateEntity(
                id = 1,
                templateKey = SmsEventType.SINGLE_SESSION,
                title = "Absence — Une séance",
                body = "CEM Frères Guénini (Seddouk) : Votre enfant {NOM_ELEVE} ({CLASSE}) a été noté absent le {DATE} lors de la séance {SEANCE}. Merci de contacter l'administration."
            ),
            NotificationTemplateEntity(
                id = 2,
                templateKey = SmsEventType.MULTI_SESSION,
                title = "Absence — Plusieurs séances",
                body = "CEM Frères Guénini (Seddouk) : Votre enfant {NOM_ELEVE} ({CLASSE}) a été absent le {DATE} aux séances : {SEANCE}. Merci de justifier cette absence."
            ),
            NotificationTemplateEntity(
                id = 3,
                templateKey = SmsEventType.FULL_DAY,
                title = "Absence — Journée complète",
                body = "CEM Frères Guénini (Seddouk) : Votre enfant {NOM_ELEVE} ({CLASSE}) a été absent toute la journée du {DATE} ({SEANCE}). Merci de vous présenter à la surveillance."
            ),
            NotificationTemplateEntity(
                id = 4,
                templateKey = SmsEventType.LATE,
                title = "Retard élève",
                body = "CEM Frères Guénini (Seddouk) : Votre enfant {NOM_ELEVE} ({CLASSE}) est arrivé en retard le {DATE} ({SEANCE} — {TYPE_ABSENCE})."
            )
        )

        fun defaultTemplatesArabic(): List<NotificationTemplateEntity> = listOf(
            NotificationTemplateEntity(
                id = 1,
                templateKey = SmsEventType.SINGLE_SESSION,
                title = "غياب — حصة واحدة",
                body = "متوسطة الإخوة قنيني (صدوق): نعلمكم بأن التلميذ(ة) {NOM_ELEVE} ({CLASSE}) سُجّل غائباً يوم {DATE} خلال الحصة {SEANCE}. يرجى التواصل مع الإدارة."
            ),
            NotificationTemplateEntity(
                id = 2,
                templateKey = SmsEventType.MULTI_SESSION,
                title = "غياب — عدة حصص",
                body = "متوسطة الإخوة قنيني (صدوق): نعلمكم بأن التلميذ(ة) {NOM_ELEVE} ({CLASSE}) سُجّل غائباً يوم {DATE} في الحصص: {SEANCE}. يرجى تبرير الغياب."
            ),
            NotificationTemplateEntity(
                id = 3,
                templateKey = SmsEventType.FULL_DAY,
                title = "غياب — يوم كامل",
                body = "متوسطة الإخوة قنيني (صدوق): نعلمكم بأن التلميذ(ة) {NOM_ELEVE} ({CLASSE}) تغيّب كامل يوم {DATE} ({SEANCE}). يرجى الحضور إلى المراقبة العامة."
            ),
            NotificationTemplateEntity(
                id = 4,
                templateKey = SmsEventType.LATE,
                title = "تأخر تلميذ",
                body = "متوسطة الإخوة قنيني (صدوق): نعلمكم بأن التلميذ(ة) {NOM_ELEVE} ({CLASSE}) وصل متأخراً يوم {DATE} ({SEANCE} — {TYPE_ABSENCE})."
            )
        )

        fun defaultTemplatesForLanguage(isArabic: Boolean): List<NotificationTemplateEntity> =
            if (isArabic) defaultTemplatesArabic() else defaultTemplates()
    }
}

@Serializable
@Entity(
    tableName = "absence_sms_notifications",
    indices = [
        Index(value = ["dedupKey"], unique = true),
        Index(value = ["status"]),
        Index(value = ["dateKey"]),
        Index(value = ["studentId"])
    ]
)
data class SmsNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dedupKey: String,           // e.g. "studentId|dateKey|sessionId|SINGLE_SESSION" or "studentId|dateKey|ALL|FULL_DAY"
    val studentId: Int,
    val studentName: String,
    val className: String,
    val parentPhone: String,
    val dateKey: String,
    val sessionIdsCsv: String,      // "1" or "1,2,3"
    val sessionLabel: String,
    val eventType: String,          // SINGLE_SESSION, MULTI_SESSION, FULL_DAY, LATE
    val messageBody: String,
    val status: String = SmsStatus.PENDING, // SCHEDULED, PENDING, SENT, FAILED, CANCELLED
    val scheduledForMillis: Long = System.currentTimeMillis(),
    val sentAtMillis: Long? = null,
    val errorMessage: String = "",
    val attempts: Int = 0,
    val createdByUserId: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "absence_users",
    indices = [Index(value = ["username"], unique = true)]
)
data class AppUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val displayName: String,
    val username: String,
    val role: String = UserRole.SURVEILLANT, // DIRECTEUR or SURVEILLANT
    val assignedClassesCsv: String = "",     // Empty = all classes for Directeur; comma-separated for Surveillant
    val canViewDirectorStats: Boolean = false,
    val canEditValidatedCalls: Boolean = true,
    val canSendSms: Boolean = false,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun assignedClassesSet(): Set<String> =
        assignedClassesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun canAccessClass(className: String): Boolean {
        if (role == UserRole.DIRECTEUR) return true
        val assigned = assignedClassesSet()
        return assigned.isEmpty() || className in assigned
    }

    companion object {
        fun defaultUsers(): List<AppUserEntity> = listOf(
            AppUserEntity(
                id = 1,
                displayName = "Directeur",
                username = "directeur",
                role = UserRole.DIRECTEUR,
                assignedClassesCsv = "",
                canViewDirectorStats = true,
                canEditValidatedCalls = true,
                canSendSms = true,
                isActive = true
            ),
            AppUserEntity(
                id = 2,
                displayName = "Surveillant général",
                username = "surveillant",
                role = UserRole.SURVEILLANT,
                assignedClassesCsv = "",
                canViewDirectorStats = false,
                canEditValidatedCalls = true,
                canSendSms = true,
                isActive = true
            )
        )
    }
}

@Serializable
@Entity(
    tableName = "absence_audit_logs",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["entityType", "entityId"])
    ]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val userName: String,
    val action: String,             // VALIDATE_CALL, EDIT_AFTER_VALIDATION, CONVERT_ABSENT_TO_LATE, SEND_SMS, CANCEL_SMS, etc.
    val entityType: String,         // CALL, RECORD, LATE, SMS, SESSION, USER
    val entityId: Int,
    val oldValue: String = "",
    val newValue: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "absence_parent_contacts",
    indices = [Index(value = ["studentId"])]
)
data class ParentContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val guardianName: String = "",
    val relation: String = "Parent",
    val phoneNumber: String = "",
    val isPrimary: Boolean = true,
    val smsOptIn: Boolean = true
)
