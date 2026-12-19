package com.example.licensing

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale

object AimedCodeConstants {
    const val OFFICIAL_APP_ID = "com.aimed.ecolehorizon"
    const val PROTOCOL_VERSION = 1
    const val REQUIRED_ALGORITHM = "ECDSA_P256_SHA256"
    const val DEVELOPER_NAME = "Aimed Bensaci"
    const val DEVELOPER_PHONE = "0780254656"

    /**
     * Clé publique officielle AIMED CODE (ECDSA P-256 / X.509 SPKI Base64).
     * Aucune clé privée développeur n'est embarquée dans l'application.
     */
    const val OFFICIAL_PUBLIC_KEY_SPKI_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEJgfDiLMvpAmea5zcpw0BrDbqoUu+oblpFZYaaX4Aa0cBI6AkOfzPa3KaIjpyDlbLu9EJaFa/hRHJAPPm3yZRyA=="

    const val EXPIRY_WARNING_DAYS = 15L
    const val ANNUAL_DURATION_DAYS = 365L
    const val MILLIS_PER_DAY = 86_400_000L
    const val CLOCK_SKEW_TOLERANCE_MS = 120_000L
    const val DEVICE_CODE_PROOF_DOMAIN = "AIMED_DYNAMIC_CODE_PROOF_V2"
    const val DEVICE_CODE_SIG_PREFIX = "DEV_CODE_V2:"
}

@Serializable(with = LicenseTypeSerializer::class)
enum class LicenseType {
    ANNUAL,
    LIFETIME
}

object LicenseTypeSerializer : KSerializer<LicenseType> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("LicenseType", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: LicenseType) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): LicenseType {
        val raw = decoder.decodeString().trim().uppercase(Locale.ROOT)
        return when (raw) {
            "ANNUAL" -> LicenseType.ANNUAL
            "LIFETIME" -> LicenseType.LIFETIME
            else -> throw IllegalArgumentException("Unsupported licenseType: $raw")
        }
    }
}

/**
 * Requête d'activation générée dans le QR code client :
 * contient strictement ces 5 champs, sans champ null ni champ supplémentaire.
 */
@Serializable
data class ActivationRequestPayload(
    val requestId: String,
    val appId: String,
    val devicePublicKey: String,
    val deviceKeyFingerprint: String,
    val protocolVersion: Int = AimedCodeConstants.PROTOCOL_VERSION
)

@Serializable
data class SignedLicensePayload(
    val licenseId: String,
    val clientId: String = "",
    val customerName: String,
    val licenseType: LicenseType,
    val packageName: String,
    val devicePublicKey: String = "",
    val publicKeyFingerprint: String,
    val protocolVersion: Int = AimedCodeConstants.PROTOCOL_VERSION,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long? = null,
    val issuedAtIso: String = "",
    val expiresAtIso: String? = null,
    val algorithm: String = AimedCodeConstants.REQUIRED_ALGORITHM,
    val issuerKeyFingerprint: String = "",
    val canonicalLicenseJson: String = "",
    val signature: String = ""
) {
    fun canonicalLicenseJsonText(): String {
        if (canonicalLicenseJson.isNotBlank()) return canonicalLicenseJson
        val resolvedIssuedAt = issuedAtIso.ifBlank { Iso8601UtcTimestamp.formatIsoUtc(issuedAtEpochMs) }
        val resolvedExpiresAtElement = when {
            licenseType == LicenseType.LIFETIME && expiresAtEpochMs == null && expiresAtIso == null -> JsonNull
            !expiresAtIso.isNullOrBlank() -> JsonPrimitive(expiresAtIso)
            expiresAtEpochMs != null -> JsonPrimitive(Iso8601UtcTimestamp.formatIsoUtc(expiresAtEpochMs))
            else -> JsonNull
        }
        val obj = JsonObject(
            mapOf(
                "clientId" to JsonPrimitive(clientId),
                "clientName" to JsonPrimitive(customerName),
                "deviceKeyFingerprint" to JsonPrimitive(publicKeyFingerprint),
                "expiresAt" to resolvedExpiresAtElement,
                "issuedAt" to JsonPrimitive(resolvedIssuedAt),
                "licenseId" to JsonPrimitive(licenseId),
                "licenseType" to JsonPrimitive(licenseType.name),
                "packageName" to JsonPrimitive(packageName),
                "protocolVersion" to JsonPrimitive(protocolVersion)
            )
        )
        return Rfc8785Canonicalizer.canonicalize(obj)
    }

    companion object {
        fun normalizeFingerprint(raw: String): String =
            raw.trim()
                .replace(":", "")
                .replace("-", "")
                .replace(" ", "")
                .lowercase(Locale.ROOT)
    }
}

@Serializable
data class StoredLicenseRecord(
    val payload: SignedLicensePayload,
    val activatedAtEpochMs: Long,
    val lastVerifiedAtEpochMs: Long
)

enum class LicenseFailureReason {
    MISSING_LICENSE,
    INVALID_FORMAT,
    UNSUPPORTED_PROTOCOL,
    INVALID_SIGNATURE,
    PACKAGE_MISMATCH,
    DEVICE_MISMATCH,
    KEYSTORE_POSSESSION_FAILED,
    EXPIRED,
    CLOCK_TAMPERED,
    INVALID_ACTIVATION_CODE
}

sealed interface LicenseStatus {
    data object Checking : LicenseStatus

    data class Active(
        val record: StoredLicenseRecord,
        val daysRemaining: Long?,
        val isExpiringSoon: Boolean
    ) : LicenseStatus

    data class Unlicensed(
        val reason: LicenseFailureReason,
        val detailMessage: String? = null
    ) : LicenseStatus
}
