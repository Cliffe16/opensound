package com.opensound.oraimo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OpenSoundPalette(
    val isDark: Boolean,
    val canvas: Color,
    val deck: Color,
    val surface: Color,
    val pill: Color,
    val hairline: Color,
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
    canvas = Color(0xFFFFFFFF),
    deck = Color(0xFFF3F4F6),
    surface = Color(0xFFF7F8FA),
    pill = Color(0xFFE8EAEE),
    hairline = Color(0xFFE9EBEF),
    inkPrimary = Color(0xFF0C0D10),
    inkSecondary = Color(0xFF636A75),
    inkMuted = Color(0xFF9AA1AD),
    accent = Color(0xFF16A34A),
    accentSoft = Color(0xFFE7F7ED),
    onAccent = Color(0xFFFFFFFF),
    warning = Color(0xFFC27803),
    warningSoft = Color(0xFFFEF3DC),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEE2E2),
    artworkBackdrop = Color(0xFF0C0E13)
)

val DarkPalette = OpenSoundPalette(
    isDark = true,
    canvas = Color(0xFF090A0D),
    deck = Color(0xFF13151B),
    surface = Color(0xFF161920),
    pill = Color(0xFF1F232D),
    hairline = Color(0xFF20242E),
    inkPrimary = Color(0xFFFAFAFB),
    inkSecondary = Color(0xFF8C929F),
    inkMuted = Color(0xFF5A606D),
    accent = Color(0xFF34D369),
    accentSoft = Color(0xFF12281B),
    onAccent = Color(0xFF06150B),
    warning = Color(0xFFF5B642),
    warningSoft = Color(0xFF2B2212),
    danger = Color(0xFFFF6467),
    dangerSoft = Color(0xFF2D1719),
    artworkBackdrop = Color(0xFF090A0D)
)

val LocalOpenSoundPalette = staticCompositionLocalOf { DarkPalette }
