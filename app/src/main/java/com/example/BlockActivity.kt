package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.security.PinVerificationResult
import com.example.ui.PinMode
import com.example.ui.PinUiState
import com.example.ui.screens.BlockOverlayScreen
import com.example.ui.screens.PinGateScreen
import com.example.ui.theme.WardTheme
import kotlinx.coroutines.delay

/**
 * Full-screen lock activity launched immediately when a blocked app enters the foreground.
 * Declared singleTask + excludeFromRecents + noHistory so blocked apps stay covered.
 */
class BlockActivity : ComponentActivity() {

    private var blockedPackage: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        blockedPackage = intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE).orEmpty()

        val wardApp = application as WardApplication
        val pm = packageManager
        val appLabel = runCatching {
            val info = pm.getApplicationInfo(blockedPackage, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(blockedPackage)
        val appIcon = runCatching { pm.getApplicationIcon(blockedPackage) }.getOrNull()

        setContent {
            WardTheme {
                var showPinGate by remember { mutableStateOf(false) }
                var enteredPin by remember { mutableStateOf("") }
                var errorTick by remember { mutableIntStateOf(0) }
                var cooldownSeconds by remember {
                    val ms = wardApp.pinManager.getRemainingCooldownMillis()
                    mutableIntStateOf(if (ms > 0L) ((ms + 999L) / 1000L).toInt() else 0)
                }

                LaunchedEffect(cooldownSeconds) {
                    if (cooldownSeconds > 0) {
                        delay(250L)
                        val ms = wardApp.pinManager.getRemainingCooldownMillis()
                        cooldownSeconds = if (ms > 0L) ((ms + 999L) / 1000L).toInt() else 0
                    }
                }

                BackHandler {
                    if (showPinGate) {
                        showPinGate = false
                        enteredPin = ""
                    } else {
                        navigateHome()
                    }
                }

                if (!showPinGate) {
                    BlockOverlayScreen(
                        appName = appLabel,
                        appIcon = appIcon,
                        onUnlockClick = {
                            if (wardApp.pinManager.isPinConfigured()) {
                                val ms = wardApp.pinManager.getRemainingCooldownMillis()
                                cooldownSeconds = if (ms > 0L) ((ms + 999L) / 1000L).toInt() else 0
                                showPinGate = true
                            } else {
                                navigateToMainPinSetup()
                            }
                        }
                    )
                } else {
                    val expectedLength = wardApp.pinManager.configuredPinLength()
                    PinGateScreen(
                        state = PinUiState(
                            mode = PinMode.VERIFY,
                            enteredPin = enteredPin,
                            expectedLength = expectedLength,
                            cooldownSeconds = cooldownSeconds,
                            errorTick = errorTick
                        ),
                        onDigit = { digit ->
                            if (cooldownSeconds > 0 || enteredPin.length >= expectedLength) return@PinGateScreen
                            val next = enteredPin + digit
                            enteredPin = next
                            if (next.length == expectedLength) {
                                when (wardApp.pinManager.verifyPin(next)) {
                                    is PinVerificationResult.Success -> {
                                        wardApp.unlockSessionManager.grantTemporaryAppBypass(blockedPackage)
                                        finish()
                                    }
                                    is PinVerificationResult.Failed -> {
                                        enteredPin = ""
                                        errorTick += 1
                                    }
                                    is PinVerificationResult.Cooldown -> {
                                        enteredPin = ""
                                        errorTick += 1
                                        val ms = wardApp.pinManager.getRemainingCooldownMillis()
                                        cooldownSeconds = if (ms > 0L) ((ms + 999L) / 1000L).toInt() else 0
                                    }
                                    is PinVerificationResult.NotConfigured -> {
                                        navigateToMainPinSetup()
                                    }
                                }
                            }
                        },
                        onBackspace = {
                            if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                            }
                        },
                        onConfirmCreate = {},
                        onCancel = {
                            showPinGate = false
                            enteredPin = ""
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val newPkg = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE)
        if (!newPkg.isNullOrEmpty()) {
            blockedPackage = newPkg
        }
    }

    private fun navigateHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun navigateToMainPinSetup() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
    }
}
