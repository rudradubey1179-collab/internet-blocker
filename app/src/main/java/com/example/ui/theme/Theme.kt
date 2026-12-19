package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

object WardRadii {
    val GroupedCard = 24.dp
    val StandardCard = 20.dp
    val Sheet = 28.dp
    val SheetInnerButton = 12.dp
    val Input = 14.dp
    val IconTile = 12.dp
    val RowInner = 16.dp // 24dp card - 8dp padding = 16dp concentric
}

object WardSpacing {
    val Xxs = 4.dp
    val Xs = 8.dp
    val Sm = 12.dp
    val Md = 16.dp
    val Lg = 20.dp
    val Xl = 24.dp
    val Xxl = 32.dp
}

object WardMotion {
    fun <T> controlSpring(reduceMotion: Boolean = false) =
        if (reduceMotion) snap() else spring<T>(stiffness = 460f, dampingRatio = 0.79f)

    fun <T> sheetSpring(reduceMotion: Boolean = false) =
        if (reduceMotion) snap() else spring<T>(stiffness = 320f, dampingRatio = 0.90f)

    val DefaultControlSpring: SpringSpec<Float> =
        spring(stiffness = 460f, dampingRatio = 0.79f)
}

val LocalWardColors = staticCompositionLocalOf { DarkWardPalette }
val LocalReduceMotion = staticCompositionLocalOf { false }

private val WardShapes = Shapes(
    small = RoundedCornerShape(WardRadii.Input),
    medium = RoundedCornerShape(WardRadii.StandardCard),
    large = RoundedCornerShape(WardRadii.GroupedCard),
    extraLarge = RoundedCornerShape(WardRadii.Sheet)
)

object WardTheme {
    val colors: WardColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalWardColors.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current
}

@Composable
fun WardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkWardPalette else LightWardPalette
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale == 0f
    }

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.cardLevel1,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardLevel2,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.semanticRed,
            onError = palette.onAccent
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.cardLevel1,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardLevel2,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.semanticRed,
            onError = palette.onAccent
        )
    }

    CompositionLocalProvider(
        LocalWardColors provides palette,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = WardTypography,
            shapes = WardShapes,
            content = content
        )
    }
}
