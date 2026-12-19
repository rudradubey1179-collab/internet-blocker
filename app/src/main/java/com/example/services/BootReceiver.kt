package com.example.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.example.WardApplication

/**
 * Restarts on-device firewall and monitor services automatically on BOOT_COMPLETED,
 * LOCKED_BOOT_COMPLETED, and MY_PACKAGE_REPLACED.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        WardMonitorService.start(context)

        val app = context.applicationContext as? WardApplication
        val shouldStartVpn = VpnService.prepare(context) == null &&
            (app == null || runCatching { app.pinManager.isFirewallDesired() }.getOrDefault(false))

        if (shouldStartVpn) {
            runCatching { WardVpnService.start(context) }
        }
    }
}
