package com.cybertouch.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

fun Long.toColor(): Color = Color(this)

fun Color.toArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

fun Long.withAlpha(alpha: Float): Color = Color(this).copy(alpha = alpha.coerceIn(0f, 1f))

fun Color.blend(other: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = alpha + (other.alpha - alpha) * t
    )
}

/**
 * Text colours follow the active theme. Dark themes use the original cool neon whites;
 * the admin White Gold theme uses deep warm browns so text stays readable on cream.
 */
val CyberWhite: Color
    @Composable @ReadOnlyComposable get() = LocalCyberPalette.current.onSurface

val CyberMuted: Color
    @Composable @ReadOnlyComposable get() = LocalCyberPalette.current.onSurfaceMuted

val CyberDim: Color
    @Composable @ReadOnlyComposable get() = LocalCyberPalette.current.onSurfaceDim

val CyberDanger = Color(0xFFFF5C7A)
val CyberSuccess = Color(0xFF4DFF9B)
