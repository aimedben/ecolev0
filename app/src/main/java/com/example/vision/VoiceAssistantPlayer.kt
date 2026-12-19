package com.example.vision

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.local.AppSettings
import com.example.data.local.entity.StudentEntity
import com.example.face.AmbientMoodCue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

data class VoiceSpeechPreferences(
    val voiceLanguage: String = "FR",
    val readNameOrder: String = ORDER_FIRST_LAST,
    val customGreeting: String = "",
    val closingEnabled: Boolean = false,
    val customClosing: String = ""
) {
    companion object {
        const val ORDER_FIRST_ONLY = "FIRST_ONLY"
        const val ORDER_LAST_ONLY = "LAST_ONLY"
        const val ORDER_FIRST_LAST = "FIRST_LAST"
        const val ORDER_LAST_FIRST = "LAST_FIRST"
        const val ORDER_NONE = "NONE"

        fun fromSettings(settings: AppSettings): VoiceSpeechPreferences = VoiceSpeechPreferences(
            voiceLanguage = settings.voiceAssistantLanguage,
            readNameOrder = settings.voiceReadNameOrder,
            customGreeting = settings.voiceCustomGreeting,
            closingEnabled = settings.voiceClosingEnabled,
            customClosing = settings.voiceCustomClosing
        )
    }
}

data class VoiceAvailability(
    val isReady: Boolean = true,
    val hasFrenchVoice: Boolean = true,
    val hasArabicVoice: Boolean = true,
    val hasSystemArabicVoice: Boolean = false,
    val hasSystemFrenchVoice: Boolean = false,
    val activeEnginePackage: String? = null,
    val activeArabicLocaleTag: String = ArabicPronunciationLexicon.DEFAULT_ARABIC_HIGH_FIDELITY_LOCALE,
    val hasOfflineArabicVoice: Boolean = false,
    val hasOfflineFrenchVoice: Boolean = false
)

data class SpeechSegment(
    val text: String,
    val languageCode: String, // "fr" or "ar"
    val pitch: Float = VoiceAssistantPlayer.DEFAULT_FEMALE_PITCH_FR,
    val rateMultiplier: Float = 1.0f,
    val isSmilingClosing: Boolean = false
)

/**
 * 100% offline multilingual voice assistant powered exclusively by on-device Android [TextToSpeech].
 * - Zero Gemini API calls, zero cloud dependencies, zero network latency.
 * - Selects installed offline female French voices (prioritizing warm, lively voices) and local
 *   Arabic voices with exact harakat normalization via [ArabicPronunciationLexicon].
 * - Applies warm, smiling vocal prosody (pitch lift + expressive phrasing) for greetings and
 *   closing remarks such as "Bon appétit !".
 */
class VoiceAssistantPlayer(context: Context) {

    private enum class SpeechCategory {
        NONE,
        HIGH_PRIORITY,
        AMBIENT
    }

    private data class PendingSpeechRequest(
        val segments: List<SpeechSegment>,
        val speechRate: Float,
        val generation: Long,
        val createdAtMs: Long
    )

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val playbackExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "horizon-voice-playback").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
        }
    }
    private val playbackDispatcher = playbackExecutor.asCoroutineDispatcher()
    private val dispatchLock = Any()

    private val arabicLexicon = ArabicPronunciationLexicon()
    private val speechGeneration = AtomicLong(0L)
    private val lastHighPrioritySpeechMs = AtomicLong(0L)
    private val lastAmbientSpeechMs = AtomicLong(0L)
    private val ambientPhraseCursor = AtomicInteger(0)

    @Volatile
    private var activeSpeechCategory: SpeechCategory = SpeechCategory.NONE

    private var activeSpeechJob: Job? = null
    private var delayedStartRunnable: Runnable? = null
    private var segmentTimeoutRunnable: Runnable? = null
    private var activeFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var localTts: TextToSpeech? = null

    @Volatile
    private var activeSystemEnginePackage: String? = null

    @Volatile
    private var engineRebindAttempted: Boolean = false

    @Volatile
    private var offlineFrenchVoice: Voice? = null

    @Volatile
    private var offlineArabicVoice: Voice? = null

    @Volatile
    private var activeArabicLocaleTag: String = ArabicPronunciationLexicon.DEFAULT_ARABIC_HIGH_FIDELITY_LOCALE

    @Volatile
    private var systemTtsReady: Boolean = false

    @Volatile
    private var lastVoiceKey: String? = null

    @Volatile
    private var lastAppliedSpeechRate: Float = -1f

    @Volatile
    private var lastAppliedPitch: Float = -1f

    @Volatile
    private var pendingSpeech: PendingSpeechRequest? = null

    @Volatile
    private var isReleased: Boolean = false

    private val _availability = MutableStateFlow(VoiceAvailability())
    val availability: StateFlow<VoiceAvailability> = _availability.asStateFlow()

    init {
        initLocalOfflineTts()
    }

    /**
     * Injects a custom pronunciation / vowelization / IPA mapping rule at runtime into this TTS player.
     */
    fun registerArabicPronunciation(term: String, vocalized: String, ipa: String? = null) {
        arabicLexicon.registerPronunciationRule(term, vocalized, ipa)
    }

    private fun initLocalOfflineTts(preferredEnginePackage: String? = null) {
        runCatching {
            lateinit var createdEngine: TextToSpeech
            val listener = TextToSpeech.OnInitListener { status ->
                if (isReleased) {
                    runCatching { createdEngine.shutdown() }
                    return@OnInitListener
                }
                if (status != TextToSpeech.SUCCESS) {
                    if (preferredEnginePackage != null) {
                        runCatching { createdEngine.shutdown() }
                        initLocalOfflineTts(preferredEnginePackage = null)
                    }
                    return@OnInitListener
                }

                // Prefer Google / Samsung local TTS engine when installed
                if (preferredEnginePackage == null && !engineRebindAttempted) {
                    engineRebindAttempted = true
                    val installed = runCatching {
                        createdEngine.engines?.mapNotNull { it.name }.orEmpty()
                    }.getOrDefault(emptyList())
                    val currentDefault = runCatching { createdEngine.defaultEngine }.getOrNull()
                    val targetEngine = buildPreferredEngineOrder(installed, currentDefault).firstOrNull()
                    if (!targetEngine.isNullOrBlank() && !targetEngine.equals(currentDefault, ignoreCase = true)) {
                        runCatching { createdEngine.shutdown() }
                        systemTtsReady = false
                        initLocalOfflineTts(preferredEnginePackage = targetEngine)
                        return@OnInitListener
                    }
                    activeSystemEnginePackage = targetEngine ?: currentDefault
                } else {
                    activeSystemEnginePackage = preferredEnginePackage ?: runCatching { createdEngine.defaultEngine }.getOrNull()
                }

                localTts = createdEngine
                runCatching {
                    createdEngine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                }
                systemTtsReady = true
                lastVoiceKey = null
                lastAppliedSpeechRate = -1f
                lastAppliedPitch = -1f
                refreshVoices()

                val pending = pendingSpeech
                pendingSpeech = null
                if (pending != null &&
                    speechGeneration.get() == pending.generation &&
                    (System.currentTimeMillis() - pending.createdAtMs) <= 2_500L
                ) {
                    speakSegmentsLocally(
                        segments = pending.segments,
                        speechRate = pending.speechRate,
                        generation = pending.generation
                    )
                } else {
                    mainHandler.post {
                        if (!isReleased && speechGeneration.get() == 0L) {
                            applyOfflineVoice(createdEngine, isArabic = false)
                            runCatching {
                                createdEngine.playSilentUtterance(1L, TextToSpeech.QUEUE_ADD, "horizon_tts_warmup")
                            }
                        }
                    }
                }
            }
            createdEngine = if (preferredEnginePackage.isNullOrBlank()) {
                TextToSpeech(appContext, listener)
            } else {
                TextToSpeech(appContext, listener, preferredEnginePackage)
            }
            localTts = createdEngine
        }.onFailure { err ->
            Log.w(TAG, "Local Android TTS initialization skipped", err)
        }
    }

    fun refreshVoices() {
        if (isReleased) return
        val engine = localTts
        if (engine != null && systemTtsReady) {
            val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())

            // Strictly offline selection (networkAvailable = false) with lively female preference for French
            val frenchPair = selectBestOfflineVoicePair(
                voices = voices,
                langPrefix = "fr",
                preferredTags = FRENCH_PREFERRED_TAGS,
                preferFemale = true
            )
            offlineFrenchVoice = frenchPair.second ?: frenchPair.first

            val arabicPair = selectBestOfflineVoicePair(
                voices = voices,
                langPrefix = "ar",
                preferredTags = ARABIC_PREFERRED_TAGS,
                preferFemale = false
            )
            offlineArabicVoice = arabicPair.second ?: arabicPair.first

            val resolvedArabicLocale = resolveHighestArabicLocaleTag(engine, offlineArabicVoice)
            activeArabicLocaleTag = resolvedArabicLocale

            val hasOfflineFr = offlineFrenchVoice != null || isLocaleSupported(engine, FRENCH_FALLBACK_LOCALES)
            val hasOfflineAr = offlineArabicVoice != null || isLocaleSupported(engine, ARABIC_FALLBACK_LOCALES)

            _availability.update {
                it.copy(
                    isReady = true,
                    hasFrenchVoice = hasOfflineFr,
                    hasArabicVoice = hasOfflineAr,
                    hasSystemFrenchVoice = hasOfflineFr,
                    hasSystemArabicVoice = hasOfflineAr,
                    activeEnginePackage = activeSystemEnginePackage,
                    activeArabicLocaleTag = resolvedArabicLocale,
                    hasOfflineFrenchVoice = hasOfflineFr,
                    hasOfflineArabicVoice = hasOfflineAr
                )
            }
        }
    }

    fun speakStudentGreeting(
        studentFullName: String,
        enabled: Boolean,
        voiceLanguage: String,
        speechRate: Float = DEFAULT_SPEECH_RATE,
        delayMillis: Long = 0L
    ) {
        speakStudentGreeting(
            student = StudentEntity(fullName = studentFullName, className = "", badgeCode = ""),
            preferences = VoiceSpeechPreferences(voiceLanguage = voiceLanguage),
            enabled = enabled,
            speechRate = speechRate,
            delayMillis = delayMillis
        )
    }

    fun speakStudentGreeting(
        student: StudentEntity,
        preferences: VoiceSpeechPreferences,
        enabled: Boolean,
        speechRate: Float = DEFAULT_SPEECH_RATE,
        @Suppress("UNUSED_PARAMETER") preferImmediateOnCacheMiss: Boolean = true,
        delayMillis: Long = 0L
    ) {
        if (isReleased) return
        if (!enabled) {
            interruptAmbientIfActive()
            return
        }
        val avail = _availability.value
        val segments = planCustomSpeechSegments(
            firstName = student.resolvedFirstName,
            lastName = student.resolvedLastName,
            fullName = student.displayFullName,
            preferences = preferences,
            hasArabicVoice = avail.hasOfflineArabicVoice,
            hasFrenchVoice = avail.hasOfflineFrenchVoice
        )
        if (segments.isEmpty()) return

        val clampedRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)
        val gen: Long
        synchronized(dispatchLock) {
            gen = speechGeneration.incrementAndGet()
            lastHighPrioritySpeechMs.set(System.currentTimeMillis())
            activeSpeechCategory = SpeechCategory.HIGH_PRIORITY
            activeSpeechJob?.cancel()
            activeSpeechJob = scope.launch(playbackDispatcher) {
                cancelActivePlayback()
                if (delayMillis > 0L) {
                    delay(delayMillis)
                }
                if (isReleased || speechGeneration.get() != gen) return@launch
                speakSegmentsLocally(segments, clampedRate, gen)
            }
        }
    }

    /**
     * Immediately interrupts any ongoing speech and announces "Déjà pointé" (FR) or "مُسَجَّلٌ مُسْبَقًا" (AR)
     * strictly offline on the device.
     */
    fun speakAlreadyCheckedIn(
        enabled: Boolean,
        voiceLanguage: String,
        speechRate: Float = DEFAULT_SPEECH_RATE
    ) {
        if (isReleased) return
        if (!enabled) {
            interruptAmbientIfActive()
            return
        }
        val normalizedLang = if (voiceLanguage.equals("AR", ignoreCase = true)) "AR" else "FR"
        val phrase = buildAlreadyCheckedInPhrase(normalizedLang)
        val clampedRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)
        val langCode = if (normalizedLang == "AR") "ar" else "fr"
        val pitch = if (normalizedLang == "AR") WARM_GREETING_PITCH_AR else DEFAULT_FEMALE_PITCH_FR
        val segment = SpeechSegment(text = phrase, languageCode = langCode, pitch = pitch, rateMultiplier = 1.0f)

        synchronized(dispatchLock) {
            val gen = speechGeneration.incrementAndGet()
            lastHighPrioritySpeechMs.set(System.currentTimeMillis())
            activeSpeechCategory = SpeechCategory.HIGH_PRIORITY
            activeSpeechJob?.cancel()
            activeSpeechJob = scope.launch(playbackDispatcher) {
                cancelActivePlayback()
                if (isReleased || speechGeneration.get() != gen) return@launch
                speakSegmentsLocally(listOf(segment), clampedRate, gen)
            }
        }
    }

    /**
     * Plays a warm, lively offline ambient voice prompt when laughing or restlessness is detected.
     * Never interrupts a high-priority check-in announcement and enforces a strict 6–8s cooldown.
     */
    fun speakAmbientCue(
        cue: AmbientMoodCue,
        enabled: Boolean,
        voiceLanguage: String,
        speechRate: Float = DEFAULT_SPEECH_RATE,
        cooldownMs: Long = AMBIENT_COOLDOWN_MS
    ): Boolean {
        if (!enabled || isReleased) return false
        val normalizedLang = if (voiceLanguage.equals("AR", ignoreCase = true)) "AR" else "FR"
        val clampedRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)

        synchronized(dispatchLock) {
            val now = System.currentTimeMillis()
            if ((now - lastHighPrioritySpeechMs.get()) < HIGH_PRIORITY_GRACE_MS) {
                return false
            }
            val highPriorityBusy = activeSpeechCategory == SpeechCategory.HIGH_PRIORITY && (
                activeSpeechJob?.isActive == true || isAnyPlaybackActive()
                )
            if (highPriorityBusy) {
                return false
            }
            val prevAmbient = lastAmbientSpeechMs.get()
            if (prevAmbient > 0L && (now - prevAmbient) < cooldownMs) {
                return false
            }

            lastAmbientSpeechMs.set(now)
            activeSpeechCategory = SpeechCategory.AMBIENT
            val gen = speechGeneration.incrementAndGet()
            val phrase = selectAmbientPhrase(
                cue = cue,
                voiceLanguage = normalizedLang,
                index = ambientPhraseCursor.getAndIncrement()
            )
            val langCode = if (normalizedLang == "AR") "ar" else "fr"
            val pitch = if (normalizedLang == "AR") AMBIENT_SMILE_PITCH_AR else AMBIENT_SMILE_PITCH_FR
            val segment = SpeechSegment(text = phrase, languageCode = langCode, pitch = pitch, rateMultiplier = 1.03f)

            activeSpeechJob?.cancel()
            activeSpeechJob = scope.launch(playbackDispatcher) {
                cancelActivePlayback()
                if (isReleased || speechGeneration.get() != gen) return@launch
                speakSegmentsLocally(listOf(segment), clampedRate, gen)
            }
            return true
        }
    }

    /**
     * Keeps the voice assistant completely silent on check-in failure / unknown / error,
     * stopping any active ambient chatter without producing any utterance.
     */
    fun silenceOnCheckInFailure() {
        if (isReleased) return
        synchronized(dispatchLock) {
            lastHighPrioritySpeechMs.set(System.currentTimeMillis())
            if (activeSpeechCategory == SpeechCategory.AMBIENT) {
                speechGeneration.incrementAndGet()
                activeSpeechCategory = SpeechCategory.NONE
                activeSpeechJob?.cancel()
                activeSpeechJob = scope.launch(playbackDispatcher) {
                    cancelActivePlayback()
                }
            }
        }
    }

    private fun interruptAmbientIfActive() {
        if (isReleased) return
        synchronized(dispatchLock) {
            lastHighPrioritySpeechMs.set(System.currentTimeMillis())
            if (activeSpeechCategory == SpeechCategory.AMBIENT) {
                speechGeneration.incrementAndGet()
                activeSpeechCategory = SpeechCategory.NONE
                activeSpeechJob?.cancel()
                activeSpeechJob = scope.launch(playbackDispatcher) {
                    cancelActivePlayback()
                }
            }
        }
    }

    private fun isAnyPlaybackActive(): Boolean {
        return runCatching { localTts?.isSpeaking == true }.getOrDefault(false)
    }

    private fun speakSegmentsLocally(
        segments: List<SpeechSegment>,
        speechRate: Float,
        generation: Long
    ) {
        if (segments.isEmpty()) return
        val engine = localTts ?: return
        if (!systemTtsReady) {
            pendingSpeech = PendingSpeechRequest(
                segments = segments,
                speechRate = speechRate,
                generation = generation,
                createdAtMs = System.currentTimeMillis()
            )
            return
        }
        val dispatch: () -> Unit = {
            if (!isReleased && speechGeneration.get() == generation) {
                requestTransientAudioFocus()
                speakOfflineSegment(engine, segments, 0, speechRate, generation)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dispatch()
        } else {
            mainHandler.post(dispatch)
        }
    }

    private fun applyOfflineVoice(engine: TextToSpeech, isArabic: Boolean) {
        val voice = if (isArabic) offlineArabicVoice else offlineFrenchVoice
        val targetKey = if (voice != null) "v:${voice.name}" else if (isArabic) "l:ar" else "l:fr"
        if (lastVoiceKey == targetKey) return

        var applied = false
        if (voice != null) {
            applied = runCatching { engine.setVoice(voice) == TextToSpeech.SUCCESS }.getOrDefault(false)
        }
        if (!applied) {
            val locales = if (isArabic) ARABIC_FALLBACK_LOCALES else FRENCH_FALLBACK_LOCALES
            locales.firstOrNull { locale ->
                val res = runCatching { engine.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
        lastVoiceKey = targetKey
    }

    private fun speakOfflineSegment(
        engine: TextToSpeech,
        segments: List<SpeechSegment>,
        index: Int,
        baseSpeechRate: Float,
        generation: Long
    ) {
        if (isReleased || speechGeneration.get() != generation || index >= segments.size) {
            if (speechGeneration.get() == generation) {
                activeSpeechCategory = SpeechCategory.NONE
            }
            abandonAudioFocus()
            return
        }
        val segment = segments[index]
        val isArabic = segment.languageCode.equals("ar", ignoreCase = true)
        applyOfflineVoice(engine, isArabic)

        // Purely offline plain vocalized text (zero SSML network dependency, zero XML tag risk)
        val payloadText = prepareSystemTtsPayload(
            rawText = segment.text,
            isArabic = isArabic,
            enginePackage = activeSystemEnginePackage,
            allowSsml = false,
            localeTag = activeArabicLocaleTag,
            lexicon = arabicLexicon
        )
        if (payloadText.isEmpty()) {
            if (speechGeneration.get() == generation) {
                activeSpeechCategory = SpeechCategory.NONE
            }
            abandonAudioFocus()
            return
        }

        val utteranceId = "horizon_off_${generation}_$index"
        var settled = false

        val advance = {
            mainHandler.post {
                if (!settled && !isReleased && speechGeneration.get() == generation) {
                    settled = true
                    clearSegmentTimeout()
                    if (index + 1 < segments.size) {
                        val nextSeg = segments[index + 1]
                        val pauseMs = if (nextSeg.isSmilingClosing) 30L else 10L
                        val nextRun = Runnable {
                            speakOfflineSegment(engine, segments, index + 1, baseSpeechRate, generation)
                        }
                        delayedStartRunnable = nextRun
                        mainHandler.postDelayed(nextRun, pauseMs)
                    } else {
                        if (speechGeneration.get() == generation) {
                            activeSpeechCategory = SpeechCategory.NONE
                        }
                        abandonAudioFocus()
                    }
                }
            }
        }

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) {
                if (id == utteranceId) advance()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId) advance()
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId) advance()
            }
        })

        clearSegmentTimeout()
        val timeoutRun = Runnable { advance() }
        segmentTimeoutRunnable = timeoutRun
        mainHandler.postDelayed(timeoutRun, 5_500L)

        runCatching {
            val effectiveRate = (baseSpeechRate * segment.rateMultiplier).coerceIn(0.65f, 1.30f)
            if (abs(effectiveRate - lastAppliedSpeechRate) > 0.005f) {
                engine.setSpeechRate(effectiveRate)
                lastAppliedSpeechRate = effectiveRate
            }
            val targetPitch = segment.pitch.coerceIn(0.85f, 1.25f)
            if (abs(targetPitch - lastAppliedPitch) > 0.005f) {
                engine.setPitch(targetPitch)
                lastAppliedPitch = targetPitch
            }
            val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }
            if (engine.speak(payloadText, TextToSpeech.QUEUE_FLUSH, params, utteranceId) == TextToSpeech.ERROR) {
                advance()
            }
        }.onFailure {
            advance()
        }
    }

    private fun cancelActivePlayback() {
        pendingSpeech = null
        activeSpeechJob?.cancel()
        activeSpeechJob = null
        val stopOnMain: () -> Unit = {
            delayedStartRunnable?.let { mainHandler.removeCallbacks(it) }
            delayedStartRunnable = null
            clearSegmentTimeout()
            runCatching { localTts?.stop() }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stopOnMain()
        } else {
            mainHandler.post(stopOnMain)
        }
    }

    private fun clearSegmentTimeout() {
        segmentTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        segmentTimeoutRunnable = null
    }

    private fun isLocaleSupported(engine: TextToSpeech, candidates: List<Locale>): Boolean {
        return candidates.any { locale ->
            val res = runCatching { engine.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun resolveHighestArabicLocaleTag(engine: TextToSpeech, selectedVoice: Voice?): String {
        val voiceTag = selectedVoice?.locale?.toLanguageTag()
        if (!voiceTag.isNullOrBlank()) return voiceTag
        ARABIC_FALLBACK_LOCALES.forEach { locale ->
            val res = runCatching { engine.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return locale.toLanguageTag()
            }
        }
        return ArabicPronunciationLexicon.DEFAULT_ARABIC_HIGH_FIDELITY_LOCALE
    }

    private fun selectBestOfflineVoicePair(
        voices: List<Voice>,
        langPrefix: String,
        preferredTags: List<String>,
        preferFemale: Boolean = false
    ): Pair<Voice?, Voice?> {
        val descriptors = voices
            .filter { !it.isNetworkConnectionRequired }
            .mapNotNull { voice ->
                val tag = voice.locale?.toLanguageTag()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                VoiceCandidateDescriptor(
                    id = voice.name,
                    localeTag = tag,
                    quality = voice.quality,
                    latency = voice.latency,
                    isNetworkRequired = false,
                    isInstalled = !voice.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED),
                    features = voice.features?.toSet().orEmpty()
                )
            }
        val (primaryDesc, offlineDesc) = ArabicPronunciationLexicon.selectPrimaryAndOfflineVoices(
            candidates = descriptors,
            langPrefix = langPrefix,
            preferredTags = preferredTags,
            networkAvailable = false,
            preferFemale = preferFemale
        )
        val byName = voices.associateBy { it.name }
        return byName[primaryDesc?.id] to byName[offlineDesc?.id]
    }

    private fun requestTransientAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener {}
                    .build()
                activeFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                activeFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    fun release() {
        isReleased = true
        speechGeneration.incrementAndGet()
        cancelActivePlayback()
        abandonAudioFocus()
        scope.cancel()
        runCatching { playbackDispatcher.close() }
        runCatching { playbackExecutor.shutdownNow() }
        val tts = localTts
        localTts = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        systemTtsReady = false
    }

    companion object {
        private const val TAG = "VoiceAssistantPlayer"
        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        const val SAMSUNG_TTS_PACKAGE = "com.samsung.SMT"
        const val DEFAULT_SPEECH_RATE = 0.90f
        const val MIN_SPEECH_RATE = 0.70f
        const val MAX_SPEECH_RATE = 1.15f
        const val CHIME_CLEARANCE_DELAY_MS = 340L
        const val AMBIENT_COOLDOWN_MS = 7_000L
        private const val HIGH_PRIORITY_GRACE_MS = 2_400L

        const val DEFAULT_FEMALE_PITCH_FR = 1.07f
        const val SMILING_CLOSING_PITCH_FR = 1.13f
        const val AMBIENT_SMILE_PITCH_FR = 1.11f
        const val WARM_GREETING_PITCH_AR = 1.04f
        const val SMILING_CLOSING_PITCH_AR = 1.09f
        const val AMBIENT_SMILE_PITCH_AR = 1.06f

        private val AMBIENT_LAUGHING_FR = listOf(
            "Arrête de rigoler, le scanner essaie de te reconnaître !",
            "Beau sourire ! Garde ton sérieux deux secondes pour le scan !",
            "On ne rigole plus un instant, la caméra valide ton passage !"
        )
        private val AMBIENT_RESTLESS_FR = listOf(
            "Doucement, ne bouge pas, le scanner a presque fini !",
            "Reste calme et regarde bien la caméra sans bouger !",
            "Un petit instant immobile, et c'est validé !"
        )
        private val AMBIENT_LAUGHING_AR = listOf(
            "لَا تَضْحَكْ، تَوَقَّفْ عَنِ الضَّحِكِ!",
            "ابْتِسَامَةٌ جَمِيلَةٌ، لَكِنِ اثْبُتْ لَحْظَةً لِيَتَعَرَّفَ عَلَيْكَ الْمَاسِحُ!",
            "تَوَقَّفْ عَنِ الضَّحِكِ قَلِيلًا حَتَّى يَنْجَحَ الْمَسْحُ!"
        )
        private val AMBIENT_RESTLESS_AR = listOf(
            "لَا تَقْلَقْ، اثْبُتْ قَلِيلًا أَمَامَ الْكَامِيرَا!",
            "تَوَقَّفْ عَنِ الْحَرَكَةِ لَحْظَةً وَاحِدَةً وَسَيَتِمُّ تَسْجِيلُكَ فَوْرًا!",
            "اهْدَأْ وَانْظُرْ مُبَاشَرَةً إِلَى الْكَامِيرَا!"
        )

        private val FRENCH_PREFERRED_TAGS = listOf("fr-fr", "fr-ca", "fr-be", "fr-ch", "fr")
        private val ARABIC_PREFERRED_TAGS = ArabicPronunciationLexicon.HIGH_FIDELITY_ARABIC_TAGS
        private val FRENCH_FALLBACK_LOCALES = listOf(Locale.FRANCE, Locale.FRENCH)
        private val ARABIC_FALLBACK_LOCALES = listOf(
            Locale.forLanguageTag("ar-XA"),
            Locale.forLanguageTag("ar-SA"),
            Locale.forLanguageTag("ar-AE"),
            Locale.forLanguageTag("ar-EG"),
            Locale.forLanguageTag("ar-DZ"),
            Locale.forLanguageTag("ar-MA"),
            Locale.forLanguageTag("ar")
        )

        fun supportsSsmlEngine(
            enginePackage: String?,
            voiceSupportsSsml: Boolean = true
        ): Boolean {
            if (enginePackage.isNullOrBlank() || !voiceSupportsSsml) return false
            return enginePackage.equals(GOOGLE_TTS_PACKAGE, ignoreCase = true)
        }

        fun prepareSystemTtsPayload(
            rawText: String,
            isArabic: Boolean,
            enginePackage: String?,
            allowSsml: Boolean,
            localeTag: String = ArabicPronunciationLexicon.DEFAULT_ARABIC_HIGH_FIDELITY_LOCALE,
            lexicon: ArabicPronunciationLexicon = ArabicPronunciationLexicon()
        ): String {
            if (!isArabic) {
                return ArabicPronunciationLexicon.stripXmlAndControlChars(rawText)
            }
            val cleanPlain = lexicon.preparePlainArabicForTts(rawText)
            if (cleanPlain.isEmpty()) return ""
            return if (allowSsml && supportsSsmlEngine(enginePackage)) {
                lexicon.buildArabicSsml(cleanPlain, localeTag).ifBlank { cleanPlain }
            } else {
                cleanPlain
            }
        }

        fun buildAlreadyCheckedInPhrase(voiceLanguage: String): String {
            return if (voiceLanguage.equals("AR", ignoreCase = true)) {
                "مُسَجَّلٌ مُسْبَقًا"
            } else {
                "Déjà pointé"
            }
        }

        fun ambientLaughingPhrases(voiceLanguage: String): List<String> =
            if (voiceLanguage.equals("AR", ignoreCase = true)) AMBIENT_LAUGHING_AR else AMBIENT_LAUGHING_FR

        fun ambientRestlessPhrases(voiceLanguage: String): List<String> =
            if (voiceLanguage.equals("AR", ignoreCase = true)) AMBIENT_RESTLESS_AR else AMBIENT_RESTLESS_FR

        fun selectAmbientPhrase(
            cue: AmbientMoodCue,
            voiceLanguage: String,
            index: Int = 0
        ): String {
            val pool = when (cue) {
                AmbientMoodCue.LAUGHING -> ambientLaughingPhrases(voiceLanguage)
                AmbientMoodCue.RESTLESS -> ambientRestlessPhrases(voiceLanguage)
            }
            val safeIdx = ((index % pool.size) + pool.size) % pool.size
            return pool[safeIdx]
        }

        fun buildPreferredEngineOrder(installedEngines: List<String>, defaultEngine: String?): List<String> {
            return buildList {
                if (GOOGLE_TTS_PACKAGE in installedEngines) add(GOOGLE_TTS_PACKAGE)
                if (SAMSUNG_TTS_PACKAGE in installedEngines) add(SAMSUNG_TTS_PACKAGE)
                if (!defaultEngine.isNullOrBlank() && defaultEngine !in this) add(defaultEngine)
                installedEngines.forEach { pkg ->
                    if (pkg.isNotBlank() && pkg !in this) add(pkg)
                }
            }
        }

        fun buildGreetingPhrase(studentFullName: String, voiceLanguage: String): String {
            val cleanName = studentFullName.trim()
            return if (voiceLanguage.equals("AR", ignoreCase = true)) {
                "مرحباً $cleanName"
            } else {
                "Marhaban $cleanName"
            }
        }

        fun normalizeNameForSpeech(rawName: String): String {
            val collapsed = rawName
                .replace('_', ' ')
                .replace('/', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()
            if (collapsed.isEmpty()) return ""

            return collapsed.split(" ").joinToString(" ") { token ->
                val letters = token.filter { it.isLetter() }
                if (letters.length >= 2 && letters.all { it.isUpperCase() }) {
                    token.split("-").joinToString("-") { part ->
                        part.lowercase(Locale.FRANCE).replaceFirstChar { ch ->
                            if (ch.isLowerCase()) ch.titlecase(Locale.FRANCE) else ch.toString()
                        }
                    }
                } else {
                    token
                }
            }
        }

        fun containsArabicScript(text: String): Boolean {
            return text.any { ch ->
                val code = ch.code
                code in 0x0600..0x06FF ||
                    code in 0x0750..0x077F ||
                    code in 0x08A0..0x08FF ||
                    code in 0xFB50..0xFDFF ||
                    code in 0xFE70..0xFEFF
            }
        }

        fun transliterateLatinToArabic(input: String): String {
            val normalized = input
                .lowercase(Locale.FRANCE)
                .replace('é', 'e')
                .replace('è', 'e')
                .replace('ê', 'e')
                .replace('ë', 'e')
                .replace('à', 'a')
                .replace('â', 'a')
                .replace('î', 'i')
                .replace('ï', 'i')
                .replace('ô', 'o')
                .replace('û', 'u')
                .replace('ù', 'u')
                .replace('ç', 's')
                .replace('-', ' ')

            val sb = StringBuilder(normalized.length * 2)
            var i = 0
            while (i < normalized.length) {
                val two = if (i + 1 < normalized.length) normalized.substring(i, i + 2) else ""
                when (two) {
                    "ch", "sh" -> { sb.append('ش'); i += 2; continue }
                    "ou" -> { sb.append('و'); i += 2; continue }
                    "kh" -> { sb.append('خ'); i += 2; continue }
                    "gh" -> { sb.append('غ'); i += 2; continue }
                    "th" -> { sb.append('ث'); i += 2; continue }
                    "ph" -> { sb.append('ف'); i += 2; continue }
                    "dj" -> { sb.append('ج'); i += 2; continue }
                    "ai", "ei", "ey" -> { sb.append("اي"); i += 2; continue }
                }
                val ch = normalized[i]
                val next = normalized.getOrNull(i + 1)
                when (ch) {
                    'a' -> sb.append('ا')
                    'b' -> sb.append('ب')
                    'c' -> sb.append(if (next == 'e' || next == 'i' || next == 'y') 'س' else 'ك')
                    'd' -> sb.append('د')
                    'e' -> if (next != null && next != ' ') sb.append('ي')
                    'f' -> sb.append('ف')
                    'g' -> sb.append(if (next == 'e' || next == 'i') 'ج' else 'غ')
                    'h' -> sb.append('ه')
                    'i', 'y' -> sb.append('ي')
                    'j' -> sb.append('ج')
                    'k' -> sb.append('ك')
                    'l' -> sb.append('ل')
                    'm' -> sb.append('م')
                    'n' -> sb.append('ن')
                    'o', 'u', 'w' -> sb.append('و')
                    'p' -> sb.append('ب')
                    'q' -> sb.append('ك')
                    'r' -> sb.append('ر')
                    's' -> sb.append('س')
                    't' -> sb.append('ت')
                    'v' -> sb.append('ف')
                    'x' -> sb.append("كس")
                    'z' -> sb.append('ز')
                    ' ' -> sb.append(' ')
                    else -> if (ch.isDigit()) sb.append(ch)
                }
                i++
            }
            return sb.toString().replace(Regex("\\s+"), " ").trim()
        }

        fun selectSpokenStudentName(
            firstName: String,
            lastName: String,
            fullName: String,
            readNameOrder: String
        ): String {
            if (readNameOrder.equals(VoiceSpeechPreferences.ORDER_NONE, ignoreCase = true)) {
                return ""
            }
            val fallbackSplit = StudentEntity.splitFullName(fullName)
            val first = normalizeNameForSpeech(firstName.trim().ifEmpty { fallbackSplit.first })
            val last = normalizeNameForSpeech(lastName.trim().ifEmpty { fallbackSplit.second })
            val full = normalizeNameForSpeech(fullName)
            return when (readNameOrder.uppercase(Locale.ROOT)) {
                VoiceSpeechPreferences.ORDER_FIRST_ONLY ->
                    first.ifEmpty { last }.ifEmpty { full }
                VoiceSpeechPreferences.ORDER_LAST_ONLY ->
                    last.ifEmpty { first }.ifEmpty { full }
                VoiceSpeechPreferences.ORDER_LAST_FIRST ->
                    listOf(last, first).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { full }
                else ->
                    listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { full }
            }
        }

        fun resolveGreetingText(customGreeting: String, voiceLanguage: String): String {
            val trimmed = customGreeting.trim()
            if (trimmed.isNotEmpty()) return trimmed
            return if (voiceLanguage.equals("AR", ignoreCase = true)) "مرحباً" else "Marhabane"
        }

        fun resolveClosingText(
            closingEnabled: Boolean,
            customClosing: String,
            voiceLanguage: String
        ): String {
            if (!closingEnabled) return ""
            val trimmed = customClosing.trim()
            if (trimmed.isNotEmpty()) return trimmed
            return if (voiceLanguage.equals("AR", ignoreCase = true)) "بالصحة و الهنا" else "Bon appétit"
        }

        /**
         * Ensures a cheerful closing phrase (such as "Bon appétit" or "بالصحة و الهنا")
         * carries warm exclamation punctuation so offline TTS lifts its pitch contour warmly.
         */
        fun formatSmilingExpression(text: String, isArabic: Boolean): String {
            val clean = text.trim()
            if (clean.isEmpty()) return ""
            val last = clean.last()
            if (last == '!' || last == '؟' || last == '?') return clean
            val withoutDot = clean.trimEnd('.', '،', ',')
            if (withoutDot.isEmpty()) return clean
            return if (isArabic) "$withoutDot!" else "$withoutDot !"
        }

        fun buildCustomGreetingTranscript(
            student: StudentEntity,
            preferences: VoiceSpeechPreferences
        ): String = buildCustomGreetingTranscript(
            firstName = student.resolvedFirstName,
            lastName = student.resolvedLastName,
            fullName = student.displayFullName,
            preferences = preferences
        )

        fun buildCustomGreetingTranscript(
            firstName: String,
            lastName: String,
            fullName: String,
            preferences: VoiceSpeechPreferences
        ): String {
            val isNoneOrder = preferences.readNameOrder.equals(VoiceSpeechPreferences.ORDER_NONE, ignoreCase = true)
            val spokenName = selectSpokenStudentName(
                firstName = firstName,
                lastName = lastName,
                fullName = fullName,
                readNameOrder = preferences.readNameOrder
            )
            if (!isNoneOrder && spokenName.isEmpty()) return ""
            val greeting = resolveGreetingText(preferences.customGreeting, preferences.voiceLanguage)
            val closing = resolveClosingText(
                closingEnabled = preferences.closingEnabled,
                customClosing = preferences.customClosing,
                voiceLanguage = preferences.voiceLanguage
            )
            val separator = if (preferences.voiceLanguage.equals("AR", ignoreCase = true)) "، " else ", "
            return listOf(greeting, spokenName, closing)
                .filter { it.isNotBlank() }
                .joinToString(separator)
        }

        private fun resolveLanguageForPart(
            part: String,
            preferArabic: Boolean,
            hasArabicVoice: Boolean,
            hasFrenchVoice: Boolean
        ): Pair<String, String> {
            val isArabicText = containsArabicScript(part)
            return when {
                isArabicText && hasArabicVoice -> part to "ar"
                !isArabicText && hasFrenchVoice -> part to "fr"
                !isArabicText && hasArabicVoice ->
                    (transliterateLatinToArabic(part).ifBlank { part }) to "ar"
                isArabicText -> {
                    val fallbackText = if (part == "مرحباً") "Marhabane" else part
                    if (preferArabic && hasArabicVoice) part to "ar"
                    else fallbackText to "fr"
                }
                else -> part to "fr"
            }
        }

        fun planCustomSpeechSegments(
            firstName: String,
            lastName: String,
            fullName: String,
            preferences: VoiceSpeechPreferences,
            hasArabicVoice: Boolean,
            hasFrenchVoice: Boolean
        ): List<SpeechSegment> {
            val isNoneOrder = preferences.readNameOrder.equals(VoiceSpeechPreferences.ORDER_NONE, ignoreCase = true)
            val spokenName = selectSpokenStudentName(
                firstName = firstName,
                lastName = lastName,
                fullName = fullName,
                readNameOrder = preferences.readNameOrder
            )
            if (!isNoneOrder && spokenName.isEmpty()) return emptyList()

            val preferArabic = preferences.voiceLanguage.equals("AR", ignoreCase = true)
            val greetingPart = resolveGreetingText(preferences.customGreeting, preferences.voiceLanguage)
            val closingPart = resolveClosingText(
                preferences.closingEnabled,
                preferences.customClosing,
                preferences.voiceLanguage
            )

            val leadParts = listOf(greetingPart, spokenName).filter { it.isNotBlank() }
            val rawLeadSegments = leadParts.map { part ->
                val (resolvedText, lang) = resolveLanguageForPart(part, preferArabic, hasArabicVoice, hasFrenchVoice)
                val pitch = if (lang == "ar") WARM_GREETING_PITCH_AR else DEFAULT_FEMALE_PITCH_FR
                SpeechSegment(
                    text = resolvedText,
                    languageCode = lang,
                    pitch = pitch,
                    rateMultiplier = 1.02f,
                    isSmilingClosing = false
                )
            }

            val merged = ArrayList<SpeechSegment>(rawLeadSegments.size + 1)
            for (seg in rawLeadSegments) {
                val last = merged.lastOrNull()
                if (last != null && last.languageCode == seg.languageCode) {
                    val sep = if (seg.languageCode == "ar") "، " else ", "
                    merged[merged.lastIndex] = last.copy(text = "${last.text}$sep${seg.text}")
                } else {
                    merged.add(seg)
                }
            }

            if (closingPart.isNotBlank()) {
                val (closingText, closingLang) = resolveLanguageForPart(
                    closingPart,
                    preferArabic,
                    hasArabicVoice,
                    hasFrenchVoice
                )
                val isArabicClosing = closingLang == "ar"
                merged.add(
                    SpeechSegment(
                        text = formatSmilingExpression(closingText, isArabic = isArabicClosing),
                        languageCode = closingLang,
                        pitch = if (isArabicClosing) SMILING_CLOSING_PITCH_AR else SMILING_CLOSING_PITCH_FR,
                        rateMultiplier = 0.96f,
                        isSmilingClosing = true
                    )
                )
            }
            return merged
        }

        fun planSpeechSegments(
            studentFullName: String,
            preferredLanguage: String,
            hasArabicVoice: Boolean,
            hasFrenchVoice: Boolean
        ): List<SpeechSegment> {
            val cleanName = normalizeNameForSpeech(studentFullName)
            if (cleanName.isEmpty()) return emptyList()

            val preferArabicGreeting = preferredLanguage.equals("AR", ignoreCase = true)
            val greetingLang = if (preferArabicGreeting && hasArabicVoice) "ar" else "fr"
            val nameIsArabic = containsArabicScript(cleanName)

            val resolvedName: String
            val nameLang: String
            when {
                nameIsArabic && hasArabicVoice -> {
                    resolvedName = cleanName
                    nameLang = "ar"
                }
                !nameIsArabic && hasFrenchVoice -> {
                    resolvedName = cleanName
                    nameLang = "fr"
                }
                !nameIsArabic && hasArabicVoice -> {
                    resolvedName = transliterateLatinToArabic(cleanName).ifBlank { cleanName }
                    nameLang = "ar"
                }
                nameIsArabic -> {
                    resolvedName = cleanName
                    nameLang = "ar"
                }
                else -> {
                    resolvedName = cleanName
                    nameLang = "fr"
                }
            }

            return if (greetingLang == nameLang) {
                val combined = if (greetingLang == "ar") {
                    "مرحباً، $resolvedName"
                } else {
                    "Marhabane, $resolvedName"
                }
                listOf(
                    SpeechSegment(
                        text = combined,
                        languageCode = greetingLang,
                        pitch = if (greetingLang == "ar") WARM_GREETING_PITCH_AR else DEFAULT_FEMALE_PITCH_FR,
                        rateMultiplier = 1.02f
                    )
                )
            } else {
                val greetingOnly = if (greetingLang == "ar") "مرحباً" else "Marhabane,"
                listOf(
                    SpeechSegment(
                        text = greetingOnly,
                        languageCode = greetingLang,
                        pitch = if (greetingLang == "ar") WARM_GREETING_PITCH_AR else DEFAULT_FEMALE_PITCH_FR,
                        rateMultiplier = 1.02f
                    ),
                    SpeechSegment(
                        text = resolvedName,
                        languageCode = nameLang,
                        pitch = if (nameLang == "ar") WARM_GREETING_PITCH_AR else DEFAULT_FEMALE_PITCH_FR,
                        rateMultiplier = 1.0f
                    )
                )
            }
        }

        fun openArabicVoiceInstall(context: Context) {
            val googleInstall = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                .setPackage(GOOGLE_TTS_PACKAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val genericInstall = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val opened = runCatching { context.startActivity(googleInstall) }.isSuccess ||
                runCatching { context.startActivity(genericInstall) }.isSuccess
            if (!opened) {
                openTtsSettings(context)
            }
        }

        fun openTtsSettings(context: Context) {
            val ttsSettings = Intent("com.android.settings.TTS_SETTINGS")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val installData = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val fallback = Intent(Settings.ACTION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val opened = runCatching { context.startActivity(ttsSettings) }.isSuccess ||
                runCatching { context.startActivity(installData) }.isSuccess
            if (!opened) {
                runCatching { context.startActivity(fallback) }
            }
        }
    }
}
