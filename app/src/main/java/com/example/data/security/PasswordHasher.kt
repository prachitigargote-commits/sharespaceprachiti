package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic password hashing and input validation for local Room authentication.
 * Uses PBKDF2WithHmacSHA256 with a unique 16-byte random salt per user and constant-time comparison.
 * Seeded showcase profiles that are not meant for direct login store an explicit locked marker.
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    const val LOCKED_ACCOUNT_HASH = "LOCKED_NO_LOGIN"

    private val secureRandom = SecureRandom()
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun hashPassword(password: CharArray): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = deriveKey(password, salt, ITERATIONS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "pbkdf2_sha256$$ITERATIONS$$saltB64$$hashB64"
    }

    fun verifyPassword(password: CharArray, stored: String): Boolean {
        if (stored == LOCKED_ACCOUNT_HASH || stored.isBlank()) return false
        val parts = stored.split('$')
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        return try {
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expected = Base64.decode(parts[3], Base64.NO_WRAP)
            val actual = deriveKey(password, salt, iterations)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun validatePasswordStrength(password: String): String? {
        if (password.length < 8) return "Password must be at least 8 characters long."
        if (!password.any { it.isLetter() } || !password.any { it.isDigit() }) {
            return "Password must include both letters and numbers."
        }
        return null
    }

    fun sanitizeInput(value: String, maxLen: Int): String =
        value.trim().take(maxLen)

    fun generateResetCode(): String {
        val num = 100000 + secureRandom.nextInt(900000)
        return num.toString()
    }
}
