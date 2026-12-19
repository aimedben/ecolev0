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
    CUSTOM("Personnalisée")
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

    fun compute7DayTrend(
        endDateKey: String,
        allClasses: List<SchoolClassEntity>,
        records: List<AbsenceRecordEntity>,
        lates: List<LateRecordEntity>,
        lvlFilter: String?,
        clsFilter: String?
    ): List<TrendDayPoint> {
        val scopedNames = allClasses.filter { cls ->
            (lvlFilter == null || AbsenceAnalytics.resolveLevelCode(cls) == lvlFilter) &&
                (clsFilter == null || cls.name == clsFilter)
        }.map { it.name }.toSet()
        val keys = AbsenceAnalytics.computeLastNDaysKeys(endDateKey, 7)
        return AbsenceAnalytics.computeTrend(
            dateKeys = keys,
            records = records.filter { it.className in scopedNames },
            lateRecords = lates.filter { it.className in scopedNames }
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
        lates: List<LateRecordEntity>
    ): List<AtRiskStudentItem> = AbsenceAnalytics.findAtRiskStudents(allStudents, records, lates)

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
            _snackbarMessage.value = if (validateNow) {
                "Appel validé pour ${schoolClass.name} (${session.code})."
            } else {
                "Brouillon enregistré pour ${schoolClass.name}."
            }
            onSaved()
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
            val late = repository.recordLateArrival(
                student = student,
                session = session,
                dateKey = dateKey,
                arrivalMinutes = arrivalMinutes,
                observation = observation,
                toleranceMinutes = settings.value.lateToleranceMinutes,
                currentUser = currentUser.value
            )
            _snackbarMessage.value = if (late.convertedFromAbsent) {
                "${student.displayFullName} converti d'Absent → Retard (+${late.minutesLate} min)."
            } else {
                "Retard enregistré : ${student.displayFullName} (+${late.minutesLate} min)."
            }
            onDone()
        }
    }

    fun justifyRecord(record: AbsenceRecordEntity, reason: String, documentRef: String) {
        viewModelScope.launch {
            repository.justifyAbsenceRecord(record, reason, documentRef, currentUser.value)
            _snackbarMessage.value = "Absence justifiée pour ${record.studentName}."
        }
    }

    fun updateParentContact(studentId: Int, phone: String, name: String) {
        viewModelScope.launch {
            repository.updateStudentParentContact(studentId, phone, name, currentUser.value)
            _snackbarMessage.value = "Contact parent mis à jour."
        }
    }

    fun prepareGroupedDailySms(dateKey: String) {
        viewModelScope.launch {
            val created = repository.prepareGroupedDailySmsForDate(dateKey, students.value, currentUser.value)
            _snackbarMessage.value = if (created > 0) {
                "$created SMS groupé(s) ajouté(s) à la file d'attente."
            } else {
                "Aucun nouveau SMS groupé à générer pour cette date."
            }
        }
    }

    fun sendSmsBatch(items: List<SmsNotificationEntity>) {
        if (items.isEmpty() || _isSendingSms.value) return
        viewModelScope.launch {
            _isSendingSms.value = true
            val outcome = repository.sendSelectedSms(items, currentUser.value)
            _isSendingSms.value = false
            val errSuffix = if (!outcome.lastError.isNullOrBlank()) " (${outcome.lastError})" else ""
            _snackbarMessage.value = "SMS : ${outcome.sentCount} envoyé(s), ${outcome.failedCount} échec(s), ${outcome.cancelledCount} annulé(s)$errSuffix."
        }
    }

    fun retrySms(sms: SmsNotificationEntity) {
        viewModelScope.launch {
            _isSendingSms.value = true
            val res = repository.retrySms(sms, currentUser.value)
            _isSendingSms.value = false
            _snackbarMessage.value = when (res) {
                is SmsSendResult.Sent -> "SMS envoyé à ${sms.studentName}."
                is SmsSendResult.Failed -> "Échec d'envoi : ${res.reason}"
                is SmsSendResult.Cancelled -> res.reason
            }
        }
    }

    fun cancelSms(sms: SmsNotificationEntity) {
        viewModelScope.launch {
            repository.cancelSms(sms, currentUser.value)
            _snackbarMessage.value = "SMS annulé."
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
            _snackbarMessage.value = "Séance ${session.code} enregistrée."
        }
    }

    fun deleteSession(session: SessionEntity) {
        viewModelScope.launch {
            repository.deleteSession(session)
            _snackbarMessage.value = "Séance supprimée."
        }
    }

    fun saveLevel(level: LevelEntity) {
        viewModelScope.launch {
            repository.upsertLevel(level)
            _snackbarMessage.value = "Niveau ${level.code} enregistré."
        }
    }

    fun deleteLevel(level: LevelEntity) {
        viewModelScope.launch {
            repository.deleteLevel(level)
            _snackbarMessage.value = "Niveau supprimé."
        }
    }

    fun saveSchoolYear(year: SchoolYearEntity) {
        viewModelScope.launch {
            repository.upsertSchoolYear(year)
            _snackbarMessage.value = "Année scolaire ${year.label} enregistrée."
        }
    }

    fun saveTemplate(template: NotificationTemplateEntity) {
        viewModelScope.launch {
            repository.upsertTemplate(template)
            _snackbarMessage.value = "Modèle SMS mis à jour."
        }
    }

    fun saveUser(user: AppUserEntity) {
        viewModelScope.launch {
            repository.upsertUser(user)
            _snackbarMessage.value = "Utilisateur ${user.displayName} enregistré."
        }
    }

    fun deleteUser(user: AppUserEntity) {
        viewModelScope.launch {
            if (user.id == 1) {
                _snackbarMessage.value = "Impossible de supprimer le compte Directeur principal."
                return@launch
            }
            repository.deleteUser(user)
            _snackbarMessage.value = "Utilisateur supprimé."
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val csv = AbsenceExportHelper.buildAbsencesCsv(allRecords.value, allLateRecords.value)
            val ok = AbsenceExportHelper.writeCsvToUri(getApplication(), uri, csv)
            _snackbarMessage.value = if (ok) "Export CSV enregistré." else "Échec de l'export CSV."
        }
    }

    fun exportPdfToUri(uri: Uri) {
        viewModelScope.launch {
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
            val atRisk = computeAtRiskStudents(students.value, allRecords.value, allLateRecords.value)
            val ok = AbsenceExportHelper.writeSummaryPdfToUri(
                context = getApplication(),
                uri = uri,
                schoolName = settings.value.schoolName,
                periodLabel = "${AbsenceAnalytics.formatDateFrench(range.first)} – ${AbsenceAnalytics.formatDateFrench(range.second)}",
                kpis = kpis,
                levelSummaries = levelSummaries,
                atRisk = atRisk
            )
            _snackbarMessage.value = if (ok) "Rapport PDF exporté." else "Échec de l'export PDF."
        }
    }
}
