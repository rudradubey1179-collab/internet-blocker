package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WardMotion
import com.example.ui.theme.WardRadii
import com.example.ui.theme.WardSpacing
import com.example.ui.theme.WardTheme

/**
 * Tactile press-scale modifier using spring physics on GPU graphicsLayer, with zero Material ripple.
 */
fun Modifier.wardPressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    role: Role? = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = WardTheme.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = WardMotion.controlSpring(reduceMotion),
        label = "ward_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * One UI grouped card container with 24dp radius, Level 1 tonal surface, and single 1dp hairline.
 * Never stacks borders; rows inside use inset 1dp horizontal dividers omitted on the last row.
 */
@Composable
fun WardGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = WardTheme.colors
    val shape = RoundedCornerShape(WardRadii.GroupedCard)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.cardLevel1)
            .border(width = 1.dp, color = colors.hairline, shape = shape),
        content = content
    )
}

@Composable
fun WardInsetDivider(
    modifier: Modifier = Modifier,
    horizontalInset: Dp = WardSpacing.Md
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset)
            .height(1.dp)
            .background(WardTheme.colors.hairline)
    )
}

@Composable
fun WardStatusDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Custom Apple x One UI tactile toggle switch with damped spring thumb glide and zero ripple.
 * Preserves a full 48dp touch target around the compact visual track.
 */
@Composable
fun WardSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = WardTheme.colors.semanticGreen,
    enabled: Boolean = true
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion

    val trackColor by animateColorAsState(
        targetValue = if (checked) activeColor else colors.switchTrackOff,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
        label = "ward_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = WardMotion.controlSpring(reduceMotion),
        label = "ward_switch_thumb"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = WardMotion.controlSpring(reduceMotion),
        label = "ward_switch_scale"
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(28.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.45f
                }
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.switchThumb)
            )
        }
    }
}

/**
 * Capsule segmented control with explicit 4dp uniform inner track padding and spring-gliding pill.
 * Zero collision with outer hairline border.
 */
@Composable
fun WardSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(if (colors.isDark) colors.cardLevel1 else colors.cardLevel2)
            .border(width = 1.dp, color = colors.hairline, shape = CircleShape)
            .padding(4.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = WardMotion.controlSpring(reduceMotion),
            label = "ward_segment_pill"
        )

        // Gliding active pill strictly inside the 4dp track padding
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(if (colors.isDark) colors.cardLevel3 else colors.cardLevel1)
                .border(
                    width = 1.dp,
                    color = colors.hairlineActive,
                    shape = CircleShape
                )
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150),
                    label = "ward_segment_text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Clean primary capsule button with press-scale spring feedback and zero ripple.
 */
@Composable
fun WardCapsuleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = WardTheme.colors.accent,
    contentColor: Color = WardTheme.colors.onAccent,
    shape: Shape = CircleShape,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.4f))
            .wardPressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = WardSpacing.Xl),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Minimal bottom navigation capsule dock with explicit 4dp padding and sliding active pill.
 */
@Composable
fun WardBottomNavDock(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    appsLabel: String,
    protectionLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(colors.cardLevel1)
            .border(width = 1.dp, color = colors.hairline, shape = CircleShape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / 2
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedTab,
            animationSpec = WardMotion.controlSpring(reduceMotion),
            label = "ward_nav_pill"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(colors.accentTint)
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple(0, appsLabel, WardIcons.Grid),
                Triple(1, protectionLabel, WardIcons.Shield)
            ).forEach { (idx, label, icon) ->
                val active = selectedTab == idx
                val tint by animateColorAsState(
                    targetValue = if (active) colors.accent else colors.textSecondary,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150),
                    label = "ward_nav_tint"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelectTab(idx) }
                        ),
                    horizontalArrangement = Arrangement.spacedBy(WardSpacing.Xs, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
