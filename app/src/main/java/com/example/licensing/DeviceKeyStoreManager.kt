package com.example.licensing

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Locale

interface DeviceKeyProvider {
    fun getOrCreatePublicKeyBase64(): String
    fun getPublicKeyFingerprint(): String
    fun signChallenge(challenge: ByteArray): ByteArray
    fun verifyChallenge(challenge: ByteArray, signature: ByteArray): Boolean
    fun hasPrivateKey(): Boolean
}

class AndroidKeyStoreDeviceKeyProvider(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : DeviceKeyProvider {

    @Synchronized
    private fun getOrCreateKeyEntry(): KeyStore.PrivateKeyEntry {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(keyAlias, null) as? KeyStore.PrivateKeyEntry
        if (existing != null) {
            return existing
        }

        val generator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(false)
            .build()

        generator.initialize(spec)
        generator.generateKeyPair()

        return keyStore.getEntry(keyAlias, null) as KeyStore.PrivateKeyEntry
    }

    override fun getOrCreatePublicKeyBase64(): String {
        val entry = getOrCreateKeyEntry()
        val encoded = entry.certificate.publicKey.encoded
        return Base64Codec.encode(encoded)
    }

    override fun getPublicKeyFingerprint(): String {
        val encoded = getOrCreateKeyEntry().certificate.publicKey.encoded
        return computeSha256Hex(encoded)
    }

    override fun signChallenge(challenge: ByteArray): ByteArray {
        val entry = getOrCreateKeyEntry()
        val sig = Signature.getInstance(SIGNATURE_ALGORITHM)
        sig.initSign(entry.privateKey)
        sig.update(challenge)
        return sig.sign()
    }

    override fun verifyChallenge(challenge: ByteArray, signature: ByteArray): Boolean =
        runCatching {
            val entry = getOrCreateKeyEntry()
            val sig = Signature.getInstance(SIGNATURE_ALGORITHM)
            sig.initVerify(entry.certificate.publicKey)
            sig.update(challenge)
            sig.verify(signature)
        }.getOrDefault(false)

    override fun hasPrivateKey(): Boolean = runCatching {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getKey(keyAlias, null) is PrivateKey
    }.getOrDefault(false)

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "aimed_code_device_key_v1"
        private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"

        fun computeSha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString("") { b ->
                "%02x".format(Locale.ROOT, b.toInt() and 0xFF)
            }
        }
    }
}
