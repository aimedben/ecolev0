package com.example.security

import java.security.MessageDigest

enum class AdminPinUpdateResult {
    SUCCESS,
    TOO_SHORT,
    MISMATCH,
    WRONG_CURRENT_PIN
}

object AdminPinHasher {
    const val MIN_ADMIN_PIN_LENGTH = 4
    private const val HASH_DOMAIN_SALT = "ecole_horizon_admin_pin_v1:"

    fun normalizePin(pin: String): String = pin.trim()

    fun isValidNewPin(pin: String): Boolean = normalizePin(pin).length >= MIN_ADMIN_PIN_LENGTH

    fun hashPin(pin: String): String {
        val payload = (HASH_DOMAIN_SALT + normalizePin(pin)).toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(payload)
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }

    fun matches(candidatePin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        val normalized = normalizePin(candidatePin)
        if (normalized.isEmpty()) return false
        val candidateBytes = hashPin(normalized).toByteArray(Charsets.UTF_8)
        val storedBytes = storedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(candidateBytes, storedBytes)
    }

    fun validateChange(
        isAlreadyConfigured: Boolean,
        storedHash: String,
        currentPin: String,
        newPin: String,
        confirmPin: String
    ): AdminPinUpdateResult {
        if (isAlreadyConfigured && !matches(currentPin, storedHash)) {
            return AdminPinUpdateResult.WRONG_CURRENT_PIN
        }
        if (!isValidNewPin(newPin)) {
            return AdminPinUpdateResult.TOO_SHORT
        }
        if (normalizePin(newPin) != normalizePin(confirmPin)) {
            return AdminPinUpdateResult.MISMATCH
        }
        return AdminPinUpdateResult.SUCCESS
    }
}
