package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.protection.ProtectionStatus
import com.example.ui.components.WardGroupedCard
import com.example.ui.components.WardIcons
import com.example.ui.components.WardInsetDivider
import com.example.ui.components.WardStatusDot
import com.example.ui.components.WardSwitch
import com.example.ui.components.wardPressable
import com.example.ui.theme.WardSpacing
import com.example.ui.theme.WardTheme

@Composable
fun ProtectionScreen(
    status: ProtectionStatus,
    onOpenAppBlocker: () -> Unit,
    onActivateUninstallLock: () -> Unit,
    onToggleUninstallLock: (Boolean) -> Unit,
    onToggleDisallowSafeBoot: (Boolean) -> Unit,
    onOpenBatteryExemption: () -> Unit,
    onChangePin: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    val isUninstallProtected = status.isDeviceAdminActive || status.isUninstallBlocked

    Box(modifier = modifier.fillMaxSize().background(colors.canvas)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + WardSpacing.Md,
                bottom = contentPadding.calculateBottomPadding() + WardSpacing.Xl,
                start = WardSpacing.Md,
                end = WardSpacing.Md
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "protection_group") {
                WardGroupedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    ProtectionChevronRow(
                        icon = WardIcons.Eye,
                        label = stringResource(R.string.protection_app_blocker),
                        statusColor = if (status.isAccessibilityEnabled) colors.semanticGreen else colors.semanticAmber,
                        onClick = onOpenAppBlocker,
                        testTag = "protection_app_blocker"
                    )
                    WardInsetDivider()

                    if (status.isDeviceOwner) {
                        ProtectionToggleRow(
                            icon = WardIcons.Lock,
                            label = stringResource(R.string.protection_uninstall_lock),
                            checked = status.isUninstallBlocked,
                            onCheckedChange = onToggleUninstallLock,
                            testTag = "protection_uninstall_lock"
                        )
                    } else {
                        ProtectionChevronRow(
                            icon = WardIcons.Lock,
                            label = stringResource(R.string.protection_uninstall_lock),
                            statusColor = if (isUninstallProtected) colors.semanticGreen else colors.semanticAmber,
                            onClick = onActivateUninstallLock,
                            testTag = "protection_uninstall_lock"
                        )
                    }
                    WardInsetDivider()

                    ProtectionChevronRow(
                        icon = WardIcons.Battery,
                        label = stringResource(R.string.protection_battery_exemption),
                        statusColor = if (status.isBatteryExempt) colors.semanticGreen else colors.semanticAmber,
                        onClick = onOpenBatteryExemption,
                        testTag = "protection_battery_exemption"
                    )
                    WardInsetDivider()

                    ProtectionChevronRow(
                        icon = WardIcons.Key,
                        label = stringResource(R.string.protection_change_pin),
                        statusColor = null,
                        onClick = onChangePin,
                        testTag = "protection_change_pin"
                    )
                }
            }

            if (status.isDeviceOwner) {
                item(key = "device_owner_spacer") {
                    Spacer(modifier = Modifier.height(WardSpacing.Md))
                }
                item(key = "device_owner_strict_group") {
                    WardGroupedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    ) {
                        ProtectionToggleRow(
                            icon = WardIcons.Shield,
                            label = stringResource(R.string.protection_lock_safe_boot),
                            checked = status.isSafeBootDisallowed,
                            onCheckedChange = onToggleDisallowSafeBoot,
                            testTag = "protection_lock_safe_boot"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProtectionChevronRow(
    icon: ImageVector,
    label: String,
    statusColor: Color?,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = WardTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .wardPressable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = WardSpacing.Md)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WardSpacing.Sm)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(20.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (statusColor != null) {
            WardStatusDot(color = statusColor)
        }

        Icon(
            imageVector = WardIcons.ChevronRight,
            contentDescription = stringResource(R.string.cd_chevron),
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ProtectionToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = WardTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(start = WardSpacing.Md, end = WardSpacing.Xs)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WardSpacing.Sm)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(20.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        WardSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = colors.semanticGreen
        )
    }
}
