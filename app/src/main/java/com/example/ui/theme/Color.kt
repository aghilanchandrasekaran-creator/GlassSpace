package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class GlassNotePalette(
    val isLight: Boolean,
    val canvasBackground: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val glassSurface: Color,
    val glassBorderSubtle: Color,
    val glassSheenTop: Color,
    val pillBackground: Color,
    val pillBorder: Color,
    val inactiveSwitchTrack: Color,
    val dockBackground: Color,
    val bannerBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val checkIconOnFill: Color,
    val danger: Color,
    val success: Color,
    val successSoft: Color,
    val isClassicUi: Boolean = false,
)

/**
 * Quiet-premium neutral graphite dark palette.
 * Contrast on surface (#14161B):
 * - textPrimary   (#F4F5F7): ~16.0:1
 * - textSecondary (#A1A7B3):  ~7.5:1
 * - textMuted     (#838A98):  ~5.1:1 (passes WCAG AA 4.5:1)
 */
val DarkGlassPalette = GlassNotePalette(
    isLight = false,
    canvasBackground = Color(0xFF0C0D10),
    surface = Color(0xFF14161B),
    surfaceVariant = Color(0xFF1C1F26),
    glassSurface = Color(0xE614161B),
    glassBorderSubtle = Color(0x1AFFFFFF),
    glassSheenTop = Color(0x12FFFFFF),
    pillBackground = Color(0x0FFFFFFF),
    pillBorder = Color(0x16FFFFFF),
    inactiveSwitchTrack = Color(0x26FFFFFF),
    dockBackground = Color(0xF014161B),
    bannerBackground = Color(0xF5181B22),
    textPrimary = Color(0xFFF4F5F7),
    textSecondary = Color(0xFFA1A7B3),
    textMuted = Color(0xFF838A98),
    checkIconOnFill = Color(0xFF0C0D10),
    danger = Color(0xFFF26D7D),
    success = Color(0xFF45C486),
    successSoft = Color(0x2445C486),
    isClassicUi = false,
)

/**
 * Quiet-premium warm alabaster light palette.
 * Contrast on surface (#FFFFFF):
 * - textPrimary   (#14161A): ~18.1:1
 * - textSecondary (#4D535E):  ~7.7:1
 * - textMuted     (#636975):  ~5.4:1 (passes WCAG AA 4.5:1)
 */
val LightGlassPalette = GlassNotePalette(
    isLight = true,
    canvasBackground = Color(0xFFF6F6F4),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECECE8),
    glassSurface = Color(0xF2FFFFFF),
    glassBorderSubtle = Color(0x140F1115),
    glassSheenTop = Color(0xB3FFFFFF),
    pillBackground = Color(0x0A0F1115),
    pillBorder = Color(0x120F1115),
    inactiveSwitchTrack = Color(0x1E0F1115),
    dockBackground = Color(0xF7FFFFFF),
    bannerBackground = Color(0xFAFFFFFF),
    textPrimary = Color(0xFF14161A),
    textSecondary = Color(0xFF4D535E),
    textMuted = Color(0xFF636975),
    checkIconOnFill = Color(0xFFFFFFFF),
    danger = Color(0xFFC92A42),
    success = Color(0xFF15804D),
    successSoft = Color(0x1A15804D),
    isClassicUi = false,
)

/** Classic glassmorphism dark palette (legacy UI option). */
val ClassicDarkGlassPalette = GlassNotePalette(
    isLight = false,
    canvasBackground = Color(0xFF090B10),
    surface = Color(0xFF10151F),
    surfaceVariant = Color(0xFF18202E),
    glassSurface = Color(0xE610151F),
    glassBorderSubtle = Color(0x26FFFFFF),
    glassSheenTop = Color(0x1FFFFFFF),
    pillBackground = Color(0x14FFFFFF),
    pillBorder = Color(0x22FFFFFF),
    inactiveSwitchTrack = Color(0x33FFFFFF),
    dockBackground = Color(0xEE0F141E),
    bannerBackground = Color(0xF5101622),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    checkIconOnFill = Color(0xFF090B10),
    danger = Color(0xFFFB7185),
    success = Color(0xFF4ADE80),
    successSoft = Color(0x2E22C55E),
    isClassicUi = true,
)

/** Classic glassmorphism light palette (legacy UI option). */
val ClassicLightGlassPalette = GlassNotePalette(
    isLight = true,
    canvasBackground = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE2E8F0),
    glassSurface = Color(0xF2FFFFFF),
    glassBorderSubtle = Color(0x1F0F172A),
    glassSheenTop = Color(0xB3FFFFFF),
    pillBackground = Color(0x0F0F172A),
    pillBorder = Color(0x1A0F172A),
    inactiveSwitchTrack = Color(0x260F172A),
    dockBackground = Color(0xF5FFFFFF),
    bannerBackground = Color(0xFAFFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    checkIconOnFill = Color(0xFFFFFFFF),
    danger = Color(0xFFE11D48),
    success = Color(0xFF16A34A),
    successSoft = Color(0x2616A34A),
    isClassicUi = true,
)
