package com.example.licensing

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface LicenseRecordStore {
    fun load(): StoredLicenseRecord?
    fun save(record: StoredLicenseRecord)
    fun clear()
}

/**
 * Stocke la licence vérifiée dans le stockage privé de l'application (`filesDir`),
 * chiffrée via Android Keystore AES-256-GCM pour protéger l'intégrité locale.
 */
class EncryptedFileLicenseStore(
    private val context: Context
) : LicenseRecordStore {

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    private val licenseFile: File
        get() = File(context.filesDir, LICENSE_FILE_NAME)

    @Synchronized
    override fun load(): StoredLicenseRecord? {
        val file = licenseFile
        if (!file.exists()) return null
        return runCatching {
            val encoded = file.readText(Charsets.UTF_8).trim()
            val parts = encoded.split(":")
            if (parts.size != 3 || parts[0] != FORMAT_PREFIX) return@runCatching null
            val iv = Base64Codec.decode(parts[1])
            val cipherBytes = Base64Codec.decode(parts[2])
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(cipherBytes).toString(Charsets.UTF_8)
            json.decodeFromString<StoredLicenseRecord>(plain)
        }.getOrNull()
    }

    @Synchronized
    override fun save(record: StoredLicenseRecord) {
        val plain = json.encodeToString(record).toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plain)
        val envelope = "$FORMAT_PREFIX:${Base64Codec.encode(iv)}:${Base64Codec.encode(cipherBytes)}"

        val tempFile = File(context.filesDir, "$LICENSE_FILE_NAME.tmp")
        tempFile.writeText(envelope, Charsets.UTF_8)
        if (!tempFile.renameTo(licenseFile)) {
            licenseFile.writeText(envelope, Charsets.UTF_8)
            tempFile.delete()
        }
    }

    @Synchronized
    override fun clear() {
        if (licenseFile.exists()) {
            licenseFile.delete()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(STORAGE_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val spec = KeyGenParameterSpec.Builder(
            STORAGE_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val LICENSE_FILE_NAME = "aimed_code_license.dat"
        private const val STORAGE_KEY_ALIAS = "aimed_code_license_storage_v1"
        private const val FORMAT_PREFIX = "AC1"
        private const val AES_GCM = "AES/GCM/NoPadding"
    }
}
