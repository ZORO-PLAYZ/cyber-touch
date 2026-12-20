package com.cybertouch.core

import android.content.Context
import android.os.Build
import android.view.Display
import android.view.WindowManager

/**
 * Display refresh-rate helpers. The animation loop targets 90 FPS when the panel can
 * do at least ~90 Hz, otherwise it targets 60 FPS. On 120/144 Hz panels the loop is
 * intentionally capped at 90 FPS to balance smoothness and battery use.
 */
object DisplayUtils {

    fun display(context: Context): Display? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display ?: defaultDisplay(context)
            } else {
                defaultDisplay(context)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun defaultDisplay(context: Context): Display? =
        runCatching {
            context.getSystemService(WindowManager::class.java)?.defaultDisplay
        }.getOrNull()

    fun maxRefreshRate(context: Context): Float {
        return runCatching {
            val display = display(context) ?: return 60f
            val modes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                display.supportedModes
            } else {
                null
            }
            modes?.maxOfOrNull { it.refreshRate } ?: display.refreshRate
        }.getOrDefault(60f)
    }

    fun targetFps(context: Context): Int = if (maxRefreshRate(context) >= 89f) 90 else 60

    fun targetFrameNanos(context: Context): Long = 1_000_000_000L / targetFps(context)

    fun preferredRefreshRate(context: Context): Float {
        return if (maxRefreshRate(context) >= 89f) 90f else 60f
    }
}
