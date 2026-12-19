package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.PinMode
import com.example.ui.components.WardBottomNavDock
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.PinGateScreen
import com.example.ui.screens.ProtectionScreen
import com.example.ui.theme.WardSpacing
import com.example.ui.theme.WardTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(EXTRA_REQUIRE_PIN, false) == true) {
            viewModel.requirePinGate()
        }

        setContent {
            WardTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val vpnLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    viewModel.onVpnPermissionResult(result.resultCode == Activity.RESULT_OK)
                }

                val isLocked = !state.isUnlocked ||
                    state.pinState.mode == PinMode.CHANGE_CREATE ||
                    state.pinState.mode == PinMode.CHANGE_CONFIRM ||
                    state.pinState.mode == PinMode.CHANGE_VERIFY

                val reduceMotion = WardTheme.reduceMotion

                AnimatedContent(
                    targetState = isLocked,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(if (reduceMotion) 0 else 220)) togetherWith
                            fadeOut(animationSpec = tween(if (reduceMotion) 0 else 180))
                    },
                    label = "root_gate_transition"
                ) { showPinGate ->
                    if (showPinGate) {
                        val canCancelChange = state.isUnlocked && viewModel.isInChangePinFlow()
                        BackHandler(enabled = canCancelChange) {
                            viewModel.cancelChangePinFlow()
                        }
                        PinGateScreen(
                            state = state.pinState,
                            onDigit = viewModel::onDigitPressed,
                            onBackspace = viewModel::onBackspacePressed,
                            onConfirmCreate = viewModel::onConfirmPinCreation,
                            onCancel = if (canCancelChange) viewModel::cancelChangePinFlow else null
                        )
                    } else {
                        WardMainShell(
                            state = state,
                            onSelectNavTab = viewModel::selectNavTab,
                            onSelectAppFilter = viewModel::selectAppFilter,
                            onSearchChange = viewModel::updateSearchQuery,
                            onToggleAppBlock = viewModel::toggleAppBlock,
                            onToggleInternetBlock = { pkg, blocked ->
                                viewModel.toggleInternetBlock(pkg, blocked) { intent ->
                                    vpnLauncher.launch(intent)
                                }
                            },
                            onOpenAppBlocker = {
                                launchSafely(viewModel.accessibilityIntent())
                            },
                            onActivateUninstallLock = {
                                launchSafely(viewModel.deviceAdminIntent())
                            },
                            onToggleUninstallLock = viewModel::toggleUninstallLock,
                            onToggleDisallowSafeBoot = viewModel::toggleDisallowSafeBoot,
                            onOpenBatteryExemption = {
                                launchSafely(viewModel.batteryIntent())
                            },
                            onChangePin = viewModel::startChangePinFlow
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_REQUIRE_PIN, false)) {
            viewModel.requirePinGate()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshProtectionStatus()
        viewModel.loadApps()
    }

    override fun onStop() {
        super.onStop()
        // Clear short-lived unlock session immediately when leaving foreground.
        viewModel.onAppBackgrounded()
    }

    private fun launchSafely(intent: Intent) {
        runCatching { startActivity(intent) }
    }

    companion object {
        const val EXTRA_REQUIRE_PIN = "extra_require_pin"
    }
}

@Composable
private fun WardMainShell(
    state: com.example.ui.MainUiState,
    onSelectNavTab: (Int) -> Unit,
    onSelectAppFilter: (com.example.ui.AppFilterTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleAppBlock: (String, Boolean) -> Unit,
    onToggleInternetBlock: (String, Boolean) -> Unit,
    onOpenAppBlocker: () -> Unit,
    onActivateUninstallLock: () -> Unit,
    onToggleUninstallLock: (Boolean) -> Unit,
    onToggleDisallowSafeBoot: (Boolean) -> Unit,
    onOpenBatteryExemption: () -> Unit,
    onChangePin: () -> Unit
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion

    BackHandler(enabled = state.selectedNavTab != 0) {
        onSelectNavTab(0)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = WardSpacing.Xl,
                        vertical = WardSpacing.Sm
                    ),
                contentAlignment = Alignment.Center
            ) {
                WardBottomNavDock(
                    selectedTab = state.selectedNavTab,
                    onSelectTab = onSelectNavTab,
                    appsLabel = stringResource(R.string.nav_apps),
                    protectionLabel = stringResource(R.string.nav_protection),
                    modifier = Modifier.widthIn(max = 360.dp)
                )
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.selectedNavTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(if (reduceMotion) 0 else 180)) togetherWith
                    fadeOut(animationSpec = tween(if (reduceMotion) 0 else 140))
            },
            label = "main_tab_transition"
        ) { tab ->
            when (tab) {
                0 -> AppsScreen(
                    apps = state.apps,
                    filterTab = state.appFilterTab,
                    searchQuery = state.searchQuery,
                    onSelectFilter = onSelectAppFilter,
                    onSearchChange = onSearchChange,
                    onToggleAppBlock = onToggleAppBlock,
                    onToggleInternetBlock = onToggleInternetBlock,
                    contentPadding = innerPadding
                )
                else -> ProtectionScreen(
                    status = state.protection,
                    onOpenAppBlocker = onOpenAppBlocker,
                    onActivateUninstallLock = onActivateUninstallLock,
                    onToggleUninstallLock = onToggleUninstallLock,
                    onToggleDisallowSafeBoot = onToggleDisallowSafeBoot,
                    onOpenBatteryExemption = onOpenBatteryExemption,
                    onChangePin = onChangePin,
                    contentPadding = innerPadding
                )
            }
        }
    }
}
