package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordHashRecord(
    val salt: String,
    val hash: String
)

object PasswordHasher {
    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private val secureRandom = SecureRandom()

    fun hashPassword(password: String): PasswordHashRecord {
        val saltBytes = ByteArray(16)
        secureRandom.nextBytes(saltBytes)
        val derived = deriveKey(password, saltBytes)
        return PasswordHashRecord(
            salt = saltBytes.toHexString(),
            hash = derived.toHexString()
        )
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        return try {
            val saltBytes = saltHex.hexToByteArray()
            val expectedBytes = expectedHashHex.hexToByteArray()
            val actualBytes = deriveKey(password, saltBytes)
            MessageDigest.isEqual(expectedBytes, actualBytes)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    private fun String.hexToByteArray(): ByteArray {
        require(length % 2 == 0)
        return ByteArray(length / 2) { index ->
            substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }
}
