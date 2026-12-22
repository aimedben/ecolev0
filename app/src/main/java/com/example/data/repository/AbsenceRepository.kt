package com.example.data.repository

import android.content.Context
import com.example.absence.AbsenceAnalytics
import com.example.absence.SmsDispatchManager
import com.example.absence.SmsSendResult
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceJustificationEntity
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.AppUserEntity
import com.example.data.local.entity.absence.AttendanceCallEntity
import com.example.data.local.entity.absence.AuditLogEntity
import com.example.data.local.entity.absence.CallState
import com.example.data.local.entity.absence.LateRecordEntity
import com.example.data.local.entity.absence.LevelEntity
import com.example.data.local.entity.absence.NotificationTemplateEntity
import com.example.data.local.entity.absence.SchoolYearEntity
import com.example.data.local.entity.absence.SessionEntity
import com.example.data.local.entity.absence.SmsEventType
import com.example.data.local.entity.absence.SmsMode
import com.example.data.local.entity.absence.SmsNotificationEntity
import com.example.data.local.entity.absence.SmsStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar

data class SmsBatchOutcome(
    val sentCount: Int,
    val failedCount: Int,
    val cancelledCount: Int,
    val lastError: String? = null
)

class AbsenceRepository(
    private val context: Context,
    private val database: AppDatabase,
    val smsDispatchManager: SmsDispatchManager = SmsDispatchManager(context)
) {
    private val absenceDao = database.absenceDao()
    private val schoolDao = database.schoolDao()

    val levels: Flow<List<LevelEntity>> = absenceDao.observeLevels()
    val sessions: Flow<List<SessionEntity>> = absenceDao.observeSessions()
    val schoolYears: Flow<List<SchoolYearEntity>> = absenceDao.observeSchoolYears()
    val allCalls: Flow<List<AttendanceCallEntity>> = absenceDao.observeAllCalls()
    val allRecords: Flow<List<AbsenceRecordEntity>> = absenceDao.observeAllRecords()
    val allLateRecords: Flow<List<LateRecordEntity>> = absenceDao.observeAllLateRecords()
    val allJustifications: Flow<List<AbsenceJustificationEntity>> = absenceDao.observeAllJustifications()
    val templates: Flow<List<NotificationTemplateEntity>> = absenceDao.observeTemplates()
    val smsNotifications: Flow<List<SmsNotificationEntity>> = absenceDao.observeAllSmsNotifications()
    val users: Flow<List<AppUserEntity>> = absenceDao.observeUsers()
    val auditLogs: Flow<List<AuditLogEntity>> = absenceDao.observeRecentAuditLogs()

    suspend fun ensureDefaultsSeeded() = withContext(Dispatchers.IO) {
        if (absenceDao.getSchoolYearCount() == 0) {
            absenceDao.upsertSchoolYear(
                SchoolYearEntity(
                    label = "2026-2027",
                    startDateKey = "2026-09-01",
                    endDateKey = "2027-07-05",
                    isActive = true
                )
            )
        }
        val existingSessions = absenceDao.getSessionsOnce()
        if (existingSessions.isEmpty()) {
            absenceDao.insertSessionsIgnore(SessionEntity.defaultSessions())
        } else if (SessionEntity.isLegacyDefaultSchedule(existingSessions)) {
            SessionEntity.defaultSessions().forEach { absenceDao.upsertSession(it) }
        }
        if (absenceDao.getTemplateCount() == 0) {
            absenceDao.insertTemplatesIgnore(NotificationTemplateEntity.defaultTemplates())
        }
        if (absenceDao.getUserCount() == 0) {
            absenceDao.insertUsersIgnore(AppUserEntity.defaultUsers())
        }
        syncLevelsFromExistingClasses()
    }

    suspend fun syncLevelsFromExistingClasses() = withContext(Dispatchers.IO) {
        val classes = schoolDao.getAllClassesOnce()
        val existingLevels = absenceDao.getLevelsOnce().map { it.code }.toSet()
        val palette = longArrayOf(0xFFEA580C, 0xFF3B82F6, 0xFF22C55E, 0xFF9333EA, 0xFF06B6D4)
        val discovered = classes
            .map { AbsenceAnalytics.resolveLevelCode(it) }
            .distinct()
            .sorted()
        val toInsert = discovered.mapIndexedNotNull { idx, code ->
            if (code in existingLevels) null
            else LevelEntity(
                code = code,
                label = when (code) {
                    "1AM" -> "1ère Année Moyenne"
                    "2AM" -> "2ème Année Moyenne"
                    "3AM" -> "3ème Année Moyenne"
                    "4AM" -> "4ème Année Moyenne"
                    else -> code
                },
                displayOrder = idx + 1,
                colorHex = palette[idx % palette.size]
            )
        }
        if (toInsert.isNotEmpty()) {
            absenceDao.insertLevelsIgnore(toInsert)
        }
    }

    suspend fun upsertSchoolYear(year: SchoolYearEntity) {
        val id = absenceDao.upsertSchoolYear(year).toInt()
        if (year.isActive && id > 0) {
            absenceDao.setActiveSchoolYear(id)
        }
    }

    suspend fun upsertLevel(level: LevelEntity) = absenceDao.upsertLevel(level)
    suspend fun deleteLevel(level: LevelEntity) = absenceDao.deleteLevel(level)

    suspend fun upsertSession(session: SessionEntity) = absenceDao.upsertSession(session)
    suspend fun deleteSession(session: SessionEntity) = absenceDao.deleteSession(session)

    suspend fun resetSessionsToDefault() = withContext(Dispatchers.IO) {
        val defaults = SessionEntity.defaultSessions()
        val defaultIds = defaults.map { it.id }.toSet()
        absenceDao.getSessionsOnce()
            .filter { it.id !in defaultIds }
            .forEach { absenceDao.deleteSession(it) }
        defaults.forEach { absenceDao.upsertSession(it) }
    }

    suspend fun upsertTemplate(template: NotificationTemplateEntity) =
        absenceDao.upsertTemplate(template.copy(updatedAtMillis = System.currentTimeMillis()))

    suspend fun upsertUser(user: AppUserEntity) = absenceDao.upsertUser(user)
    suspend fun deleteUser(user: AppUserEntity) = absenceDao.deleteUser(user)

    suspend fun updateStudentParentContact(
        studentId: Int,
        parentPhone: String,
        parentName: String,
        user: AppUserEntity
    ) = withContext(Dispatchers.IO) {
        val normalized = if (parentPhone.isBlank()) "" else StudentEntity.normalizePhoneNumber(parentPhone)
        absenceDao.updateStudentParentContact(studentId, normalized, parentName.trim())
        absenceDao.insertAuditLog(
            AuditLogEntity(
                userId = user.id,
                userName = user.displayName,
                action = "UPDATE_PARENT_CONTACT",
                entityType = "STUDENT",
                entityId = studentId,
                newValue = "$parentName ($normalized)"
            )
        )
    }

    /**
     * Saves or validates a class roll call transactionally.
     * UNSPECIFIED students are NEVER automatically converted to ABSENT!
     */
    suspend fun saveRollCall(
        schoolClass: SchoolClassEntity,
        dateKey: String,
        session: SessionEntity,
        statusByStudentId: Map<Int, String>,
        observationByStudentId: Map<Int, String>,
        students: List<StudentEntity>,
        validateNow: Boolean,
        notes: String,
        currentUser: AppUserEntity,
        settings: AppSettings
    ): Int = withContext(Dispatchers.IO) {
        val existingCall = absenceDao.getCallOnce(schoolClass.name, dateKey, session.id)
        val wasAlreadyValidated = existingCall?.status == CallState.COMPLETED
        val levelCode = AbsenceAnalytics.resolveLevelCode(schoolClass)
        val now = System.currentTimeMillis()

        val oldRecordsMap = existingCall?.let {
            absenceDao.getRecordsForCallOnce(it.id).associateBy { r -> r.studentId }
        }.orEmpty()

        val recordsToSave = students.map { stu ->
            val st = statusByStudentId[stu.id] ?: AbsenceStatus.UNSPECIFIED
            val obs = observationByStudentId[stu.id].orEmpty().trim()
            val prev = oldRecordsMap[stu.id]
            AbsenceRecordEntity(
                id = prev?.id ?: 0,
                callId = existingCall?.id ?: 0,
                studentId = stu.id,
                studentUid = stu.referenceId,
                studentName = stu.displayFullName,
                className = schoolClass.name,
                levelCode = levelCode,
                dateKey = dateKey,
                sessionId = session.id,
                status = st,
                observation = obs,
                updatedByUserId = currentUser.id,
                updatedByUserName = currentUser.displayName,
                updatedAtMillis = now
            )
        }

        val call = AttendanceCallEntity(
            id = existingCall?.id ?: 0,
            className = schoolClass.name,
            levelCode = levelCode,
            dateKey = dateKey,
            sessionId = session.id,
            status = if (validateNow || wasAlreadyValidated) CallState.COMPLETED else CallState.IN_PROGRESS,
            startedAtMillis = existingCall?.startedAtMillis ?: now,
            validatedAtMillis = when {
                validateNow -> now
                wasAlreadyValidated -> existingCall?.validatedAtMillis ?: now
                else -> null
            },
            responsibleUserId = currentUser.id,
            responsibleUserName = currentUser.displayName,
            totalStudents = recordsToSave.size,
            presentCount = recordsToSave.count { it.status == AbsenceStatus.PRESENT },
            absentCount = recordsToSave.count { it.status == AbsenceStatus.ABSENT },
            lateCount = recordsToSave.count { it.status == AbsenceStatus.LATE },
            justifiedCount = recordsToSave.count { it.status == AbsenceStatus.JUSTIFIED },
            unspecifiedCount = recordsToSave.count { it.status == AbsenceStatus.UNSPECIFIED },
            notes = notes.trim(),
            lastModifiedAtMillis = now
        )

        val callId = absenceDao.saveCallAndRecords(call, recordsToSave)

        // Audit trail for validation or post-validation changes
        if (wasAlreadyValidated) {
            for (rec in recordsToSave) {
                val oldSt = oldRecordsMap[rec.studentId]?.status
                if (oldSt != null && oldSt != rec.status) {
                    absenceDao.insertAuditLog(
                        AuditLogEntity(
                            userId = currentUser.id,
                            userName = currentUser.displayName,
                            action = "EDIT_AFTER_VALIDATION",
                            entityType = "RECORD",
                            entityId = rec.studentId,
                            oldValue = "$oldSt ($dateKey ${session.code})",
                            newValue = "${rec.status} ($dateKey ${session.code})",
                            timestampMillis = now
                        )
                    )
                    // If student was changed from ABSENT to PRESENT/JUSTIFIED/LATE, cancel pending/scheduled SMS
                    if (oldSt == AbsenceStatus.ABSENT && rec.status != AbsenceStatus.ABSENT) {
                        cancelObsoleteSmsForStudent(
                            rec.studentId,
                            dateKey,
                            session.id,
                            isArabic = settings.language.equals("AR", ignoreCase = true)
                        )
                    }
                }
            }
        } else if (validateNow) {
            absenceDao.insertAuditLog(
                AuditLogEntity(
                    userId = currentUser.id,
                    userName = currentUser.displayName,
                    action = "VALIDATE_CALL",
                    entityType = "CALL",
                    entityId = callId,
                    newValue = "${schoolClass.name} | $dateKey | ${session.code} | A:${call.absentCount} R:${call.lateCount} P:${call.presentCount}",
                    timestampMillis = now
                )
            )
        }

        // Queue SMS notifications ONLY after validation (never before!)
        if (validateNow || wasAlreadyValidated) {
            queueSmsForValidatedCall(
                students = students,
                records = recordsToSave,
                dateKey = dateKey,
                session = session,
                settings = settings,
                currentUser = currentUser
            )
        }
        callId
    }

    private suspend fun cancelObsoleteSmsForStudent(
        studentId: Int,
        dateKey: String,
        sessionId: Int,
        isArabic: Boolean = false
    ) {
        val pending = absenceDao.getDueOrPendingSms()
        for (sms in pending) {
            if (sms.studentId == studentId && sms.dateKey == dateKey) {
                val sIds = sms.sessionIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
                if (sessionId in sIds && sms.eventType != SmsEventType.LATE) {
                    absenceDao.updateSmsDeliveryState(
                        id = sms.id,
                        status = SmsStatus.CANCELLED,
                        errorMessage = if (isArabic) {
                            "تم الإلغاء: تم تعديل حالة التلميذ بعد المناداة."
                        } else {
                            "Annulé : statut de l'élève corrigé après appel."
                        },
                        sentAtMillis = null,
                        attempts = sms.attempts
                    )
                }
            }
        }
    }

    private suspend fun queueSmsForValidatedCall(
        students: List<StudentEntity>,
        records: List<AbsenceRecordEntity>,
        dateKey: String,
        session: SessionEntity,
        settings: AppSettings,
        currentUser: AppUserEntity
    ) {
        val isArabic = settings.language.equals("AR", ignoreCase = true)
        val studentsById = students.associateBy { it.id }
        val templatesMap = absenceDao.getTemplatesOnce().associateBy { it.templateKey }
        val defaults = NotificationTemplateEntity.defaultTemplatesForLanguage(isArabic)
        val singleTpl = templatesMap[SmsEventType.SINGLE_SESSION]?.localizedBody(isArabic)
            ?: defaults.first { it.templateKey == SmsEventType.SINGLE_SESSION }.body
        val lateTpl = templatesMap[SmsEventType.LATE]?.localizedBody(isArabic)
            ?: defaults.first { it.templateKey == SmsEventType.LATE }.body

        val now = System.currentTimeMillis()
        val (targetStatus, scheduledFor) = when (settings.smsMode) {
            SmsMode.AUTO_DELAY -> {
                SmsStatus.SCHEDULED to (now + settings.smsAutoDelayMinutes.coerceAtLeast(1) * 60_000L)
            }
            SmsMode.GROUPED_EOD -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, settings.smsGroupedHour.coerceIn(7, 22))
                    set(Calendar.MINUTE, settings.smsGroupedMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now) add(Calendar.MINUTE, 1)
                }
                SmsStatus.SCHEDULED to cal.timeInMillis
            }
            else -> SmsStatus.PENDING to now
        }

        var scheduledAny = false
        for (rec in records) {
            if (rec.status != AbsenceStatus.ABSENT && !(settings.smsIncludeLateNotifications && rec.status == AbsenceStatus.LATE)) {
                continue
            }
            val stu = studentsById[rec.studentId] ?: continue
            val eventType = if (rec.status == AbsenceStatus.LATE) SmsEventType.LATE else SmsEventType.SINGLE_SESSION
            val dedupKey = AbsenceAnalytics.buildSmsDedupKey(stu.id, dateKey, "${session.id}", eventType)
            if (absenceDao.getSmsByDedupKey(dedupKey) != null) continue

            val tpl = if (eventType == SmsEventType.LATE) lateTpl else singleTpl
            val body = AbsenceAnalytics.renderSmsTemplate(
                templateBody = tpl,
                studentName = stu.displayFullName,
                className = stu.className,
                dateKey = dateKey,
                sessionLabel = "${session.code} (${session.timeRangeFormatted})",
                eventType = eventType,
                isArabic = isArabic
            )
            val inserted = absenceDao.insertSmsIgnore(
                SmsNotificationEntity(
                    dedupKey = dedupKey,
                    studentId = stu.id,
                    studentName = stu.displayFullName,
                    className = stu.className,
                    parentPhone = stu.normalizedParentPhone,
                    dateKey = dateKey,
                    sessionIdsCsv = session.id.toString(),
                    sessionLabel = "${session.code} (${session.timeRangeFormatted})",
                    eventType = eventType,
                    messageBody = body,
                    status = targetStatus,
                    scheduledForMillis = scheduledFor,
                    createdByUserId = currentUser.id,
                    createdAtMillis = now
                )
            )
            if (inserted > 0 && targetStatus == SmsStatus.SCHEDULED) {
                scheduledAny = true
            }
        }

        if (scheduledAny && targetStatus == SmsStatus.SCHEDULED) {
            val delayMin = ((scheduledFor - now) / 60_000L).toInt().coerceAtLeast(1)
            smsDispatchManager.scheduleDelayedDispatch(
                delayMinutes = delayMin,
                uniqueWorkKey = "sms_dispatch_${dateKey}_${settings.smsMode}"
            )
        }
    }

    /**
     * Records a late arrival and optionally converts an existing ABSENT record to LATE.
     * Cancels obsolete absence SMS automatically!
     */
    suspend fun recordLateArrival(
        student: StudentEntity,
        session: SessionEntity,
        dateKey: String,
        arrivalMinutes: Int,
        observation: String,
        toleranceMinutes: Int,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ): LateRecordEntity = withContext(Dispatchers.IO) {
        val minutesLate = AbsenceAnalytics.calculateMinutesLate(
            sessionStartMinutes = session.startMinutes,
            arrivalMinutes = arrivalMinutes,
            toleranceMinutes = toleranceMinutes
        ).coerceAtLeast(1)
        val existingRecord = absenceDao.getRecordForStudentSession(student.id, dateKey, session.id)
        val convertedFromAbsent = existingRecord?.status == AbsenceStatus.ABSENT
        val levelCode = student.className.substringBefore(" ").ifBlank { "1AM" }
        val now = System.currentTimeMillis()

        val late = LateRecordEntity(
            studentId = student.id,
            studentName = student.displayFullName,
            className = student.className,
            levelCode = levelCode,
            dateKey = dateKey,
            sessionId = session.id,
            sessionStartMinutes = session.startMinutes,
            arrivalMinutes = arrivalMinutes,
            minutesLate = minutesLate,
            observation = observation.trim(),
            convertedFromAbsent = convertedFromAbsent,
            recordedByUserId = currentUser.id,
            recordedByUserName = currentUser.displayName,
            recordedAtMillis = now
        )
        val lateId = absenceDao.upsertLateRecord(late).toInt()

        if (existingRecord != null) {
            absenceDao.upsertRecord(
                existingRecord.copy(
                    status = AbsenceStatus.LATE,
                    observation = observation.trim().ifBlank { existingRecord.observation },
                    updatedByUserId = currentUser.id,
                    updatedByUserName = currentUser.displayName,
                    updatedAtMillis = now
                )
            )
            // Refresh call counters
            val call = absenceDao.getCallById(existingRecord.callId)
            if (call != null) {
                val refreshed = absenceDao.getRecordsForCallOnce(call.id)
                absenceDao.upsertCall(
                    call.copy(
                        presentCount = refreshed.count { it.status == AbsenceStatus.PRESENT },
                        absentCount = refreshed.count { it.status == AbsenceStatus.ABSENT },
                        lateCount = refreshed.count { it.status == AbsenceStatus.LATE },
                        justifiedCount = refreshed.count { it.status == AbsenceStatus.JUSTIFIED },
                        unspecifiedCount = refreshed.count { it.status == AbsenceStatus.UNSPECIFIED },
                        lastModifiedAtMillis = now
                    )
                )
            }
            if (convertedFromAbsent) {
                cancelObsoleteSmsForStudent(student.id, dateKey, session.id, isArabic = isArabic)
                absenceDao.insertAuditLog(
                    AuditLogEntity(
                        userId = currentUser.id,
                        userName = currentUser.displayName,
                        action = "CONVERT_ABSENT_TO_LATE",
                        entityType = "LATE",
                        entityId = lateId,
                        oldValue = "ABSENT ($dateKey ${session.code})",
                        newValue = "LATE +${minutesLate}min ($dateKey ${session.code})",
                        timestampMillis = now
                    )
                )
            }
        }
        late.copy(id = lateId)
    }

    suspend fun justifyAbsenceRecord(
        record: AbsenceRecordEntity,
        reason: String,
        documentRef: String,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        absenceDao.upsertRecord(
            record.copy(
                status = AbsenceStatus.JUSTIFIED,
                observation = reason.trim().ifBlank { record.observation },
                updatedByUserId = currentUser.id,
                updatedByUserName = currentUser.displayName,
                updatedAtMillis = now
            )
        )
        absenceDao.insertJustification(
            AbsenceJustificationEntity(
                recordId = record.id,
                studentId = record.studentId,
                dateKey = record.dateKey,
                reason = reason.trim(),
                documentRef = documentRef.trim(),
                approvedByUserId = currentUser.id,
                approvedAtMillis = now
            )
        )
        val call = absenceDao.getCallById(record.callId)
        if (call != null) {
            val refreshed = absenceDao.getRecordsForCallOnce(call.id)
            absenceDao.upsertCall(
                call.copy(
                    presentCount = refreshed.count { it.status == AbsenceStatus.PRESENT },
                    absentCount = refreshed.count { it.status == AbsenceStatus.ABSENT },
                    lateCount = refreshed.count { it.status == AbsenceStatus.LATE },
                    justifiedCount = refreshed.count { it.status == AbsenceStatus.JUSTIFIED },
                    unspecifiedCount = refreshed.count { it.status == AbsenceStatus.UNSPECIFIED },
                    lastModifiedAtMillis = now
                )
            )
        }
        cancelObsoleteSmsForStudent(record.studentId, record.dateKey, record.sessionId, isArabic = isArabic)
    }

    /**
     * Generates a grouped daily digest SMS queue (multi-session or full-day) from validated ABSENT records.
     */
    suspend fun prepareGroupedDailySmsForDate(
        dateKey: String,
        students: List<StudentEntity>,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val records = absenceDao.getRecordsForDateOnce(dateKey)
            .filter { it.status == AbsenceStatus.ABSENT }
        if (records.isEmpty()) return@withContext 0

        val sessions = absenceDao.getSessionsOnce()
        val activeSessionsCount = sessions.count { it.isEnabled }.coerceAtLeast(1)
        val sessionById = sessions.associateBy { it.id }
        val studentsById = students.associateBy { it.id }
        val templates = absenceDao.getTemplatesOnce().associateBy { it.templateKey }
        val defaults = NotificationTemplateEntity.defaultTemplatesForLanguage(isArabic)

        var created = 0
        for ((studentId, stuRecs) in records.groupBy { it.studentId }) {
            val stu = studentsById[studentId] ?: continue
            val sessionIds = stuRecs.map { it.sessionId }.distinct().sorted()
            val sessionLabels = sessionIds.mapNotNull { sessionById[it]?.code }.joinToString(", ")
            val eventType = when {
                sessionIds.size >= activeSessionsCount -> SmsEventType.FULL_DAY
                sessionIds.size > 1 -> SmsEventType.MULTI_SESSION
                else -> SmsEventType.SINGLE_SESSION
            }
            val scopeKey = if (eventType == SmsEventType.SINGLE_SESSION) sessionIds.first().toString() else "ALL"
            val dedupKey = AbsenceAnalytics.buildSmsDedupKey(stu.id, dateKey, scopeKey, eventType)
            if (absenceDao.getSmsByDedupKey(dedupKey) != null) continue

            val tplBody = templates[eventType]?.localizedBody(isArabic)
                ?: defaults.first { it.templateKey == eventType }.body
            val msg = AbsenceAnalytics.renderSmsTemplate(
                templateBody = tplBody,
                studentName = stu.displayFullName,
                className = stu.className,
                dateKey = dateKey,
                sessionLabel = sessionLabels,
                eventType = eventType,
                isArabic = isArabic
            )
            val id = absenceDao.insertSmsIgnore(
                SmsNotificationEntity(
                    dedupKey = dedupKey,
                    studentId = stu.id,
                    studentName = stu.displayFullName,
                    className = stu.className,
                    parentPhone = stu.normalizedParentPhone,
                    dateKey = dateKey,
                    sessionIdsCsv = sessionIds.joinToString(","),
                    sessionLabel = sessionLabels,
                    eventType = eventType,
                    messageBody = msg,
                    status = SmsStatus.PENDING,
                    createdByUserId = currentUser.id
                )
            )
            if (id > 0) created++
        }
        created
    }

    suspend fun sendSelectedSms(
        items: List<SmsNotificationEntity>,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ): SmsBatchOutcome =
        withContext(Dispatchers.IO) {
            var sent = 0
            var failed = 0
            var cancelled = 0
            var lastErr: String? = null
            for (sms in items) {
                when (val outcome = smsDispatchManager.dispatchOneWithVerification(database, sms, isArabic = isArabic)) {
                    is SmsSendResult.Sent -> sent++
                    is SmsSendResult.Failed -> {
                        failed++
                        lastErr = outcome.reason
                    }
                    is SmsSendResult.Cancelled -> cancelled++
                }
            }
            absenceDao.insertAuditLog(
                AuditLogEntity(
                    userId = currentUser.id,
                    userName = currentUser.displayName,
                    action = "SEND_SMS_BATCH",
                    entityType = "SMS",
                    entityId = 0,
                    newValue = "Envoyés: $sent, Échecs: $failed, Annulés: $cancelled"
                )
            )
            SmsBatchOutcome(sent, failed, cancelled, lastErr)
        }

    suspend fun cancelSms(
        sms: SmsNotificationEntity,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ) = withContext(Dispatchers.IO) {
        absenceDao.updateSmsDeliveryState(
            id = sms.id,
            status = SmsStatus.CANCELLED,
            errorMessage = if (isArabic) {
                "تم الإلغاء يدوياً من طرف ${currentUser.displayName}"
            } else {
                "Annulé manuellement par ${currentUser.displayName}"
            },
            sentAtMillis = null,
            attempts = sms.attempts
        )
    }

    suspend fun retrySms(
        sms: SmsNotificationEntity,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ): SmsSendResult =
        withContext(Dispatchers.IO) {
            smsDispatchManager.dispatchOneWithVerification(database, sms, isArabic = isArabic)
        }

    /**
     * Creates custom event SMS entries for selected students (supporting {NOM_ELEVE}, {CLASSE}, {DATE}).
     * If sendImmediately is true, attempts real OS dispatch via SmsDispatchManager right away.
     */
    suspend fun queueAndSendCustomSms(
        students: List<StudentEntity>,
        messageTemplate: String,
        dateKey: String,
        eventLabel: String,
        sendImmediately: Boolean,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ): Pair<Int, SmsBatchOutcome?> = withContext(Dispatchers.IO) {
        if (students.isEmpty() || messageTemplate.isBlank()) return@withContext 0 to null
        val now = System.currentTimeMillis()
        val locale = if (isArabic) java.util.Locale("ar", "DZ") else java.util.Locale.FRANCE
        val formattedDate = AbsenceAnalytics.formatDate(dateKey, locale)
        val createdItems = mutableListOf<SmsNotificationEntity>()

        for (stu in students) {
            val renderedBody = messageTemplate.trim()
                .replace("{NOM_ELEVE}", stu.displayFullName)
                .replace("{CLASSE}", stu.className)
                .replace("{DATE}", formattedDate)
            val dedupKey = "CUSTOM|${stu.id}|$now"
            val entity = SmsNotificationEntity(
                dedupKey = dedupKey,
                studentId = stu.id,
                studentName = stu.displayFullName,
                className = stu.className,
                parentPhone = stu.normalizedParentPhone,
                dateKey = dateKey,
                sessionIdsCsv = "",
                sessionLabel = eventLabel.ifBlank { if (isArabic) "رسالة مخصصة" else "Message personnalisé" },
                eventType = SmsEventType.CUSTOM,
                messageBody = renderedBody,
                status = SmsStatus.PENDING,
                scheduledForMillis = now,
                createdByUserId = currentUser.id,
                createdAtMillis = now
            )
            val id = absenceDao.insertSmsIgnore(entity).toInt()
            if (id > 0) {
                createdItems.add(entity.copy(id = id))
            }
        }

        absenceDao.insertAuditLog(
            AuditLogEntity(
                userId = currentUser.id,
                userName = currentUser.displayName,
                action = "CUSTOM_SMS_QUEUE",
                entityType = "SMS",
                entityId = 0,
                newValue = "${createdItems.size} SMS personnalisés ($eventLabel)"
            )
        )

        if (sendImmediately && createdItems.isNotEmpty()) {
            val outcome = sendSelectedSms(createdItems, currentUser, isArabic = isArabic)
            createdItems.size to outcome
        } else {
            createdItems.size to null
        }
    }

    /**
     * Marks a single student PRESENT or LATE from a cross-class QR / Facial quick scan.
     * Preserves every other student's existing status in the class call and cancels any obsolete
     * pending absence SMS if the student was previously marked ABSENT.
     */
    suspend fun recordSingleStudentScan(
        student: StudentEntity,
        schoolClass: SchoolClassEntity?,
        classStudents: List<StudentEntity>,
        dateKey: String,
        session: SessionEntity,
        targetStatus: String,
        methodLabel: String,
        currentUser: AppUserEntity,
        isArabic: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val existingCall = absenceDao.getCallOnce(student.className, dateKey, session.id)
        val levelCode = schoolClass?.let { AbsenceAnalytics.resolveLevelCode(it) }
            ?: student.className.takeWhile { it.isDigit() || it == 'A' || it == 'M' }.ifBlank { "1AM" }
        val now = System.currentTimeMillis()
        val oldRecordsMap = existingCall?.let {
            absenceDao.getRecordsForCallOnce(it.id).associateBy { r -> r.studentId }
        }.orEmpty()

        val roster = if (classStudents.any { it.id == student.id }) classStudents else classStudents + student
        val recordsToSave = roster.map { stu ->
            val prev = oldRecordsMap[stu.id]
            if (stu.id == student.id) {
                val obsPrefix = if (isArabic) "مسح $methodLabel" else "Scan $methodLabel"
                AbsenceRecordEntity(
                    id = prev?.id ?: 0,
                    callId = existingCall?.id ?: 0,
                    studentId = stu.id,
                    studentUid = stu.referenceId,
                    studentName = stu.displayFullName,
                    className = student.className,
                    levelCode = levelCode,
                    dateKey = dateKey,
                    sessionId = session.id,
                    status = targetStatus,
                    observation = prev?.observation?.takeIf { it.isNotBlank() } ?: obsPrefix,
                    updatedByUserId = currentUser.id,
                    updatedByUserName = currentUser.displayName,
                    updatedAtMillis = now
                )
            } else {
                AbsenceRecordEntity(
                    id = prev?.id ?: 0,
                    callId = existingCall?.id ?: 0,
                    studentId = stu.id,
                    studentUid = stu.referenceId,
                    studentName = stu.displayFullName,
                    className = student.className,
                    levelCode = levelCode,
                    dateKey = dateKey,
                    sessionId = session.id,
                    status = prev?.status ?: AbsenceStatus.UNSPECIFIED,
                    observation = prev?.observation.orEmpty(),
                    updatedByUserId = prev?.updatedByUserId ?: currentUser.id,
                    updatedByUserName = prev?.updatedByUserName ?: currentUser.displayName,
                    updatedAtMillis = prev?.updatedAtMillis ?: now
                )
            }
        }

        val call = AttendanceCallEntity(
            id = existingCall?.id ?: 0,
            className = student.className,
            levelCode = levelCode,
            dateKey = dateKey,
            sessionId = session.id,
            status = if (existingCall?.status == CallState.COMPLETED) CallState.COMPLETED else CallState.IN_PROGRESS,
            startedAtMillis = existingCall?.startedAtMillis ?: now,
            validatedAtMillis = existingCall?.validatedAtMillis,
            responsibleUserId = currentUser.id,
            responsibleUserName = currentUser.displayName,
            totalStudents = recordsToSave.size,
            presentCount = recordsToSave.count { it.status == AbsenceStatus.PRESENT },
            absentCount = recordsToSave.count { it.status == AbsenceStatus.ABSENT },
            lateCount = recordsToSave.count { it.status == AbsenceStatus.LATE },
            justifiedCount = recordsToSave.count { it.status == AbsenceStatus.JUSTIFIED },
            unspecifiedCount = recordsToSave.count { it.status == AbsenceStatus.UNSPECIFIED },
            notes = existingCall?.notes.orEmpty(),
            lastModifiedAtMillis = now
        )

        absenceDao.saveCallAndRecords(call, recordsToSave)

        val previousStatus = oldRecordsMap[student.id]?.status
        if (previousStatus == AbsenceStatus.ABSENT && targetStatus != AbsenceStatus.ABSENT) {
            cancelObsoleteSmsForStudent(
                studentId = student.id,
                dateKey = dateKey,
                sessionId = session.id,
                isArabic = isArabic
            )
        }
    }
}
