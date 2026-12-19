package com.example.services

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.BlockActivity
import com.example.WardApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight foreground monitor service providing:
 * 1. UsageStatsManager fallback detection when AccessibilityService is unavailable.
 * 2. Screen-off broadcast listener that immediately clears any active unlock session.
 */
class WardMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var screenOffReceiver: BroadcastReceiver? = null

    @Volatile
    private var blockedPackages: Set<String> = emptySet()

    @Volatile
    private var lastBlockedLaunchMillis: Long = 0L

    override fun onCreate() {
        super.onCreate()
        startForegroundSafely()
        registerScreenLockReceiver()

        val app = application as? WardApplication
        if (app != null) {
            serviceScope.launch {
                app.repository.appBlockedPackages.collect { set ->
                    blockedPackages = set
                }
            }
        }
        startUsageFallbackLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        unregisterScreenLockReceiver()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val notification = WardNotificationHelper.buildActiveNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                WardNotificationHelper.MONITOR_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(WardNotificationHelper.MONITOR_NOTIFICATION_ID, notification)
        }
    }

    private fun registerScreenLockReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    (application as? WardApplication)?.unlockSessionManager?.clearSession()
                }
            }
        }
        screenOffReceiver = receiver
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    private fun unregisterScreenLockReceiver() {
        val receiver = screenOffReceiver ?: return
        runCatching { unregisterReceiver(receiver) }
        screenOffReceiver = null
    }

    private fun startUsageFallbackLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val usageManager = getSystemService(UsageStatsManager::class.java) ?: return@launch
            val app = application as? WardApplication ?: return@launch

            while (isActive) {
                delay(POLL_INTERVAL_MILLIS)
                // Primary blocking runs through AccessibilityService when active.
                if (WardAccessibilityService.isConnected.value) continue
                if (blockedPackages.isEmpty()) continue
                if (!app.protectionManager.hasUsageStatsPermission()) continue

                val foregroundPkg = detectForegroundPackage(usageManager) ?: continue
                if (foregroundPkg == packageName) continue
                if (blockedPackages.contains(foregroundPkg) &&
                    !app.unlockSessionManager.isAppTemporarilyBypassed(foregroundPkg)
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastBlockedLaunchMillis >= LAUNCH_COOLDOWN_MILLIS) {
                        lastBlockedLaunchMillis = now
                        val intent = Intent(this@WardMonitorService, BlockActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                                Intent.FLAG_ACTIVITY_NO_ANIMATION
                            putExtra(BlockActivity.EXTRA_BLOCKED_PACKAGE, foregroundPkg)
                        }
                        startActivity(intent)
                    }
                }
            }
        }
    }

    private fun detectForegroundPackage(usageManager: UsageStatsManager): String? {
        val end = System.currentTimeMillis()
        val start = end - LOOKBACK_MILLIS
        val events = runCatching { usageManager.queryEvents(start, end) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTimestamp = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED &&
                event.timeStamp >= latestTimestamp
            ) {
                latestTimestamp = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }

    companion object {
        private const val POLL_INTERVAL_MILLIS = 750L
        private const val LOOKBACK_MILLIS = 5_000L
        private const val LAUNCH_COOLDOWN_MILLIS = 400L

        fun start(context: Context) {
            val intent = Intent(context, WardMonitorService::class.java)
            runCatching { context.startForegroundService(intent) }
        }
    }
}
