package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InstalledAppItem
import com.example.ui.AppFilterTab
import com.example.ui.components.WardGroupedCard
import com.example.ui.components.WardIcons
import com.example.ui.components.WardInsetDivider
import com.example.ui.components.WardSegmentedControl
import com.example.ui.components.WardSwitch
import com.example.ui.theme.WardRadii
import com.example.ui.theme.WardSpacing
import com.example.ui.theme.WardTheme

@Composable
fun AppsScreen(
    apps: List<InstalledAppItem>,
    filterTab: AppFilterTab,
    searchQuery: String,
    onSelectFilter: (AppFilterTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleAppBlock: (String, Boolean) -> Unit,
    onToggleInternetBlock: (String, Boolean) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    val blockedLabel = stringResource(R.string.tab_blocked)
    val allLabel = stringResource(R.string.tab_all)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + WardSpacing.Md,
            bottom = contentPadding.calculateBottomPadding() + WardSpacing.Xl,
            start = WardSpacing.Md,
            end = WardSpacing.Md
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "header_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(WardSpacing.Sm)
            ) {
                WardSegmentedControl(
                    options = listOf(blockedLabel, allLabel),
                    selectedIndex = if (filterTab == AppFilterTab.BLOCKED) 0 else 1,
                    onSelect = { index ->
                        onSelectFilter(if (index == 0) AppFilterTab.BLOCKED else AppFilterTab.ALL)
                    },
                    modifier = Modifier.testTag("apps_segmented_control")
                )

                WardSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = stringResource(R.string.search_placeholder),
                    modifier = Modifier.testTag("apps_search_field")
                )
            }
            Spacer(modifier = Modifier.height(WardSpacing.Md))
        }

        if (apps.isEmpty()) {
            item(key = "empty_state") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(vertical = 72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.empty_apps),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textTertiary,
                        modifier = Modifier.testTag("apps_empty_state")
                    )
                }
            }
        } else {
            item(key = "apps_grouped_card") {
                WardGroupedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    apps.forEachIndexed { index, app ->
                        AppRuleRow(
                            item = app,
                            onToggleInternet = { onToggleInternetBlock(app.packageName, !app.isInternetBlocked) },
                            onToggleAppBlock = { checked -> onToggleAppBlock(app.packageName, checked) }
                        )
                        if (index < apps.lastIndex) {
                            WardInsetDivider(horizontalInset = WardSpacing.Md)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WardSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    val shape = RoundedCornerShape(WardRadii.Input)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(colors.cardLevel1)
            .border(width = 1.dp, color = colors.hairline, shape = shape)
            .padding(horizontal = WardSpacing.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WardSpacing.Xs)
    ) {
        Icon(
            imageVector = WardIcons.Search,
            contentDescription = stringResource(R.string.cd_search),
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp)
        )

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textTertiary,
                    maxLines = 1
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onQueryChange("") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = WardIcons.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = colors.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AppRuleRow(
    item: InstalledAppItem,
    onToggleInternet: () -> Unit,
    onToggleAppBlock: (Boolean) -> Unit
) {
    val colors = WardTheme.colors
    val reduceMotion = WardTheme.reduceMotion

    val internetBg by animateColorAsState(
        targetValue = if (item.isInternetBlocked) colors.semanticRedTint else colors.cardLevel2,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150),
        label = "internet_btn_bg"
    )
    val internetTint by animateColorAsState(
        targetValue = if (item.isInternetBlocked) colors.semanticRed else colors.textSecondary,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150),
        label = "internet_btn_tint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = WardSpacing.Md,
                end = WardSpacing.Xs,
                top = WardSpacing.Xs,
                bottom = WardSpacing.Xs
            )
            .testTag("app_row_${item.packageName}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WardSpacing.Sm)
    ) {
        AppIconTile(drawable = item.icon, size = 40.dp)

        Text(
            text = item.label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Independent Internet Block toggle icon button (48dp touch target)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Switch,
                    onClick = onToggleInternet
                )
                .testTag("internet_toggle_${item.packageName}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(internetBg)
                    .border(
                        width = 1.dp,
                        color = if (item.isInternetBlocked) colors.semanticRed.copy(alpha = 0.25f) else colors.hairline,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isInternetBlocked) WardIcons.GlobeOff else WardIcons.Globe,
                    contentDescription = stringResource(R.string.cd_internet_toggle),
                    tint = internetTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Independent App Block switch
        WardSwitch(
            checked = item.isAppBlocked,
            onCheckedChange = onToggleAppBlock,
            activeColor = colors.semanticRed,
            modifier = Modifier.testTag("app_block_switch_${item.packageName}")
        )
    }
}

@Composable
internal fun AppIconTile(
    drawable: Drawable?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    val bitmap = remember(drawable) { drawable?.toSafeBitmap() }
    val shape = RoundedCornerShape(WardRadii.IconTile)

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(colors.cardLevel2)
                .border(width = 1.dp, color = colors.hairline, shape = shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = WardIcons.AppPlaceholder,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

private fun Drawable.toSafeBitmap(): androidx.compose.ui.graphics.ImageBitmap? {
    return runCatching {
        val w = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(192) ?: 96
        val h = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(192) ?: 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, w, h)
        draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}
