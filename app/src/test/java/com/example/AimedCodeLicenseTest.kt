package com.example

import com.example.licensing.ActivationOutcome
import com.example.licensing.AimedCodeConstants
import com.example.licensing.AimedCodeLicenseManager
import com.example.licensing.AimedCodeLicenseVerifier
import com.example.licensing.AndroidKeyStoreDeviceKeyProvider
import com.example.licensing.CalculatorEvaluator
import com.example.licensing.DeviceKeyProvider
import com.example.licensing.DynamicActivationCode
import com.example.licensing.Iso8601UtcTimestamp
import com.example.licensing.LicenseFailureReason
import com.example.licensing.LicenseRecordStore
import com.example.licensing.LicenseStatus
import com.example.licensing.LicenseType
import com.example.licensing.Rfc8785Canonicalizer
import com.example.licensing.SignedLicensePayload
import com.example.licensing.StoredLicenseRecord
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.Calendar
import java.util.TimeZone

class AimedCodeLicenseTest {

    private val json = Json { prettyPrint = false }
    private val targetPackage = AimedCodeConstants.OFFICIAL_APP_ID

    private class InMemoryDeviceKeyProvider(
        private val keyPair: KeyPair = generateEcKeyPair(),
        var privateKeyAvailable: Boolean = true,
        var corruptChallengeSignature: Boolean = false
    ) : DeviceKeyProvider {
        override fun getOrCreatePublicKeyBase64(): String =
            Base64.getEncoder().encodeToString(keyPair.public.encoded)

        override fun getPublicKeyFingerprint(): String =
            AndroidKeyStoreDeviceKeyProvider.computeSha256Hex(keyPair.public.encoded)

        override fun signChallenge(challenge: ByteArray): ByteArray {
            if (corruptChallengeSignature) return ByteArray(64) { 0x5A }
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initSign(keyPair.private)
            sig.update(challenge)
            return sig.sign()
        }

        override fun verifyChallenge(challenge: ByteArray, signature: ByteArray): Boolean =
            runCatching {
                val sig = Signature.getInstance("SHA256withECDSA")
                sig.initVerify(keyPair.public)
                sig.update(challenge)
                sig.verify(signature)
            }.getOrDefault(false)

        override fun hasPrivateKey(): Boolean = privateKeyAvailable
    }

    private class InMemoryLicenseStore : LicenseRecordStore {
        var stored: StoredLicenseRecord? = null
        override fun load(): StoredLicenseRecord? = stored
        override fun save(record: StoredLicenseRecord) {
            stored = record
        }
        override fun clear() {
            stored = null
        }
    }

    companion object {
        fun generateEcKeyPair(): KeyPair {
            val gen = KeyPairGenerator.getInstance("EC")
            gen.initialize(ECGenParameterSpec("secp256r1"))
            return gen.generateKeyPair()
        }
    }

    private fun buildManagerEnvelopeJson(
        licenseJsonObj: JsonObject,
        authorityKeyPair: KeyPair,
        algorithm: String = AimedCodeConstants.REQUIRED_ALGORITHM,
        includeIssuerFp: Boolean = true
    ): String {
        val canonicalLicense = Rfc8785Canonicalizer.canonicalize(licenseJsonObj)
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(authorityKeyPair.private)
        signer.update(canonicalLicense.toByteArray(Charsets.UTF_8))
        val sigB64 = Base64.getEncoder().encodeToString(signer.sign())
        val issuerFp = AndroidKeyStoreDeviceKeyProvider.computeSha256Hex(authorityKeyPair.public.encoded)

        val issuerLine = if (includeIssuerFp) {
            "\"issuerKeyFingerprint\": \"$issuerFp\","
        } else {
            ""
        }
        return """
            {
              "algorithm": "$algorithm",
              $issuerLine
              "license": $canonicalLicense,
              "signature": "$sigB64"
            }
        """.trimIndent()
    }

    private fun makeLicenseJsonObj(
        clientId: String = "AC-CLIENT-0001-XXXX",
        clientName: String = "École Horizon",
        deviceKeyFingerprint: String,
        issuedAtIso: String,
        expiresAtIso: String?,
        licenseId: String = "AC-LIC-20261205-0001-XXXX",
        licenseType: String = "ANNUAL",
        packageName: String = targetPackage,
        protocolVersion: Int = 1
    ): JsonObject = JsonObject(
        mapOf(
            "licenseType" to JsonPrimitive(licenseType),
            "packageName" to JsonPrimitive(packageName),
            "clientId" to JsonPrimitive(clientId),
            "clientName" to JsonPrimitive(clientName),
            "deviceKeyFingerprint" to JsonPrimitive(deviceKeyFingerprint),
            "expiresAt" to (expiresAtIso?.let { JsonPrimitive(it) } ?: JsonNull),
            "issuedAt" to JsonPrimitive(issuedAtIso),
            "licenseId" to JsonPrimitive(licenseId),
            "protocolVersion" to JsonPrimitive(protocolVersion)
        )
    )

    private fun createManager(
        deviceProvider: DeviceKeyProvider,
        store: LicenseRecordStore,
        authorityKeyPair: KeyPair,
        timeZone: TimeZone = TimeZone.getTimeZone("UTC"),
        nowMillis: () -> Long
    ): AimedCodeLicenseManager {
        val verifier = AimedCodeLicenseVerifier(
            deviceKeyProvider = deviceProvider,
            officialPublicKeyProvider = { authorityKeyPair.public },
            nowProvider = nowMillis
        )
        return AimedCodeLicenseManager(
            expectedPackageName = targetPackage,
            deviceKeyProvider = deviceProvider,
            licenseStore = store,
            verifier = verifier,
            nowProvider = nowMillis,
            timeZoneProvider = { timeZone }
        )
    }

    private fun localEpochMs(
        year: Int,
        month1Based: Int,
        day: Int,
        hour24: Int,
        minute: Int,
        second: Int = 0,
        timeZone: TimeZone = TimeZone.getTimeZone("Africa/Algiers")
    ): Long = Calendar.getInstance(timeZone).apply {
        set(year, month1Based - 1, day, hour24, minute, second)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun embeddedOfficialPublicKeyDecodesAsEcKey() {
        val pub: PublicKey = AimedCodeLicenseVerifier.decodeOfficialPublicKey(
            AimedCodeConstants.OFFICIAL_PUBLIC_KEY_SPKI_B64
        )
        assertEquals("EC", pub.algorithm)
    }

    @Test
    fun activationRequestContainsExactFiveStrictFieldsWithIntegerProtocolVersion1() {
        val device = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val manager = createManager(device, store, authority) { 1_750_000_000_000L }

        val req = manager.generateActivationRequest("REQ-123456")
        assertEquals("REQ-123456", req.requestId)
        assertEquals("com.aimed.ecolehorizon", req.appId)
        assertEquals(device.getOrCreatePublicKeyBase64(), req.devicePublicKey)
        assertEquals(device.getPublicKeyFingerprint(), req.deviceKeyFingerprint)
        assertEquals(1, req.protocolVersion)

        val encodedJson = manager.encodeActivationRequestJson(req)
        val obj = json.parseToJsonElement(encodedJson).jsonObject
        assertEquals(
            setOf("requestId", "appId", "devicePublicKey", "deviceKeyFingerprint", "protocolVersion"),
            obj.keys
        )
        obj.values.forEach { assertFalse(it is JsonNull) }
        assertEquals("REQ-123456", obj["requestId"]?.jsonPrimitive?.content)
        assertEquals("com.aimed.ecolehorizon", obj["appId"]?.jsonPrimitive?.content)
        assertEquals(device.getOrCreatePublicKeyBase64(), obj["devicePublicKey"]?.jsonPrimitive?.content)

        val decodedPub = Base64.getDecoder().decode(obj["devicePublicKey"]!!.jsonPrimitive.content)
        val computedFp = AndroidKeyStoreDeviceKeyProvider.computeSha256Hex(decodedPub)
        assertEquals(64, computedFp.length)
        assertEquals(computedFp, obj["deviceKeyFingerprint"]?.jsonPrimitive?.content)

        val protocolPrim = obj["protocolVersion"]!!.jsonPrimitive
        assertFalse(protocolPrim.isString)
        assertEquals(1, protocolPrim.intOrNull)
        assertFalse(encodedJson.contains("aistudio", ignoreCase = true))
    }

    @Test
    fun rfc8785CanonicalizerSortsKeysAlphabeticallyPreservesNullAndZeroWhitespace() {
        val obj = makeLicenseJsonObj(
            deviceKeyFingerprint = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
            issuedAtIso = "2026-12-05T09:34:05Z",
            expiresAtIso = null,
            licenseType = "LIFETIME"
        )
        val canonical = Rfc8785Canonicalizer.canonicalize(obj)
        val expected = """{"clientId":"AC-CLIENT-0001-XXXX","clientName":"École Horizon","deviceKeyFingerprint":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","expiresAt":null,"issuedAt":"2026-12-05T09:34:05Z","licenseId":"AC-LIC-20261205-0001-XXXX","licenseType":"LIFETIME","packageName":"com.aimed.ecolehorizon","protocolVersion":1}"""
        assertEquals(expected, canonical)
    }

    @Test
    fun annualLicenseEnvelopeWithIso8601DatesActivatesPersistsAndDetectsExpiryWarning() {
        val device = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val issuedIso = "2026-12-05T09:34:05Z"
        val expiresIso = "2027-12-05T09:34:05Z"
        val issuedMs = Iso8601UtcTimestamp.parseToEpochMs(issuedIso)!!
        var now = issuedMs
        val manager = createManager(device, store, authority) { now }

        val initial = manager.verifyStoredLicense()
        assertTrue(initial is LicenseStatus.Unlicensed)
        assertEquals(LicenseFailureReason.MISSING_LICENSE, (initial as LicenseStatus.Unlicensed).reason)

        // Include colon-separated uppercase fingerprint in license JSON to verify insensitive matching
        val colonUppercaseFp = device.getPublicKeyFingerprint().uppercase().chunked(2).joinToString(":")
        val licenseObj = makeLicenseJsonObj(
            clientName = "École Les Frères Guenini",
            deviceKeyFingerprint = colonUppercaseFp,
            issuedAtIso = issuedIso,
            expiresAtIso = expiresIso,
            licenseType = "ANNUAL"
        )
        val envelopeJson = buildManagerEnvelopeJson(licenseObj, authority)

        val outcome = manager.activateWithLicenseQr(envelopeJson)
        assertTrue(outcome is ActivationOutcome.Success)
        val active = (outcome as ActivationOutcome.Success).activeStatus
        assertEquals(365L, active.daysRemaining)
        assertFalse(active.isExpiringSoon)
        assertNotNull(store.load())

        // Fast forward 355 days -> 10 days remaining -> expiry warning triggers
        now = issuedMs + (355L * AimedCodeConstants.MILLIS_PER_DAY)
        val recheckSoon = manager.verifyStoredLicense()
        assertTrue(recheckSoon is LicenseStatus.Active)
        assertTrue((recheckSoon as LicenseStatus.Active).isExpiringSoon)
        assertEquals(10L, recheckSoon.daysRemaining)

        // Fast forward past expiry (366 days) -> Rejected as EXPIRED
        now = issuedMs + (366L * AimedCodeConstants.MILLIS_PER_DAY)
        val expiredStatus = manager.verifyStoredLicense()
        assertTrue(expiredStatus is LicenseStatus.Unlicensed)
        assertEquals(LicenseFailureReason.EXPIRED, (expiredStatus as LicenseStatus.Unlicensed).reason)
    }

    @Test
    fun lifetimeLicenseWithNullExpiresAtActivatesAndNeverExpires() {
        val device = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val issuedIso = "2026-12-05T09:34:05Z"
        var now = Iso8601UtcTimestamp.parseToEpochMs(issuedIso)!!
        val manager = createManager(device, store, authority) { now }

        val licenseObj = makeLicenseJsonObj(
            clientName = "Cantine El Amir",
            deviceKeyFingerprint = device.getPublicKeyFingerprint(),
            issuedAtIso = issuedIso,
            expiresAtIso = null,
            licenseType = "LIFETIME"
        )
        val envelopeJson = buildManagerEnvelopeJson(licenseObj, authority)

        val outcome = manager.activateWithLicenseQr(envelopeJson)
        assertTrue(outcome is ActivationOutcome.Success)
        val active = (outcome as ActivationOutcome.Success).activeStatus
        assertNull(active.daysRemaining)
        assertFalse(active.isExpiringSoon)

        // 50 years later -> still active
        now += 50L * 365L * AimedCodeConstants.MILLIS_PER_DAY
        val later = manager.verifyStoredLicense()
        assertTrue(later is LicenseStatus.Active)
        assertFalse((later as LicenseStatus.Active).isExpiringSoon)
    }

    @Test
    fun forgedOrTamperedLicenseAndWholeEnvelopeSignatureAreRejected() {
        val device = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val realAuthority = generateEcKeyPair()
        val attackerAuthority = generateEcKeyPair()
        val issuedIso = "2026-12-05T09:34:05Z"
        val now = Iso8601UtcTimestamp.parseToEpochMs(issuedIso)!!
        val manager = createManager(device, store, realAuthority) { now }

        val forgedObj = makeLicenseJsonObj(
            clientName = "Pirate",
            deviceKeyFingerprint = device.getPublicKeyFingerprint(),
            issuedAtIso = issuedIso,
            expiresAtIso = null,
            licenseType = "LIFETIME"
        )
        val forgedEnvelope = buildManagerEnvelopeJson(forgedObj, attackerAuthority)
        val forgedOutcome = manager.activateWithLicenseQr(forgedEnvelope)
        assertTrue(forgedOutcome is ActivationOutcome.Failure)
        assertEquals(LicenseFailureReason.INVALID_SIGNATURE, (forgedOutcome as ActivationOutcome.Failure).reason)
        assertNull(store.load())

        // Genuine signature on licenseObj, then clientName is tampered inside license JSON -> rejected
        val genuineObj = makeLicenseJsonObj(
            clientName = "École A",
            deviceKeyFingerprint = device.getPublicKeyFingerprint(),
            issuedAtIso = issuedIso,
            expiresAtIso = null,
            licenseType = "LIFETIME"
        )
        val genuineEnvelope = buildManagerEnvelopeJson(genuineObj, realAuthority)
        val tamperedEnvelope = genuineEnvelope.replace("École A", "École B")
        val tamperedOutcome = manager.activateWithLicenseQr(tamperedEnvelope)
        assertEquals(LicenseFailureReason.INVALID_SIGNATURE, (tamperedOutcome as ActivationOutcome.Failure).reason)
        assertNull(store.load())
    }

    @Test
    fun wrongPackageWrongDeviceWrongProtocolAndRollbackAreRejected() {
        val device = InMemoryDeviceKeyProvider()
        val otherDevice = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val issuedIso = "2026-12-05T09:34:05Z"
        val expiresIso = "2027-12-05T09:34:05Z"
        var now = Iso8601UtcTimestamp.parseToEpochMs(issuedIso)!!
        val manager = createManager(device, store, authority) { now }

        val wrongPkg = buildManagerEnvelopeJson(
            makeLicenseJsonObj(
                deviceKeyFingerprint = device.getPublicKeyFingerprint(),
                issuedAtIso = issuedIso,
                expiresAtIso = null,
                licenseType = "LIFETIME",
                packageName = "com.other.app"
            ),
            authority
        )
        assertEquals(
            LicenseFailureReason.PACKAGE_MISMATCH,
            (manager.activateWithLicenseQr(wrongPkg) as ActivationOutcome.Failure).reason
        )

        val wrongDev = buildManagerEnvelopeJson(
            makeLicenseJsonObj(
                deviceKeyFingerprint = otherDevice.getPublicKeyFingerprint(),
                issuedAtIso = issuedIso,
                expiresAtIso = null,
                licenseType = "LIFETIME"
            ),
            authority
        )
        assertEquals(
            LicenseFailureReason.DEVICE_MISMATCH,
            (manager.activateWithLicenseQr(wrongDev) as ActivationOutcome.Failure).reason
        )

        val wrongProto = buildManagerEnvelopeJson(
            makeLicenseJsonObj(
                deviceKeyFingerprint = device.getPublicKeyFingerprint(),
                issuedAtIso = issuedIso,
                expiresAtIso = null,
                licenseType = "LIFETIME",
                protocolVersion = 2
            ),
            authority
        )
        assertEquals(
            LicenseFailureReason.UNSUPPORTED_PROTOCOL,
            (manager.activateWithLicenseQr(wrongProto) as ActivationOutcome.Failure).reason
        )

        val validAnnual = buildManagerEnvelopeJson(
            makeLicenseJsonObj(
                deviceKeyFingerprint = device.getPublicKeyFingerprint(),
                issuedAtIso = issuedIso,
                expiresAtIso = expiresIso,
                licenseType = "ANNUAL"
            ),
            authority
        )
        assertTrue(manager.activateWithLicenseQr(validAnnual) is ActivationOutcome.Success)

        now += 10L * AimedCodeConstants.MILLIS_PER_DAY
        assertTrue(manager.verifyStoredLicense() is LicenseStatus.Active)

        now -= 20L * AimedCodeConstants.MILLIS_PER_DAY
        val rollback = manager.verifyStoredLicense()
        assertEquals(LicenseFailureReason.CLOCK_TAMPERED, (rollback as LicenseStatus.Unlicensed).reason)
    }

    @Test
    fun missingKeystorePrivateKeyAndMalformedQrFailClosed() {
        val device = InMemoryDeviceKeyProvider(corruptChallengeSignature = true)
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val issuedIso = "2026-12-05T09:34:05Z"
        val now = Iso8601UtcTimestamp.parseToEpochMs(issuedIso)!!
        val manager = createManager(device, store, authority) { now }

        val valid = buildManagerEnvelopeJson(
            makeLicenseJsonObj(
                deviceKeyFingerprint = device.getPublicKeyFingerprint(),
                issuedAtIso = issuedIso,
                expiresAtIso = null,
                licenseType = "LIFETIME"
            ),
            authority
        )

        val ksOutcome = manager.activateWithLicenseQr(valid)
        assertEquals(LicenseFailureReason.KEYSTORE_POSSESSION_FAILED, (ksOutcome as ActivationOutcome.Failure).reason)

        val badQr = manager.activateWithLicenseQr("not-a-valid-qr-payload")
        assertEquals(LicenseFailureReason.INVALID_FORMAT, (badQr as ActivationOutcome.Failure).reason)
    }

    @Test
    fun calculatorEvaluator_handlesScientificExpressionsAndGuardsInvalidInputs() {
        assertEquals(479_027_813L, CalculatorEvaluator.evaluateToExactLongOrNull("(19+48)*19^2+12!+2026"))
        assertEquals(479_028_174L, CalculatorEvaluator.evaluateToExactLongOrNull("(19+49)×19^2+12!+2026"))
        assertEquals(479_001_600L, CalculatorEvaluator.evaluateToExactLongOrNull("12!"))
        assertEquals(14L, CalculatorEvaluator.evaluateToExactLongOrNull("2(3+4)"))
        assertEquals(24_187L, CalculatorEvaluator.evaluateToExactLongOrNull("(19+48)(19^2)"))
        assertEquals(2L, CalculatorEvaluator.evaluateToExactLongOrNull("8÷4"))
        assertEquals(479_027_813L, CalculatorEvaluator.evaluateToExactLongOrNull("٤٧٩٠٢٧٨١٣"))
        assertEquals("2.5", CalculatorEvaluator.evaluate("5÷2")?.let(CalculatorEvaluator::formatResult))
        assertNull(CalculatorEvaluator.evaluateToExactLongOrNull("5÷2"))
        assertNull(CalculatorEvaluator.evaluate("10÷0"))
        assertNull(CalculatorEvaluator.evaluate("25!"))
        assertNull(CalculatorEvaluator.evaluate("(-3)!"))
        assertNull(CalculatorEvaluator.evaluate("(19+49"))
        assertNull(CalculatorEvaluator.evaluate("9^99"))
    }

    @Test
    fun dynamicActivationCode_matchesSecretEquationAndMinuteToleranceBoundaries() {
        val algiersTz = TimeZone.getTimeZone("Africa/Algiers")
        // 19 décembre 2026 à 19h48 -> (19+48)*19^2 + 12! + 2026 = 479027813
        val dec19At1948 = localEpochMs(2026, 12, 19, 19, 48, 30, algiersTz)
        assertEquals(479_027_813L, DynamicActivationCode.computeForEpochMs(dec19At1948, algiersTz))
        assertTrue(DynamicActivationCode.isValid("479027813", dec19At1948, algiersTz))
        assertTrue(DynamicActivationCode.isValid("(19+48)*19^2+12!+2026", dec19At1948, algiersTz))
        assertTrue(DynamicActivationCode.isValid("  (19+48)×19^2+12!+2026  ", dec19At1948, algiersTz))
        assertTrue(DynamicActivationCode.isValid("٤٧٩٠٢٧٨١٣", dec19At1948, algiersTz))
        assertFalse(DynamicActivationCode.isValid("1937+31-2026", dec19At1948, algiersTz))
        assertFalse(DynamicActivationCode.isValid("80", dec19At1948, algiersTz))
        assertFalse(DynamicActivationCode.isValid("Aimed23ecole2004", dec19At1948, algiersTz))
        assertFalse(DynamicActivationCode.isValid("", dec19At1948, algiersTz))

        // At 19:49 -> current is 479028174, previous minute (19:48 = 479027813) accepted
        val dec19At1949 = localEpochMs(2026, 12, 19, 19, 49, 5, algiersTz)
        assertEquals(479_028_174L, DynamicActivationCode.computeForEpochMs(dec19At1949, algiersTz))
        assertTrue(DynamicActivationCode.isValid("479028174", dec19At1949, algiersTz))
        assertTrue(DynamicActivationCode.isValid("479027813", dec19At1949, algiersTz))
        assertFalse(DynamicActivationCode.isValid("479027452", dec19At1949, algiersTz)) // 2 minutes ago
        assertFalse(DynamicActivationCode.isValid("479028535", dec19At1949, algiersTz)) // future minute

        // Strict mode (tolerance = 0) rejects previous minute
        assertFalse(
            DynamicActivationCode.isValid(
                rawInput = "479027813",
                nowEpochMs = dec19At1949,
                timeZone = algiersTz,
                previousMinuteTolerance = 0
            )
        )

        // New Year midnight rollover: Jan 1 2027 00:00 accepts Dec 31 2026 23:59
        val dec31At2359 = localEpochMs(2026, 12, 31, 23, 59, 50, algiersTz)
        val jan1At0000 = localEpochMs(2027, 1, 1, 0, 0, 5, algiersTz)
        val prevYearCode = DynamicActivationCode.computeForEpochMs(dec31At2359, algiersTz).toString()
        val newYearCode = DynamicActivationCode.computeForEpochMs(jan1At0000, algiersTz).toString()
        assertTrue(DynamicActivationCode.isValid(newYearCode, jan1At0000, algiersTz))
        assertTrue(DynamicActivationCode.isValid(prevYearCode, jan1At0000, algiersTz))
    }

    @Test
    fun activationCode_activatesLifetimeOfflineAndRejectsInvalidExpiredOrFixedCodes() {
        val device = InMemoryDeviceKeyProvider()
        val otherDevice = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val algiersTz = TimeZone.getTimeZone("Africa/Algiers")
        // 19 décembre 2026 à 19h48 -> code attendu = 479027813
        var now = localEpochMs(2026, 12, 19, 19, 48, 15, algiersTz)
        val manager = createManager(device, store, authority, timeZone = algiersTz) { now }

        // Legacy fixed and previous formats must be rejected
        assertEquals(
            LicenseFailureReason.INVALID_ACTIVATION_CODE,
            (manager.activateWithCode("Aimed23ecole2004") as ActivationOutcome.Failure).reason
        )
        assertEquals(
            LicenseFailureReason.INVALID_ACTIVATION_CODE,
            (manager.activateWithCode("1937+31-2026") as ActivationOutcome.Failure).reason
        )
        assertFalse(manager.isLicenseActive())

        // Wrong / expired code (2 minutes earlier -> 479027091) must be rejected
        assertEquals(
            LicenseFailureReason.INVALID_ACTIVATION_CODE,
            (manager.activateWithCode("479027091") as ActivationOutcome.Failure).reason
        )
        assertFalse(manager.isLicenseActive())

        // Valid secret equation expression at 19:48 activates lifetime license
        val validOutcome = manager.activateWithCode("(19+48)*19^2+12!+2026", "École Horizon")
        assertTrue(validOutcome is ActivationOutcome.Success)
        val active = (validOutcome as ActivationOutcome.Success).activeStatus
        assertEquals(LicenseType.LIFETIME, active.record.payload.licenseType)
        assertNull(active.record.payload.expiresAtEpochMs)
        assertNull(active.daysRemaining)
        assertFalse(active.isExpiringSoon)
        assertTrue(manager.isLicenseActive())

        // Remains active after minute changes and even 50 years later
        now += 10L * DynamicActivationCode.MILLIS_PER_MINUTE
        assertTrue(manager.verifyStoredLicense() is LicenseStatus.Active)
        now += 50L * 365L * AimedCodeConstants.MILLIS_PER_DAY
        val persistedStatus = manager.verifyStoredLicense()
        assertTrue(persistedStatus is LicenseStatus.Active)
        assertNull((persistedStatus as LicenseStatus.Active).daysRemaining)
        assertFalse(persistedStatus.isExpiringSoon)

        // Tampered device fingerprint is still rejected
        val stored = store.load()!!
        val tamperedDeviceRecord = stored.copy(
            payload = stored.payload.copy(
                publicKeyFingerprint = otherDevice.getPublicKeyFingerprint()
            )
        )
        store.save(tamperedDeviceRecord)
        val rejected = manager.verifyStoredLicense()
        assertEquals(LicenseFailureReason.DEVICE_MISMATCH, (rejected as LicenseStatus.Unlicensed).reason)
    }

    @Test
    fun activationCode_acceptsPreviousMinuteWithinOneMinuteTolerance() {
        val device = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val algiersTz = TimeZone.getTimeZone("Africa/Algiers")
        // User computed 479027813 at 19:48 and pressed '=' at 19:49:03
        val now = localEpochMs(2026, 12, 19, 19, 49, 3, algiersTz)
        val manager = createManager(device, store, authority, timeZone = algiersTz) { now }

        val outcome = manager.activateWithCode("479027813", "École Horizon")
        assertTrue(outcome is ActivationOutcome.Success)
        assertTrue(manager.isLicenseActive())
    }

    @Test
    fun arbitraryKeyOrderInPrettyPrintedManagerEnvelopeStillVerifiesViaRfc8785() {
        val device = InMemoryDeviceKeyProvider()
        val store = InMemoryLicenseStore()
        val authority = generateEcKeyPair()
        val issuedIso = "2026-12-05T09:34:05Z"
        val expiresIso = "2027-12-05T09:34:05Z"
        val now = Iso8601UtcTimestamp.parseToEpochMs(issuedIso)!!
        val manager = createManager(device, store, authority) { now }

        val canonicalLicenseObj = makeLicenseJsonObj(
            clientId = "AC-CLIENT-0001-9988",
            clientName = "Cantine École Horizon",
            deviceKeyFingerprint = device.getPublicKeyFingerprint(),
            issuedAtIso = issuedIso,
            expiresAtIso = expiresIso,
            licenseId = "AC-LIC-20261205-0001-9988",
            licenseType = "ANNUAL",
            packageName = "com.aimed.ecolehorizon",
            protocolVersion = 1
        )
        val canonicalMsg = Rfc8785Canonicalizer.canonicalize(canonicalLicenseObj)
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(authority.private)
        signer.update(canonicalMsg.toByteArray(Charsets.UTF_8))
        val sigB64 = Base64.getEncoder().encodeToString(signer.sign())
        val issuerFp = AndroidKeyStoreDeviceKeyProvider.computeSha256Hex(authority.public.encoded)

        // Deliberately unsorted pretty JSON with whitespace and BOM
        val unsortedPrettyResponse = "\uFEFF" + """
            {
              "signature": "$sigB64",
              "algorithm": "ECDSA_P256_SHA256",
              "issuerKeyFingerprint": "$issuerFp",
              "license": {
                "protocolVersion": 1,
                "packageName": "com.aimed.ecolehorizon",
                "licenseType": "ANNUAL",
                "licenseId": "AC-LIC-20261205-0001-9988",
                "issuedAt": "$issuedIso",
                "expiresAt": "$expiresIso",
                "deviceKeyFingerprint": "${device.getPublicKeyFingerprint()}",
                "clientName": "Cantine École Horizon",
                "clientId": "AC-CLIENT-0001-9988"
              }
            }
        """.trimIndent()

        val outcome = manager.activateWithLicenseQr(unsortedPrettyResponse)
        assertTrue(outcome is ActivationOutcome.Success)
        assertEquals("Cantine École Horizon", (outcome as ActivationOutcome.Success).activeStatus.record.payload.customerName)
    }
}
