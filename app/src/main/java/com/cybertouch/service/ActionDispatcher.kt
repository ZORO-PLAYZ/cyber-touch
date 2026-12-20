package com.cybertouch.service

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import com.cybertouch.core.AppShortcutLoader
import com.cybertouch.core.PermissionUtils
import com.cybertouch.data.ActionType
import com.cybertouch.data.MenuItemConfig

enum class CaptureMode { SCREENSHOT, RECORD }

sealed interface ActionOutcome {
    data object Done : ActionOutcome
    data class Message(val text: String) : ActionOutcome
    data object NeedsAccessibility : ActionOutcome
    data object NeedsLockSetup : ActionOutcome
    data class NeedsProjection(val mode: CaptureMode) : ActionOutcome
    data object NeedsWriteSettings : ActionOutcome
    data object NeedsLegacyStorage : ActionOutcome
    data object RecordingStopped : ActionOutcome
    data object OpenBrightness : ActionOutcome
    data object OpenApps : ActionOutcome
    data object OpenSettings : ActionOutcome
    data object HideAvatar : ActionOutcome
    data object NoFlash : ActionOutcome
}

/** Central place that maps a menu item to the right native Android API. */
object ActionDispatcher {

    fun accessibilityConnected(): Boolean = CyberAccessibilityService.instance != null

    fun performGlobal(action: Int): Boolean {
        val service = CyberAccessibilityService.instance ?: return false
        return runCatching { service.performAction(action) }.getOrDefault(false)
    }

    /** Locks the screen using Accessibility (Android 9+) or Device Admin (Android 8). */
    fun lockScreen(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && accessibilityConnected()) {
            if (performGlobal(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)) return true
        }
        if (PermissionUtils.isDeviceAdminActive(context)) {
            val dpm = context.getSystemService(DevicePolicyManager::class.java)
            if (dpm != null) {
                val ok = runCatching { dpm.lockNow() }.isSuccess
                if (ok) return true
            }
        }
        return false
    }

    private fun global(context: Context, action: Int): ActionOutcome =
        if (performGlobal(action)) ActionOutcome.Done else ActionOutcome.NeedsAccessibility

    private fun volume(context: Context, up: Boolean): ActionOutcome {
        val am = context.getSystemService(AudioManager::class.java)
            ?: return ActionOutcome.Message("Audio service unavailable")
        val stream = AudioManager.STREAM_MUSIC
        return runCatching {
            am.adjustStreamVolume(
                stream,
                if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI
            )
            val max = am.getStreamMaxVolume(stream)
            val cur = am.getStreamVolume(stream)
            val pct = if (max > 0) (cur * 100 / max) else 0
            ActionOutcome.Message("Media volume $pct%")
        }.getOrElse { ActionOutcome.Message("Volume control unavailable") }
    }

    private fun openSettings(context: Context, action: String): ActionOutcome =
        if (PermissionUtils.openSettingsIntent(context, action)) ActionOutcome.Done
        else ActionOutcome.Message("Settings screen unavailable on this device")

    fun execute(context: Context, item: MenuItemConfig): ActionOutcome {
        return when (item.type) {
            ActionType.HOME -> global(context, AccessibilityService.GLOBAL_ACTION_HOME)
            ActionType.BACK -> global(context, AccessibilityService.GLOBAL_ACTION_BACK)
            ActionType.RECENTS -> global(context, AccessibilityService.GLOBAL_ACTION_RECENTS)
            ActionType.NOTIFICATIONS -> global(context, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            ActionType.QUICK_SETTINGS -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    global(context, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
                } else if (performGlobal(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)) {
                    ActionOutcome.Message("Quick Settings needs Android 12+ — opened notifications instead")
                } else {
                    ActionOutcome.NeedsAccessibility
                }
            }
            ActionType.LOCK_SCREEN ->
                if (lockScreen(context)) ActionOutcome.Done else ActionOutcome.NeedsLockSetup

            ActionType.SCREENSHOT -> {
                val canUseAccessibility =
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && accessibilityConnected()
                if (canUseAccessibility) {
                    val started = CyberAccessibilityService.instance?.captureScreenshot() == true
                    if (started) ActionOutcome.Done else ActionOutcome.NeedsProjection(CaptureMode.SCREENSHOT)
                } else if (Build.VERSION.SDK_INT <= 28 && !PermissionUtils.hasLegacyStoragePermission(context)) {
                    ActionOutcome.NeedsLegacyStorage
                } else {
                    ActionOutcome.NeedsProjection(CaptureMode.SCREENSHOT)
                }
            }

            ActionType.SCREEN_RECORD -> {
                if (ScreenCaptureService.isRecording) {
                    ScreenCaptureService.stopRecording(context)
                    ActionOutcome.RecordingStopped
                } else {
                    ActionOutcome.NeedsProjection(CaptureMode.RECORD)
                }
            }

            ActionType.VOLUME_UP -> volume(context, true)
            ActionType.VOLUME_DOWN -> volume(context, false)

            ActionType.BRIGHTNESS ->
                if (PermissionUtils.canWriteSettings(context)) ActionOutcome.OpenBrightness
                else ActionOutcome.NeedsWriteSettings

            ActionType.FLASHLIGHT -> {
                val state = FlashlightController.toggle(context)
                when (state) {
                    null -> ActionOutcome.NoFlash
                    true -> ActionOutcome.Message("Flashlight on")
                    false -> ActionOutcome.Message("Flashlight off")
                }
            }

            ActionType.WIFI -> openSettings(context, Settings.ACTION_WIFI_SETTINGS)
            ActionType.BLUETOOTH -> openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS)
            ActionType.MOBILE_DATA -> openSettings(
                context,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Settings.ACTION_DATA_USAGE_SETTINGS
                else Settings.ACTION_WIRELESS_SETTINGS
            )
            ActionType.AIRPLANE -> openSettings(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS)

            ActionType.APPS -> ActionOutcome.OpenApps

            ActionType.CUSTOM_APP -> {
                val pkg = item.customPackage
                if (pkg != null && AppShortcutLoader.launchApp(context, pkg)) ActionOutcome.Done
                else ActionOutcome.Message("${item.customLabel ?: "App"} is not installed")
            }

            ActionType.HIDE_AVATAR -> ActionOutcome.HideAvatar
            ActionType.OPEN_SETTINGS -> ActionOutcome.OpenSettings
        }
    }
}

/** Torch control through the native CameraManager (no camera permission required). */
object FlashlightController {
    @Volatile
    private var on = false

    val isOn: Boolean get() = on

    fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_FLASH)

    fun toggle(context: Context): Boolean? {
        if (!isAvailable(context)) return null
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
            ?: return null
        return try {
            val id = cm.cameraIdList.firstOrNull { cid ->
                try {
                    cm.getCameraCharacteristics(cid)
                        .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                } catch (t: Throwable) {
                    false
                }
            } ?: return null
            val want = !on
            cm.setTorchMode(id, want)
            on = want
            want
        } catch (t: Throwable) {
            null
        }
    }
}
