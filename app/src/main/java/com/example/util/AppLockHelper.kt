package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom

data class LockTimeoutOption(
    val seconds: Int,
    val label: String
)

object AppLockHelper {
    const val PIN_LENGTH = 4
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_SECONDS = 30

    val TIMEOUT_OPTIONS: List<LockTimeoutOption> = listOf(
        LockTimeoutOption(0, "Immediately"),
        LockTimeoutOption(30, "After 30 sec"),
        LockTimeoutOption(60, "After 1 min"),
        LockTimeoutOption(300, "After 5 min")
    )

    fun timeoutLabel(seconds: Int): String {
        return TIMEOUT_OPTIONS.firstOrNull { it.seconds == seconds }?.label
            ?: if (seconds <= 0) "Immediately" else "After ${seconds}s"
    }

    fun isValidPin(pin: String): Boolean {
        return pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }
    }

    fun hashPin(pin: String): String {
        require(isValidPin(pin)) { "PIN must be exactly $PIN_LENGTH digits." }
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val digest = computeHash(salt, pin)
        return "${toHex(salt)}:${toHex(digest)}"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (!isValidPin(pin) || storedHash.isBlank()) return false
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = fromHex(parts[0])
            val expected = fromHex(parts[1])
            val actual = computeHash(salt, pin)
            MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun computeHash(salt: ByteArray, pin: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        return md.digest(pin.toByteArray(Charsets.UTF_8))
    }

    private fun toHex(bytes: ByteArray): String =
        bytes.joinToString(separator = "") { "%02x".format(it) }

    private fun fromHex(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "Invalid hex length" }
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
