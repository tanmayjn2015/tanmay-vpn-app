package com.example.auth

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic password hashing and input validation utilities for TANMAY VPN accounts.
 * Uses PBKDF2WithHmacSHA256 with a 128-bit random salt and constant-time digest verification.
 */
object AuthCrypto {

  private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
  private const val ITERATIONS = 120_000
  private const val KEY_LENGTH_BITS = 256
  private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
  private val secureRandom = SecureRandom()

  fun normalizeEmail(raw: String): String = raw.trim().lowercase()

  fun validateDisplayName(raw: String): String? {
    val clean = raw.trim()
    return when {
      clean.length < 2 -> "Enter your full name (at least 2 characters)."
      clean.length > 48 -> "Name must be 48 characters or fewer."
      else -> null
    }
  }

  fun validateEmail(raw: String): String? {
    val normalized = normalizeEmail(raw)
    return when {
      normalized.isBlank() -> "Email address is required."
      !EMAIL_REGEX.matches(normalized) -> "Enter a valid email address (e.g. name@domain.com)."
      else -> null
    }
  }

  fun validatePassword(password: String): String? {
    return when {
      password.length < 8 -> "Password must be at least 8 characters long."
      !password.any { it.isLetter() } -> "Password must include at least one letter."
      !password.any { it.isDigit() } -> "Password must include at least one number."
      else -> null
    }
  }

  fun generateSaltHex(byteLength: Int = 16): String {
    val bytes = ByteArray(byteLength)
    secureRandom.nextBytes(bytes)
    return bytes.toHex()
  }

  fun hashPassword(password: String, saltHex: String): String {
    val saltBytes = saltHex.hexToBytes()
    val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
      factory.generateSecret(spec).encoded.toHex()
    } finally {
      spec.clearPassword()
    }
  }

  fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
    if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
    val candidateBytes = hashPassword(password, saltHex).hexToBytes()
    val expectedBytes = expectedHashHex.hexToBytes()
    return MessageDigest.isEqual(candidateBytes, expectedBytes)
  }

  private fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }

  private fun String.hexToBytes(): ByteArray {
    if (length % 2 != 0) return ByteArray(0)
    return ByteArray(length / 2) { idx ->
      val hi = Character.digit(this[idx * 2], 16)
      val lo = Character.digit(this[idx * 2 + 1], 16)
      if (hi == -1 || lo == -1) return ByteArray(0)
      ((hi shl 4) or lo).toByte()
    }
  }
}
