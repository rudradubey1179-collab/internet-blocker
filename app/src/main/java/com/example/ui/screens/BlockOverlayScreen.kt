package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.WardCapsuleButton
import com.example.ui.theme.WardSpacing
import com.example.ui.theme.WardTheme

@Composable
fun BlockOverlayScreen(
    appName: String,
    appIcon: Drawable?,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = WardTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(WardSpacing.Xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            AppIconTile(
                drawable = appIcon,
                size = 80.dp
            )

            Spacer(modifier = Modifier.height(WardSpacing.Lg))

            Text(
                text = appName,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("blocked_app_name")
            )

            Spacer(modifier = Modifier.height(WardSpacing.Xxl))

            WardCapsuleButton(
                text = stringResource(R.string.action_unlock),
                onClick = onUnlockClick,
                modifier = Modifier.testTag("block_unlock_button")
            )
        }
    }
}
