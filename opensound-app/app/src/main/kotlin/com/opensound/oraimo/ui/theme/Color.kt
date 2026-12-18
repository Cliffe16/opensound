package com.opensound.oraimo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OpenSoundPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val divider: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val artworkBackdrop: Color
)

val LightPalette = OpenSoundPalette(
    isDark = false,
    canvas = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDEFF3),
    divider = Color(0xFFE3E6EC),
    inkPrimary = Color(0xFF14171C),
    inkSecondary = Color(0xFF5D6572),
    inkMuted = Color(0xFF8891A0),
    accent = Color(0xFF287D49),
    accentSoft = Color(0xFFE6F4EB),
    onAccent = Color(0xFFFFFFFF),
    warning = Color(0xFFB7791F),
    warningSoft = Color(0xFFFEF3DC),
    danger = Color(0xFFC53030),
    dangerSoft = Color(0xFFFDECEC),
    artworkBackdrop = Color(0xFF101319)
)

val DarkPalette = OpenSoundPalette(
    isDark = true,
    canvas = Color(0xFF111317),
    surface = Color(0xFF1A1D23),
    surfaceSubtle = Color(0xFF242830),
    divider = Color(0xFF2A2F39),
    inkPrimary = Color(0xFFF1F3F6),
    inkSecondary = Color(0xFF9AA2AE),
    inkMuted = Color(0xFF6E7684),
    accent = Color(0xFF4CA96E),
    accentSoft = Color(0xFF1D3025),
    onAccent = Color(0xFF0A140E),
    warning = Color(0xFFE0A43B),
    warningSoft = Color(0xFF2C2416),
    danger = Color(0xFFE56B6B),
    dangerSoft = Color(0xFF2E1C1E),
    artworkBackdrop = Color(0xFF0D1015)
)

val LocalOpenSoundPalette = staticCompositionLocalOf { LightPalette }
