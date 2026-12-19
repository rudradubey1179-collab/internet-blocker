package com.example.security

import android.content.Context
import android.content.SharedPreferences

data class StoredPinRecord(
    val hashBase64: String,
    val saltBase64: String,
    val iterations: Int,
    val pinLength: Int
)

interface PinStore {
    fun loadPinRecord(): StoredPinRecord?
    fun savePinRecord(record: StoredPinRecord)
    fun loadFailedAttempts(): Int
    fun saveFailedAttempts(attempts: Int)
    fun loadCooldownUntilMillis(): Long
    fun saveCooldownUntilMillis(timestampMillis: Long)
    fun loadFirewallEnabled(): Boolean
    fun saveFirewallEnabled(enabled: Boolean)
}

/**
 * Persists PIN hash/salt/cooldown state encrypted with Android Keystore AES-GCM.
 * Uses SharedPreferences strictly as an opaque ciphertext container (no plaintext values).
 */
class EncryptedPinStore(
    context: Context,
    private val cipher: SecretCipher = AndroidKeystoreCipher()
) : PinStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadPinRecord(): StoredPinRecord? {
        val raw = prefs.getString(KEY_PIN_RECORD, null) ?: return null
        val decrypted = cipher.decrypt(raw) ?: return null
        val parts = decrypted.split("|")
        if (parts.size != 4) return null
        val iterations = parts[2].toIntOrNull() ?: return null
        val pinLength = parts[3].toIntOrNull() ?: return null
        return StoredPinRecord(
            hashBase64 = parts[0],
            saltBase64 = parts[1],
            iterations = iterations,
            pinLength = pinLength
        )
    }

    override fun savePinRecord(record: StoredPinRecord) {
        val serialized = "${record.hashBase64}|${record.saltBase64}|${record.iterations}|${record.pinLength}"
        prefs.edit().putString(KEY_PIN_RECORD, cipher.encrypt(serialized)).commit()
    }

    override fun loadFailedAttempts(): Int {
        val raw = prefs.getString(KEY_FAILED_ATTEMPTS, null) ?: return 0
        return cipher.decrypt(raw)?.toIntOrNull() ?: 0
    }

    override fun saveFailedAttempts(attempts: Int) {
        prefs.edit().putString(KEY_FAILED_ATTEMPTS, cipher.encrypt(attempts.toString())).commit()
    }

    override fun loadCooldownUntilMillis(): Long {
        val raw = prefs.getString(KEY_COOLDOWN_UNTIL, null) ?: return 0L
        return cipher.decrypt(raw)?.toLongOrNull() ?: 0L
    }

    override fun saveCooldownUntilMillis(timestampMillis: Long) {
        prefs.edit().putString(KEY_COOLDOWN_UNTIL, cipher.encrypt(timestampMillis.toString())).commit()
    }

    override fun loadFirewallEnabled(): Boolean {
        val raw = prefs.getString(KEY_FIREWALL_ENABLED, null) ?: return false
        return cipher.decrypt(raw)?.toBooleanStrictOrNull() ?: false
    }

    override fun saveFirewallEnabled(enabled: Boolean) {
        prefs.edit().putString(KEY_FIREWALL_ENABLED, cipher.encrypt(enabled.toString())).commit()
    }

    companion object {
        private const val PREFS_NAME = "ward_secure_vault"
        private const val KEY_PIN_RECORD = "k_pin"
        private const val KEY_FAILED_ATTEMPTS = "k_fail"
        private const val KEY_COOLDOWN_UNTIL = "k_cool"
        private const val KEY_FIREWALL_ENABLED = "k_fw"
    }
}
