package com.cybertouch.ui.theme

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

val CyberWhite = Color(0xFFEAF5FF)
val CyberMuted = Color(0xFF8FA6BE)
val CyberDim = Color(0xFF5E7389)
val CyberDanger = Color(0xFFFF5C7A)
val CyberSuccess = Color(0xFF4DFF9B)
