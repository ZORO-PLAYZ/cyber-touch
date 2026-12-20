package com.cybertouch.core

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import com.cybertouch.service.CyberAccessibilityService
import com.cybertouch.service.CyberDeviceAdminReceiver

/** Live permission probes and safe settings-intent launchers. */
object PermissionUtils {

    // ---------- Probes ----------

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java)
        val targetPkg = context.packageName
        val targetClass = CyberAccessibilityService::class.java.name

        // 1) Live list from AccessibilityManager (most reliable)
        val enabled = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        if (enabled != null && enabled.any {
                it.resolveInfo?.serviceInfo?.packageName == targetPkg &&
                    it.resolveInfo?.serviceInfo?.name == targetClass
            }
        ) return true

        // 2) Fallback: secure settings string
        val raw = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(raw)
        while (splitter.hasNext()) {
            val component = ComponentName.unflattenFromString(splitter.next())
            if (component != null && component.packageName == targetPkg && component.className == targetClass) {
                return true
            }
        }
        return false
    }

    fun adminComponent(context: Context): ComponentName =
        ComponentName(context.applicationContext, CyberDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return runCatching { dpm.isAdminActive(adminComponent(context)) }.getOrDefault(false)
    }

    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun hasNotificationPermission(context: Context): Boolean =
        NotificationHelper.isNotificationPermissionGranted(context)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return false
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    fun hasLegacyStoragePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT > 28 ||
            context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    // ---------- Launchers ----------

    private fun safeStart(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        if (!safeStart(context, intent)) openAppDetails(context)
    }

    fun openAccessibilitySettings(context: Context) {
        if (!safeStart(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))) {
            safeStart(context, Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openWriteSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
            if (!safeStart(context, intent)) openAppDetails(context)
        }
    }

    fun openBatterySettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (!safeStart(context, intent)) safeStart(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        }
        if (!safeStart(context, intent)) openAppDetails(context)
    }

    fun openAppDetails(context: Context) {
        safeStart(
            context,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        )
    }

    fun openDeviceAdminSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_SECURITY_SETTINGS))
    }

    fun requestDeviceAdmin(context: Context): Boolean {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Cyber Touch uses device admin only to lock the screen when you trigger the Lock action."
            )
        }
        return safeStart(context, intent)
    }

    fun removeDeviceAdmin(context: Context) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return
        runCatching { dpm.removeActiveAdmin(adminComponent(context)) }
    }

    fun openSettingsIntent(context: Context, action: String): Boolean {
        return safeStart(context, Intent(action))
    }
}
