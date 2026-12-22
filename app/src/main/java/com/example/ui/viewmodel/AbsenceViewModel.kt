package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.absence.AbsenceAnalytics
import com.example.absence.AbsenceDashboardKpis
import com.example.absence.AbsenceExportHelper
import com.example.absence.AtRiskStudentItem
import com.example.absence.ClassCallCardUi
import com.example.absence.LevelSummaryStats
import com.example.absence.SmsSendResult
import com.example.absence.StudentAttendanceSummary
import com.example.absence.TrendDayPoint
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.SettingsStore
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
import com.example.data.local.entity.absence.SchoolYearEntity
import com.example.data.local.entity.absence.SessionEntity
import com.example.data.local.entity.absence.SmsNotificationEntity
import com.example.data.local.entity.absence.UserRole
import com.example.data.repository.AbsenceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AbsencePeriodFilter(val label: String) {
    TODAY("Aujourd'hui"),
    WEEK("Cette semaine"),
    MONTH("Ce mois"),
    CUSTOM("Personnalisée");

    fun localizedLabel(isArabic: Boolean): String = if (isArabic) {
        when (this) {
            TODAY -> "اليوم"
            WEEK -> "هذا الأسبوع"
            MONTH -> "هذا الشهر"
            CUSTOM -> "فترة مخصصة"
        }
    } else label
}

class AbsenceViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    val repository = AbsenceRepository(application, database)
    private val schoolDao = database.schoolDao()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), settingsStore.getFastInitialSettings())

    val classes: StateFlow<List<SchoolClassEntity>> = schoolDao.observeClasses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = schoolDao.observeAllStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val levels: StateFlow<List<LevelEntity>> = repository.levels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<SessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schoolYears: StateFlow<List<SchoolYearEntity>> = repository.schoolYears
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCalls: StateFlow<List<AttendanceCallEntity>> = repository.allCalls
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecords: StateFlow<List<AbsenceRecordEntity>> = repository.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLateRecords: StateFlow<List<LateRecordEntity>> = repository.allLateRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allJustifications: StateFlow<List<AbsenceJustificationEntity>> = repository.allJustifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<NotificationTemplateEntity>> = repository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smsNotifications: StateFlow<List<SmsNotificationEntity>> = repository.smsNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<AppUserEntity>> = repository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDateKey = MutableStateFlow(AbsenceAnalytics.currentDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _selectedSessionId = MutableStateFlow<Int?>(null)
    val selectedSessionId: StateFlow<Int?> = _selectedSessionId.asStateFlow()

    private val _periodFilter = MutableStateFlow(AbsencePeriodFilter.TODAY)
    val periodFilter: StateFlow<AbsencePeriodFilter> = _periodFilter.asStateFlow()

    private val _customStartDateKey = MutableStateFlow(AbsenceAnalytics.dateKeyOffsetDays(AbsenceAnalytics.currentDateKey(), -6))
    val customStartDateKey: StateFlow<String> = _customStartDateKey.asStateFlow()

    private val _customEndDateKey = MutableStateFlow(AbsenceAnalytics.currentDateKey())
    val customEndDateKey: StateFlow<String> = _customEndDateKey.asStateFlow()

    private val _levelFilter = MutableStateFlow<String?>(null)
    val levelFilter: StateFlow<String?> = _levelFilter.asStateFlow()

    private val _classFilter = MutableStateFlow<String?>(null)
    val classFilter: StateFlow<String?> = _classFilter.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSendingSms = MutableStateFlow(false)
    val isSendingSms: StateFlow<Boolean> = _isSendingSms.asStateFlow()

    val currentUser: StateFlow<AppUserEntity> = combine(users, settings) { userList, cfg ->
        userList.firstOrNull { it.id == cfg.activeAbsenceUserId && it.isActive }
            ?: userList.firstOrNull { it.role == UserRole.DIRECTEUR }
            ?: AppUserEntity.defaultUsers().first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppUserEntity.defaultUsers().first())

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            val allSessions = database.absenceDao().getSessionsOnce()
            val nowMin = AbsenceAnalytics.minutesFromMidnight()
            val current = allSessions.firstOrNull { it.isEnabled && nowMin in it.startMinutes..it.endMinutes }
                ?: allSessions.firstOrNull { it.isEnabled }
            if (_selectedSessionId.value == null && current != null) {
                _selectedSessionId.value = current.id
            }
        }
        viewModelScope.launch {
            classes.collect {
                if (it.isNotEmpty()) repository.syncLevelsFromExistingClasses()
            }
        }
    }

    fun setSelectedDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun setSelectedSessionId(sessionId: Int) {
        _selectedSessionId.value = sessionId
    }

    fun setPeriodFilter(filter: AbsencePeriodFilter) {
        _periodFilter.value = filter
    }

    fun setCustomDateRange(startDateKey: String, endDateKey: String) {
        _customStartDateKey.value = minOf(startDateKey, endDateKey)
        _customEndDateKey.value = maxOf(startDateKey, endDateKey)
    }

    fun setLevelFilter(levelCode: String?) {
        _levelFilter.value = levelCode
        if (levelCode != null && _classFilter.value != null) {
            val match = classes.value.firstOrNull { it.name == _classFilter.value }
            if (match != null && AbsenceAnalytics.resolveLevelCode(match) != levelCode) {
                _classFilter.value = null
            }
        }
    }

    fun setClassFilter(className: String?) {
        _classFilter.value = className
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun activeDateRange(): Pair<String, String> {
        val today = _selectedDateKey.value
        return when (_periodFilter.value) {
            AbsencePeriodFilter.TODAY -> today to today
            AbsencePeriodFilter.WEEK -> AbsenceAnalytics.dateKeyOffsetDays(today, -6) to today
            AbsencePeriodFilter.MONTH -> {
                val cal = Calendar.getInstance()
                val yearMonth = today.take(7)
                val start = "$yearMonth-01"
                start to today.ifBlank { AbsenceAnalytics.currentDateKey(cal) }
            }
            AbsencePeriodFilter.CUSTOM -> _customStartDateKey.value to _customEndDateKey.value
        }
    }

    fun computeKpisForCurrentScope(
        allClasses: List<SchoolClassEntity>,
        allStudents: List<StudentEntity>,
        records: List<AbsenceRecordEntity>,
        calls: List<AttendanceCallEntity>,
        lates: List<LateRecordEntity>,
        dateRange: Pair<String, String>,
        lvlFilter: String?,
        clsFilter: String?
    ): AbsenceDashboardKpis {
        val scopedClasses = allClasses.filter { cls ->
            (lvlFilter == null || AbsenceAnalytics.resolveLevelCode(cls) == lvlFilter) &&
                (clsFilter == null || cls.name == clsFilter)
        }
        val scopedClassNames = scopedClasses.map { it.name }.toSet()
        val scopedStudents = allStudents.filter { it.className in scopedClassNames }
        val scopedRecords = records.filter {
            it.dateKey in dateRange.first..dateRange.second && it.className in scopedClassNames
        }
        val scopedCalls = calls.filter {
            it.dateKey in dateRange.first..dateRange.second && it.className in scopedClassNames
        }
        val scopedLates = lates.filter {
            it.dateKey in dateRange.first..dateRange.second && it.className in scopedClassNames
        }
        return AbsenceAnalytics.computeDashboardKpis(
            totalStudentsInScope = scopedStudents.size,
            totalClassesInScope = scopedClasses.size,
            recordsInRange = scopedRecords,
            callsInRange = scopedCalls,
            lateRecordsInRange = scopedLates
        )
    }

    private fun isArabic(): Boolean = settings.value.language.equals("AR", ignoreCase = true)

    fun compute7DayTrend(
        endDateKey: String,
        allClasses: List<SchoolClassEntity>,
        records: List<AbsenceRecordEntity>,
        lates: List<LateRecordEntity>,
        lvlFilter: String?,
        clsFilter: String?,
        locale: java.util.Locale = if (isArabic()) java.util.Locale("ar", "DZ") else java.util.Locale.FRANCE
    ): List<TrendDayPoint> {
        val scopedNames = allClasses.filter { cls ->
            (lvlFilter == null || AbsenceAnalytics.resolveLevelCode(cls) == lvlFilter) &&
                (clsFilter == null || cls.name == clsFilter)
        }.map { it.name }.toSet()
        val keys = AbsenceAnalytics.computeLastNDaysKeys(endDateKey, 7)
        return AbsenceAnalytics.computeTrend(
            dateKeys = keys,
            records = records.filter { it.className in scopedNames },
            lateRecords = lates.filter { it.className in scopedNames },
            locale = locale
        )
    }

    fun buildClassCardsForSession(
        allClasses: List<SchoolClassEntity>,
        allStudents: List<StudentEntity>,
        calls: List<AttendanceCallEntity>,
        records: List<AbsenceRecordEntity>,
        dateKey: String,
        session: SessionEntity?,
        user: AppUserEntity
    ): List<ClassCallCardUi> {
        val accessible = allClasses.filter { user.canAccessClass(it.name) }
        val sId = session?.id ?: -1
        return AbsenceAnalytics.buildClassCallCards(
            classes = accessible,
            students = allStudents,
            callsForDateSession = calls.filter { it.dateKey == dateKey && it.sessionId == sId },
            recordsForDateSession = records.filter { it.dateKey == dateKey && it.sessionId == sId },
            session = session,
            selectedDateKey = dateKey,
            todayDateKey = AbsenceAnalytics.currentDateKey(),
            nowMinutesFromMidnight = AbsenceAnalytics.minutesFromMidnight()
        )
    }

    fun buildLevelSummaries(
        allLevels: List<LevelEntity>,
        classCards: List<ClassCallCardUi>
    ): List<LevelSummaryStats> = AbsenceAnalytics.buildLevelSummaries(allLevels, classCards)

    fun computeStudentSummary(
        student: StudentEntity,
        records: List<AbsenceRecordEntity>,
        lates: List<LateRecordEntity>
    ): StudentAttendanceSummary = AbsenceAnalytics.computeStudentSummary(student, records, lates)

    fun computeAtRiskStudents(
        allStudents: List<StudentEntity>,
        records: List<AbsenceRecordEntity>,
        lates: List<LateRecordEntity>,
        arabic: Boolean = isArabic()
    ): List<AtRiskStudentItem> = AbsenceAnalytics.findAtRiskStudents(allStudents, records, lates, isArabic = arabic)

    fun saveRollCall(
        schoolClass: SchoolClassEntity,
        dateKey: String,
        session: SessionEntity,
        statusByStudentId: Map<Int, String>,
        observationByStudentId: Map<Int, String>,
        studentsInClass: List<StudentEntity>,
        validateNow: Boolean,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveRollCall(
                schoolClass = schoolClass,
                dateKey = dateKey,
                session = session,
                statusByStudentId = statusByStudentId,
                observationByStudentId = observationByStudentId,
                students = studentsInClass,
                validateNow = validateNow,
                notes = notes,
                currentUser = currentUser.value,
                settings = settings.value
            )
            val ar = isArabic()
            _snackbarMessage.value = if (validateNow) {
                if (ar) "تم تأكيد المناداة لقسم ${schoolClass.name} (${session.code})."
                else "Appel validé pour ${schoolClass.name} (${session.code})."
            } else {
                if (ar) "تم حفظ المسودة لقسم ${schoolClass.name}."
                else "Brouillon enregistré pour ${schoolClass.name}."
            }
            onSaved()
        }
    }

    fun recordQuickScanAttendance(
        student: StudentEntity,
        session: SessionEntity,
        dateKey: String,
        targetStatus: String,
        methodLabel: String
    ) {
        viewModelScope.launch {
            val ar = isArabic()
            val cls = classes.value.firstOrNull { it.name == student.className }
            val roster = students.value.filter { it.className == student.className && it.isActive }
            repository.recordSingleStudentScan(
                student = student,
                schoolClass = cls,
                classStudents = roster,
                dateKey = dateKey,
                session = session,
                targetStatus = targetStatus,
                methodLabel = methodLabel,
                currentUser = currentUser.value,
                isArabic = ar
            )
        }
    }

    fun recordLateArrival(
        student: StudentEntity,
        session: SessionEntity,
        dateKey: String,
        arrivalMinutes: Int,
        observation: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val ar = isArabic()
            val late = repository.recordLateArrival(
                student = student,
                session = session,
                dateKey = dateKey,
                arrivalMinutes = arrivalMinutes,
                observation = observation,
                toleranceMinutes = settings.value.lateToleranceMinutes,
                currentUser = currentUser.value,
                isArabic = ar
            )
            _snackbarMessage.value = if (late.convertedFromAbsent) {
                if (ar) "تم تحويل ${student.displayFullName} من غائب إلى متأخر (+${late.minutesLate} د)."
                else "${student.displayFullName} converti d'Absent → Retard (+${late.minutesLate} min)."
            } else {
                if (ar) "تم تسجيل التأخر: ${student.displayFullName} (+${late.minutesLate} د)."
                else "Retard enregistré : ${student.displayFullName} (+${late.minutesLate} min)."
            }
            onDone()
        }
    }

    fun justifyRecord(record: AbsenceRecordEntity, reason: String, documentRef: String) {
        viewModelScope.launch {
            val ar = isArabic()
            repository.justifyAbsenceRecord(record, reason, documentRef, currentUser.value, isArabic = ar)
            _snackbarMessage.value = if (ar) {
                "تم تبرير غياب ${record.studentName}."
            } else {
                "Absence justifiée pour ${record.studentName}."
            }
        }
    }

    fun updateParentContact(studentId: Int, phone: String, name: String) {
        viewModelScope.launch {
            repository.updateStudentParentContact(studentId, phone, name, currentUser.value)
            _snackbarMessage.value = if (isArabic()) {
                "تم تحديث رقم هاتف الولي."
            } else {
                "Contact parent mis à jour."
            }
        }
    }

    fun prepareGroupedDailySms(dateKey: String) {
        viewModelScope.launch {
            val ar = isArabic()
            val created = repository.prepareGroupedDailySmsForDate(dateKey, students.value, currentUser.value, isArabic = ar)
            _snackbarMessage.value = if (created > 0) {
                if (ar) "تمت إضافة $created رسالة مجمّعة إلى قائمة الانتظار."
                else "$created SMS groupé(s) ajouté(s) à la file d'attente."
            } else {
                if (ar) "لا توجد رسائل مجمّعة جديدة لإنشائها لهذا التاريخ."
                else "Aucun nouveau SMS groupé à générer pour cette date."
            }
        }
    }

    fun sendSmsBatch(items: List<SmsNotificationEntity>) {
        if (items.isEmpty() || _isSendingSms.value) return
        viewModelScope.launch {
            val ar = isArabic()
            _isSendingSms.value = true
            val outcome = repository.sendSelectedSms(items, currentUser.value, isArabic = ar)
            _isSendingSms.value = false
            val errSuffix = if (!outcome.lastError.isNullOrBlank()) " (${outcome.lastError})" else ""
            _snackbarMessage.value = if (ar) {
                "SMS: ${outcome.sentCount} مرسلة، ${outcome.failedCount} فاشلة، ${outcome.cancelledCount} ملغاة$errSuffix."
            } else {
                "SMS : ${outcome.sentCount} envoyé(s), ${outcome.failedCount} échec(s), ${outcome.cancelledCount} annulé(s)$errSuffix."
            }
        }
    }

    fun retrySms(sms: SmsNotificationEntity) {
        viewModelScope.launch {
            val ar = isArabic()
            _isSendingSms.value = true
            val res = repository.retrySms(sms, currentUser.value, isArabic = ar)
            _isSendingSms.value = false
            _snackbarMessage.value = when (res) {
                is SmsSendResult.Sent -> if (ar) "تم إرسال الرسالة إلى ${sms.studentName}." else "SMS envoyé à ${sms.studentName}."
                is SmsSendResult.Failed -> if (ar) "فشل الإرسال: ${res.reason}" else "Échec d'envoi : ${res.reason}"
                is SmsSendResult.Cancelled -> res.reason
            }
        }
    }

    fun cancelSms(sms: SmsNotificationEntity) {
        viewModelScope.launch {
            val ar = isArabic()
            repository.cancelSms(sms, currentUser.value, isArabic = ar)
            _snackbarMessage.value = if (ar) "تم إلغاء الرسالة." else "SMS annulé."
        }
    }

    fun sendCustomSmsBatch(
        selectedStudents: List<StudentEntity>,
        messageTemplate: String,
        eventLabel: String,
        sendImmediately: Boolean,
        dateKey: String = _selectedDateKey.value,
        isArabicMessage: Boolean = isArabic()
    ) {
        if (selectedStudents.isEmpty() || messageTemplate.isBlank() || _isSendingSms.value) return
        viewModelScope.launch {
            val ar = isArabicMessage
            if (sendImmediately) _isSendingSms.value = true
            val (createdCount, outcome) = repository.queueAndSendCustomSms(
                students = selectedStudents,
                messageTemplate = messageTemplate,
                dateKey = dateKey,
                eventLabel = eventLabel,
                sendImmediately = sendImmediately,
                currentUser = currentUser.value,
                isArabic = ar
            )
            if (sendImmediately) _isSendingSms.value = false
            _snackbarMessage.value = if (outcome != null) {
                val errSuffix = if (!outcome.lastError.isNullOrBlank()) " (${outcome.lastError})" else ""
                if (ar) "رسالة مخصصة: ${outcome.sentCount} مرسلة، ${outcome.failedCount} فاشلة$errSuffix."
                else "SMS personnalisé : ${outcome.sentCount} envoyé(s), ${outcome.failedCount} échec(s)$errSuffix."
            } else {
                if (ar) "تمت إضافة $createdCount رسالة مخصصة إلى قائمة الانتظار."
                else "$createdCount SMS personnalisé(s) ajouté(s) à la file d'attente."
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.saveSettings(transform(settings.value))
        }
    }

    fun saveSession(session: SessionEntity) {
        viewModelScope.launch {
            repository.upsertSession(session)
            _snackbarMessage.value = if (isArabic()) "تم حفظ الحصة ${session.code}." else "Séance ${session.code} enregistrée."
        }
    }

    fun deleteSession(session: SessionEntity) {
        viewModelScope.launch {
            repository.deleteSession(session)
            _snackbarMessage.value = if (isArabic()) "تم حذف الحصة." else "Séance supprimée."
        }
    }

    fun resetSessionsToDefault() {
        viewModelScope.launch {
            repository.resetSessionsToDefault()
            _snackbarMessage.value = if (isArabic()) {
                "تم استرجاع التوقيت الافتراضي (08:00–12:00 / 13:30–17:30)."
            } else {
                "Horaires par défaut appliqués (08:00–12:00 / 13:30–17:30)."
            }
        }
    }

    fun saveLevel(level: LevelEntity) {
        viewModelScope.launch {
            repository.upsertLevel(level)
            _snackbarMessage.value = if (isArabic()) "تم حفظ المستوى ${level.code}." else "Niveau ${level.code} enregistré."
        }
    }

    fun deleteLevel(level: LevelEntity) {
        viewModelScope.launch {
            repository.deleteLevel(level)
            _snackbarMessage.value = if (isArabic()) "تم حذف المستوى." else "Niveau supprimé."
        }
    }

    fun saveSchoolYear(year: SchoolYearEntity) {
        viewModelScope.launch {
            repository.upsertSchoolYear(year)
            _snackbarMessage.value = if (isArabic()) "تم حفظ السنة الدراسية ${year.label}." else "Année scolaire ${year.label} enregistrée."
        }
    }

    fun saveTemplate(template: NotificationTemplateEntity) {
        viewModelScope.launch {
            repository.upsertTemplate(template)
            _snackbarMessage.value = if (isArabic()) "تم تحديث نموذج الرسالة." else "Modèle SMS mis à jour."
        }
    }

    fun saveUser(user: AppUserEntity) {
        viewModelScope.launch {
            repository.upsertUser(user)
            _snackbarMessage.value = if (isArabic()) "تم حفظ المستخدم ${user.displayName}." else "Utilisateur ${user.displayName} enregistré."
        }
    }

    fun deleteUser(user: AppUserEntity) {
        viewModelScope.launch {
            val ar = isArabic()
            if (user.id == 1) {
                _snackbarMessage.value = if (ar) {
                    "لا يمكن حذف حساب المدير الرئيسي."
                } else {
                    "Impossible de supprimer le compte Directeur principal."
                }
                return@launch
            }
            repository.deleteUser(user)
            _snackbarMessage.value = if (ar) "تم حذف المستخدم." else "Utilisateur supprimé."
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val ar = isArabic()
            val csv = AbsenceExportHelper.buildAbsencesCsv(allRecords.value, allLateRecords.value)
            val ok = AbsenceExportHelper.writeCsvToUri(getApplication(), uri, csv)
            _snackbarMessage.value = if (ok) {
                if (ar) "تم حفظ ملف CSV بنجاح." else "Export CSV enregistré."
            } else {
                if (ar) "فشل تصدير ملف CSV." else "Échec de l'export CSV."
            }
        }
    }

    fun exportPdfToUri(uri: Uri) {
        viewModelScope.launch {
            val ar = isArabic()
            val range = activeDateRange()
            val kpis = computeKpisForCurrentScope(
                allClasses = classes.value,
                allStudents = students.value,
                records = allRecords.value,
                calls = allCalls.value,
                lates = allLateRecords.value,
                dateRange = range,
                lvlFilter = _levelFilter.value,
                clsFilter = _classFilter.value
            )
            val currentSession = sessions.value.firstOrNull { it.id == _selectedSessionId.value }
            val classCards = buildClassCardsForSession(
                allClasses = classes.value,
                allStudents = students.value,
                calls = allCalls.value,
                records = allRecords.value,
                dateKey = _selectedDateKey.value,
                session = currentSession,
                user = currentUser.value
            )
            val levelSummaries = buildLevelSummaries(levels.value, classCards)
            val atRisk = computeAtRiskStudents(students.value, allRecords.value, allLateRecords.value, arabic = ar)
            val locale = if (ar) java.util.Locale("ar", "DZ") else java.util.Locale.FRANCE
            val ok = AbsenceExportHelper.writeSummaryPdfToUri(
                context = getApplication(),
                uri = uri,
                schoolName = settings.value.schoolName,
                periodLabel = "${AbsenceAnalytics.formatDate(range.first, locale)} – ${AbsenceAnalytics.formatDate(range.second, locale)}",
                kpis = kpis,
                levelSummaries = levelSummaries,
                atRisk = atRisk
            )
            _snackbarMessage.value = if (ok) {
                if (ar) "تم تصدير تقرير PDF بنجاح." else "Rapport PDF exporté."
            } else {
                if (ar) "فشل تصدير تقرير PDF." else "Échec de l'export PDF."
            }
        }
    }
}
