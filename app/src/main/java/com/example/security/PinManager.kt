package com.example.security

import kotlin.math.min

sealed class PinVerificationResult {
    data object Success : PinVerificationResult()
    data class Failed(val remainingBeforeCooldown: Int) : PinVerificationResult()
    data class Cooldown(val remainingMillis: Long) : PinVerificationResult()
    data object NotConfigured : PinVerificationResult()
}

/**
 * Manages PIN lifecycle (4-6 digits), PBKDF2 verification, and exponential cooldown backoff.
 * Cooldown schedule:
 *  - 1..4 failures: no cooldown
 *  - 5 failures: 30s
 *  - 6 failures: 60s
 *  - 7 failures: 120s
 *  - 8 failures: 240s
 *  - 9 failures: 480s
 *  - 10+ failures: capped at 15 min (900s)
 */
class PinManager(
    private val store: PinStore,
    private val iterations: Int = PinHasher.DEFAULT_ITERATIONS,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    fun isPinConfigured(): Boolean = store.loadPinRecord() != null

    fun configuredPinLength(): Int = store.loadPinRecord()?.pinLength ?: DEFAULT_PIN_LENGTH

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it.isDigit() }

    fun setPin(pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val salt = PinHasher.generateSalt()
        val chars = pin.toCharArray()
        val hash = try {
            PinHasher.hashPin(chars, salt, iterations)
        } finally {
            chars.fill('\u0000')
        }
        store.savePinRecord(
            StoredPinRecord(
                hashBase64 = PinHasher.encode(hash),
                saltBase64 = PinHasher.encode(salt),
                iterations = iterations,
                pinLength = pin.length
            )
        )
        hash.fill(0)
        salt.fill(0)
        store.saveFailedAttempts(0)
        store.saveCooldownUntilMillis(0L)
        return true
    }

    fun getRemainingCooldownMillis(): Long {
        val until = store.loadCooldownUntilMillis()
        if (until <= 0L) return 0L
        val remaining = until - clockMillis()
        if (remaining <= 0L) {
            store.saveCooldownUntilMillis(0L)
            return 0L
        }
        return remaining
    }

    fun verifyPin(candidate: String): PinVerificationResult {
        val record = store.loadPinRecord() ?: return PinVerificationResult.NotConfigured
        val activeCooldown = getRemainingCooldownMillis()
        if (activeCooldown > 0L) {
            return PinVerificationResult.Cooldown(activeCooldown)
        }

        val expectedHash = PinHasher.decode(record.hashBase64)
        val salt = PinHasher.decode(record.saltBase64)
        val matches = PinHasher.verifyPin(candidate, expectedHash, salt, record.iterations)
        expectedHash.fill(0)
        salt.fill(0)

        return if (matches) {
            store.saveFailedAttempts(0)
            store.saveCooldownUntilMillis(0L)
            PinVerificationResult.Success
        } else {
            val attempts = store.loadFailedAttempts() + 1
            store.saveFailedAttempts(attempts)
            val cooldownDuration = computeCooldownMillis(attempts)
            if (cooldownDuration > 0L) {
                val until = clockMillis() + cooldownDuration
                store.saveCooldownUntilMillis(until)
                PinVerificationResult.Cooldown(cooldownDuration)
            } else {
                PinVerificationResult.Failed(
                    remainingBeforeCooldown = (COOLDOWN_THRESHOLD - attempts).coerceAtLeast(0)
                )
            }
        }
    }

    fun isFirewallDesired(): Boolean = store.loadFirewallEnabled()

    fun setFirewallDesired(enabled: Boolean) {
        store.saveFirewallEnabled(enabled)
    }

    companion object {
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 6
        const val DEFAULT_PIN_LENGTH = 4
        const val COOLDOWN_THRESHOLD = 5
        private const val BASE_COOLDOWN_MILLIS = 30_000L
        private const val MAX_COOLDOWN_MILLIS = 900_000L

        fun computeCooldownMillis(failedAttempts: Int): Long {
            if (failedAttempts < COOLDOWN_THRESHOLD) return 0L
            val exponent = (failedAttempts - COOLDOWN_THRESHOLD).coerceAtMost(6)
            val scaled = BASE_COOLDOWN_MILLIS shl exponent
            return min(scaled, MAX_COOLDOWN_MILLIS)
        }
    }
}
