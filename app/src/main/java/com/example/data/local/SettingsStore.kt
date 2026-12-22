package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "horizon_settings")

@Serializable
data class AppSettings(
    // Établissement & Général
    val schoolName: String = "",
    val directorName: String = "",
    val schoolSetupCompleted: Boolean = false,
    val autoMode: Boolean = true,
    val soundEnabled: Boolean = true,
    val voiceAssistantEnabled: Boolean = true,
    val voiceAssistantLanguage: String = "FR", // FR, AR
    val voiceSpeechRate: Float = 0.88f,
    val voiceReadNameOrder: String = "FIRST_LAST", // FIRST_ONLY, LAST_ONLY, FIRST_LAST, LAST_FIRST, NONE
    val voiceCustomGreeting: String = "",
    val voiceClosingEnabled: Boolean = false,
    val voiceCustomClosing: String = "",
    val ambientVoiceEnabled: Boolean = true,
    val ambientVoiceLanguage: String = "FR", // FR, AR
    val themeMode: String = "CLAIR", // CLAIR, SOMBRE, SYSTEME
    val language: String = "FR", // FR, EN, AR
    // Caméra
    val useFrontCamera: Boolean = true,
    val showDetectionOverlay: Boolean = true,
    val autoReturnSeconds: Int = 3,
    val highResolution: Boolean = true,
    // Reconnaissance
    val confidenceThreshold: Float = 0.82f,
    val qrFallbackEnabled: Boolean = true,
    val biometricEncryptionEnabled: Boolean = true,
    val requireParentalConsent: Boolean = true,
    // Affichage TV
    val tvWelcomeTitle: String = "Bienvenue",
    val tvWelcomeSubtitle: String = "à notre cantine scolaire",
    val tvFooterMessage: String = "Ensemble pour une école meilleure",
    val tvShowClass: Boolean = true,
    val tvShowRemainingCount: Boolean = true,
    // Espace Absences & Notifications SMS
    val schoolYearLabel: String = "2026-2027",
    val lateToleranceMinutes: Int = 5,
    val smsMode: String = "MANUAL", // AUTO_DELAY, MANUAL, GROUPED_EOD
    val smsAutoDelayMinutes: Int = 20, // 15, 20, 30 or custom
    val smsGroupedHour: Int = 16,
    val smsGroupedMinute: Int = 30,
    val smsGroupedPerSession: Boolean = false,
    val smsConfirmBeforeSend: Boolean = true,
    val smsIncludeLateNotifications: Boolean = false,
    val activeAbsenceUserId: Int = 1
)

class SettingsStore(private val context: Context) {

    private val fastPrefs by lazy {
        context.applicationContext.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private object Keys {
        val SCHOOL_NAME = stringPreferencesKey("school_name")
        val DIRECTOR_NAME = stringPreferencesKey("director_name")
        val SCHOOL_SETUP_COMPLETED = booleanPreferencesKey("school_setup_completed")
        val AUTO_MODE = booleanPreferencesKey("auto_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VOICE_ASSISTANT_ENABLED = booleanPreferencesKey("voice_assistant_enabled")
        val VOICE_ASSISTANT_LANGUAGE = stringPreferencesKey("voice_assistant_language")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_READ_NAME_ORDER = stringPreferencesKey("voice_read_name_order")
        val VOICE_CUSTOM_GREETING = stringPreferencesKey("voice_custom_greeting")
        val VOICE_CLOSING_ENABLED = booleanPreferencesKey("voice_closing_enabled")
        val VOICE_CUSTOM_CLOSING = stringPreferencesKey("voice_custom_closing")
        val AMBIENT_VOICE_ENABLED = booleanPreferencesKey("ambient_voice_enabled")
        val AMBIENT_VOICE_LANGUAGE = stringPreferencesKey("ambient_voice_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val USE_FRONT_CAMERA = booleanPreferencesKey("use_front_camera")
        val SHOW_DETECTION_OVERLAY = booleanPreferencesKey("show_detection_overlay")
        val AUTO_RETURN_SECONDS = intPreferencesKey("auto_return_seconds")
        val HIGH_RESOLUTION = booleanPreferencesKey("high_resolution")
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val QR_FALLBACK_ENABLED = booleanPreferencesKey("qr_fallback_enabled")
        val BIOMETRIC_ENCRYPTION = booleanPreferencesKey("biometric_encryption")
        val REQUIRE_PARENTAL_CONSENT = booleanPreferencesKey("require_parental_consent")
        val TV_WELCOME_TITLE = stringPreferencesKey("tv_welcome_title")
        val TV_WELCOME_SUBTITLE = stringPreferencesKey("tv_welcome_subtitle")
        val TV_FOOTER_MESSAGE = stringPreferencesKey("tv_footer_message")
        val TV_SHOW_CLASS = booleanPreferencesKey("tv_show_class")
        val TV_SHOW_REMAINING = booleanPreferencesKey("tv_show_remaining")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val SCHOOL_YEAR_LABEL = stringPreferencesKey("school_year_label")
        val LATE_TOLERANCE_MINUTES = intPreferencesKey("late_tolerance_minutes")
        val SMS_MODE = stringPreferencesKey("sms_mode")
        val SMS_AUTO_DELAY_MINUTES = intPreferencesKey("sms_auto_delay_minutes")
        val SMS_GROUPED_HOUR = intPreferencesKey("sms_grouped_hour")
        val SMS_GROUPED_MINUTE = intPreferencesKey("sms_grouped_minute")
        val SMS_GROUPED_PER_SESSION = booleanPreferencesKey("sms_grouped_per_session")
        val SMS_CONFIRM_BEFORE_SEND = booleanPreferencesKey("sms_confirm_before_send")
        val SMS_INCLUDE_LATE = booleanPreferencesKey("sms_include_late")
        val ACTIVE_ABSENCE_USER_ID = intPreferencesKey("active_absence_user_id")
    }

    /**
     * Synchronous snapshot for zero-lag first-frame rendering (language, direction, theme, school name).
     */
    fun getFastInitialSettings(): AppSettings {
        val prefs = fastPrefs
        return AppSettings(
            schoolName = prefs.getString("school_name", "") ?: "",
            directorName = prefs.getString("director_name", "") ?: "",
            schoolSetupCompleted = prefs.getBoolean("school_setup_completed", false),
            autoMode = prefs.getBoolean("auto_mode", true),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            voiceAssistantEnabled = prefs.getBoolean("voice_assistant_enabled", true),
            voiceAssistantLanguage = prefs.getString("voice_assistant_language", "FR") ?: "FR",
            voiceSpeechRate = prefs.getFloat("voice_speech_rate", 0.88f),
            voiceReadNameOrder = prefs.getString("voice_read_name_order", "FIRST_LAST") ?: "FIRST_LAST",
            voiceCustomGreeting = prefs.getString("voice_custom_greeting", "") ?: "",
            voiceClosingEnabled = prefs.getBoolean("voice_closing_enabled", false),
            voiceCustomClosing = prefs.getString("voice_custom_closing", "") ?: "",
            ambientVoiceEnabled = prefs.getBoolean("ambient_voice_enabled", true),
            ambientVoiceLanguage = prefs.getString("ambient_voice_language", "FR") ?: "FR",
            themeMode = prefs.getString("theme_mode", "CLAIR") ?: "CLAIR",
            language = prefs.getString("language", "FR") ?: "FR",
            useFrontCamera = prefs.getBoolean("use_front_camera", true),
            showDetectionOverlay = prefs.getBoolean("show_detection_overlay", true),
            autoReturnSeconds = prefs.getInt("auto_return_seconds", 3),
            highResolution = prefs.getBoolean("high_resolution", true),
            confidenceThreshold = prefs.getFloat("confidence_threshold", 0.82f),
            qrFallbackEnabled = prefs.getBoolean("qr_fallback_enabled", true),
            biometricEncryptionEnabled = prefs.getBoolean("biometric_encryption", true),
            requireParentalConsent = prefs.getBoolean("require_parental_consent", true),
            tvWelcomeTitle = prefs.getString("tv_welcome_title", "Bienvenue") ?: "Bienvenue",
            tvWelcomeSubtitle = prefs.getString("tv_welcome_subtitle", "à notre cantine scolaire") ?: "à notre cantine scolaire",
            tvFooterMessage = prefs.getString("tv_footer_message", "Ensemble pour une école meilleure") ?: "Ensemble pour une école meilleure",
            tvShowClass = prefs.getBoolean("tv_show_class", true),
            tvShowRemainingCount = prefs.getBoolean("tv_show_remaining", true),
            schoolYearLabel = prefs.getString("school_year_label", "2026-2027") ?: "2026-2027",
            lateToleranceMinutes = prefs.getInt("late_tolerance_minutes", 5),
            smsMode = prefs.getString("sms_mode", "MANUAL") ?: "MANUAL",
            smsAutoDelayMinutes = prefs.getInt("sms_auto_delay_minutes", 20),
            smsGroupedHour = prefs.getInt("sms_grouped_hour", 16),
            smsGroupedMinute = prefs.getInt("sms_grouped_minute", 30),
            smsGroupedPerSession = prefs.getBoolean("sms_grouped_per_session", false),
            smsConfirmBeforeSend = prefs.getBoolean("sms_confirm_before_send", true),
            smsIncludeLateNotifications = prefs.getBoolean("sms_include_late", false),
            activeAbsenceUserId = prefs.getInt("active_absence_user_id", 1)
        )
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val resolved = AppSettings(
            schoolName = prefs[Keys.SCHOOL_NAME] ?: "",
            directorName = prefs[Keys.DIRECTOR_NAME] ?: "",
            schoolSetupCompleted = prefs[Keys.SCHOOL_SETUP_COMPLETED] ?: false,
            autoMode = prefs[Keys.AUTO_MODE] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            voiceAssistantEnabled = prefs[Keys.VOICE_ASSISTANT_ENABLED] ?: true,
            voiceAssistantLanguage = prefs[Keys.VOICE_ASSISTANT_LANGUAGE] ?: "FR",
            voiceSpeechRate = prefs[Keys.VOICE_SPEECH_RATE] ?: 0.88f,
            voiceReadNameOrder = prefs[Keys.VOICE_READ_NAME_ORDER] ?: "FIRST_LAST",
            voiceCustomGreeting = prefs[Keys.VOICE_CUSTOM_GREETING] ?: "",
            voiceClosingEnabled = prefs[Keys.VOICE_CLOSING_ENABLED] ?: false,
            voiceCustomClosing = prefs[Keys.VOICE_CUSTOM_CLOSING] ?: "",
            ambientVoiceEnabled = prefs[Keys.AMBIENT_VOICE_ENABLED] ?: true,
            ambientVoiceLanguage = prefs[Keys.AMBIENT_VOICE_LANGUAGE] ?: "FR",
            themeMode = prefs[Keys.THEME_MODE] ?: "CLAIR",
            language = prefs[Keys.LANGUAGE] ?: "FR",
            useFrontCamera = prefs[Keys.USE_FRONT_CAMERA] ?: true,
            showDetectionOverlay = prefs[Keys.SHOW_DETECTION_OVERLAY] ?: true,
            autoReturnSeconds = prefs[Keys.AUTO_RETURN_SECONDS] ?: 3,
            highResolution = prefs[Keys.HIGH_RESOLUTION] ?: true,
            confidenceThreshold = prefs[Keys.CONFIDENCE_THRESHOLD] ?: 0.82f,
            qrFallbackEnabled = prefs[Keys.QR_FALLBACK_ENABLED] ?: true,
            biometricEncryptionEnabled = prefs[Keys.BIOMETRIC_ENCRYPTION] ?: true,
            requireParentalConsent = prefs[Keys.REQUIRE_PARENTAL_CONSENT] ?: true,
            tvWelcomeTitle = prefs[Keys.TV_WELCOME_TITLE] ?: "Bienvenue",
            tvWelcomeSubtitle = prefs[Keys.TV_WELCOME_SUBTITLE] ?: "à notre cantine scolaire",
            tvFooterMessage = prefs[Keys.TV_FOOTER_MESSAGE] ?: "Ensemble pour une école meilleure",
            tvShowClass = prefs[Keys.TV_SHOW_CLASS] ?: true,
            tvShowRemainingCount = prefs[Keys.TV_SHOW_REMAINING] ?: true,
            schoolYearLabel = prefs[Keys.SCHOOL_YEAR_LABEL] ?: "2026-2027",
            lateToleranceMinutes = prefs[Keys.LATE_TOLERANCE_MINUTES] ?: 5,
            smsMode = prefs[Keys.SMS_MODE] ?: "MANUAL",
            smsAutoDelayMinutes = prefs[Keys.SMS_AUTO_DELAY_MINUTES] ?: 20,
            smsGroupedHour = prefs[Keys.SMS_GROUPED_HOUR] ?: 16,
            smsGroupedMinute = prefs[Keys.SMS_GROUPED_MINUTE] ?: 30,
            smsGroupedPerSession = prefs[Keys.SMS_GROUPED_PER_SESSION] ?: false,
            smsConfirmBeforeSend = prefs[Keys.SMS_CONFIRM_BEFORE_SEND] ?: true,
            smsIncludeLateNotifications = prefs[Keys.SMS_INCLUDE_LATE] ?: false,
            activeAbsenceUserId = prefs[Keys.ACTIVE_ABSENCE_USER_ID] ?: 1
        )
        mirrorToFastPrefs(resolved)
        resolved
    }

    fun getFastAdminPinHash(): String =
        fastPrefs.getString("admin_pin_hash", "") ?: ""

    val adminPinHashFlow: Flow<String> = context.dataStore.data.map { prefs ->
        val hash = prefs[Keys.ADMIN_PIN_HASH] ?: ""
        fastPrefs.edit().putString("admin_pin_hash", hash).apply()
        hash
    }

    suspend fun saveAdminPinHash(hash: String) {
        fastPrefs.edit().putString("admin_pin_hash", hash).apply()
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_HASH] = hash
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        mirrorToFastPrefs(settings)
        context.dataStore.edit { prefs ->
            prefs[Keys.SCHOOL_NAME] = settings.schoolName
            prefs[Keys.DIRECTOR_NAME] = settings.directorName
            prefs[Keys.SCHOOL_SETUP_COMPLETED] = settings.schoolSetupCompleted
            prefs[Keys.AUTO_MODE] = settings.autoMode
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VOICE_ASSISTANT_ENABLED] = settings.voiceAssistantEnabled
            prefs[Keys.VOICE_ASSISTANT_LANGUAGE] = settings.voiceAssistantLanguage
            prefs[Keys.VOICE_SPEECH_RATE] = settings.voiceSpeechRate
            prefs[Keys.VOICE_READ_NAME_ORDER] = settings.voiceReadNameOrder
            prefs[Keys.VOICE_CUSTOM_GREETING] = settings.voiceCustomGreeting
            prefs[Keys.VOICE_CLOSING_ENABLED] = settings.voiceClosingEnabled
            prefs[Keys.VOICE_CUSTOM_CLOSING] = settings.voiceCustomClosing
            prefs[Keys.AMBIENT_VOICE_ENABLED] = settings.ambientVoiceEnabled
            prefs[Keys.AMBIENT_VOICE_LANGUAGE] = settings.ambientVoiceLanguage
            prefs[Keys.THEME_MODE] = settings.themeMode
            prefs[Keys.LANGUAGE] = settings.language
            prefs[Keys.USE_FRONT_CAMERA] = settings.useFrontCamera
            prefs[Keys.SHOW_DETECTION_OVERLAY] = settings.showDetectionOverlay
            prefs[Keys.AUTO_RETURN_SECONDS] = settings.autoReturnSeconds
            prefs[Keys.HIGH_RESOLUTION] = settings.highResolution
            prefs[Keys.CONFIDENCE_THRESHOLD] = settings.confidenceThreshold
            prefs[Keys.QR_FALLBACK_ENABLED] = settings.qrFallbackEnabled
            prefs[Keys.BIOMETRIC_ENCRYPTION] = settings.biometricEncryptionEnabled
            prefs[Keys.REQUIRE_PARENTAL_CONSENT] = settings.requireParentalConsent
            prefs[Keys.TV_WELCOME_TITLE] = settings.tvWelcomeTitle
            prefs[Keys.TV_WELCOME_SUBTITLE] = settings.tvWelcomeSubtitle
            prefs[Keys.TV_FOOTER_MESSAGE] = settings.tvFooterMessage
            prefs[Keys.TV_SHOW_CLASS] = settings.tvShowClass
            prefs[Keys.TV_SHOW_REMAINING] = settings.tvShowRemainingCount
            prefs[Keys.SCHOOL_YEAR_LABEL] = settings.schoolYearLabel
            prefs[Keys.LATE_TOLERANCE_MINUTES] = settings.lateToleranceMinutes
            prefs[Keys.SMS_MODE] = settings.smsMode
            prefs[Keys.SMS_AUTO_DELAY_MINUTES] = settings.smsAutoDelayMinutes
            prefs[Keys.SMS_GROUPED_HOUR] = settings.smsGroupedHour
            prefs[Keys.SMS_GROUPED_MINUTE] = settings.smsGroupedMinute
            prefs[Keys.SMS_GROUPED_PER_SESSION] = settings.smsGroupedPerSession
            prefs[Keys.SMS_CONFIRM_BEFORE_SEND] = settings.smsConfirmBeforeSend
            prefs[Keys.SMS_INCLUDE_LATE] = settings.smsIncludeLateNotifications
            prefs[Keys.ACTIVE_ABSENCE_USER_ID] = settings.activeAbsenceUserId
        }
    }

    private fun mirrorToFastPrefs(settings: AppSettings) {
        fastPrefs.edit()
            .putString("school_name", settings.schoolName)
            .putString("director_name", settings.directorName)
            .putBoolean("school_setup_completed", settings.schoolSetupCompleted)
            .putBoolean("auto_mode", settings.autoMode)
            .putBoolean("sound_enabled", settings.soundEnabled)
            .putBoolean("voice_assistant_enabled", settings.voiceAssistantEnabled)
            .putString("voice_assistant_language", settings.voiceAssistantLanguage)
            .putFloat("voice_speech_rate", settings.voiceSpeechRate)
            .putString("voice_read_name_order", settings.voiceReadNameOrder)
            .putString("voice_custom_greeting", settings.voiceCustomGreeting)
            .putBoolean("voice_closing_enabled", settings.voiceClosingEnabled)
            .putString("voice_custom_closing", settings.voiceCustomClosing)
            .putBoolean("ambient_voice_enabled", settings.ambientVoiceEnabled)
            .putString("ambient_voice_language", settings.ambientVoiceLanguage)
            .putString("theme_mode", settings.themeMode)
            .putString("language", settings.language)
            .putBoolean("use_front_camera", settings.useFrontCamera)
            .putBoolean("show_detection_overlay", settings.showDetectionOverlay)
            .putInt("auto_return_seconds", settings.autoReturnSeconds)
            .putBoolean("high_resolution", settings.highResolution)
            .putFloat("confidence_threshold", settings.confidenceThreshold)
            .putBoolean("qr_fallback_enabled", settings.qrFallbackEnabled)
            .putBoolean("biometric_encryption", settings.biometricEncryptionEnabled)
            .putBoolean("require_parental_consent", settings.requireParentalConsent)
            .putString("tv_welcome_title", settings.tvWelcomeTitle)
            .putString("tv_welcome_subtitle", settings.tvWelcomeSubtitle)
            .putString("tv_footer_message", settings.tvFooterMessage)
            .putBoolean("tv_show_class", settings.tvShowClass)
            .putBoolean("tv_show_remaining", settings.tvShowRemainingCount)
            .putString("school_year_label", settings.schoolYearLabel)
            .putInt("late_tolerance_minutes", settings.lateToleranceMinutes)
            .putString("sms_mode", settings.smsMode)
            .putInt("sms_auto_delay_minutes", settings.smsAutoDelayMinutes)
            .putInt("sms_grouped_hour", settings.smsGroupedHour)
            .putInt("sms_grouped_minute", settings.smsGroupedMinute)
            .putBoolean("sms_grouped_per_session", settings.smsGroupedPerSession)
            .putBoolean("sms_confirm_before_send", settings.smsConfirmBeforeSend)
            .putBoolean("sms_include_late", settings.smsIncludeLateNotifications)
            .putInt("active_absence_user_id", settings.activeAbsenceUserId)
            .apply()
    }

    companion object {
        private const val FAST_PREFS_NAME = "horizon_fast_settings"
    }
}
