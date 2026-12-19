package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class WardColorPalette(
    val isDark: Boolean,
    val canvas: Color,
    val cardLevel1: Color,
    val cardLevel2: Color,
    val cardLevel3: Color,
    val hairline: Color,
    val hairlineActive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentTint: Color,
    val semanticGreen: Color,
    val semanticGreenTint: Color,
    val semanticAmber: Color,
    val semanticAmberTint: Color,
    val semanticRed: Color,
    val semanticRedTint: Color,
    val switchTrackOff: Color,
    val switchThumb: Color,
    val onAccent: Color
)

val DarkWardPalette = WardColorPalette(
    isDark = true,
    canvas = Color(0xFF000000),
    cardLevel1 = Color(0xFF141417),
    cardLevel2 = Color(0xFF1C1C21),
    cardLevel3 = Color(0xFF25252B),
    hairline = Color(0x14FFFFFF),       // rgba(255,255,255,0.08)
    hairlineActive = Color(0x24FFFFFF), // rgba(255,255,255,0.14)
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF98989F),
    textTertiary = Color(0xFF5E5E66),
    accent = Color(0xFF0A84FF),
    accentTint = Color(0x1F0A84FF),     // 12% alpha
    semanticGreen = Color(0xFF30D158),
    semanticGreenTint = Color(0x1F30D158),
    semanticAmber = Color(0xFFFF9F0A),
    semanticAmberTint = Color(0x1FFF9F0A),
    semanticRed = Color(0xFFFF453A),
    semanticRedTint = Color(0x1FFF453A),
    switchTrackOff = Color(0xFF2C2C32),
    switchThumb = Color(0xFFFFFFFF),
    onAccent = Color(0xFFFFFFFF)
)

val LightWardPalette = WardColorPalette(
    isDark = false,
    canvas = Color(0xFFF4F4F6),
    cardLevel1 = Color(0xFFFFFFFF),
    cardLevel2 = Color(0xFFFAFAFC),
    cardLevel3 = Color(0xFFECECF0),
    hairline = Color(0x0F000000),       // rgba(0,0,0,0.06)
    hairlineActive = Color(0x1F000000), // rgba(0,0,0,0.12)
    textPrimary = Color(0xFF111114),
    textSecondary = Color(0xFF63636B),
    textTertiary = Color(0xFF9A9AA3),
    accent = Color(0xFF007AFF),
    accentTint = Color(0x1F007AFF),     // 12% alpha
    semanticGreen = Color(0xFF30D158),
    semanticGreenTint = Color(0x1F30D158),
    semanticAmber = Color(0xFFFF9F0A),
    semanticAmberTint = Color(0x1FFF9F0A),
    semanticRed = Color(0xFFFF453A),
    semanticRedTint = Color(0x1FFF453A),
    switchTrackOff = Color(0xFFDADAE0),
    switchThumb = Color(0xFFFFFFFF),
    onAccent = Color(0xFFFFFFFF)
)
