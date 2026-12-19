package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AbsenceDao
import com.example.data.local.dao.SchoolDao
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.CustomMealItemEntity
import com.example.data.local.entity.MealPlanEntity
import com.example.data.local.entity.SchoolClassEntity
import com.example.data.local.entity.StudentEntity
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
import java.io.File

@Database(
    entities = [
        SchoolClassEntity::class,
        StudentEntity::class,
        AttendanceEntity::class,
        MealPlanEntity::class,
        CustomMealItemEntity::class,
        SchoolYearEntity::class,
        LevelEntity::class,
        SessionEntity::class,
        AttendanceCallEntity::class,
        AbsenceRecordEntity::class,
        AbsenceJustificationEntity::class,
        LateRecordEntity::class,
        NotificationTemplateEntity::class,
        SmsNotificationEntity::class,
        AppUserEntity::class,
        AuditLogEntity::class,
        ParentContactEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao
    abstract fun absenceDao(): AbsenceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS students_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentUid TEXT NOT NULL,
                        fullName TEXT NOT NULL,
                        className TEXT NOT NULL,
                        gender TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        avatarColorHex INTEGER NOT NULL,
                        badgeCode TEXT NOT NULL,
                        encryptedFaceEmbedding TEXT,
                        embeddingModelVersion TEXT,
                        embeddingDimension INTEGER NOT NULL,
                        faceEnrolledAt INTEGER,
                        biometricConsent INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO students_new (
                        id, studentUid, fullName, className, gender, isActive,
                        avatarColorHex, badgeCode, encryptedFaceEmbedding,
                        embeddingModelVersion, embeddingDimension, faceEnrolledAt,
                        biometricConsent, createdAt
                    )
                    SELECT
                        id, 'stu-' || id || '-' || createdAt, fullName, className, gender, isActive,
                        avatarColorHex, badgeCode, NULL,
                        NULL, 0, NULL,
                        biometricConsent, createdAt
                    FROM students
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE students")
                db.execSQL("ALTER TABLE students_new RENAME TO students")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN profilePhotoUri TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove legacy pre-seeded test records without touching any enrolled student profiles
                db.execSQL(
                    """
                    DELETE FROM attendance_records
                    WHERE studentId IN (
                        SELECT id FROM students
                        WHERE badgeCode LIKE 'HORIZON-0%'
                        AND encryptedFaceEmbedding IS NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM students
                    WHERE badgeCode LIKE 'HORIZON-0%'
                    AND encryptedFaceEmbedding IS NULL
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM school_classes
                    WHERE teacherName IN ('Mme Laurent', 'M. Moreau', 'Mme Girard', 'Mme Petit', 'M. Bernard', 'Mme Rahmani')
                    AND NOT EXISTS (SELECT 1 FROM students WHERE students.className = school_classes.name)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN firstName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN lastName TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    UPDATE students
                    SET
                        firstName = CASE
                            WHEN instr(trim(fullName), ' ') > 0
                            THEN trim(substr(trim(fullName), 1, instr(trim(fullName), ' ') - 1))
                            ELSE trim(fullName)
                        END,
                        lastName = CASE
                            WHEN instr(trim(fullName), ' ') > 0
                            THEN trim(substr(trim(fullName), instr(trim(fullName), ' ') + 1))
                            ELSE ''
                        END
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS canteen_meals (
                        dayIndex INTEGER NOT NULL PRIMARY KEY,
                        mainDish TEXT NOT NULL,
                        sideDish TEXT NOT NULL,
                        dessert TEXT NOT NULL,
                        dishStyleKey TEXT NOT NULL,
                        isLastMinuteModified INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE canteen_meals ADD COLUMN mainPhotoUri TEXT")
                db.execSQL("ALTER TABLE canteen_meals ADD COLUMN dessertPhotoUri TEXT")
                db.execSQL(
                    """
                    UPDATE canteen_meals
                    SET sideDish = 'Salade fraîche'
                    WHERE isLastMinuteModified = 0
                    OR sideDish IN (
                        'Salade fraîche & Lben',
                        'Pois chiches & olives',
                        'Carottes mijotées & pain chaud',
                        'Pain maison & salade verte',
                        'Haricots verts sautés'
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_meal_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        photoUri TEXT,
                        dishStyleKey TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE canteen_meals ADD COLUMN sidePhotoUri TEXT")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN eventType TEXT NOT NULL DEFAULT 'IN'")
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN eventUid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'SYNCED'")
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN syncAttempts INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE attendance_records SET eventUid = 'att-' || id || '-' || studentId || '-' || timestampMillis WHERE eventUid = ''"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_attendance_records_dateKey ON attendance_records(dateKey)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_attendance_records_studentId_dateKey ON attendance_records(studentId, dateKey)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_attendance_records_eventUid ON attendance_records(eventUid)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_attendance_records_syncStatus ON attendance_records(syncStatus)"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Non-destructive extension of shared students table
                db.execSQL("ALTER TABLE students ADD COLUMN parentPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN parentName TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_school_years (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        label TEXT NOT NULL,
                        startDateKey TEXT NOT NULL,
                        endDateKey TEXT NOT NULL,
                        isActive INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_levels (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        code TEXT NOT NULL,
                        label TEXT NOT NULL,
                        displayOrder INTEGER NOT NULL,
                        colorHex INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_levels_code ON absence_levels(code)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        code TEXT NOT NULL,
                        label TEXT NOT NULL,
                        period TEXT NOT NULL,
                        startMinutes INTEGER NOT NULL,
                        endMinutes INTEGER NOT NULL,
                        activeDaysCsv TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        displayOrder INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_sessions_displayOrder ON absence_sessions(displayOrder)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_calls (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        className TEXT NOT NULL,
                        levelCode TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        startedAtMillis INTEGER NOT NULL,
                        validatedAtMillis INTEGER,
                        responsibleUserId INTEGER NOT NULL,
                        responsibleUserName TEXT NOT NULL,
                        totalStudents INTEGER NOT NULL,
                        presentCount INTEGER NOT NULL,
                        absentCount INTEGER NOT NULL,
                        lateCount INTEGER NOT NULL,
                        justifiedCount INTEGER NOT NULL,
                        unspecifiedCount INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        lastModifiedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_calls_className_dateKey_sessionId ON absence_calls(className, dateKey, sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_calls_dateKey_sessionId ON absence_calls(dateKey, sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_calls_status ON absence_calls(status)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        callId INTEGER NOT NULL,
                        studentId INTEGER NOT NULL,
                        studentUid TEXT NOT NULL,
                        studentName TEXT NOT NULL,
                        className TEXT NOT NULL,
                        levelCode TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        observation TEXT NOT NULL,
                        updatedByUserId INTEGER NOT NULL,
                        updatedByUserName TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_records_callId_studentId ON absence_records(callId, studentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_records_dateKey_sessionId ON absence_records(dateKey, sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_records_studentId_dateKey ON absence_records(studentId, dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_records_className_dateKey ON absence_records(className, dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_records_status ON absence_records(status)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_justifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        recordId INTEGER NOT NULL,
                        studentId INTEGER NOT NULL,
                        dateKey TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        documentRef TEXT NOT NULL,
                        approvedByUserId INTEGER NOT NULL,
                        approvedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_justifications_studentId_dateKey ON absence_justifications(studentId, dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_justifications_recordId ON absence_justifications(recordId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_late_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId INTEGER NOT NULL,
                        studentName TEXT NOT NULL,
                        className TEXT NOT NULL,
                        levelCode TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        sessionStartMinutes INTEGER NOT NULL,
                        arrivalMinutes INTEGER NOT NULL,
                        minutesLate INTEGER NOT NULL,
                        observation TEXT NOT NULL,
                        convertedFromAbsent INTEGER NOT NULL,
                        recordedByUserId INTEGER NOT NULL,
                        recordedByUserName TEXT NOT NULL,
                        recordedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_late_records_studentId_dateKey_sessionId ON absence_late_records(studentId, dateKey, sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_late_records_dateKey ON absence_late_records(dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_late_records_className_dateKey ON absence_late_records(className, dateKey)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_notification_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        templateKey TEXT NOT NULL,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_notification_templates_templateKey ON absence_notification_templates(templateKey)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_sms_notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dedupKey TEXT NOT NULL,
                        studentId INTEGER NOT NULL,
                        studentName TEXT NOT NULL,
                        className TEXT NOT NULL,
                        parentPhone TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        sessionIdsCsv TEXT NOT NULL,
                        sessionLabel TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        messageBody TEXT NOT NULL,
                        status TEXT NOT NULL,
                        scheduledForMillis INTEGER NOT NULL,
                        sentAtMillis INTEGER,
                        errorMessage TEXT NOT NULL,
                        attempts INTEGER NOT NULL,
                        createdByUserId INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_sms_notifications_dedupKey ON absence_sms_notifications(dedupKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_sms_notifications_status ON absence_sms_notifications(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_sms_notifications_dateKey ON absence_sms_notifications(dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_sms_notifications_studentId ON absence_sms_notifications(studentId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        displayName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        role TEXT NOT NULL,
                        assignedClassesCsv TEXT NOT NULL,
                        canViewDirectorStats INTEGER NOT NULL,
                        canEditValidatedCalls INTEGER NOT NULL,
                        canSendSms INTEGER NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_absence_users_username ON absence_users(username)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_audit_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        userName TEXT NOT NULL,
                        action TEXT NOT NULL,
                        entityType TEXT NOT NULL,
                        entityId INTEGER NOT NULL,
                        oldValue TEXT NOT NULL,
                        newValue TEXT NOT NULL,
                        timestampMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_audit_logs_timestampMillis ON absence_audit_logs(timestampMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_audit_logs_entityType_entityId ON absence_audit_logs(entityType, entityId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS absence_parent_contacts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId INTEGER NOT NULL,
                        guardianName TEXT NOT NULL,
                        relation TEXT NOT NULL,
                        phoneNumber TEXT NOT NULL,
                        isPrimary INTEGER NOT NULL,
                        smsOptIn INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_absence_parent_contacts_studentId ON absence_parent_contacts(studentId)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                runCatching {
                    File(context.applicationContext.filesDir, "avatars").deleteRecursively()
                }
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ecole_horizon_canteen.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
