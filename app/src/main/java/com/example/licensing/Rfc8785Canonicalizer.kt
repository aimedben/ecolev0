package com.example.licensing

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Canonicalisation JSON stricte conforme à RFC 8785 (JCS) pour la vérification
 * de signature ECDSA P-256 SHA-256 de l'objet `license`.
 */
object Rfc8785Canonicalizer {

    private val utf16Comparator = Comparator<String> { a, b ->
        val minLen = minOf(a.length, b.length)
        for (i in 0 until minLen) {
            val diff = a[i].code - b[i].code
            if (diff != 0) return@Comparator diff
        }
        a.length - b.length
    }

    fun canonicalize(element: JsonElement): String {
        val sb = StringBuilder()
        appendCanonical(element, sb)
        return sb.toString()
    }

    private fun appendCanonical(element: JsonElement, out: StringBuilder) {
        when (element) {
            is JsonNull -> out.append("null")
            is JsonPrimitive -> appendPrimitive(element, out)
            is JsonArray -> {
                out.append('[')
                element.forEachIndexed { index, item ->
                    if (index > 0) out.append(',')
                    appendCanonical(item, out)
                }
                out.append(']')
            }
            is JsonObject -> {
                out.append('{')
                val sortedKeys = element.keys.sortedWith(utf16Comparator)
                sortedKeys.forEachIndexed { index, key ->
                    if (index > 0) out.append(',')
                    appendEscapedString(key, out)
                    out.append(':')
                    appendCanonical(element.getValue(key), out)
                }
                out.append('}')
            }
        }
    }

    private fun appendPrimitive(primitive: JsonPrimitive, out: StringBuilder) {
        if (primitive.isString) {
            appendEscapedString(primitive.content, out)
            return
        }
        val boolVal = primitive.booleanOrNull
        if (boolVal != null) {
            out.append(if (boolVal) "true" else "false")
            return
        }
        val longVal = primitive.longOrNull
        if (longVal != null) {
            out.append(if (longVal == 0L) "0" else longVal.toString())
            return
        }
        val doubleVal = primitive.doubleOrNull
        if (doubleVal != null) {
            require(doubleVal.isFinite()) { "RFC 8785 forbids non-finite JSON numbers" }
            if (doubleVal == 0.0) {
                out.append('0')
            } else {
                val asLong = doubleVal.toLong()
                if (doubleVal == asLong.toDouble() && doubleVal >= -9007199254740991.0 && doubleVal <= 9007199254740991.0) {
                    out.append(asLong.toString())
                } else {
                    out.append(doubleVal.toString())
                }
            }
            return
        }
        out.append(primitive.content)
    }

    private fun appendEscapedString(value: String, out: StringBuilder) {
        out.append('"')
        for (i in value.indices) {
            val ch = value[i]
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> {
                    val code = ch.code
                    if (code < 0x20) {
                        out.append("\\u")
                        out.append(code.toString(16).padStart(4, '0').lowercase(Locale.ROOT))
                    } else {
                        out.append(ch)
                    }
                }
            }
        }
        out.append('"')
    }
}

/**
 * Parseur et formateur ISO-8601 UTC compatible dès API 24 sans dépendance `java.time`.
 */
object Iso8601UtcTimestamp {

    fun parseToEpochMs(raw: String): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        text.toLongOrNull()?.let { return it }

        val normalized = normalizeIsoString(text) ?: return null
        val pattern = if (normalized.contains(".")) {
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ"
        } else {
            "yyyy-MM-dd'T'HH:mm:ssZ"
        }
        return runCatching {
            val fmt = SimpleDateFormat(pattern, Locale.ROOT).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            fmt.parse(normalized)?.time
        }.getOrNull()
    }

    fun formatIsoUtc(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochMs))
    }

    private fun normalizeIsoString(input: String): String? {
        // Expected patterns: YYYY-MM-DDTHH:mm:ss[.fraction](Z|+HH:MM|-HH:MM|+HHMM|-HHMM)
        val tIndex = input.indexOf('T')
        if (tIndex != 10) return null

        val dateTimeRest = input.substring(0, 19)
        var tail = input.substring(19)

        var fractionPart = ""
        if (tail.startsWith('.')) {
            var endFrac = 1
            while (endFrac < tail.length && tail[endFrac].isDigit()) {
                endFrac++
            }
            val digits = tail.substring(1, endFrac)
            val millis = when {
                digits.isEmpty() -> "000"
                digits.length == 1 -> "${digits}00"
                digits.length == 2 -> "${digits}0"
                else -> digits.substring(0, 3)
            }
            fractionPart = ".$millis"
            tail = tail.substring(endFrac)
        }

        val tzPart = when {
            tail.equals("Z", ignoreCase = true) || tail.isEmpty() -> "+0000"
            (tail.startsWith("+") || tail.startsWith("-")) && tail.length == 6 && tail[3] == ':' ->
                tail.substring(0, 3) + tail.substring(4, 6)
            (tail.startsWith("+") || tail.startsWith("-")) && tail.length == 5 ->
                tail
            else -> return null
        }

        return "$dateTimeRest$fractionPart$tzPart"
    }
}
