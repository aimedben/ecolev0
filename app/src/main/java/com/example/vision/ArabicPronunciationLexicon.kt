package com.example.vision

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Custom Arabic pronunciation lexicon, harakat vowelizer, text sanitizer, and safe SSML builder.
 * Ensures exact vowelization (fatha/kasra/damma/shadda/sukun) for key phrases
 * (such as "مسجل مسبقا" -> "مُسَجَّلٌ مُسْبَقًا") and guarantees no raw XML/SSML tags
 * or isolated spaced/hyphenated letters ever reach TextToSpeech.speak().
 */
data class ArabicLexiconEntry(
    val key: String,
    val vocalized: String,
    val ipa: String? = null
)

data class VoiceCandidateDescriptor(
    val id: String,
    val localeTag: String,
    val quality: Int,
    val latency: Int,
    val isNetworkRequired: Boolean,
    val isInstalled: Boolean,
    val features: Set<String> = emptySet()
)

class ArabicPronunciationLexicon {

    private val customPhrases = ConcurrentHashMap<String, ArabicLexiconEntry>()
    private val customWords = ConcurrentHashMap<String, ArabicLexiconEntry>()

    init {
        DEFAULT_PHRASE_ENTRIES.forEach { entry ->
            customPhrases[normalizeLookupKey(entry.key)] = entry
        }
        DEFAULT_WORD_ENTRIES.forEach { entry ->
            customWords[normalizeLookupKey(entry.key)] = entry
        }
    }

    /**
     * Registers or overrides a term/phrase at runtime in the active TTS instance lexicon.
     */
    fun registerPronunciationRule(
        term: String,
        vocalized: String,
        ipa: String? = null
    ) {
        val key = normalizeLookupKey(term)
        val cleanVocalized = normalizeArabicTextForTts(stripXmlAndControlChars(vocalized))
        if (key.isEmpty() || cleanVocalized.isBlank()) return
        val entry = ArabicLexiconEntry(
            key = key,
            vocalized = cleanVocalized,
            ipa = ipa?.trim()?.takeIf { it.isNotEmpty() }
        )
        if (key.contains(' ')) {
            customPhrases[key] = entry
        } else {
            customWords[key] = entry
        }
    }

    fun getRegisteredPhraseCount(): Int = customPhrases.size + customWords.size

    fun lookupPhrase(text: String): ArabicLexiconEntry? {
        val key = normalizeLookupKey(text)
        if (key.isEmpty()) return null
        return customPhrases[key]
    }

    /**
     * Guarantees a clean, tag-free, fully vocalized plain Arabic phrase ready for any TTS engine.
     */
    fun preparePlainArabicForTts(text: String): String {
        val vocalized = applyVocalizedLexicon(text)
        return normalizeArabicTextForTts(stripXmlAndControlChars(vocalized))
    }

    /**
     * Rewrites unvocalized or partially vocalized Arabic terms into fully diacritized forms
     * using the injected lexicon while preserving student proper names untouched.
     */
    fun applyVocalizedLexicon(text: String): String {
        val sanitized = normalizeArabicTextForTts(stripXmlAndControlChars(text))
        if (sanitized.isEmpty()) return ""

        lookupPhrase(sanitized)?.let { entry ->
            return vocalizeTrailingPunctuation(entry.vocalized, sanitized)
        }

        // Split into clauses to check multi-word phrase matches before falling back to token-by-token
        val clauses = sanitized.split(CLAUSE_SPLIT_REGEX)
        if (clauses.size > 1) {
            val sb = StringBuilder(sanitized.length + 16)
            var cursor = 0
            val matcher = CLAUSE_SPLIT_REGEX.toPattern().matcher(sanitized)
            while (matcher.find()) {
                val clause = sanitized.substring(cursor, matcher.start())
                sb.append(vocalizeClause(clause))
                sb.append(matcher.group())
                cursor = matcher.end()
            }
            if (cursor < sanitized.length) {
                sb.append(vocalizeClause(sanitized.substring(cursor)))
            }
            return normalizeArabicTextForTts(sb.toString())
        }

        return normalizeArabicTextForTts(vocalizeClause(sanitized))
    }

    private fun vocalizeClause(clause: String): String {
        val leadingWs = clause.takeWhile { it.isWhitespace() }
        val trailingWs = clause.takeLastWhile { it.isWhitespace() }
        val core = clause.trim()
        if (core.isEmpty()) return clause

        lookupPhrase(core)?.let { entry ->
            return "$leadingWs${vocalizeTrailingPunctuation(entry.vocalized, core)}$trailingWs"
        }

        // Token-by-token replacement preserving surrounding punctuation
        val replaced = ARABIC_TOKEN_REGEX.replace(core) { match ->
            val rawToken = match.value
            val normalized = normalizeLookupKey(rawToken)
            customWords[normalized]?.vocalized ?: rawToken
        }
        return "$leadingWs$replaced$trailingWs"
    }

    /**
     * Builds minimal, Android-safe W3C SSML (<speak>...</speak> with optional <break/>)
     * wrapping fully vocalized Arabic text. Intentionally avoids <phoneme>, <lang>, <sub>,
     * and <prosody> tags because Android TextToSpeech engines frequently fail on them or read
     * their raw attributes/letters out loud.
     */
    fun buildArabicSsml(
        text: String,
        @Suppress("UNUSED_PARAMETER") localeTag: String = DEFAULT_ARABIC_HIGH_FIDELITY_LOCALE
    ): String {
        val cleanPlain = preparePlainArabicForTts(text)
        if (cleanPlain.isBlank()) return ""

        val clauses = cleanPlain.split(CLAUSE_SPLIT_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
        if (clauses.isEmpty()) return ""

        val ssmlBody = if (clauses.size == 1) {
            escapeXmlText(clauses[0])
        } else {
            clauses.joinToString(separator = "<break time=\"110ms\"/>") { clause ->
                escapeXmlText(clause)
            }
        }
        return "<speak>$ssmlBody</speak>"
    }

    private fun vocalizeTrailingPunctuation(vocalized: String, original: String): String {
        val origTrim = original.trim()
        val last = origTrim.lastOrNull() ?: return vocalized
        return if ((last == '!' || last == '؟') && !vocalized.endsWith(last)) {
            "$vocalized$last"
        } else {
            vocalized
        }
    }

    companion object {
        const val DEFAULT_ARABIC_HIGH_FIDELITY_LOCALE = "ar-XA"

        val HIGH_FIDELITY_ARABIC_TAGS = listOf(
            "ar-xa",
            "ar-sa",
            "ar-ae",
            "ar-eg",
            "ar-dz",
            "ar-ma",
            "ar-tn",
            "ar"
        )

        private val ARABIC_DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
        private val TRAILING_PUNCT_REGEX = Regex("[!?.،؛؟\\s]+$")
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val CLAUSE_SPLIT_REGEX = Regex("[,،؛;]+")
        private val ARABIC_TOKEN_REGEX = Regex("[\\u0621-\\u064A\\u064B-\\u065F\\u0670]+")
        private val XML_TAG_REGEX = Regex("<[^>]+>")
        private val CONTROL_AND_BIDI_REGEX = Regex("[\\u0000-\\u001F\\u007F-\\u009F\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF\\u0640]")
        private val INITIAL_ALEF_KASRA_REGEX = Regex("(^|\\s)ا\\u0650")
        private val ISOLATED_WAW_CONJUNCTION_REGEX = Regex("(?<=^|\\s)و[\\u064E\\u064B-\\u065F]?\\s+(?=[\\u0621-\\u064A])")
        private val ARABIC_SEPARATOR_HYPHEN_REGEX = Regex("(?<=[\\u0621-\\u064A\\u064B-\\u065F])\\s*[-–—_/]+\\s*(?=[\\u0621-\\u064A])")
        private val SPACED_SINGLE_ARABIC_LETTERS_REGEX = Regex(
            "(?:(?<=^)|(?<=\\s))([\\u0621-\\u064A][\\u064B-\\u065F\\u0670]?)(?:\\s+([\\u0621-\\u064A][\\u064B-\\u065F\\u0670]?)){1,}(?=$|\\s|[!?.،؛؟])"
        )
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("\\s+([!?.،؛؟,])")
        private val COMMA_MISSING_SPACE_REGEX = Regex("([،؛])(?=[^\\s!?.،؛؟])")
        private val GOOGLE_FR_LIVELY_FEMALE_REGEX = Regex("(?:^|[-_])x-(?:vlf|frc)(?:[-_]|$)")
        private val GOOGLE_FR_FEMALE_REGEX = Regex("(?:^|[-_])x-(?:fra|frf|caa|cac)(?:[-_]|$)")
        private val GOOGLE_FR_MALE_REGEX = Regex("(?:^|[-_])x-(?:frb|frd|cab|cad)(?:[-_]|$)")
        private val EXPLICIT_FEMALE_TOKEN_REGEX = Regex(
            "(?:^|[-_\\s])(female|femme|woman|smtf\\d*|f0\\d|amelie|audrey|aurelie|celine|claire|denise|elise|hortense|julie|lea|margaux|marie|nathalie|sylvie|virginie|vivienne|brigitte|charline)(?:[-_\\s]|$)"
        )
        private val EXPLICIT_MALE_TOKEN_REGEX = Regex(
            "(?:^|[-_\\s])(male|homme|man|smtm\\d*|m0\\d|thomas|henri|nicolas|paul|antoine|matthieu|alain|remy|jerome|claude)(?:[-_\\s]|$)"
        )

        private val DEFAULT_PHRASE_ENTRIES = listOf(
            ArabicLexiconEntry(
                key = "مسجل مسبقا",
                vocalized = "مُسَجَّلٌ مُسْبَقًا"
            ),
            ArabicLexiconEntry(
                key = "مرحبا",
                vocalized = "مَرْحَبًا"
            ),
            ArabicLexiconEntry(
                key = "السلام عليكم",
                vocalized = "السَّلَامُ عَلَيْكُمْ"
            ),
            ArabicLexiconEntry(
                key = "اهلا بك",
                vocalized = "أَهْلًا بِكَ"
            ),
            ArabicLexiconEntry(
                key = "بالصحة و الهنا",
                vocalized = "بِالصِّحَّةِ وَالْهَنَا"
            ),
            ArabicLexiconEntry(
                key = "بالصحة والهنا",
                vocalized = "بِالصِّحَّةِ وَالْهَنَا"
            ),
            ArabicLexiconEntry(
                key = "بالهنا والشفا",
                vocalized = "بِالْهَنَا وَالشِّفَا"
            ),
            ArabicLexiconEntry(
                key = "أهلا وسهلا",
                vocalized = "أَهْلًا وَسَهْلًا"
            ),
            ArabicLexiconEntry(
                key = "لا تضحك، توقف عن الضحك",
                vocalized = "لَا تَضْحَكْ، تَوَقَّفْ عَنِ الضَّحِكِ"
            ),
            ArabicLexiconEntry(
                key = "ابتسامة جميلة، لكن اثبت لحظة ليتعرف عليك الماسح",
                vocalized = "ابْتِسَامَةٌ جَمِيلَةٌ، لَكِنِ اثْبُتْ لَحْظَةً لِيَتَعَرَّفَ عَلَيْكَ الْمَاسِحُ"
            ),
            ArabicLexiconEntry(
                key = "توقف عن الضحك قليلا حتى ينجح المسح",
                vocalized = "تَوَقَّفْ عَنِ الضَّحِكِ قَلِيلًا حَتَّى يَنْجَحَ الْمَسْحُ"
            ),
            ArabicLexiconEntry(
                key = "لا تقلق، اثبت قليلا أمام الكاميرا",
                vocalized = "لَا تَقْلَقْ، اثْبُتْ قَلِيلًا أَمَامَ الْكَامِيرَا"
            ),
            ArabicLexiconEntry(
                key = "توقف عن الحركة لحظة واحدة وسيتم تسجيلك فورا",
                vocalized = "تَوَقَّفْ عَنِ الْحَرَكَةِ لَحْظَةً وَاحِدَةً وَسَيَتِمُّ تَسْجِيلُكَ فَوْرًا"
            ),
            ArabicLexiconEntry(
                key = "اهدأ وانظر مباشرة إلى الكاميرا",
                vocalized = "اهْدَأْ وَانْظُرْ مُبَاشَرَةً إِلَى الْكَامِيرَا"
            )
        )

        private val DEFAULT_WORD_ENTRIES = listOf(
            ArabicLexiconEntry(key = "مسجل", vocalized = "مُسَجَّلٌ"),
            ArabicLexiconEntry(key = "مسبقا", vocalized = "مُسْبَقًا"),
            ArabicLexiconEntry(key = "مرحبا", vocalized = "مَرْحَبًا"),
            ArabicLexiconEntry(key = "اهلا", vocalized = "أَهْلًا"),
            ArabicLexiconEntry(key = "بكم", vocalized = "بِكُمْ"),
            ArabicLexiconEntry(key = "في", vocalized = "فِي"),
            ArabicLexiconEntry(key = "المدرسة", vocalized = "الْمَدْرَسَةِ"),
            ArabicLexiconEntry(key = "مدرسة", vocalized = "مَدْرَسَة"),
            ArabicLexiconEntry(key = "المطعم", vocalized = "الْمَطْعَمِ"),
            ArabicLexiconEntry(key = "مطعم", vocalized = "مَطْعَم"),
            ArabicLexiconEntry(key = "التلميذ", vocalized = "التِّلْمِيذُ"),
            ArabicLexiconEntry(key = "تلميذ", vocalized = "تِلْمِيذ"),
            ArabicLexiconEntry(key = "التلاميذ", vocalized = "التَّلَامِيذُ"),
            ArabicLexiconEntry(key = "بنجاح", vocalized = "بِنَجَاحٍ"),
            ArabicLexiconEntry(key = "شكرا", vocalized = "شُكْرًا"),
            ArabicLexiconEntry(key = "تفضل", vocalized = "تَفَضَّلْ"),
            ArabicLexiconEntry(key = "صباح", vocalized = "صَبَاحَ"),
            ArabicLexiconEntry(key = "مساء", vocalized = "مَسَاءَ"),
            ArabicLexiconEntry(key = "الخير", vocalized = "الْخَيْرِ"),
            ArabicLexiconEntry(key = "الكاميرا", vocalized = "الْكَامِيرَا"),
            ArabicLexiconEntry(key = "الماسح", vocalized = "الْمَاسِحُ"),
            ArabicLexiconEntry(key = "الحضور", vocalized = "الْحُضُورُ"),
            ArabicLexiconEntry(key = "اليوم", vocalized = "الْيَوْمَ")
        )

        /**
         * Strips any residual XML/SSML tags, XML entities, control characters, zero-width marks,
         * and tatweel so no TTS engine can ever read raw markup or control artifacts aloud.
         */
        fun stripXmlAndControlChars(input: String): String {
            if (input.isEmpty()) return ""
            var cleaned = input
                .replace(XML_TAG_REGEX, " ")
                .replace("<", " ")
                .replace(">", " ")
                .replace("&amp;", "&")
                .replace("&lt;", " ")
                .replace("&gt;", " ")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace(CONTROL_AND_BIDI_REGEX, "")
            cleaned = cleaned.replace(WHITESPACE_REGEX, " ").trim()
            return cleaned
        }

        /**
         * Normalizes Arabic text for fluent word-level TTS pronunciation:
         * - Joins accidentally spaced/hyphenated single Arabic letters
         * - Attaches isolated conjunction "و " to the following Arabic word
         * - Removes non-standard kasra under initial hamzat al-wasl
         * - Normalizes punctuation and spacing
         */
        fun normalizeArabicTextForTts(input: String): String {
            if (input.isBlank()) return ""
            var out = input.replace(CONTROL_AND_BIDI_REGEX, "")
            // Join spaced-out single Arabic letters (e.g. "م ر ح ب ا" or "م-س-ج-ل")
            out = out.replace(ARABIC_SEPARATOR_HYPHEN_REGEX) { match ->
                // Check surrounding context after replacement via spaced-letter pass below;
                // replace hyphens between Arabic tokens with a single space first unless single letters
                " "
            }
            // Also collapse hyphenated single Arabic letters written without spaces first (handled after space join)
            // First check original for hyphen-separated single letters like "ا-ل-ض-ح-ك"
            out = SPACED_SINGLE_ARABIC_LETTERS_REGEX.replace(out) { match ->
                match.value.replace(WHITESPACE_REGEX, "")
            }
            out = out.replace(INITIAL_ALEF_KASRA_REGEX, "$1ا")
            out = out.replace(ISOLATED_WAW_CONJUNCTION_REGEX, "وَ")
            out = out.replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
            out = out.replace(COMMA_MISSING_SPACE_REGEX, "$1 ")
            return out.replace(WHITESPACE_REGEX, " ").trim()
        }

        fun normalizeLookupKey(input: String): String {
            return stripXmlAndControlChars(input)
                .replace(ARABIC_DIACRITICS_REGEX, "")
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ى', 'ي')
                .replace(TRAILING_PUNCT_REGEX, "")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }

        fun escapeXmlText(value: String): String {
            return buildString(value.length + 8) {
                for (ch in value) {
                    when (ch) {
                        '&' -> append("&amp;")
                        '<' -> append("&lt;")
                        '>' -> append("&gt;")
                        else -> append(ch)
                    }
                }
            }
        }

        fun escapeXmlAttr(value: String): String {
            return buildString(value.length + 8) {
                for (ch in value) {
                    when (ch) {
                        '&' -> append("&amp;")
                        '<' -> append("&lt;")
                        '>' -> append("&gt;")
                        '"' -> append("&quot;")
                        '\'' -> append("&apos;")
                        else -> append(ch)
                    }
                }
            }
        }

        fun frenchFemalePreferenceRank(cand: VoiceCandidateDescriptor): Int {
            val lowerFeatures = cand.features.map { it.lowercase(Locale.US).trim() }
            val lowerId = cand.id.lowercase(Locale.US)
            if (GOOGLE_FR_LIVELY_FEMALE_REGEX.containsMatchIn(lowerId)) return 2
            if (lowerFeatures.any { "female" in it || it == "f" || it == "gender=female" }) return 1
            if (lowerFeatures.any { "male" in it || it == "m" || it == "gender=male" }) return -1

            if (GOOGLE_FR_FEMALE_REGEX.containsMatchIn(lowerId) ||
                EXPLICIT_FEMALE_TOKEN_REGEX.containsMatchIn(lowerId)
            ) {
                return 1
            }
            if (GOOGLE_FR_MALE_REGEX.containsMatchIn(lowerId) ||
                EXPLICIT_MALE_TOKEN_REGEX.containsMatchIn(lowerId)
            ) {
                return -1
            }
            return 0
        }

        /**
         * Selects both the highest-fidelity voice (prioritizing high-fidelity locales such as
         * ar-XA / ar-SA / ar-AE + High/Very-High quality + Network neural voices when online,
         * and prioritizing female voices when [preferFemale] is true)
         * and the best installed offline voice for transparent fallback without network lag.
         */
        fun selectPrimaryAndOfflineVoices(
            candidates: List<VoiceCandidateDescriptor>,
            langPrefix: String,
            preferredTags: List<String>,
            networkAvailable: Boolean,
            preferFemale: Boolean = false
        ): Pair<VoiceCandidateDescriptor?, VoiceCandidateDescriptor?> {
            val matching = candidates.filter { cand ->
                val tag = cand.localeTag.lowercase(Locale.US)
                (tag == langPrefix || tag.startsWith("$langPrefix-")) && cand.isInstalled
            }
            if (matching.isEmpty()) return null to null

            fun tagRank(localeTag: String): Int {
                val tag = localeTag.lowercase(Locale.US)
                val idx = preferredTags.indexOfFirst { pref -> tag == pref || tag.startsWith("$pref-") }
                return if (idx >= 0) preferredTags.size - idx else 0
            }

            fun isHighQualityDescriptor(cand: VoiceCandidateDescriptor): Boolean {
                val lowerId = cand.id.lowercase(Locale.US)
                return cand.quality >= 400 ||
                    "network" in lowerId ||
                    "neural" in lowerId ||
                    "wavenet" in lowerId ||
                    "hq" in lowerId
            }

            val offlineComparator = compareBy<VoiceCandidateDescriptor>(
                { if (preferFemale) frenchFemalePreferenceRank(it) else 0 },
                { tagRank(it.localeTag) },
                { it.quality >= 400 },
                { it.quality >= 300 },
                { it.quality },
                { -it.latency }
            )

            val offlineBest = matching
                .filter { !it.isNetworkRequired }
                .maxWithOrNull(offlineComparator)

            val primaryComparator = compareBy<VoiceCandidateDescriptor>(
                { if (preferFemale) frenchFemalePreferenceRank(it) else 0 },
                // Strictly enforce regional high-fidelity locale tier first (e.g. ar-XA > ar-SA > ar-AE)
                { tagRank(it.localeTag) },
                // Prefer High / Very-High quality voices (Network / Neural when online, offline when disconnected)
                { isHighQualityDescriptor(it) },
                { if (networkAvailable) it.isNetworkRequired else !it.isNetworkRequired },
                { it.quality },
                { -it.latency }
            )

            val onlineEligible = if (networkAvailable) matching else matching.filter { !it.isNetworkRequired }
            val primaryBest = onlineEligible.maxWithOrNull(primaryComparator) ?: offlineBest

            return primaryBest to offlineBest
        }
    }
}
