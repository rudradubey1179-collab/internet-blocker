package com.example

import com.example.security.PinHasher
import com.example.security.PinManager
import com.example.security.PinStore
import com.example.security.PinVerificationResult
import com.example.security.StoredPinRecord
import com.example.security.UnlockSessionManager
import com.example.ui.screens.formatCooldownTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryPinStore : PinStore {
    var record: StoredPinRecord? = null
    var failures: Int = 0
    var cooldownUntil: Long = 0L
    var firewallEnabled: Boolean = false

    override fun loadPinRecord(): StoredPinRecord? = record
    override fun savePinRecord(record: StoredPinRecord) {
        this.record = record
    }

    override fun loadFailedAttempts(): Int = failures
    override fun saveFailedAttempts(attempts: Int) {
        failures = attempts
    }

    override fun loadCooldownUntilMillis(): Long = cooldownUntil
    override fun saveCooldownUntilMillis(timestampMillis: Long) {
        cooldownUntil = timestampMillis
    }

    override fun loadFirewallEnabled(): Boolean = firewallEnabled
    override fun saveFirewallEnabled(enabled: Boolean) {
        firewallEnabled = enabled
    }
}

class PinManagerTest {

    @Test
    fun `hasher uses unique random salts and verifies matching pins only`() {
        val saltA = PinHasher.generateSalt()
        val saltB = PinHasher.generateSalt()
        assertFalse(saltA.contentEquals(saltB))

        val hashA = PinHasher.hashPin("4829".toCharArray(), saltA, iterations = 1_000)
        val hashB = PinHasher.hashPin("4829".toCharArray(), saltB, iterations = 1_000)
        assertNotEquals(PinHasher.encode(hashA), PinHasher.encode(hashB))

        assertTrue(PinHasher.verifyPin("4829", hashA, saltA, iterations = 1_000))
        assertFalse(PinHasher.verifyPin("4820", hashA, saltA, iterations = 1_000))
    }

    @Test
    fun `pin format enforces 4 to 6 digits`() {
        val manager = PinManager(InMemoryPinStore(), iterations = 1_000)
        assertFalse(manager.setPin("123"))
        assertFalse(manager.setPin("1234567"))
        assertFalse(manager.setPin("12a4"))
        assertTrue(manager.setPin("1234"))
        assertTrue(manager.setPin("12345"))
        assertTrue(manager.setPin("123456"))
    }

    @Test
    fun `stored pin record never holds plaintext pin`() {
        val store = InMemoryPinStore()
        val manager = PinManager(store, iterations = 1_000)
        assertTrue(manager.setPin("904218"))

        val record = store.record!!
        assertFalse(record.hashBase64.contains("904218"))
        assertFalse(record.saltBase64.contains("904218"))
        assertEquals(6, record.pinLength)
        assertTrue(manager.verifyPin("904218") is PinVerificationResult.Success)
        assertTrue(manager.verifyPin("111111") is PinVerificationResult.Failed)
    }

    @Test
    fun `exponential cooldown backoff triggers at 5 failures and scales up`() {
        var now = 10_000L
        val store = InMemoryPinStore()
        val manager = PinManager(store, iterations = 1_000, clockMillis = { now })
        manager.setPin("1357")

        // First 4 failures produce Failed with countdown before cooldown
        for (attempt in 1..4) {
            val result = manager.verifyPin("0000")
            assertTrue(result is PinVerificationResult.Failed)
            assertEquals(5 - attempt, (result as PinVerificationResult.Failed).remainingBeforeCooldown)
        }

        // 5th failure triggers 30s cooldown
        val fifth = manager.verifyPin("0000")
        assertTrue(fifth is PinVerificationResult.Cooldown)
        assertEquals(30_000L, (fifth as PinVerificationResult.Cooldown).remainingMillis)

        // Correct PIN while cooled down must still be rejected
        assertTrue(manager.verifyPin("1357") is PinVerificationResult.Cooldown)

        // Advance 30s -> cooldown clears, 6th failure triggers 60s
        now += 30_001L
        assertEquals(0L, manager.getRemainingCooldownMillis())
        val sixth = manager.verifyPin("0000")
        assertTrue(sixth is PinVerificationResult.Cooldown)
        assertEquals(60_000L, (sixth as PinVerificationResult.Cooldown).remainingMillis)

        // Check schedule capping at 15 min (900s)
        assertEquals(0L, PinManager.computeCooldownMillis(4))
        assertEquals(30_000L, PinManager.computeCooldownMillis(5))
        assertEquals(60_000L, PinManager.computeCooldownMillis(6))
        assertEquals(120_000L, PinManager.computeCooldownMillis(7))
        assertEquals(240_000L, PinManager.computeCooldownMillis(8))
        assertEquals(900_000L, PinManager.computeCooldownMillis(12))

        // After cooldown expires, valid PIN resets failure counter
        now += 60_001L
        assertTrue(manager.verifyPin("1357") is PinVerificationResult.Success)
        assertEquals(0, store.failures)
        assertEquals(0L, store.cooldownUntil)
    }

    @Test
    fun `unlock session expires after 30s and clears on demand`() {
        var elapsed = 1_000L
        val session = UnlockSessionManager(
            sessionDurationMillis = 30_000L,
            bypassDurationMillis = 300_000L,
            elapsedClockMillis = { elapsed }
        )

        assertFalse(session.isSessionActive())
        session.grantSession()
        assertTrue(session.isSessionActive())

        elapsed += 29_999L
        assertTrue(session.isSessionActive())

        elapsed += 2L
        assertFalse(session.isSessionActive())

        session.grantSession()
        session.grantTemporaryAppBypass("com.social.app")
        assertTrue(session.isAppTemporarilyBypassed("com.social.app"))

        session.clearSession()
        assertFalse(session.isSessionActive())
        assertTrue(session.isAppTemporarilyBypassed("com.social.app"))

        elapsed += 300_001L
        assertFalse(session.isAppTemporarilyBypassed("com.social.app"))
    }

    @Test
    fun `cooldown timer formats tabular mm ss strings`() {
        assertEquals("00:30", formatCooldownTimer(30))
        assertEquals("01:05", formatCooldownTimer(65))
        assertEquals("15:00", formatCooldownTimer(900))
        assertEquals("00:00", formatCooldownTimer(-3))
    }

    @Test
    fun `vpn sinkhole dns addresses are valid non-loopback non-wildcard addresses`() {
        val addresses = listOf(
            com.example.services.WardVpnService.TUNNEL_IPV4,
            com.example.services.WardVpnService.TUNNEL_IPV6,
            com.example.services.WardVpnService.SINKHOLE_DNS_IPV4,
            com.example.services.WardVpnService.SINKHOLE_DNS_IPV6
        )
        for (raw in addresses) {
            val addr = java.net.InetAddress.getByName(raw)
            assertFalse("$raw must not be loopback", addr.isLoopbackAddress)
            assertFalse("$raw must not be wildcard", addr.isAnyLocalAddress)
            assertFalse("$raw must not be multicast", addr.isMulticastAddress)
        }
    }
}
