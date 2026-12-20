package com.cybertouch.service

import android.app.Activity
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.cybertouch.R
import com.cybertouch.core.MediaStoreUtils
import com.cybertouch.core.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service (type mediaProjection) that performs one-shot screenshots and
 * start/stop screen recordings using the system MediaProjection APIs.
 * The user's consent token is supplied by MenuActivity for every session.
 */
class ScreenCaptureService : Service() {

    companion object {
        const val ACTION_SCREENSHOT = "com.cybertouch.action.CAPTURE_SCREENSHOT"
        const val ACTION_START_RECORDING = "com.cybertouch.action.START_RECORDING"
        const val ACTION_STOP_RECORDING = "com.cybertouch.action.STOP_RECORDING"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        @Volatile
        var isRecording: Boolean = false
            private set

        private fun captureIntent(context: Context, action: String, resultCode: Int, data: Intent): Intent =
            Intent(context, ScreenCaptureService::class.java)
                .setAction(action)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)

        fun startScreenshot(context: Context, resultCode: Int, data: Intent) {
            ContextCompat.startForegroundService(
                context,
                captureIntent(context, ACTION_SCREENSHOT, resultCode, data)
            )
        }

        fun startRecording(context: Context, resultCode: Int, data: Intent) {
            ContextCompat.startForegroundService(
                context,
                captureIntent(context, ACTION_START_RECORDING, resultCode, data)
            )
        }

        fun stopRecording(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, ScreenCaptureService::class.java).setAction(ACTION_STOP_RECORDING)
                )
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var recorder: MediaRecorder? = null
    private var captureThread: HandlerThread? = null
    private var pendingVideo: MediaStoreUtils.PendingVideo? = null
    private var finishing = false
    private var screenshotDelivered = false

    private val timeoutRunnable = Runnable {
        if (!screenshotDelivered) {
            toast("Screenshot timed out")
            finishAndStop()
        }
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            if (finishing) return
            if (isRecording) {
                finishAndStop(finalizeVideo = true, userMessage = true)
            } else {
                finishAndStop()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SCREENSHOT -> {
                startCaptureForeground()
                beginScreenshot(intent)
            }
            ACTION_START_RECORDING -> {
                startCaptureForeground()
                beginRecording(intent)
            }
            ACTION_STOP_RECORDING -> {
                if (isRecording || projection != null || recorder != null) {
                    finishAndStop(finalizeVideo = true, userMessage = true)
                } else {
                    stopSelf()
                }
            }
            else -> if (!isRecording) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startCaptureForeground() {
        val notif = NotificationHelper.buildCaptureNotification(
            this,
            getString(R.string.capture_notification_title),
            getString(R.string.capture_notification_text)
        )
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(this, NotificationHelper.CAPTURE_NOTIFICATION_ID, notif, type)
    }

    private fun obtainProjection(intent: Intent): MediaProjection? {
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode != Activity.RESULT_OK || data == null) return null
        val manager = getSystemService(MediaProjectionManager::class.java) ?: return null
        val mp = runCatching { manager.getMediaProjection(resultCode, data) }.getOrNull() ?: return null
        // Must be registered before createVirtualDisplay() on Android 14+.
        mp.registerCallback(projectionCallback, mainHandler)
        projection = mp
        return mp
    }

    private fun displaySize(): Triple<Int, Int, Int> {
        val densityDpi = resources.displayMetrics.densityDpi
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            Triple(bounds.width(), bounds.height(), densityDpi)
        } else {
            val dm = resources.displayMetrics
            Triple(dm.widthPixels, dm.heightPixels, densityDpi)
        }
    }

    // ------------------------------------------------------------- Screenshot

    private fun beginScreenshot(intent: Intent) {
        val mp = obtainProjection(intent)
        if (mp == null) {
            toast("Screen capture permission was not granted")
            finishAndStop()
            return
        }
        val (width, height, dpi) = displaySize()
        val thread = HandlerThread("cyber-screenshot").apply { start() }
        captureThread = thread
        val handler = Handler(thread.looper)
        val reader = runCatching {
            ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        }.getOrNull()
        if (reader == null) {
            toast("Unable to prepare screen capture")
            finishAndStop()
            return
        }
        imageReader = reader
        reader.setOnImageAvailableListener({ r ->
            val img: Image? = try {
                r.acquireLatestImage()
            } catch (t: Throwable) {
                null
            }
            if (img == null) return@setOnImageAvailableListener
            if (screenshotDelivered) {
                runCatching { img.close() }
                return@setOnImageAvailableListener
            }
            screenshotDelivered = true
            val bitmap: Bitmap? = try {
                imageToBitmap(img, width, height)
            } catch (t: Throwable) {
                null
            } finally {
                runCatching { img.close() }
            }
            if (bitmap == null) {
                mainHandler.post {
                    toast("Screenshot failed")
                    finishAndStop()
                }
                return@setOnImageAvailableListener
            }
            serviceScope.launch {
                val location = MediaStoreUtils.saveScreenshot(applicationContext, bitmap)
                bitmap.recycle()
                toast(if (location != null) "Screenshot saved to $location" else "Screenshot failed")
                finishAndStop()
            }
        }, handler)

        val display = runCatching {
            mp.createVirtualDisplay(
                "CyberTouchScreenshot",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler
            )
        }.getOrNull()
        if (display == null) {
            toast("Unable to start screen capture")
            finishAndStop()
            return
        }
        virtualDisplay = display
        mainHandler.postDelayed(timeoutRunnable, 6000L)
    }

    private fun imageToBitmap(image: Image, width: Int, height: Int): Bitmap? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * width
        val fullWidth = width + rowPadding / pixelStride
        val full = Bitmap.createBitmap(fullWidth, height, Bitmap.Config.ARGB_8888)
        buffer.rewind()
        full.copyPixelsFromBuffer(buffer)
        if (fullWidth == width) return full
        val cropped = Bitmap.createBitmap(full, 0, 0, width, height)
        full.recycle()
        return cropped
    }

    // ------------------------------------------------------------- Recording

    private fun beginRecording(intent: Intent) {
        if (isRecording) {
            finishAndStop()
            return
        }
        val mp = obtainProjection(intent)
        if (mp == null) {
            toast("Screen capture permission was not granted")
            finishAndStop()
            return
        }
        val (rawW, rawH, dpi) = displaySize()
        val width = (rawW / 2) * 2
        val height = (rawH / 2) * 2
        val name = "CyberTouch_${System.currentTimeMillis()}.mp4"
        val pending = MediaStoreUtils.prepareVideo(this, name)
        val descriptor = pending?.descriptor
        if (pending == null || descriptor == null) {
            toast("Unable to create a recording file")
            finishAndStop()
            return
        }
        pendingVideo = pending
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            rec.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            rec.setVideoSize(width, height)
            rec.setVideoFrameRate(30)
            rec.setVideoEncodingBitRate(8_000_000)
            rec.setOutputFile(descriptor.fileDescriptor)
            rec.prepare()
            val surface = rec.surface
            val display = mp.createVirtualDisplay(
                "CyberTouchRecord",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                surface,
                null,
                mainHandler
            )
            virtualDisplay = display
            rec.start()
            recorder = rec
            isRecording = true
        } catch (t: Throwable) {
            runCatching { rec.reset() }
            runCatching { rec.release() }
            toast("Unable to start screen recording on this device")
            finishAndStop()
            return
        }
        updateRecordingNotification(pending.locationLabel)
    }

    private fun updateRecordingNotification(location: String) {
        val stopIntent = PendingIntent.getService(
            this,
            9,
            Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP_RECORDING),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationHelper.buildCaptureNotification(
            this,
            "Recording screen",
            "Saving to $location",
            stopActionLabel = getString(R.string.notification_action_stop),
            stopIntent = stopIntent
        )
        runCatching {
            getSystemService(NotificationManager::class.java)?.notify(
                NotificationHelper.CAPTURE_NOTIFICATION_ID,
                notif
            )
        }
    }

    // --------------------------------------------------------------- Teardown

    private fun finishAndStop(finalizeVideo: Boolean = false, userMessage: Boolean = false) {
        if (finishing) return
        finishing = true
        mainHandler.removeCallbacksAndMessages(null)
        isRecording = false

        val rec = recorder
        recorder = null
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }

        val p = pendingVideo
        pendingVideo = null
        if (p != null) {
            if (finalizeVideo) {
                MediaStoreUtils.finalizeVideo(applicationContext, p)
                if (userMessage) toast("Recording saved to ${p.locationLabel}")
            } else {
                MediaStoreUtils.discardVideo(applicationContext, p)
            }
        }

        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null

        val mp = projection
        projection = null
        runCatching { mp?.stop() }

        runCatching { captureThread?.quitSafely() }
        captureThread = null

        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun toast(text: String) {
        Toast.makeText(applicationContext, text, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        if (!finishing) finishAndStop()
        serviceScope.cancel()
        super.onDestroy()
    }
}
