package com.example.protection

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.services.WardAccessibilityService
import com.example.services.WardDeviceAdminReceiver
import com.example.services.WardVpnService

data class ProtectionStatus(
    val isAccessibilityEnabled: Boolean = false,
    val isUsageAccessGranted: Boolean = false,
    val isFirewallActive: Boolean = false,
    val isVpnPrepared: Boolean = false,
    val isDeviceAdminActive: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val isUninstallBlocked: Boolean = false,
    val isConfigVpnDisallowed: Boolean = false,
    val isSafeBootDisallowed: Boolean = false,
    val isBatteryExempt: Boolean = false,
    val isAlwaysOnVpnEnabled: Boolean = false
)

class ProtectionManager(private val context: Context) {

    private val dpm: DevicePolicyManager? =
        context.getSystemService(DevicePolicyManager::class.java)
    private val adminComponent = WardDeviceAdminReceiver.getComponentName(context)

    fun readStatus(): ProtectionStatus {
        val isOwner = isDeviceOwner()
        return ProtectionStatus(
            isAccessibilityEnabled = isAccessibilityServiceEnabled(),
            isUsageAccessGranted = hasUsageStatsPermission(),
            isFirewallActive = WardVpnService.isRunning.value,
            isVpnPrepared = VpnService.prepare(context) == null,
            isDeviceAdminActive = isDeviceAdminActive(),
            isDeviceOwner = isOwner,
            isUninstallBlocked = if (isOwner) isUninstallBlocked() else false,
            isConfigVpnDisallowed = if (isOwner) isUserRestrictionSet(UserManager.DISALLOW_CONFIG_VPN) else false,
            isSafeBootDisallowed = if (isOwner) isUserRestrictionSet(UserManager.DISALLOW_SAFE_BOOT) else false,
            isBatteryExempt = isIgnoringBatteryOptimizations(),
            isAlwaysOnVpnEnabled = isAlwaysOnVpnConfigured()
        )
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        if (WardAccessibilityService.isConnected.value) return true
        val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val enabledServices = manager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        return enabledServices.any {
            it.resolveInfo?.serviceInfo?.packageName == context.packageName &&
                it.resolveInfo?.serviceInfo?.name == WardAccessibilityService::class.java.name
        }
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isDeviceAdminActive(): Boolean {
        return dpm?.isAdminActive(adminComponent) == true
    }

    fun isDeviceOwner(): Boolean {
        return dpm?.isDeviceOwnerApp(context.packageName) == true
    }

    fun isUninstallBlocked(): Boolean {
        if (!isDeviceOwner()) return false
        return runCatching {
            dpm?.isUninstallBlocked(adminComponent, context.packageName) == true
        }.getOrDefault(false)
    }

    fun setUninstallBlocked(blocked: Boolean): Boolean {
        if (!isDeviceOwner()) return false
        return runCatching {
            dpm?.setUninstallBlocked(adminComponent, context.packageName, blocked)
            true
        }.getOrDefault(false)
    }

    fun setConfigVpnDisallowed(disallowed: Boolean): Boolean {
        if (!isDeviceOwner()) return false
        return runCatching {
            if (disallowed) {
                dpm?.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_VPN)
            } else {
                dpm?.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_VPN)
            }
            true
        }.getOrDefault(false)
    }

    fun setSafeBootDisallowed(disallowed: Boolean): Boolean {
        if (!isDeviceOwner()) return false
        return runCatching {
            if (disallowed) {
                dpm?.addUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
            } else {
                dpm?.clearUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
            }
            true
        }.getOrDefault(false)
    }

    private fun isUserRestrictionSet(restriction: String): Boolean {
        val um = context.getSystemService(UserManager::class.java) ?: return false
        return runCatching { um.hasUserRestriction(restriction) }.getOrDefault(false)
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun isAlwaysOnVpnConfigured(): Boolean {
        return runCatching {
            val configured = Settings.Secure.getString(
                context.contentResolver,
                "always_on_vpn_app"
            )
            configured == context.packageName
        }.getOrDefault(false)
    }

    fun deviceOwnerAdbCommand(): String {
        val receiverName = WardDeviceAdminReceiver::class.java.name
        return "adb shell dpm set-device-owner ${context.packageName}/$receiverName"
    }

    fun createAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    fun createUsageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun createVpnSettingsIntent(): Intent =
        Intent(Settings.ACTION_VPN_SETTINGS)

    fun createBatteryOptimizationIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    fun createDeviceAdminIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
        }

    fun prepareVpnIntent(): Intent? = VpnService.prepare(context)
}
