package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentUid: String = UUID.randomUUID().toString(),
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val className: String,
    val gender: String = "F", // "F" or "M" for French grammar ("Présente" / "Présent")
    val isActive: Boolean = true,
    val avatarColorHex: Long = 0xFF5E4CE6,
    val profilePhotoUri: String? = null,
    val badgeCode: String,
    val encryptedFaceEmbedding: String? = null,
    val embeddingModelVersion: String? = null,
    val embeddingDimension: Int = 0,
    val faceEnrolledAt: Long? = null,
    val biometricConsent: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val parentPhone: String = "",
    val parentName: String = ""
) {
    val hasEnrolledFace: Boolean
        get() = !encryptedFaceEmbedding.isNullOrBlank() && embeddingDimension > 0

    val resolvedFirstName: String
        get() = firstName.trim().ifEmpty { splitFullName(fullName).first }

    val resolvedLastName: String
        get() = lastName.trim().ifEmpty { splitFullName(fullName).second }

    val displayFullName: String
        get() = composeFullName(resolvedFirstName, resolvedLastName, fullName)

    /** Canonical student Reference ID (`studentUid` — e.g. national 16-digit رقم التعريف or custom ID). */
    val referenceId: String
        get() = studentUid.trim()

    val hasValidParentPhone: Boolean
        get() = isValidParentPhone(parentPhone)

    val normalizedParentPhone: String
        get() = normalizePhoneNumber(parentPhone)

    companion object {
        fun normalizePhoneNumber(raw: String): String {
            val cleaned = raw.trim()
                .replace("٠", "0").replace("١", "1").replace("٢", "2").replace("٣", "3").replace("٤", "4")
                .replace("٥", "5").replace("٦", "6").replace("٧", "7").replace("٨", "8").replace("٩", "9")
                .replace(Regex("[\\s\\-.()/]"), "")
            return if (cleaned.startsWith("00")) "+${cleaned.substring(2)}" else cleaned
        }

        fun isValidParentPhone(raw: String): Boolean {
            val norm = normalizePhoneNumber(raw)
            if (norm.isBlank()) return false
            // Algerian local mobile/landline (05/06/07xxxxxxxx or 0xxxxxxxxx), Algerian international (+213[567]xxxxxxxx),
            // or general E.164 international (+ followed by 8..15 digits)
            return norm.matches(Regex("^0[567]\\d{8}$")) ||
                norm.matches(Regex("^\\+213[567]\\d{8}$")) ||
                norm.matches(Regex("^0[2-9]\\d{7,8}$")) ||
                norm.matches(Regex("^\\+[1-9]\\d{7,14}$"))
        }

        fun isOfficialNumericId(raw: String): Boolean =
            normalizeReferenceId(raw).matches(Regex("^\\d{16}$"))

        /**
         * Generates a 16-digit numeric student ID matching the official school format
         * (e.g. `1001506390000300` for boys, `1101506250209700` for girls).
         */
        fun generateNumericReferenceId(
            gender: String = "F",
            existingIds: Set<String> = emptySet(),
            seedIndex: Int = 1
        ): String {
            val prefix = if (gender.equals("M", ignoreCase = true)) "10" else "11"
            var seq = seedIndex.coerceAtLeast(1)
            while (seq < 99999) {
                val candidate = "${prefix}0150625${seq.toString().padStart(5, '0')}00"
                if (candidate !in existingIds) return candidate
                seq++
            }
            val fallbackTail = (System.currentTimeMillis() % 1_000_000_000_000L).toString().padStart(12, '0')
            return "${prefix}01$fallbackTail"
        }

        fun normalizeReferenceId(raw: String): String =
            raw.trim().replace(Regex("\\s+"), "")

        fun sanitizeReferenceFileKey(referenceId: String): String =
            normalizeReferenceId(referenceId)
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .take(80)
                .ifBlank { "unknown_student" }

        fun composeFullName(
            firstName: String,
            lastName: String,
            fallbackFullName: String = ""
        ): String {
            val combined = listOf(firstName.trim(), lastName.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            return combined.ifEmpty { fallbackFullName.trim() }
        }

        fun splitFullName(fullName: String): Pair<String, String> {
            val cleaned = fullName.trim().replace(Regex("\\s+"), " ")
            if (cleaned.isEmpty()) return "" to ""
            val spaceIdx = cleaned.indexOf(' ')
            return if (spaceIdx > 0) {
                cleaned.substring(0, spaceIdx).trim() to cleaned.substring(spaceIdx + 1).trim()
            } else {
                cleaned to ""
            }
        }
    }
}
