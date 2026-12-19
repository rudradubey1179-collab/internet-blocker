package com.example.services

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.BlockActivity
import com.example.MainActivity
import com.example.R
import com.example.WardApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Provides immediate foreground app blocking via TYPE_WINDOW_STATE_CHANGED and
 * Tamper Guard protection for Settings screens targeting this app, unless an
 * authenticated short-lived unlock session is active.
 */
class WardAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var blockedPackages: Set<String> = emptySet()

    @Volatile
    private var lastRedirectMillis: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
        val app = application as? WardApplication ?: return
        serviceScope.launch {
            app.repository.appBlockedPackages.collect { set ->
                blockedPackages = set
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val app = application as? WardApplication ?: return
        val sessionManager = app.unlockSessionManager

        // 1. Foreground app blocking
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (blockedPackages.contains(pkg) && !sessionManager.isAppTemporarilyBypassed(pkg)) {
                launchBlockScreen(pkg)
                return
            }
        }

        // 2. Tamper guard on Settings / Package Installer targeting Ward
        if (SETTINGS_PACKAGES.contains(pkg) && !sessionManager.isSessionActive()) {
            val className = event.className?.toString()?.lowercase().orEmpty()
            if (isTamperScreen(pkg, className)) {
                redirectToPinGate()
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun launchBlockScreen(blockedPackage: String) {
        val now = System.currentTimeMillis()
        if (now - lastRedirectMillis < REDIRECT_DEBOUNCE_MILLIS) return
        lastRedirectMillis = now

        val intent = Intent(this, BlockActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
            putExtra(BlockActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
        }
        startActivity(intent)
    }

    private fun redirectToPinGate() {
        val now = System.currentTimeMillis()
        if (now - lastRedirectMillis < REDIRECT_DEBOUNCE_MILLIS) return
        lastRedirectMillis = now

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
            putExtra(MainActivity.EXTRA_REQUIRE_PIN, true)
        }
        startActivity(intent)
    }

    private fun isTamperScreen(pkg: String, className: String): Boolean {
        if (pkg == "com.android.vpndialogs") return true

        val root = rootInActiveWindow ?: return false
        val appLabel = getString(R.string.app_name).lowercase()
        val selfPkg = packageName.lowercase()

        val hasSelfReference = containsKeyword(root, appLabel, selfPkg)
        if (!hasSelfReference) return false

        val isSensitiveClass = className.contains("installedappdetails") ||
            className.contains("appinfo") ||
            className.contains("deviceadmin") ||
            className.contains("accessibility") ||
            className.contains("vpn") ||
            className.contains("uninstall") ||
            className.contains("delete") ||
            className.contains("packageinstaller")

        if (isSensitiveClass) return true

        return containsAnyKeyword(root, TAMPER_KEYWORDS)
    }

    private fun containsKeyword(node: AccessibilityNodeInfo?, vararg keywords: String): Boolean {
        if (node == null) return false
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        for (kw in keywords) {
            if (text.contains(kw) || desc.contains(kw)) return true
        }
        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            val matched = containsKeyword(child, *keywords)
            if (matched) return true
        }
        return false
    }

    private fun containsAnyKeyword(node: AccessibilityNodeInfo?, keywords: List<String>): Boolean {
        if (node == null) return false
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        for (kw in keywords) {
            if (text.contains(kw) || desc.contains(kw)) return true
        }
        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            if (containsAnyKeyword(child, keywords)) return true
        }
        return false
    }

    companion object {
        private const val REDIRECT_DEBOUNCE_MILLIS = 350L

        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.samsung.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.vpndialogs"
        )

        private val TAMPER_KEYWORDS = listOf(
            "force stop",
            "uninstall",
            "clear storage",
            "clear data",
            "deactivate",
            "disconnect vpn",
            "always-on vpn",
            "device admin"
        )

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
