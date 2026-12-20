package com.cybertouch.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

object AppShortcutLoader {

    /** Returns every launchable app except Cyber Touch itself, sorted by name. */
    fun loadLaunchableApps(context: Context): List<InstalledApp> {
        return runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val result = ArrayList<InstalledApp>(resolved.size)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == context.packageName) continue
                if (!seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { ri.loadIcon(pm) }.getOrNull()
                result.add(InstalledApp(pkg, label, icon))
            }
            result.sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun loadApp(context: Context, packageName: String): InstalledApp? {
        return runCatching {
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(packageName) ?: return null
            val ri = pm.resolveActivity(intent, 0) ?: return null
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(packageName)
            val icon = runCatching { ri.loadIcon(pm) }.getOrNull()
            InstalledApp(packageName, label, icon)
        }.getOrNull()
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        return runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launch)
            true
        }.getOrDefault(false)
    }

    fun isInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }
}
