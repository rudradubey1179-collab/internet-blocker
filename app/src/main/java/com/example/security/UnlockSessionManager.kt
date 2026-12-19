package com.example.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds strictly in-memory unlock session state (default 30s).
 * Cleared immediately when the app leaves foreground or the screen locks.
 */
class UnlockSessionManager(
    private val sessionDurationMillis: Long = DEFAULT_SESSION_DURATION_MILLIS,
    private val bypassDurationMillis: Long = DEFAULT_BYPASS_DURATION_MILLIS,
    private val elapsedClockMillis: () -> Long = { android.os.SystemClock.elapsedRealtime() }
) {
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Volatile
    private var unlockExpiresAtMillis: Long = 0L

    private val temporaryAppBypass = ConcurrentHashMap<String, Long>()

    fun grantSession() {
        unlockExpiresAtMillis = elapsedClockMillis() + sessionDurationMillis
        _isUnlocked.value = true
    }

    fun isSessionActive(): Boolean {
        if (!_isUnlocked.value) return false
        val active = elapsedClockMillis() < unlockExpiresAtMillis
        if (!active) {
            clearSession()
        }
        return active
    }

    fun remainingSessionMillis(): Long {
        if (!isSessionActive()) return 0L
        return (unlockExpiresAtMillis - elapsedClockMillis()).coerceAtLeast(0L)
    }

    fun clearSession() {
        unlockExpiresAtMillis = 0L
        _isUnlocked.value = false
    }

    fun grantTemporaryAppBypass(packageName: String) {
        temporaryAppBypass[packageName] = elapsedClockMillis() + bypassDurationMillis
    }

    fun isAppTemporarilyBypassed(packageName: String): Boolean {
        val until = temporaryAppBypass[packageName] ?: return false
        val active = elapsedClockMillis() < until
        if (!active) {
            temporaryAppBypass.remove(packageName)
        }
        return active
    }

    fun clearAppBypasses() {
        temporaryAppBypass.clear()
    }

    fun clearAll() {
        clearSession()
        clearAppBypasses()
    }

    companion object {
        const val DEFAULT_SESSION_DURATION_MILLIS = 30_000L
        const val DEFAULT_BYPASS_DURATION_MILLIS = 300_000L // 5 min optional temporary app bypass
    }
}
