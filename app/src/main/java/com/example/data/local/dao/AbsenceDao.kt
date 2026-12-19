package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.absence.AbsenceJustificationEntity
import com.example.data.local.entity.absence.AbsenceRecordEntity
import com.example.data.local.entity.absence.AppUserEntity
import com.example.data.local.entity.absence.AttendanceCallEntity
import com.example.data.local.entity.absence.AuditLogEntity
import com.example.data.local.entity.absence.LateRecordEntity
import com.example.data.local.entity.absence.LevelEntity
import com.example.data.local.entity.absence.NotificationTemplateEntity
import com.example.data.local.entity.absence.ParentContactEntity
import com.example.data.local.entity.absence.SchoolYearEntity
import com.example.data.local.entity.absence.SessionEntity
import com.example.data.local.entity.absence.SmsNotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AbsenceDao {

    // --- School Years ---
    @Query("SELECT * FROM absence_school_years ORDER BY isActive DESC, startDateKey DESC")
    fun observeSchoolYears(): Flow<List<SchoolYearEntity>>

    @Query("SELECT COUNT(*) FROM absence_school_years")
    suspend fun getSchoolYearCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolYear(year: SchoolYearEntity): Long

    @Query("UPDATE absence_school_years SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
    suspend fun setActiveSchoolYear(activeId: Int)

    // --- Levels ---
    @Query("SELECT * FROM absence_levels ORDER BY displayOrder ASC, code ASC")
    fun observeLevels(): Flow<List<LevelEntity>>

    @Query("SELECT * FROM absence_levels ORDER BY displayOrder ASC, code ASC")
    suspend fun getLevelsOnce(): List<LevelEntity>

    @Query("SELECT COUNT(*) FROM absence_levels")
    suspend fun getLevelCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLevelsIgnore(levels: List<LevelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(level: LevelEntity): Long

    @Delete
    suspend fun deleteLevel(level: LevelEntity)

    // --- Sessions ---
    @Query("SELECT * FROM absence_sessions ORDER BY displayOrder ASC, startMinutes ASC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM absence_sessions ORDER BY displayOrder ASC, startMinutes ASC")
    suspend fun getSessionsOnce(): List<SessionEntity>

    @Query("SELECT COUNT(*) FROM absence_sessions")
    suspend fun getSessionCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSessionsIgnore(sessions: List<SessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionEntity): Long

    @Delete
    suspend fun deleteSession(session: SessionEntity)

    // --- Attendance Calls ---
    @Query("SELECT * FROM absence_calls ORDER BY dateKey DESC, sessionId ASC, className ASC")
    fun observeAllCalls(): Flow<List<AttendanceCallEntity>>

    @Query("SELECT * FROM absence_calls WHERE dateKey = :dateKey")
    fun observeCallsForDate(dateKey: String): Flow<List<AttendanceCallEntity>>

    @Query("SELECT * FROM absence_calls WHERE dateKey BETWEEN :startDate AND :endDate")
    fun observeCallsInRange(startDate: String, endDate: String): Flow<List<AttendanceCallEntity>>

    @Query("SELECT * FROM absence_calls WHERE className = :className AND dateKey = :dateKey AND sessionId = :sessionId LIMIT 1")
    suspend fun getCallOnce(className: String, dateKey: String, sessionId: Int): AttendanceCallEntity?

    @Query("SELECT * FROM absence_calls WHERE id = :callId LIMIT 1")
    suspend fun getCallById(callId: Int): AttendanceCallEntity?

    @Query("SELECT * FROM absence_calls WHERE dateKey = :dateKey")
    suspend fun getCallsForDateOnce(dateKey: String): List<AttendanceCallEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCall(call: AttendanceCallEntity): Long

    // --- Absence Records ---
    @Query("SELECT * FROM absence_records ORDER BY dateKey DESC, sessionId ASC, studentName ASC")
    fun observeAllRecords(): Flow<List<AbsenceRecordEntity>>

    @Query("SELECT * FROM absence_records WHERE callId = :callId ORDER BY studentName ASC")
    fun observeRecordsForCall(callId: Int): Flow<List<AbsenceRecordEntity>>

    @Query("SELECT * FROM absence_records WHERE callId = :callId")
    suspend fun getRecordsForCallOnce(callId: Int): List<AbsenceRecordEntity>

    @Query("SELECT * FROM absence_records WHERE dateKey = :dateKey")
    fun observeRecordsForDate(dateKey: String): Flow<List<AbsenceRecordEntity>>

    @Query("SELECT * FROM absence_records WHERE dateKey = :dateKey")
    suspend fun getRecordsForDateOnce(dateKey: String): List<AbsenceRecordEntity>

    @Query("SELECT * FROM absence_records WHERE studentId = :studentId ORDER BY dateKey DESC, sessionId ASC")
    fun observeRecordsForStudent(studentId: Int): Flow<List<AbsenceRecordEntity>>

    @Query("SELECT * FROM absence_records WHERE studentId = :studentId AND dateKey = :dateKey AND sessionId = :sessionId LIMIT 1")
    suspend fun getRecordForStudentSession(studentId: Int, dateKey: String, sessionId: Int): AbsenceRecordEntity?

    @Query("SELECT * FROM absence_records WHERE studentId = :studentId AND dateKey = :dateKey")
    suspend fun getRecordsForStudentOnDate(studentId: Int, dateKey: String): List<AbsenceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: AbsenceRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<AbsenceRecordEntity>)

    @Transaction
    suspend fun saveCallAndRecords(
        call: AttendanceCallEntity,
        records: List<AbsenceRecordEntity>
    ): Int {
        val existing = getCallOnce(call.className, call.dateKey, call.sessionId)
        val callToSave = if (existing != null) call.copy(id = existing.id) else call
        val callId = upsertCall(callToSave).toInt().let { if (it <= 0 && existing != null) existing.id else it }
        if (records.isNotEmpty()) {
            upsertRecords(records.map { it.copy(callId = callId) })
        }
        return callId
    }

    // --- Justifications ---
    @Query("SELECT * FROM absence_justifications ORDER BY approvedAtMillis DESC")
    fun observeAllJustifications(): Flow<List<AbsenceJustificationEntity>>

    @Query("SELECT * FROM absence_justifications WHERE studentId = :studentId ORDER BY approvedAtMillis DESC")
    fun observeJustificationsForStudent(studentId: Int): Flow<List<AbsenceJustificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJustification(justification: AbsenceJustificationEntity): Long

    // --- Late Records ---
    @Query("SELECT * FROM absence_late_records ORDER BY dateKey DESC, recordedAtMillis DESC")
    fun observeAllLateRecords(): Flow<List<LateRecordEntity>>

    @Query("SELECT * FROM absence_late_records WHERE dateKey = :dateKey ORDER BY recordedAtMillis DESC")
    fun observeLateRecordsForDate(dateKey: String): Flow<List<LateRecordEntity>>

    @Query("SELECT * FROM absence_late_records WHERE studentId = :studentId ORDER BY dateKey DESC, sessionId ASC")
    fun observeLateRecordsForStudent(studentId: Int): Flow<List<LateRecordEntity>>

    @Query("SELECT * FROM absence_late_records WHERE studentId = :studentId AND dateKey = :dateKey AND sessionId = :sessionId LIMIT 1")
    suspend fun getLateRecordOnce(studentId: Int, dateKey: String, sessionId: Int): LateRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLateRecord(record: LateRecordEntity): Long

    @Delete
    suspend fun deleteLateRecord(record: LateRecordEntity)

    // --- SMS Templates ---
    @Query("SELECT * FROM absence_notification_templates ORDER BY id ASC")
    fun observeTemplates(): Flow<List<NotificationTemplateEntity>>

    @Query("SELECT * FROM absence_notification_templates ORDER BY id ASC")
    suspend fun getTemplatesOnce(): List<NotificationTemplateEntity>

    @Query("SELECT * FROM absence_notification_templates WHERE templateKey = :key LIMIT 1")
    suspend fun getTemplateByKey(key: String): NotificationTemplateEntity?

    @Query("SELECT COUNT(*) FROM absence_notification_templates")
    suspend fun getTemplateCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplatesIgnore(templates: List<NotificationTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: NotificationTemplateEntity): Long

    // --- SMS Notifications ---
    @Query("SELECT * FROM absence_sms_notifications ORDER BY createdAtMillis DESC")
    fun observeAllSmsNotifications(): Flow<List<SmsNotificationEntity>>

    @Query("SELECT * FROM absence_sms_notifications WHERE id = :id LIMIT 1")
    suspend fun getSmsById(id: Int): SmsNotificationEntity?

    @Query("SELECT * FROM absence_sms_notifications WHERE dedupKey = :dedupKey LIMIT 1")
    suspend fun getSmsByDedupKey(dedupKey: String): SmsNotificationEntity?

    @Query("SELECT * FROM absence_sms_notifications WHERE status IN ('SCHEDULED', 'PENDING') ORDER BY scheduledForMillis ASC")
    suspend fun getDueOrPendingSms(): List<SmsNotificationEntity>

    @Query("SELECT * FROM absence_sms_notifications WHERE status = 'FAILED' ORDER BY createdAtMillis DESC")
    suspend fun getFailedSms(): List<SmsNotificationEntity>

    @Query("SELECT * FROM absence_sms_notifications WHERE status = 'SCHEDULED' AND scheduledForMillis <= :nowMillis")
    suspend fun getScheduledDueSms(nowMillis: Long): List<SmsNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSmsIgnore(sms: SmsNotificationEntity): Long

    @Update
    suspend fun updateSms(sms: SmsNotificationEntity)

    @Query("UPDATE absence_sms_notifications SET status = :status, errorMessage = :errorMessage, sentAtMillis = :sentAtMillis, attempts = :attempts WHERE id = :id")
    suspend fun updateSmsDeliveryState(
        id: Int,
        status: String,
        errorMessage: String,
        sentAtMillis: Long?,
        attempts: Int
    )

    @Query("UPDATE absence_sms_notifications SET status = 'CANCELLED', errorMessage = :reason WHERE studentId = :studentId AND dateKey = :dateKey AND status IN ('SCHEDULED', 'PENDING')")
    suspend fun cancelPendingSmsForStudentOnDate(studentId: Int, dateKey: String, reason: String)

    // --- Users & Permissions ---
    @Query("SELECT * FROM absence_users ORDER BY role ASC, displayName ASC")
    fun observeUsers(): Flow<List<AppUserEntity>>

    @Query("SELECT * FROM absence_users ORDER BY role ASC, displayName ASC")
    suspend fun getUsersOnce(): List<AppUserEntity>

    @Query("SELECT * FROM absence_users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Int): AppUserEntity?

    @Query("SELECT COUNT(*) FROM absence_users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsersIgnore(users: List<AppUserEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: AppUserEntity): Long

    @Delete
    suspend fun deleteUser(user: AppUserEntity)

    // --- Audit Logs ---
    @Query("SELECT * FROM absence_audit_logs ORDER BY timestampMillis DESC LIMIT 300")
    fun observeRecentAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    // --- Parent Contacts ---
    @Query("SELECT * FROM absence_parent_contacts WHERE studentId = :studentId ORDER BY isPrimary DESC")
    fun observeParentContactsForStudent(studentId: Int): Flow<List<ParentContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParentContact(contact: ParentContactEntity): Long

    @Query("UPDATE students SET parentPhone = :parentPhone, parentName = :parentName WHERE id = :studentId")
    suspend fun updateStudentParentContact(studentId: Int, parentPhone: String, parentName: String)
}
