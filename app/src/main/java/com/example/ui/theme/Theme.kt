package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.GlassThemePreset

/** Canonical 3-token radius scale used across the entire app. */
object GlassRadius {
    val Small = 12.dp
    val Medium = 20.dp
    val Large = 28.dp
}

/** Canonical 4/8dp spacing rhythm tokens. */
object GlassSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Screen = 20.dp
    val Section = 24.dp
}

private val GlassNoteShapes = Shapes(
    small = RoundedCornerShape(GlassRadius.Small),
    medium = RoundedCornerShape(GlassRadius.Medium),
    large = RoundedCornerShape(GlassRadius.Large),
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

val MaterialTheme.glass: GlassNotePalette
    @Composable
    @ReadOnlyComposable
    get() = LocalGlassPalette.current

@Composable
fun GlassNoteTheme(
    activePreset: GlassThemePreset = GlassThemePreset.AMBER_STICKY,
    isLightMode: Boolean = false,
    useClassicUi: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = when {
        useClassicUi && isLightMode -> ClassicLightGlassPalette
        useClassicUi -> ClassicDarkGlassPalette
        isLightMode -> LightGlassPalette
        else -> DarkGlassPalette
    }
    val accent = activePreset.accentColor(isLightMode)
    val onAccent = activePreset.badgeTextColor(isLightMode)
    val outline = activePreset.borderColor(isLightMode, isClassicUi = useClassicUi)

    val colorScheme = if (isLightMode) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent.copy(alpha = 0.85f),
            onSecondary = onAccent,
            background = palette.canvasBackground,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = outline,
            outlineVariant = palette.glassBorderSubtle,
            error = palette.danger,
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent.copy(alpha = 0.85f),
            onSecondary = onAccent,
            background = palette.canvasBackground,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = outline,
            outlineVariant = palette.glassBorderSubtle,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GlassNoteTypography,
            shapes = GlassNoteShapes,
            content = content,
        )
    }
}
