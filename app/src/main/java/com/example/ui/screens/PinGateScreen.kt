package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.PinManager
import com.example.ui.PinMode
import com.example.ui.PinUiState
import com.example.ui.components.WardIcons
import com.example.ui.theme.WardMotion
import com.example.ui.theme.WardSpacing
import com.example.ui.theme.WardTheme
import com.example.ui.theme.tabularNums
import java.util.Locale

@Composable
fun PinGateScreen(
    state: PinUiState,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onConfirmCreate: () -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(state.errorTick) {
        if (state.errorTick > 0 && !reduceMotion) {
            shakeOffset.snapTo(0f)
            val offsets = listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    val isCreateMode = state.mode == PinMode.CREATE || state.mode == PinMode.CHANGE_CREATE
    val isInCooldown = state.cooldownSeconds > 0
    val headerText = when {
        isInCooldown -> formatCooldownTimer(state.cooldownSeconds)
        state.mode == PinMode.CREATE || state.mode == PinMode.CHANGE_CREATE ->
            stringResource(R.string.pin_create)
        state.mode == PinMode.CONFIRM || state.mode == PinMode.CHANGE_CONFIRM ->
            stringResource(R.string.pin_confirm)
        else -> stringResource(R.string.pin_enter)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .padding(horizontal = WardSpacing.Xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Single clean label or tabular-nums cooldown timer only
            Text(
                text = headerText,
                style = MaterialTheme.typography.headlineMedium.let {
                    if (isInCooldown) it.tabularNums() else it
                },
                color = if (isInCooldown) colors.semanticRed else colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("pin_header_label")
            )

            Spacer(modifier = Modifier.height(WardSpacing.Xl))

            // Dot indicators
            val totalDots = if (isCreateMode) PinManager.MAX_PIN_LENGTH else state.expectedLength
            val filledCount = state.enteredPin.length
            val pinDotCd = stringResource(R.string.cd_pin_dot)

            Row(
                modifier = Modifier
                    .graphicsLayer { translationX = shakeOffset.value }
                    .semantics { contentDescription = pinDotCd }
                    .testTag("pin_dots"),
                horizontalArrangement = Arrangement.spacedBy(WardSpacing.Md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until totalDots) {
                    val filled = i < filledCount
                    val isOptionalSlot = isCreateMode && i >= PinManager.MIN_PIN_LENGTH
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            isInCooldown -> colors.semanticRedTint
                            filled -> colors.accent
                            isOptionalSlot -> colors.hairline
                            else -> colors.cardLevel3
                        },
                        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 140),
                        label = "pin_dot_color"
                    )
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.15f else 1f,
                        animationSpec = WardMotion.controlSpring(reduceMotion),
                        label = "pin_dot_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Tactile circular numeric keypad
            val rows = listOf(
                listOf(1, 2, 3),
                listOf(4, 5, 6),
                listOf(7, 8, 9)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(WardSpacing.Md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(WardSpacing.Xl)) {
                        row.forEach { digit ->
                            KeypadDigitButton(
                                digit = digit,
                                enabled = !isInCooldown,
                                onClick = { onDigit(digit) }
                            )
                        }
                    }
                }

                // Bottom row: Confirm (in create mode once >= 4 digits) / Cancel, 0, Backspace
                Row(horizontalArrangement = Arrangement.spacedBy(WardSpacing.Xl)) {
                    val canConfirmCreate =
                        isCreateMode && state.enteredPin.length >= PinManager.MIN_PIN_LENGTH
                    when {
                        canConfirmCreate -> {
                            KeypadActionButton(
                                onClick = onConfirmCreate,
                                enabled = !isInCooldown,
                                contentDescription = stringResource(R.string.action_save),
                                icon = WardIcons.Check,
                                tint = colors.accent,
                                containerColor = colors.accentTint,
                                testTag = "pin_confirm_button"
                            )
                        }
                        onCancel != null -> {
                            KeypadActionButton(
                                onClick = onCancel,
                                enabled = true,
                                contentDescription = stringResource(R.string.action_cancel),
                                icon = WardIcons.Close,
                                tint = colors.textSecondary,
                                containerColor = colors.canvas,
                                testTag = "pin_cancel_button"
                            )
                        }
                        else -> {
                            Spacer(modifier = Modifier.size(76.dp))
                        }
                    }

                    KeypadDigitButton(
                        digit = 0,
                        enabled = !isInCooldown,
                        onClick = { onDigit(0) }
                    )

                    KeypadActionButton(
                        onClick = onBackspace,
                        enabled = !isInCooldown && state.enteredPin.isNotEmpty(),
                        contentDescription = stringResource(R.string.cd_backspace),
                        icon = WardIcons.Backspace,
                        tint = if (state.enteredPin.isNotEmpty()) colors.textPrimary else colors.textTertiary,
                        containerColor = colors.canvas,
                        testTag = "pin_backspace_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    digit: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = WardMotion.controlSpring(reduceMotion),
        label = "keypad_digit_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed && enabled) colors.cardLevel3 else colors.cardLevel1,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 140),
        label = "keypad_digit_bg"
    )

    Box(
        modifier = Modifier
            .size(76.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.dp, color = colors.hairline, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("pin_key_$digit"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium
            ).tabularNums(),
            color = colors.textPrimary
        )
    }
}

@Composable
private fun KeypadActionButton(
    onClick: () -> Unit,
    enabled: Boolean,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    testTag: String
) {
    val reduceMotion = WardTheme.reduceMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = WardMotion.controlSpring(reduceMotion),
        label = "keypad_action_scale"
    )

    Box(
        modifier = Modifier
            .size(76.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

internal fun formatCooldownTimer(seconds: Int): String {
    val clamped = seconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
