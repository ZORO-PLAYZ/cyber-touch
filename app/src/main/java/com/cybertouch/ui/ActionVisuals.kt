package com.cybertouch.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.cybertouch.data.ActionType
import com.cybertouch.data.MenuItemConfig

fun ActionType.icon(): ImageVector = when (this) {
    ActionType.HOME -> Icons.Rounded.Home
    ActionType.BACK -> Icons.Rounded.ArrowBack
    ActionType.RECENTS -> Icons.Rounded.History
    ActionType.LOCK_SCREEN -> Icons.Rounded.Lock
    ActionType.SCREENSHOT -> Icons.Rounded.Screenshot
    ActionType.NOTIFICATIONS -> Icons.Rounded.Notifications
    ActionType.QUICK_SETTINGS -> Icons.Rounded.Tune
    ActionType.VOLUME_UP -> Icons.Rounded.VolumeUp
    ActionType.VOLUME_DOWN -> Icons.Rounded.VolumeDown
    ActionType.BRIGHTNESS -> Icons.Rounded.BrightnessMedium
    ActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    ActionType.SCREEN_RECORD -> Icons.Rounded.Videocam
    ActionType.WIFI -> Icons.Rounded.Wifi
    ActionType.BLUETOOTH -> Icons.Rounded.Bluetooth
    ActionType.MOBILE_DATA -> Icons.Rounded.SignalCellularAlt
    ActionType.AIRPLANE -> Icons.Rounded.AirplanemodeActive
    ActionType.APPS -> Icons.Rounded.Apps
    ActionType.CUSTOM_APP -> Icons.Rounded.Android
    ActionType.HIDE_AVATAR -> Icons.Rounded.VisibilityOff
    ActionType.OPEN_SETTINGS -> Icons.Rounded.Settings
}

fun MenuItemConfig.displayLabel(): String = when (type) {
    ActionType.CUSTOM_APP -> customLabel?.takeIf { it.isNotBlank() } ?: "App"
    else -> type.title
}

/** Short honest description of how each action is performed for the menu editor. */
fun ActionType.mechanismNote(): String = when (this) {
    ActionType.HOME, ActionType.BACK, ActionType.RECENTS -> "Accessibility service"
    ActionType.LOCK_SCREEN -> "Accessibility (Android 9+) or Device Admin"
    ActionType.SCREENSHOT -> "Accessibility (Android 11+) or MediaProjection"
    ActionType.NOTIFICATIONS -> "Accessibility service"
    ActionType.QUICK_SETTINGS -> "Accessibility (Android 12+), notifications fallback"
    ActionType.VOLUME_UP, ActionType.VOLUME_DOWN -> "Native audio manager"
    ActionType.BRIGHTNESS -> "System settings (Write Settings)"
    ActionType.FLASHLIGHT -> "Native torch mode"
    ActionType.SCREEN_RECORD -> "MediaProjection + MediaRecorder"
    ActionType.WIFI, ActionType.BLUETOOTH, ActionType.MOBILE_DATA, ActionType.AIRPLANE ->
        "Opens the matching Android settings screen"
    ActionType.APPS -> "In-menu app drawer"
    ActionType.CUSTOM_APP -> "Launches the selected app"
    ActionType.HIDE_AVATAR -> "Stops the floating overlay"
    ActionType.OPEN_SETTINGS -> "Opens Cyber Touch"
}
