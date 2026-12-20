package com.cybertouch.data

import kotlinx.serialization.Serializable

@Serializable
enum class AvatarShape { CIRCLE, ROUNDED_SQUARE, ORIGINAL }

@Serializable
enum class IconStyle { GLASS, SOLID, MINIMAL }

@Serializable
enum class MenuLayout { GRID, LIST }

@Serializable
enum class TapAction(val title: String) {
    OPEN_MENU("Open control menu"),
    HOME("Go Home"),
    BACK("Go Back"),
    NONE("Do nothing")
}

@Serializable
enum class DoubleTapAction(val title: String) {
    LOCK_SCREEN("Lock screen"),
    OPEN_MENU("Open control menu"),
    HIDE_AVATAR("Hide avatar"),
    NONE("Do nothing")
}

@Serializable
enum class LongPressAction(val title: String) {
    OPEN_MENU("Open control menu"),
    LOCK_SCREEN("Lock screen"),
    HIDE_AVATAR("Hide avatar"),
    NONE("Do nothing")
}

@Serializable
enum class ActionType(val title: String, val category: String) {
    HOME("Home", "Navigation"),
    BACK("Back", "Navigation"),
    RECENTS("Recents", "Navigation"),
    LOCK_SCREEN("Lock", "System"),
    SCREENSHOT("Screenshot", "Capture"),
    NOTIFICATIONS("Notifications", "System"),
    QUICK_SETTINGS("Quick Settings", "System"),
    VOLUME_UP("Volume +", "Sound"),
    VOLUME_DOWN("Volume −", "Sound"),
    BRIGHTNESS("Brightness", "Display"),
    FLASHLIGHT("Flashlight", "Hardware"),
    SCREEN_RECORD("Record", "Capture"),
    WIFI("Wi-Fi", "Connectivity"),
    BLUETOOTH("Bluetooth", "Connectivity"),
    MOBILE_DATA("Mobile Data", "Connectivity"),
    AIRPLANE("Airplane", "Connectivity"),
    APPS("Apps", "Launcher"),
    CUSTOM_APP("App Shortcut", "Launcher"),
    HIDE_AVATAR("Hide Avatar", "Cyber Touch"),
    OPEN_SETTINGS("Settings", "Cyber Touch")
}

@Serializable
data class MenuItemConfig(
    val type: ActionType,
    val customPackage: String? = null,
    val customLabel: String? = null,
    val visible: Boolean = true
) {
    val key: String get() = type.name + ":" + (customPackage ?: "")
}

@Serializable
data class AvatarConfig(
    val imagePath: String? = null,
    val sizeDp: Int = 64,
    val opacity: Float = 1f,
    val shape: AvatarShape = AvatarShape.CIRCLE,
    val borderWidth: Int = 2,
    val borderColor: Long = 0xFF00E5FF,
    val glowEnabled: Boolean = true,
    val glowColor: Long = 0xFF00E5FF,
    val shadowEnabled: Boolean = true,
    val cornerRadius: Int = 22,
    val floatSpeed: Float = 1f,
    val snapToEdges: Boolean = true,
    val xRatio: Float = 0.93f,
    val yRatio: Float = 0.58f,
    val animationsEnabled: Boolean = true,
    val idleAnimation: Boolean = true,
    val blink: Boolean = true,
    val breathing: Boolean = true,
    val touchReaction: Boolean = true,
    val dragReaction: Boolean = true,
    val menuReaction: Boolean = true,
    val chargingReaction: Boolean = true,
    val sleeping: Boolean = false,
    val tapAction: TapAction = TapAction.OPEN_MENU,
    val doubleTapAction: DoubleTapAction = DoubleTapAction.NONE,
    val longPressAction: LongPressAction = LongPressAction.OPEN_MENU
)

@Serializable
data class ThemeConfig(
    val name: String = "Cyber Neon",
    val accent: Long = 0xFF00E5FF,
    val secondary: Long = 0xFFB14EFF,
    val background: Long = 0xFF05070C,
    val glassAlpha: Float = 0.62f,
    val cornerRadius: Int = 28,
    val iconStyle: IconStyle = IconStyle.GLASS,
    val menuColumns: Int = 4,
    val menuLayout: MenuLayout = MenuLayout.GRID,
    val glowIntensity: Float = 1f
)

@Serializable
data class Profile(
    val id: String,
    val name: String,
    val avatar: AvatarConfig,
    val theme: ThemeConfig,
    val menu: List<MenuItemConfig>,
    val createdAt: Long = 0L
)

@Serializable
data class AdminConfig(
    /** Shake the phone to open/close the control menu (admin mode only). */
    val shakeToOpen: Boolean = false,
    /** Read voice command results aloud using Android TextToSpeech. */
    val spokenFeedback: Boolean = false
)

@Serializable
data class AppSettings(
    val avatar: AvatarConfig = AvatarConfig(),
    val theme: ThemeConfig = ThemeConfig(),
    val menu: List<MenuItemConfig> = defaultMenu(),
    val overlayEnabled: Boolean = false,
    val startOnBoot: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val profiles: List<Profile> = emptyList(),
    /** Local admin session. The admin account is a device-local easter egg, not a security boundary. */
    val adminMode: Boolean = false,
    /** Theme restored when the admin logs out. */
    val preAdminTheme: ThemeConfig? = null,
    /** Admin-only automation preferences. */
    val admin: AdminConfig = AdminConfig()
) {
    companion object {
        fun defaultMenu(): List<MenuItemConfig> = listOf(
            MenuItemConfig(ActionType.HOME),
            MenuItemConfig(ActionType.BACK),
            MenuItemConfig(ActionType.RECENTS),
            MenuItemConfig(ActionType.LOCK_SCREEN),
            MenuItemConfig(ActionType.SCREENSHOT),
            MenuItemConfig(ActionType.NOTIFICATIONS),
            MenuItemConfig(ActionType.QUICK_SETTINGS),
            MenuItemConfig(ActionType.VOLUME_UP),
            MenuItemConfig(ActionType.VOLUME_DOWN),
            MenuItemConfig(ActionType.BRIGHTNESS),
            MenuItemConfig(ActionType.FLASHLIGHT),
            MenuItemConfig(ActionType.SCREEN_RECORD),
            MenuItemConfig(ActionType.WIFI),
            MenuItemConfig(ActionType.BLUETOOTH),
            MenuItemConfig(ActionType.MOBILE_DATA),
            MenuItemConfig(ActionType.AIRPLANE),
            MenuItemConfig(ActionType.APPS),
            MenuItemConfig(ActionType.HIDE_AVATAR),
            MenuItemConfig(ActionType.OPEN_SETTINGS)
        )
    }
}
