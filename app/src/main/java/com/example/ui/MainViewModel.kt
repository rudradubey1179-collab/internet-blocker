package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.WardApplication
import com.example.data.InstalledAppItem
import com.example.data.InstalledAppMetadata
import com.example.protection.ProtectionStatus
import com.example.security.PinManager
import com.example.security.PinVerificationResult
import com.example.services.WardMonitorService
import com.example.services.WardVpnService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PinMode {
    VERIFY,
    CREATE,
    CONFIRM,
    CHANGE_VERIFY,
    CHANGE_CREATE,
    CHANGE_CONFIRM
}

data class PinUiState(
    val mode: PinMode = PinMode.VERIFY,
    val enteredPin: String = "",
    val expectedLength: Int = PinManager.DEFAULT_PIN_LENGTH,
    val cooldownSeconds: Int = 0,
    val errorTick: Int = 0
)

enum class AppFilterTab {
    BLOCKED,
    ALL
}

data class MainUiState(
    val isUnlocked: Boolean = false,
    val selectedNavTab: Int = 0,
    val appFilterTab: AppFilterTab = AppFilterTab.BLOCKED,
    val searchQuery: String = "",
    val apps: List<InstalledAppItem> = emptyList(),
    val isLoadingApps: Boolean = true,
    val protection: ProtectionStatus = ProtectionStatus(),
    val pinState: PinUiState = PinUiState()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val wardApp = application as WardApplication
    private val repository = wardApp.repository
    private val pinManager = wardApp.pinManager
    private val sessionManager = wardApp.unlockSessionManager
    private val protectionManager = wardApp.protectionManager

    private val _selectedNavTab = MutableStateFlow(0)
    private val _appFilterTab = MutableStateFlow(AppFilterTab.BLOCKED)
    private val _searchQuery = MutableStateFlow("")
    private val _installedApps = MutableStateFlow<List<InstalledAppMetadata>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _protectionStatus = MutableStateFlow(protectionManager.readStatus())
    private val _pinState = MutableStateFlow(initialPinState())

    private var pendingNewPin: String = ""
    private var cooldownJobActive = false
    private var pendingVpnStartAfterPermission = false

    private val filteredAppsFlow = combine(
        _installedApps,
        repository.allRules,
        _appFilterTab,
        _searchQuery
    ) { installed, rules, filterTab, query ->
        val ruleMap = rules.associateBy { it.packageName }
        val normalizedQuery = query.trim().lowercase()
        installed.mapNotNull { app ->
            val rule = ruleMap[app.packageName]
            val isAppBlocked = rule?.isAppBlocked == true
            val isInternetBlocked = rule?.isInternetBlocked == true
            if (filterTab == AppFilterTab.BLOCKED && !isAppBlocked && !isInternetBlocked) {
                return@mapNotNull null
            }
            if (normalizedQuery.isNotEmpty() && !app.label.lowercase().contains(normalizedQuery)) {
                return@mapNotNull null
            }
            InstalledAppItem(
                packageName = app.packageName,
                label = app.label,
                icon = app.icon,
                isAppBlocked = isAppBlocked,
                isInternetBlocked = isInternetBlocked
            )
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        listOf(
            sessionManager.isUnlocked,
            _selectedNavTab,
            _appFilterTab,
            _searchQuery,
            filteredAppsFlow,
            _isLoadingApps,
            _protectionStatus,
            _pinState
        )
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MainUiState(
            isUnlocked = values[0] as Boolean,
            selectedNavTab = values[1] as Int,
            appFilterTab = values[2] as AppFilterTab,
            searchQuery = values[3] as String,
            apps = values[4] as List<InstalledAppItem>,
            isLoadingApps = values[5] as Boolean,
            protection = values[6] as ProtectionStatus,
            pinState = values[7] as PinUiState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(pinState = initialPinState())
    )

    init {
        viewModelScope.launch {
            WardVpnService.isRunning.collect {
                refreshProtectionStatus()
            }
        }
        loadApps()
        startCooldownTickerIfNeeded()
        WardMonitorService.start(wardApp)
        ensureInternetBlockingActive()
    }

    private fun ensureInternetBlockingActive() {
        viewModelScope.launch {
            val blocked = repository.getInternetBlockedPackagesOnce()
            if (blocked.isNotEmpty() && protectionManager.prepareVpnIntent() == null) {
                pinManager.setFirewallDesired(true)
                if (WardVpnService.isRunning.value) {
                    WardVpnService.refresh(wardApp)
                } else {
                    WardVpnService.start(wardApp)
                }
            }
        }
    }

    private fun initialPinState(): PinUiState {
        return if (pinManager.isPinConfigured()) {
            val cooldownSec = remainingCooldownSeconds()
            PinUiState(
                mode = PinMode.VERIFY,
                expectedLength = pinManager.configuredPinLength(),
                cooldownSeconds = cooldownSec
            )
        } else {
            PinUiState(
                mode = PinMode.CREATE,
                expectedLength = PinManager.MAX_PIN_LENGTH
            )
        }
    }

    private fun remainingCooldownSeconds(): Int {
        val ms = pinManager.getRemainingCooldownMillis()
        if (ms <= 0L) return 0
        return ((ms + 999L) / 1000L).toInt()
    }

    private fun startCooldownTickerIfNeeded() {
        if (cooldownJobActive) return
        if (remainingCooldownSeconds() <= 0) return
        cooldownJobActive = true
        viewModelScope.launch {
            try {
                while (true) {
                    val sec = remainingCooldownSeconds()
                    _pinState.value = _pinState.value.copy(cooldownSeconds = sec)
                    if (sec <= 0) break
                    delay(250L)
                }
            } finally {
                cooldownJobActive = false
            }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = repository.loadLaunchableApps()
            _isLoadingApps.value = false
        }
    }

    fun refreshProtectionStatus() {
        _protectionStatus.value = protectionManager.readStatus()
    }

    fun requirePinGate() {
        if (sessionManager.isSessionActive()) return
        pendingNewPin = ""
        _pinState.value = initialPinState()
        startCooldownTickerIfNeeded()
    }

    fun onAppBackgrounded() {
        sessionManager.clearSession()
        pendingNewPin = ""
        _pinState.value = initialPinState()
        startCooldownTickerIfNeeded()
    }

    fun onDigitPressed(digit: Int) {
        val current = _pinState.value
        if (current.cooldownSeconds > 0) return
        val maxLen = when (current.mode) {
            PinMode.CREATE, PinMode.CHANGE_CREATE -> PinManager.MAX_PIN_LENGTH
            PinMode.CONFIRM, PinMode.CHANGE_CONFIRM -> pendingNewPin.length
            PinMode.VERIFY, PinMode.CHANGE_VERIFY -> current.expectedLength
        }
        if (current.enteredPin.length >= maxLen) return

        val nextPin = current.enteredPin + digit.toString()
        _pinState.value = current.copy(enteredPin = nextPin)

        when (current.mode) {
            PinMode.VERIFY, PinMode.CHANGE_VERIFY -> {
                if (nextPin.length == current.expectedLength) {
                    submitVerify(nextPin, current.mode)
                }
            }
            PinMode.CONFIRM, PinMode.CHANGE_CONFIRM -> {
                if (nextPin.length == pendingNewPin.length) {
                    submitConfirm(nextPin, current.mode)
                }
            }
            PinMode.CREATE, PinMode.CHANGE_CREATE -> {
                if (nextPin.length == PinManager.MAX_PIN_LENGTH) {
                    advanceToConfirm(nextPin, current.mode)
                }
            }
        }
    }

    fun onBackspacePressed() {
        val current = _pinState.value
        if (current.cooldownSeconds > 0 || current.enteredPin.isEmpty()) return
        _pinState.value = current.copy(enteredPin = current.enteredPin.dropLast(1))
    }

    fun onConfirmPinCreation() {
        val current = _pinState.value
        if (current.mode != PinMode.CREATE && current.mode != PinMode.CHANGE_CREATE) return
        if (current.enteredPin.length !in PinManager.MIN_PIN_LENGTH..PinManager.MAX_PIN_LENGTH) return
        advanceToConfirm(current.enteredPin, current.mode)
    }

    private fun advanceToConfirm(pin: String, mode: PinMode) {
        pendingNewPin = pin
        val nextMode = if (mode == PinMode.CREATE) PinMode.CONFIRM else PinMode.CHANGE_CONFIRM
        _pinState.value = PinUiState(
            mode = nextMode,
            enteredPin = "",
            expectedLength = pin.length
        )
    }

    private fun submitVerify(pin: String, mode: PinMode) {
        when (pinManager.verifyPin(pin)) {
            is PinVerificationResult.Success -> {
                sessionManager.grantSession()
                if (mode == PinMode.CHANGE_VERIFY) {
                    _pinState.value = PinUiState(
                        mode = PinMode.CHANGE_CREATE,
                        enteredPin = "",
                        expectedLength = PinManager.MAX_PIN_LENGTH
                    )
                } else {
                    _pinState.value = _pinState.value.copy(enteredPin = "")
                }
            }
            is PinVerificationResult.Failed -> {
                _pinState.value = _pinState.value.copy(
                    enteredPin = "",
                    errorTick = _pinState.value.errorTick + 1
                )
            }
            is PinVerificationResult.Cooldown -> {
                _pinState.value = _pinState.value.copy(
                    enteredPin = "",
                    cooldownSeconds = remainingCooldownSeconds(),
                    errorTick = _pinState.value.errorTick + 1
                )
                startCooldownTickerIfNeeded()
            }
            is PinVerificationResult.NotConfigured -> {
                _pinState.value = PinUiState(
                    mode = PinMode.CREATE,
                    expectedLength = PinManager.MAX_PIN_LENGTH
                )
            }
        }
    }

    private fun submitConfirm(pin: String, mode: PinMode) {
        if (pin == pendingNewPin && pinManager.setPin(pin)) {
            pendingNewPin = ""
            sessionManager.grantSession()
            _pinState.value = PinUiState(
                mode = PinMode.VERIFY,
                enteredPin = "",
                expectedLength = pin.length
            )
        } else {
            val resetMode = if (mode == PinMode.CONFIRM) PinMode.CREATE else PinMode.CHANGE_CREATE
            pendingNewPin = ""
            _pinState.value = PinUiState(
                mode = resetMode,
                enteredPin = "",
                expectedLength = PinManager.MAX_PIN_LENGTH,
                errorTick = _pinState.value.errorTick + 1
            )
        }
    }

    fun startChangePinFlow() {
        if (!sessionManager.isSessionActive()) {
            requirePinGate()
            return
        }
        pendingNewPin = ""
        _pinState.value = PinUiState(
            mode = PinMode.CHANGE_CREATE,
            enteredPin = "",
            expectedLength = PinManager.MAX_PIN_LENGTH
        )
    }

    fun cancelChangePinFlow() {
        if (_pinState.value.mode == PinMode.CHANGE_CREATE ||
            _pinState.value.mode == PinMode.CHANGE_CONFIRM
        ) {
            pendingNewPin = ""
            _pinState.value = PinUiState(
                mode = PinMode.VERIFY,
                enteredPin = "",
                expectedLength = pinManager.configuredPinLength()
            )
        }
    }

    fun isInChangePinFlow(): Boolean {
        val m = _pinState.value.mode
        return m == PinMode.CHANGE_CREATE || m == PinMode.CHANGE_CONFIRM || m == PinMode.CHANGE_VERIFY
    }

    fun selectNavTab(index: Int) {
        _selectedNavTab.value = index
        if (index == 1) refreshProtectionStatus()
    }

    fun selectAppFilter(tab: AppFilterTab) {
        _appFilterTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleAppBlock(packageName: String, blocked: Boolean) {
        if (!sessionManager.isSessionActive()) {
            requirePinGate()
            return
        }
        viewModelScope.launch {
            repository.setAppBlocked(packageName, blocked)
            if (blocked) {
                sessionManager.clearAppBypasses()
            }
        }
    }

    fun toggleInternetBlock(packageName: String, blocked: Boolean, onNeedNetworkPermission: (Intent) -> Unit) {
        if (!sessionManager.isSessionActive()) {
            requirePinGate()
            return
        }
        viewModelScope.launch {
            repository.setInternetBlocked(packageName, blocked)
            val remainingBlocked = repository.getInternetBlockedPackagesOnce()
            if (remainingBlocked.isEmpty()) {
                pinManager.setFirewallDesired(false)
                WardVpnService.stop(wardApp)
            } else {
                val prepareIntent = protectionManager.prepareVpnIntent()
                if (prepareIntent != null) {
                    pendingVpnStartAfterPermission = true
                    onNeedNetworkPermission(prepareIntent)
                } else {
                    pinManager.setFirewallDesired(true)
                    if (WardVpnService.isRunning.value) {
                        WardVpnService.refresh(wardApp)
                    } else {
                        WardVpnService.start(wardApp)
                    }
                }
            }
            refreshProtectionStatus()
        }
    }

    fun onVpnPermissionResult(granted: Boolean) {
        if (granted && pendingVpnStartAfterPermission) {
            pinManager.setFirewallDesired(true)
            WardVpnService.start(wardApp)
        }
        pendingVpnStartAfterPermission = false
        refreshProtectionStatus()
    }

    fun toggleUninstallLock(enabled: Boolean) {
        if (!sessionManager.isSessionActive()) {
            requirePinGate()
            return
        }
        protectionManager.setUninstallBlocked(enabled)
        refreshProtectionStatus()
    }

    fun toggleDisallowSafeBoot(disallowed: Boolean) {
        if (!sessionManager.isSessionActive()) {
            requirePinGate()
            return
        }
        protectionManager.setSafeBootDisallowed(disallowed)
        refreshProtectionStatus()
    }

    fun accessibilityIntent(): Intent = protectionManager.createAccessibilitySettingsIntent()
    fun deviceAdminIntent(): Intent = protectionManager.createDeviceAdminIntent()
    fun batteryIntent(): Intent = protectionManager.createBatteryOptimizationIntent()
}
