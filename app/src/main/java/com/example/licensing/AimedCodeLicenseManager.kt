package com.example.licensing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.TimeZone
import java.util.UUID

sealed interface ActivationOutcome {
    data class Success(val activeStatus: LicenseStatus.Active) : ActivationOutcome
    data class Failure(
        val reason: LicenseFailureReason,
        val detailMessage: String? = null
    ) : ActivationOutcome
}

class AimedCodeLicenseManager(
    private val expectedPackageName: String = AimedCodeConstants.OFFICIAL_APP_ID,
    private val deviceKeyProvider: DeviceKeyProvider,
    private val licenseStore: LicenseRecordStore,
    private val verifier: AimedCodeLicenseVerifier = AimedCodeLicenseVerifier(deviceKeyProvider),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) {
    private val json = Json {
        prettyPrint = false
        encodeDefaults = true
    }

    private val _status = MutableStateFlow<LicenseStatus>(LicenseStatus.Checking)
    val status: StateFlow<LicenseStatus> = _status.asStateFlow()

    fun verifyStoredLicense(): LicenseStatus {
        val stored = licenseStore.load()
        if (stored == null) {
            val missing = LicenseStatus.Unlicensed(LicenseFailureReason.MISSING_LICENSE)
            _status.value = missing
            return missing
        }

        return when (
            val outcome = verifier.verifyPayload(
                payload = stored.payload,
                expectedPackageName = expectedPackageName,
                previousLastVerifiedAtEpochMs = stored.lastVerifiedAtEpochMs,
                verifyKeystorePossession = true
            )
        ) {
            is LicenseVerificationOutcome.Valid -> {
                val now = nowProvider()
                val updated = stored.copy(
                    lastVerifiedAtEpochMs = maxOf(stored.lastVerifiedAtEpochMs, now)
                )
                runCatching { licenseStore.save(updated) }
                val active = LicenseStatus.Active(
                    record = updated,
                    daysRemaining = outcome.daysRemaining,
                    isExpiringSoon = outcome.isExpiringSoon
                )
                _status.value = active
                active
            }
            is LicenseVerificationOutcome.Invalid -> {
                val invalid = LicenseStatus.Unlicensed(outcome.reason, outcome.detail)
                _status.value = invalid
                invalid
            }
        }
    }

    fun generateActivationRequest(requestId: String = generateRequestId()): ActivationRequestPayload {
        val publicKeyB64 = deviceKeyProvider.getOrCreatePublicKeyBase64()
        val fingerprint = deviceKeyProvider.getPublicKeyFingerprint()
        return ActivationRequestPayload(
            requestId = requestId,
            appId = expectedPackageName.trim(),
            devicePublicKey = publicKeyB64,
            deviceKeyFingerprint = fingerprint,
            protocolVersion = AimedCodeConstants.PROTOCOL_VERSION
        )
    }

    fun encodeActivationRequestJson(request: ActivationRequestPayload): String =
        json.encodeToString(request)

    fun activateWithLicenseQr(rawQrText: String): ActivationOutcome {
        val payload = verifier.parseSignedLicenseQr(rawQrText)
            ?: return ActivationOutcome.Failure(LicenseFailureReason.INVALID_FORMAT)
        return verifyAndPersistPayload(payload)
    }

    fun activateWithCode(
        rawCode: String,
        customerName: String = AimedCodeConstants.DEVELOPER_NAME
    ): ActivationOutcome {
        val now = nowProvider()
        val timeZone = timeZoneProvider()
        if (!DynamicActivationCode.isValid(rawInput = rawCode, nowEpochMs = now, timeZone = timeZone)) {
            return ActivationOutcome.Failure(LicenseFailureReason.INVALID_ACTIVATION_CODE)
        }
        val publicKeyB64 = runCatching { deviceKeyProvider.getOrCreatePublicKeyBase64() }.getOrNull()
            ?: return ActivationOutcome.Failure(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
        val fingerprint = runCatching { deviceKeyProvider.getPublicKeyFingerprint() }.getOrNull()
            ?: return ActivationOutcome.Failure(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
        val licenseSuffix = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
        val unsignedPayload = SignedLicensePayload(
            licenseId = "CODE-$licenseSuffix",
            clientId = "AC-CODE-OFFLINE",
            customerName = customerName.trim().ifBlank { "AIMED CODE" },
            licenseType = LicenseType.LIFETIME,
            packageName = expectedPackageName.trim(),
            devicePublicKey = publicKeyB64,
            publicKeyFingerprint = fingerprint,
            protocolVersion = AimedCodeConstants.PROTOCOL_VERSION,
            issuedAtEpochMs = now,
            expiresAtEpochMs = null,
            issuedAtIso = Iso8601UtcTimestamp.formatIsoUtc(now),
            expiresAtIso = null,
            signature = ""
        )
        val proofBytes = AimedCodeLicenseVerifier.canonicalCodeProofMessage(unsignedPayload)
            .toByteArray(Charsets.UTF_8)
        val sigBytes = runCatching { deviceKeyProvider.signChallenge(proofBytes) }.getOrNull()
            ?: return ActivationOutcome.Failure(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED)
        val signedPayload = unsignedPayload.copy(
            signature = "${AimedCodeConstants.DEVICE_CODE_SIG_PREFIX}${Base64Codec.encode(sigBytes)}"
        )
        return verifyAndPersistPayload(signedPayload)
    }

    private fun verifyAndPersistPayload(payload: SignedLicensePayload): ActivationOutcome {
        return when (
            val outcome = verifier.verifyPayload(
                payload = payload,
                expectedPackageName = expectedPackageName,
                previousLastVerifiedAtEpochMs = null,
                verifyKeystorePossession = true
            )
        ) {
            is LicenseVerificationOutcome.Valid -> {
                val now = nowProvider()
                val record = StoredLicenseRecord(
                    payload = outcome.payload,
                    activatedAtEpochMs = now,
                    lastVerifiedAtEpochMs = now
                )
                licenseStore.save(record)
                val active = LicenseStatus.Active(
                    record = record,
                    daysRemaining = outcome.daysRemaining,
                    isExpiringSoon = outcome.isExpiringSoon
                )
                _status.value = active
                ActivationOutcome.Success(active)
            }
            is LicenseVerificationOutcome.Invalid -> {
                ActivationOutcome.Failure(outcome.reason, outcome.detail)
            }
        }
    }

    fun isLicenseActive(): Boolean = _status.value is LicenseStatus.Active

    private fun generateRequestId(): String {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
        return "REQ-$suffix"
    }
}
