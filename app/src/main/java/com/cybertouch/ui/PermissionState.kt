package com.cybertouch.ui

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cybertouch.core.PermissionUtils
import com.cybertouch.service.FloatingAvatarService

data class LivePermissions(
    val overlay: Boolean,
    val accessibility: Boolean,
    val deviceAdmin: Boolean,
    val writeSettings: Boolean,
    val notifications: Boolean,
    val batteryUnrestricted: Boolean,
    val legacyStorage: Boolean,
    val serviceRunning: Boolean
)

class PermissionsHandle(val perms: LivePermissions, val refresh: () -> Unit)

/** Reads live permission state and re-checks it every time the screen resumes. */
@Composable
fun rememberPermissions(): PermissionsHandle {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val perms = remember(tick) { readPermissions(context) }
    return remember(perms) { PermissionsHandle(perms) { tick++ } }
}

fun readPermissions(context: Context): LivePermissions = LivePermissions(
    overlay = PermissionUtils.canDrawOverlays(context),
    accessibility = PermissionUtils.isAccessibilityEnabled(context),
    deviceAdmin = PermissionUtils.isDeviceAdminActive(context),
    writeSettings = PermissionUtils.canWriteSettings(context),
    notifications = PermissionUtils.hasNotificationPermission(context),
    batteryUnrestricted = PermissionUtils.isIgnoringBatteryOptimizations(context),
    legacyStorage = Build.VERSION.SDK_INT > 28 || PermissionUtils.hasLegacyStoragePermission(context),
    serviceRunning = FloatingAvatarService.isRunning
)
