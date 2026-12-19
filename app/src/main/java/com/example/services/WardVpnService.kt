package com.example.services

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.WardApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.FileInputStream
import java.io.IOException

/**
 * Fully offline, on-device loopback VPN firewall.
 *
 * Routes ONLY internet-blocked packages into the TUN interface via
 * VpnService.Builder.addAllowedApplication(pkg). Outgoing packets read from the TUN descriptor
 * are discarded locally with no external server and no INTERNET permission declared.
 * All unblocked apps bypass the VPN completely and keep normal Wi-Fi / mobile data access.
 */
class WardVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tunMutex = Mutex()
    private var drainJob: Job? = null
    private var tunInterface: ParcelFileDescriptor? = null
    private var lastBlockedPackages: Set<String> = emptySet()
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        registerNetworkCallback()
        startForegroundSafely()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopFirewall()
                return START_NOT_STICKY
            }
            ACTION_REFRESH, ACTION_START, null -> {
                startForegroundSafely()
                _isRunning.value = true
                serviceScope.launch {
                    applyBlockedRules()
                }
            }
        }
        return START_STICKY
    }

    override fun onRevoke() {
        stopFirewall()
        super.onRevoke()
    }

    override fun onDestroy() {
        unregisterNetworkCallback()
        closeTunnel()
        _isRunning.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val notification = WardNotificationHelper.buildActiveNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                WardNotificationHelper.VPN_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(WardNotificationHelper.VPN_NOTIFICATION_ID, notification)
        }
    }

    private suspend fun applyBlockedRules() = tunMutex.withLock {
        val repo = (application as? WardApplication)?.repository ?: return@withLock
        val blocked = repo.getInternetBlockedPackagesOnce()

        // If no packages are internet-blocked, stop the tunnel service cleanly so no icon lingers.
        if (blocked.isEmpty()) {
            lastBlockedPackages = emptySet()
            stopFirewall()
            return@withLock
        }

        if (blocked == lastBlockedPackages && tunInterface != null) {
            return@withLock
        }

        val builder = runCatching {
            Builder()
                .setSession("Ward")
                .setMtu(1500)
                .addAddress(TUNNEL_IPV4, 32)
                .addRoute("0.0.0.0", 0)
                .addAddress(TUNNEL_IPV6, 128)
                .addRoute("::", 0)
                .addDnsServer(SINKHOLE_DNS_IPV4)
                .addDnsServer(SINKHOLE_DNS_IPV6)
                .setBlocking(true)
                .also {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        it.setMetered(false)
                    }
                }
        }.getOrNull() ?: return@withLock

        var addedAny = false
        for (pkg in blocked) {
            if (pkg == packageName) continue
            val added = runCatching {
                builder.addAllowedApplication(pkg)
                true
            }.getOrDefault(false)
            if (added) addedAny = true
        }

        if (!addedAny) {
            lastBlockedPackages = emptySet()
            closeTunnel()
            return@withLock
        }

        val nextTun = runCatching { builder.establish() }.getOrNull() ?: return@withLock
        closeTunnel()
        tunInterface = nextTun
        lastBlockedPackages = blocked
        startPacketBlackhole(nextTun)
    }

    private fun startPacketBlackhole(pfd: ParcelFileDescriptor) {
        drainJob?.cancel()
        drainJob = serviceScope.launch {
            val buffer = ByteArray(32_767)
            try {
                FileInputStream(pfd.fileDescriptor).use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        // Intentionally drop packet on-device without forwarding.
                    }
                }
            } catch (_: IOException) {
                // Tunnel closed or revoked cleanly.
            }
        }
    }

    @Synchronized
    private fun closeTunnel() {
        drainJob?.cancel()
        drainJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
    }

    private fun stopFirewall() {
        closeTunnel()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun registerNetworkCallback() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                serviceScope.launch {
                    applyBlockedRules()
                }
            }

            override fun onLost(network: Network) {
                // Keep local loopback tunnel intact while switching Wi-Fi / cellular.
            }
        }
        connectivityCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }

    private fun unregisterNetworkCallback() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = connectivityCallback ?: return
        runCatching { cm.unregisterNetworkCallback(callback) }
        connectivityCallback = null
    }

    companion object {
        const val ACTION_START = "com.example.action.VPN_START"
        const val ACTION_REFRESH = "com.example.action.VPN_REFRESH"
        const val ACTION_STOP = "com.example.action.VPN_STOP"

        internal const val TUNNEL_IPV4 = "10.215.173.1"
        internal const val TUNNEL_IPV6 = "fd00:1::1"
        // Android VpnService.Builder.addDnsServer() rejects loopback (127.0.0.1 / ::1) and
        // wildcard addresses. These private RFC 1918 / ULA addresses route into the local
        // blackhole TUN interface so blocked apps' DNS packets are dropped without leaving device.
        internal const val SINKHOLE_DNS_IPV4 = "10.215.173.2"
        internal const val SINKHOLE_DNS_IPV6 = "fd00:1::2"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, WardVpnService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun refresh(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context, WardVpnService::class.java).apply {
                action = ACTION_REFRESH
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WardVpnService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
