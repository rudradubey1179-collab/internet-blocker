package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hashes and verifies user PINs using PBKDF2WithHmacSHA256 with a cryptographically random
 * 16-byte salt and constant-time equality check. Never stores plaintext or reversible PINs.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    const val DEFAULT_ITERATIONS = 120_000

    private val secureRandom = SecureRandom()

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        return salt
    }

    fun hashPin(
        pin: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS
    ): ByteArray {
        val spec = PBEKeySpec(pin, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPin(
        candidatePin: String,
        expectedHash: ByteArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS
    ): Boolean {
        val chars = candidatePin.toCharArray()
        return try {
            val candidateHash = hashPin(chars, salt, iterations)
            try {
                MessageDigest.isEqual(candidateHash, expectedHash)
            } finally {
                candidateHash.fill(0)
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    fun decode(encoded: String): ByteArray = Base64.getDecoder().decode(encoded)
}
