package com.cybertouch.data

/** Built-in visual themes. Applying a preset keeps the user's menu and layout preferences. */
object ThemePresets {
    data class Preset(val id: String, val label: String, val theme: ThemeConfig)

    val presets: List<Preset> = listOf(
        Preset(
            "neon", "Cyber Neon",
            ThemeConfig(
                name = "Cyber Neon",
                accent = 0xFF00E5FF,
                secondary = 0xFFB14EFF,
                background = 0xFF05070C
            )
        ),
        Preset(
            "aurora", "Aurora",
            ThemeConfig(
                name = "Aurora",
                accent = 0xFF5CFFC8,
                secondary = 0xFF12B8FF,
                background = 0xFF04110F
            )
        ),
        Preset(
            "ember", "Ember",
            ThemeConfig(
                name = "Ember",
                accent = 0xFFFF7A45,
                secondary = 0xFFFF3D81,
                background = 0xFF12070A
            )
        ),
        Preset(
            "midnight", "Midnight",
            ThemeConfig(
                name = "Midnight",
                accent = 0xFF8EA2FF,
                secondary = 0xFFC084FC,
                background = 0xFF070912
            )
        ),
        Preset(
            "matrix", "Matrix",
            ThemeConfig(
                name = "Matrix",
                accent = 0xFF4DFF7C,
                secondary = 0xFF00E5FF,
                background = 0xFF030B07
            )
        ),
        Preset(
            "solar", "Solar",
            ThemeConfig(
                name = "Solar",
                accent = 0xFFFFD166,
                secondary = 0xFFFF8A3D,
                background = 0xFF0F0B05
            )
        )
    )

    /** Admin-only white & gold theme. Kept separate so it does not appear for normal users. */
    val adminGold: Preset = Preset(
        "white_gold", "White Gold",
        ThemeConfig(
            name = "White Gold",
            accent = 0xFF9C7A1E,
            secondary = 0xFFD4AF37,
            background = 0xFFFFFDF7,
            glassAlpha = 0.82f,
            cornerRadius = 26,
            iconStyle = IconStyle.GLASS,
            glowIntensity = 0.9f
        )
    )

    val accentSwatches: List<Long> = listOf(
        0xFF00E5FF, 0xFF5CFFC8, 0xFF4DFF7C, 0xFFFFD166,
        0xFFFF7A45, 0xFFFF3D81, 0xFFC084FC, 0xFF8EA2FF,
        0xFF9C7A1E, 0xFFD4AF37
    )

    val secondarySwatches: List<Long> = listOf(
        0xFFB14EFF, 0xFF12B8FF, 0xFF00E5FF, 0xFFFF3D81,
        0xFFFF8A3D, 0xFF34D399, 0xFFFF5C8A, 0xFFFFFFFF,
        0xFFD4AF37, 0xFF6B4E0E
    )

    val backgrounds: List<Long> = listOf(
        0xFF05070C, 0xFF04110F, 0xFF12070A, 0xFF070912,
        0xFF030B07, 0xFF0F0B05, 0xFF0C0C10, 0xFF000000,
        0xFFF7F2E3, 0xFFFFFFFF
    )
}

/** Animation presets. Each maps to the animation toggles on [AvatarConfig]. */
enum class AnimationPreset(val title: String, val description: String) {
    CALM("Calm", "Soft breathing and gentle bobbing"),
    ENERGETIC("Energetic", "Fast float with bounce, tilt and pulse"),
    MINIMAL("Minimal", "Static avatar with touch feedback only"),
    SLEEPY("Sleepy", "Slow drowsy drift with blinks"),
    CUSTOM("Custom", "Your own mix")
}
