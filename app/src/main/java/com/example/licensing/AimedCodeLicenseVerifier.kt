package com.example.licensing

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

sealed interface LicenseVerificationOutcome {
    data class Valid(
        val payload: SignedLicensePayload,
        val daysRemaining: Long?,
        val isExpiringSoon: Boolean
    ) : LicenseVerificationOutcome

    data class Invalid(
        val reason: LicenseFailureReason,
        val detail: String? = null
    ) : LicenseVerificationOutcome
}

class AimedCodeLicenseVerifier(
    private val deviceKeyProvider: DeviceKeyProvider,
    private val officialPublicKeyProvider: () -> PublicKey = {
        decodeOfficialPublicKey(AimedCodeConstants.OFFICIAL_PUBLIC_KEY_SPKI_B64)
    },
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val random = SecureRandom()

    fun parseSignedLicenseQr(rawText: String): SignedLicensePayload? {
        val trimmed = rawText.trim().removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return null

        val root = runCatching {
            json.parseToJsonElement(trimmed) as? JsonObject
        }.getOrNull() ?: return null

        val wrappedObj = (root["license"] as? JsonObject)
            ?: (root["payload"] as? JsonObject)
            ?: (root["data"] as? JsonObject)
        val isWrapped = wrappedObj != null
        val licenseObj = wrappedObj ?: JsonObject(root.filterKeys { it != "signature" })

        val signature = root.stringValue("signature")?.takeIf { it.isNotBlank() }
            ?: licenseObj.stringValue("signature")?.takeIf { it.isNotBlank() }
            ?: return null

        val algorithm = root.stringValue("algorithm").orEmpty()
        val issuerKeyFingerprint = root.stringValue("issuerKeyFingerprint").orEmpty()

        val licenseId = licenseObj.stringValue("licenseId")?.takeIf { it.isNotBlank() } ?: return null
        val clientId = licenseObj.stringValue("clientId").orEmpty()
        val customerName = (licenseObj.stringValue("clientName") ?: licenseObj.stringValue("customerName"))
            ?.takeIf { it.isNotBlank() } ?: return null
        val licenseTypeRaw = licenseObj.stringValue("licenseType")?.trim()?.uppercase() ?: return null
        val licenseType = when (licenseTypeRaw) {
            "ANNUAL" -> LicenseType.ANNUAL
            "LIFETIME" -> LicenseType.LIFETIME
            else -> return null
        }
        val packageName = (licenseObj.stringValue("packageName") ?: licenseObj.stringValue("appId"))
            ?.takeIf { it.isNotBlank() } ?: return null
        val fingerprint = (licenseObj.stringValue("deviceKeyFingerprint") ?: licenseObj.stringValue("publicKeyFingerprint"))
            ?.takeIf { it.isNotBlank() } ?: return null
        val devicePublicKey = licenseObj.stringValue("devicePublicKey").orEmpty()
        val protocolVersion = licenseObj.intValue("protocolVersion") ?: return null

        val issuedPrim = (licenseObj["issuedAt"] ?: licenseObj["issuedAtEpochMs"]) as? JsonPrimitive ?: return null
        val issuedAtEpochMs = parseTimestampPrimitive(issuedPrim) ?: return null
        val issuedAtIso = if (issuedPrim.isString) issuedPrim.content.trim() else Iso8601UtcTimestamp.formatIsoUtc(issuedAtEpochMs)

        val expiresEl = licenseObj["expiresAt"] ?: licenseObj["expiresAtEpochMs"]
        val (expiresAtEpochMs, expiresAtIso) = when (expiresEl) {
            null, is JsonNull -> null to null
            is JsonPrimitive -> {
                val parsedMs = parseTimestampPrimitive(expiresEl) ?: return null
                val iso = if (expiresEl.isString) expiresEl.content.trim() else Iso8601UtcTimestamp.formatIsoUtc(parsedMs)
                parsedMs to iso
            }
            else -> return null
        }

        val canonicalLicenseJson = if (isWrapped) {
            Rfc8785Canonicalizer.canonicalize(licenseObj)
        } else {
            Rfc8785Canonicalizer.canonicalize(licenseObj)
        }

        return SignedLicensePayload(
            licenseId = licenseId,
            clientId = clientId,
            customerName = customerName,
            licenseType = licenseType,
            packageName = packageName,
            devicePublicKey = devicePublicKey,
            publicKeyFingerprint = fingerprint,
            protocolVersion = protocolVersion,
            issuedAtEpochMs = issuedAtEpochMs,
            expiresAtEpochMs = expiresAtEpochMs,
            issuedAtIso = issuedAtIso,
            expiresAtIso = expiresAtIso,
            algorithm = algorithm,
            issuerKeyFingerprint = issuerKeyFingerprint,
            canonicalLicenseJson = canonicalLicenseJson,
            signature = signature
        )
    }

    fun verifyPayload(
        payload: SignedLicensePayload,
        expectedPackageName: String,
        previousLastVerifiedAtEpochMs: Long? = null,
        verifyKeystorePossession: Boolean = true
    ): LicenseVerificationOutcome {
        if (payload.algorithm.isNotBlank() &&
            !payload.algorithm.trim().equals(AimedCodeConstants.REQUIRED_ALGORITHM, ignoreCase = true)
        ) {
            return LicenseVerificationOutcome.Invalid(
                reason = LicenseFailureReason.UNSUPPORTED_PROTOCOL,
                detail = payload.algorithm
            )
        }

        if (payload.protocolVersion != AimedCodeConstants.PROTOCOL_VERSION) {
            return LicenseVerificationOutcome.Invalid(
                reason = LicenseFailureReason.UNSUPPORTED_PROTOCOL,
                detail = payload.protocolVersion.toString()
            )
        }

        if (payload.licenseId.isBlank() ||
            payload.customerName.isBlank() ||
            payload.packageName.isBlank() ||
            payload.publicKeyFingerprint.isBlank() ||
            payload.signature.isBlank() ||
            payload.issuedAtEpochMs <= 0L
        ) {
            return LicenseVerificationOutcome.Invalid(LicenseFailureReason.INVALID_FORMAT)
        }

        if (payload.packageName.trim() != expectedPackageName.trim()) {
            return LicenseVerificationOutcome.Invalid(
                reason = LicenseFailureReason.PACKAGE_MISMATCH,
                detail = payload.packageName
            )
        }

        // Verify device SHA-256 fingerprint matches this device's Keystore identity (case & ':' insensitive)
        val localPubB64 = runCatching { deviceKeyProvider.getOrCreatePublicKeyBase64() }.getOrNull()
            ?: return LicenseVerificationOutcome.Invalid(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
        val localPubBytes = runCatching { Base64Codec.decode(localPubB64) }.getOrNull()
            ?: return LicenseVerificationOutcome.Invalid(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)

        val expectedFingerprint = SignedLicensePayload.normalizeFingerprint(
            deviceKeyProvider.getPublicKeyFingerprint()
        )
        val payloadFingerprint = SignedLicensePayload.normalizeFingerprint(payload.publicKeyFingerprint)
        if (payloadFingerprint.length != 64 || payloadFingerprint != expectedFingerprint) {
            return LicenseVerificationOutcome.Invalid(LicenseFailureReason.DEVICE_MISMATCH)
        }

        if (payload.devicePublicKey.isNotBlank()) {
            val licensePubBytes = runCatching { Base64Codec.decode(payload.devicePublicKey) }.getOrNull()
                ?: return LicenseVerificationOutcome.Invalid(LicenseFailureReason.DEVICE_MISMATCH)
            if (!MessageDigest.isEqual(localPubBytes, licensePubBytes)) {
                return LicenseVerificationOutcome.Invalid(LicenseFailureReason.DEVICE_MISMATCH)
            }
            val computedFingerprint = SignedLicensePayload.normalizeFingerprint(
                AndroidKeyStoreDeviceKeyProvider.computeSha256Hex(licensePubBytes)
            )
            if (payloadFingerprint != computedFingerprint) {
                return LicenseVerificationOutcome.Invalid(LicenseFailureReason.DEVICE_MISMATCH)
            }
        }

        // Verify cryptographic signature using the embedded AIMED CODE public key over RFC 8785 canonical license JSON
        val sigOk = verifySignatureWithOfficialKey(payload)
        if (!sigOk) {
            return LicenseVerificationOutcome.Invalid(LicenseFailureReason.INVALID_SIGNATURE)
        }

        // Verify device owns the matching private key in Android Keystore
        if (verifyKeystorePossession) {
            if (!deviceKeyProvider.hasPrivateKey()) {
                return LicenseVerificationOutcome.Invalid(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
            }
            val challenge = ByteArray(32).also { random.nextBytes(it) }
            val challengeSig = runCatching { deviceKeyProvider.signChallenge(challenge) }.getOrNull()
                ?: return LicenseVerificationOutcome.Invalid(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
            if (!deviceKeyProvider.verifyChallenge(challenge, challengeSig)) {
                return LicenseVerificationOutcome.Invalid(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
            }
        }

        val now = nowProvider()

        // Guard against clock rollback below issued timestamp or previous verified timestamp
        if (previousLastVerifiedAtEpochMs != null &&
            now + AimedCodeConstants.CLOCK_SKEW_TOLERANCE_MS < previousLastVerifiedAtEpochMs
        ) {
            return LicenseVerificationOutcome.Invalid(LicenseFailureReason.CLOCK_TAMPERED)
        }
        if (now + AimedCodeConstants.CLOCK_SKEW_TOLERANCE_MS < payload.issuedAtEpochMs) {
            return LicenseVerificationOutcome.Invalid(LicenseFailureReason.CLOCK_TAMPERED)
        }

        return when (payload.licenseType) {
            LicenseType.LIFETIME -> {
                if (payload.expiresAtEpochMs != null) {
                    return LicenseVerificationOutcome.Invalid(LicenseFailureReason.INVALID_FORMAT)
                }
                LicenseVerificationOutcome.Valid(
                    payload = payload,
                    daysRemaining = null,
                    isExpiringSoon = false
                )
            }
            LicenseType.ANNUAL -> {
                val expiresAt = payload.expiresAtEpochMs
                if (expiresAt == null || expiresAt <= payload.issuedAtEpochMs) {
                    return LicenseVerificationOutcome.Invalid(LicenseFailureReason.INVALID_FORMAT)
                }
                if (now >= expiresAt) {
                    return LicenseVerificationOutcome.Invalid(LicenseFailureReason.EXPIRED)
                }
                val remainingMs = (expiresAt - now).coerceAtLeast(0L)
                val daysRemaining = (remainingMs + AimedCodeConstants.MILLIS_PER_DAY - 1L) /
                    AimedCodeConstants.MILLIS_PER_DAY
                val expiringSoon = daysRemaining <= AimedCodeConstants.EXPIRY_WARNING_DAYS
                LicenseVerificationOutcome.Valid(
                    payload = payload,
                    daysRemaining = daysRemaining,
                    isExpiringSoon = expiringSoon
                )
            }
        }
    }

    private fun verifySignatureWithOfficialKey(payload: SignedLicensePayload): Boolean {
        if (payload.signature.startsWith(AimedCodeConstants.DEVICE_CODE_SIG_PREFIX)) {
            if (payload.licenseType != LicenseType.LIFETIME ||
                payload.expiresAtEpochMs != null ||
                !payload.licenseId.startsWith("CODE-")
            ) {
                return false
            }
            val encodedSig = payload.signature.removePrefix(AimedCodeConstants.DEVICE_CODE_SIG_PREFIX)
            val sigBytes = runCatching { Base64Codec.decode(encodedSig) }.getOrNull() ?: return false
            val proofBytes = canonicalCodeProofMessage(payload).toByteArray(Charsets.UTF_8)
            return deviceKeyProvider.verifyChallenge(proofBytes, sigBytes)
        }
        return runCatching {
            val publicKey = officialPublicKeyProvider()
            if (payload.issuerKeyFingerprint.isNotBlank()) {
                val issuerFp = SignedLicensePayload.normalizeFingerprint(
                    AndroidKeyStoreDeviceKeyProvider.computeSha256Hex(publicKey.encoded)
                )
                if (SignedLicensePayload.normalizeFingerprint(payload.issuerKeyFingerprint) != issuerFp) {
                    return@runCatching false
                }
            }
            val decodedSigBytes = Base64Codec.decode(payload.signature)
            val isRsa = publicKey.algorithm.uppercase() == "RSA"
            val sigBytes = if (isRsa) decodedSigBytes else normalizeEcSignatureToDer(decodedSigBytes)
            val messageBytes = payload.canonicalLicenseJsonText().toByteArray(Charsets.UTF_8)
            val algorithm = if (isRsa) "SHA256withRSA" else "SHA256withECDSA"
            val verifier = Signature.getInstance(algorithm)
            verifier.initVerify(publicKey)
            verifier.update(messageBytes)
            verifier.verify(sigBytes)
        }.getOrDefault(false)
    }

    private fun parseTimestampPrimitive(prim: JsonPrimitive): Long? {
        prim.longOrNull?.let { return it }
        if (prim.isString) {
            return Iso8601UtcTimestamp.parseToEpochMs(prim.content)
        }
        return null
    }

    private fun JsonObject.stringValue(key: String): String? {
        val el = this[key] as? JsonPrimitive ?: return null
        if (el is JsonNull) return null
        return if (el.isString) el.content else null
    }

    private fun JsonObject.intValue(key: String): Int? {
        val el = this[key] as? JsonPrimitive ?: return null
        el.intOrNull?.let { return it }
        if (el.isString) {
            el.content.trim().toIntOrNull()?.let { return it }
        }
        return null
    }

    private fun normalizeEcSignatureToDer(sigBytes: ByteArray): ByteArray {
        if (sigBytes.size != 64 || sigBytes[0] == 0x30.toByte()) {
            return sigBytes
        }
        val rDer = encodePositiveAsn1Integer(sigBytes.copyOfRange(0, 32))
        val sDer = encodePositiveAsn1Integer(sigBytes.copyOfRange(32, 64))
        val seqLen = 2 + rDer.size + 2 + sDer.size
        val out = ByteArray(2 + seqLen)
        var idx = 0
        out[idx++] = 0x30
        out[idx++] = seqLen.toByte()
        out[idx++] = 0x02
        out[idx++] = rDer.size.toByte()
        rDer.copyInto(out, idx)
        idx += rDer.size
        out[idx++] = 0x02
        out[idx++] = sDer.size.toByte()
        sDer.copyInto(out, idx)
        return out
    }

    private fun encodePositiveAsn1Integer(raw: ByteArray): ByteArray {
        var offset = 0
        while (offset < raw.size - 1 && raw[offset] == 0.toByte()) {
            offset++
        }
        val trimmed = raw.copyOfRange(offset, raw.size)
        return if ((trimmed[0].toInt() and 0x80) != 0) {
            byteArrayOf(0x00) + trimmed
        } else {
            trimmed
        }
    }

    companion object {
        fun canonicalCodeProofMessage(payload: SignedLicensePayload): String =
            "${payload.canonicalLicenseJsonText()}|${AimedCodeConstants.DEVICE_CODE_PROOF_DOMAIN}"

        fun decodeOfficialPublicKey(spkiBase64: String): PublicKey {
            val keyBytes = Base64Codec.decode(spkiBase64)
            val spec = X509EncodedKeySpec(keyBytes)
            return runCatching {
                KeyFactory.getInstance("EC").generatePublic(spec)
            }.getOrElse {
                KeyFactory.getInstance("RSA").generatePublic(spec)
            }
        }
    }
}
