package com.cybertouch.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cybertouch.data.ThemeConfig

val LocalThemeConfig = staticCompositionLocalOf { ThemeConfig() }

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
    val scheme = remember(theme.accent, theme.secondary, theme.background) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF02060A),
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = accent,
            secondary = secondary,
            onSecondary = Color(0xFF02060A),
            secondaryContainer = secondary.copy(alpha = 0.18f),
            onSecondaryContainer = secondary,
            tertiary = accent,
            onTertiary = Color(0xFF02060A),
            background = background,
            onBackground = CyberWhite,
            surface = background,
            onSurface = CyberWhite,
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
    androidx.compose.runtime.CompositionLocalProvider(LocalThemeConfig provides theme) {
        MaterialTheme(
            colorScheme = scheme,
            typography = CyberTypography,
            shapes = CyberShapes,
            content = content
        )
    }
}
