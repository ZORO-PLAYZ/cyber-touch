package com.cybertouch.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.annotation.RequiresApi
import com.cybertouch.core.MediaStoreUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Optional accessibility service that powers Home / Back / Recents / Notifications /
 * Quick Settings / Lock screen and (Android 11+) hardware-accelerated screenshots.
 * It never retrieves window content.
 */
class CyberAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: CyberAccessibilityService? = null
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        serviceScope.cancel()
        super.onDestroy()
    }

    fun performAction(action: Int): Boolean = performGlobalAction(action)

    /**
     * Takes a real screenshot via AccessibilityService.takeScreenshot (API 30+), saves it
     * to Pictures/CyberTouch and shows a toast. No MediaProjection dialog is needed.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    fun captureScreenshot(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        serviceScope.launch {
                            val location = withContext(Dispatchers.Default) {
                                val buffer = screenshot.hardwareBuffer
                                try {
                                    val wrapped = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                                    val bitmap = wrapped?.copy(Bitmap.Config.ARGB_8888, false)
                                    if (bitmap != null) {
                                        val saved = MediaStoreUtils.saveScreenshot(applicationContext, bitmap)
                                        bitmap.recycle()
                                        saved
                                    } else {
                                        null
                                    }
                                } catch (t: Throwable) {
                                    null
                                } finally {
                                    runCatching { buffer.close() }
                                }
                            }
                            Toast.makeText(
                                applicationContext,
                                if (location != null) "Screenshot saved to $location" else "Screenshot failed",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        Toast.makeText(
                            applicationContext,
                            "Screenshot failed (error $errorCode)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
            true
        } catch (t: Throwable) {
            false
        }
    }
}
