package com.example.services

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Standard Android Device Admin receiver.
 *
 * Security note on OS uninstall resistance:
 * - While standard Device Admin is active, Android prevents regular uninstallation until
 *   admin status is revoked. Combined with WardAccessibilityService Tamper Guard, attempts
 *   to deactivate it are redirected to the PIN gate.
 * - True hard OS-level un-uninstallability requires Device Owner (DPC) mode, provisioned
 *   once on a fresh/unprovisioned device via:
 *     adb shell dpm set-device-owner <package>/<receiver>
 *   Only in Device Owner mode does DevicePolicyManager.setUninstallBlocked(...) enforce
 *   OS-level uninstall lock and user restrictions (DISALLOW_CONFIG_VPN, DISALLOW_SAFE_BOOT).
 */
class WardDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return context.getString(com.example.R.string.app_name)
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context.applicationContext, WardDeviceAdminReceiver::class.java)
        }
    }
}
