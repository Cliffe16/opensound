package com.opensound.oraimo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OpenSoundPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val divider: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentGlow: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val artworkBackdrop: Color
)

/**
 * Warm studio alabaster light palette inspired by industrial audio hardware
 * (clean warm paper canvas, crisp white surfaces, lively botanical signal green).
 */
val LightPalette = OpenSoundPalette(
    isDark = false,
    canvas = Color(0xFFF4F3EF),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFBFBF9),
    surfaceSubtle = Color(0xFFEBEAE4),
    border = Color(0xFFE5E3DC),
    divider = Color(0xFFEBE9E3),
    inkPrimary = Color(0xFF141619),
    inkSecondary = Color(0xFF5A606B),
    inkMuted = Color(0xFF8C929E),
    accent = Color(0xFF1F9D4C),
    accentGlow = Color(0x241F9D4C),
    accentSoft = Color(0xFFE4F6EA),
    onAccent = Color(0xFFFFFFFF),
    warning = Color(0xFFC27803),
    warningSoft = Color(0xFFFEF3DC),
    danger = Color(0xFFD63939),
    dangerSoft = Color(0xFFFDECEC),
    artworkBackdrop = Color(0xFF0E1117)
)

/**
 * Smoked obsidian dark palette with tonal elevation and refined signal green
 * (distinct hardware presence without harsh pure-black neon contrast).
 */
val DarkPalette = OpenSoundPalette(
    isDark = true,
    canvas = Color(0xFF0E1014),
    surface = Color(0xFF171A21),
    surfaceElevated = Color(0xFF1F232C),
    surfaceSubtle = Color(0xFF262B36),
    border = Color(0xFF262B35),
    divider = Color(0xFF232832),
    inkPrimary = Color(0xFFF3F5F8),
    inkSecondary = Color(0xFF9AA3B2),
    inkMuted = Color(0xFF6B7382),
    accent = Color(0xFF5CD64F),
    accentGlow = Color(0x285CD64F),
    accentSoft = Color(0xFF192E1C),
    onAccent = Color(0xFF081409),
    warning = Color(0xFFF0AD4E),
    warningSoft = Color(0xFF2C2314),
    danger = Color(0xFFFF6B6B),
    dangerSoft = Color(0xFF2E1A1D),
    artworkBackdrop = Color(0xFF0B0E13)
)

val LocalOpenSoundPalette = staticCompositionLocalOf { LightPalette }
