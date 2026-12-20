package com.cybertouch.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.cybertouch.data.ThemeConfig

val LocalThemeConfig = staticCompositionLocalOf { ThemeConfig() }

/**
 * Colours that depend on whether the active theme is dark or light. The built-in themes
 * are dark; the admin "White Gold" theme is light. Components read this palette instead of
 * hard-coding white, so both modes stay readable.
 */
@Immutable
data class CyberPalette(
    val isLight: Boolean,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val onSurfaceDim: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassHighlight: Color,
    val glassBorder: Color,
    val chipFill: Color,
    val chipBorder: Color,
    val trackInactive: Color,
    val divider: Color,
    val gridLine: Color,
    val scrim: Color,
    val onAccent: Color,
    val activeFill: Color,
    val activeBorder: Color
)

fun isLightTheme(theme: ThemeConfig): Boolean = Color(theme.background).luminance() > 0.5f

fun cyberPaletteFor(theme: ThemeConfig): CyberPalette {
    val background = Color(theme.background)
    val accent = Color(theme.accent)
    val light = background.luminance() > 0.5f
    return if (light) {
        CyberPalette(
            isLight = true,
            onSurface = Color(0xFF211B10),
            onSurfaceMuted = Color(0xFF6D6352),
            onSurfaceDim = Color(0xFF9A8F7C),
            glassFill = Color(0xFFFFFFFF).copy(alpha = (0.58f + theme.glassAlpha * 0.30f).coerceIn(0.55f, 0.95f)),
            glassFillStrong = Color(0xFFFFFDF7).copy(alpha = 0.98f),
            glassHighlight = Color.White.copy(alpha = 0.75f),
            glassBorder = Color(0xFF000000).copy(alpha = 0.10f),
            chipFill = Color(0xFF000000).copy(alpha = 0.055f),
            chipBorder = Color(0xFF000000).copy(alpha = 0.10f),
            trackInactive = Color(0xFF000000).copy(alpha = 0.12f),
            divider = Color(0xFF000000).copy(alpha = 0.08f),
            gridLine = Color(0xFF000000).copy(alpha = 0.035f),
            scrim = Color(0xFF1A160F).copy(alpha = 0.30f),
            onAccent = Color(0xFF1E1A12),
            activeFill = accent.copy(alpha = 0.14f),
            activeBorder = accent.copy(alpha = 0.48f)
        )
    } else {
        CyberPalette(
            isLight = false,
            onSurface = Color(0xFFEAF5FF),
            onSurfaceMuted = Color(0xFF8FA6BE),
            onSurfaceDim = Color(0xFF5E7389),
            glassFill = background.copy(alpha = (0.30f + theme.glassAlpha * 0.45f).coerceIn(0.2f, 0.9f)),
            glassFillStrong = background.copy(alpha = 0.97f),
            glassHighlight = Color.White.copy(alpha = 0.085f),
            glassBorder = Color.White.copy(alpha = 0.10f),
            chipFill = Color.White.copy(alpha = 0.05f),
            chipBorder = Color.White.copy(alpha = 0.10f),
            trackInactive = Color.White.copy(alpha = 0.12f),
            divider = Color.White.copy(alpha = 0.07f),
            gridLine = Color.White.copy(alpha = 0.022f),
            scrim = Color.Black.copy(alpha = 0.30f),
            onAccent = Color(0xFF02060A),
            activeFill = accent.copy(alpha = 0.12f),
            activeBorder = accent.copy(alpha = 0.45f)
        )
    }
}

val LocalCyberPalette = staticCompositionLocalOf { cyberPaletteFor(ThemeConfig()) }

private val CyberShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CyberTouchTheme(theme: ThemeConfig, content: @Composable () -> Unit) {
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    val background = Color(theme.background)
    val palette = remember(theme) { cyberPaletteFor(theme) }
    val scheme = remember(theme) {
        if (palette.isLight) {
            lightColorScheme(
                primary = accent,
                onPrimary = palette.onAccent,
                primaryContainer = accent.copy(alpha = 0.18f),
                onPrimaryContainer = accent,
                secondary = secondary,
                onSecondary = palette.onAccent,
                secondaryContainer = secondary.copy(alpha = 0.18f),
                onSecondaryContainer = secondary,
                tertiary = accent,
                onTertiary = palette.onAccent,
                background = background,
                onBackground = palette.onSurface,
                surface = background,
                onSurface = palette.onSurface,
                surfaceVariant = Color(0xFFEDE4D0),
                onSurfaceVariant = palette.onSurfaceMuted,
                surfaceContainer = Color(0xFFF1EADB),
                surfaceContainerHigh = Color(0xFFE9DFC8),
                outline = Color(0xFFB7A98D),
                outlineVariant = Color(0xFFD8CCB2),
                error = CyberDanger,
                onError = Color.White
            )
        } else {
            darkColorScheme(
                primary = accent,
                onPrimary = palette.onAccent,
                primaryContainer = accent.copy(alpha = 0.18f),
                onPrimaryContainer = accent,
                secondary = secondary,
                onSecondary = palette.onAccent,
                secondaryContainer = secondary.copy(alpha = 0.18f),
                onSecondaryContainer = secondary,
                tertiary = accent,
                onTertiary = palette.onAccent,
                background = background,
                onBackground = palette.onSurface,
                surface = background,
                onSurface = palette.onSurface,
                surfaceVariant = Color(0xFF101827),
                onSurfaceVariant = Color(0xFF9FB3C8),
                surfaceContainer = Color(0xFF0C1320),
                surfaceContainerHigh = Color(0xFF121B2B),
                outline = Color(0xFF2A3A4F),
                outlineVariant = Color(0xFF1A2433),
                error = CyberDanger,
                onError = Color.White
            )
        }
    }
    CompositionLocalProvider(
        LocalThemeConfig provides theme,
        LocalCyberPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = CyberTypography,
            shapes = CyberShapes,
            content = content
        )
    }
}
