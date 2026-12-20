package com.cybertouch.service

import android.accessibilityservice.AccessibilityService
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.cybertouch.CyberTouchApp
import com.cybertouch.core.DisplayUtils
import com.cybertouch.core.NotificationHelper
import com.cybertouch.data.AdminConfig
import com.cybertouch.data.AvatarConfig
import com.cybertouch.data.DoubleTapAction
import com.cybertouch.data.LongPressAction
import com.cybertouch.data.SettingsRepository
import com.cybertouch.data.TapAction
import com.cybertouch.data.ThemeConfig
import com.cybertouch.overlay.AvatarView
import com.cybertouch.ui.menu.MenuActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Persistent, lightweight foreground service that hosts the floating avatar overlay.
 * Observes settings, manages drag + edge snapping, restores its last position and
 * pauses all animation while the screen is off.
 */
class FloatingAvatarService : Service() {

    companion object {
        private const val PAD_DP = 24f

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            ContextCompat.startForegroundService(
                context,
                Intent(context, FloatingAvatarService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingAvatarService::class.java))
        }
    }

    private data class ScreenBounds(val width: Int, val height: Int, val top: Int, val bottom: Int)

    private lateinit var windowManager: WindowManager
    private lateinit var repository: SettingsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var avatarView: AvatarView? = null
    private var params: WindowManager.LayoutParams? = null
    private var config = AvatarConfig()
    private var theme = ThemeConfig()
    private var haptics = true
    private var xRatio = 0.93f
    private var yRatio = 0.58f
    private var viewSize = 0
    private var receivedSettings = false
    private var snapAnimator: ValueAnimator? = null
    private var screenOn = true
    private var charging = false
    private var bounds = ScreenBounds(1080, 1920, 0, 0)
    private var lastNotificationAccent: Long = 0L
    private var adminMode = false
    private var adminConfig = AdminConfig()
    private var sensorManager: SensorManager? = null
    private var shakeRegistered = false
    private var shakeWanted = false
    private var lastShakeAt = 0L

    private val shakeListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (!screenOn || event.values.size < 3) return
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            val g = sqrt(x * x + y * y + z * z)
            if (g < 16f) return
            val now = SystemClock.elapsedRealtime()
            if (now - lastShakeAt < 1500L) return
            lastShakeAt = now
            toggleMenu()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    avatarView?.setCharging(charging)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    avatarView?.setScreenOn(false)
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    avatarView?.setScreenOn(true)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(WindowManager::class.java)
        repository = (applicationContext as CyberTouchApp).settingsRepository
        bounds = computeBounds()

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NotificationHelper.OVERLAY_NOTIFICATION_ID,
            NotificationHelper.buildOverlayNotification(this, 0xFF00E5FF),
            type
        )
        lastNotificationAccent = 0xFF00E5FF

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, stateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        observeSettings()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return when (intent?.action) {
            NotificationHelper.ACTION_HIDE_AVATAR, NotificationHelper.ACTION_STOP_OVERLAY -> {
                hideAndStop()
                START_NOT_STICKY
            }
            else -> START_STICKY
        }
    }

    private fun density(): Float = resources.displayMetrics.density

    private fun dp(v: Float): Float = v * density()

    private fun computeBounds(): ScreenBounds {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val b = metrics.bounds
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
            )
            ScreenBounds(b.width(), b.height(), insets.top, insets.bottom)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            ScreenBounds(
                dm.widthPixels,
                dm.heightPixels,
                systemDimen("status_bar_height"),
                systemDimen("navigation_bar_height")
            )
        }
    }

    private fun systemDimen(name: String): Int {
        val id = resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }

    // ---------------------------------------------------------- Settings sync

    private fun observeSettings() {
        scope.launch {
            repository.settings.collect { s ->
                val first = !receivedSettings
                receivedSettings = true
                config = s.avatar
                theme = s.theme
                haptics = s.hapticsEnabled
                adminMode = s.adminMode
                adminConfig = s.admin
                syncShakeListener()
                if (first) {
                    xRatio = s.avatar.xRatio
                    yRatio = s.avatar.yRatio
                }
                if (avatarView == null) {
                    addAvatar()
                } else {
                    applyToView()
                }
                if (theme.accent != lastNotificationAccent) {
                    lastNotificationAccent = theme.accent
                    runCatching {
                        getSystemService(NotificationManager::class.java)?.notify(
                            NotificationHelper.OVERLAY_NOTIFICATION_ID,
                            NotificationHelper.buildOverlayNotification(this@FloatingAvatarService, theme.accent)
                        )
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun addAvatar() {
        val pad = (PAD_DP * density()).roundToInt()
        viewSize = (config.sizeDp * density()).roundToInt() + pad * 2
        val screen = computeBounds()
        bounds = screen
        val availX = (screen.width - viewSize).coerceAtLeast(0)
        val availY = (screen.height - screen.top - screen.bottom - viewSize).coerceAtLeast(0)
        val lp = WindowManager.LayoutParams(
            viewSize,
            viewSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (xRatio * availX).roundToInt().coerceIn(0, availX)
            y = (screen.top + yRatio * availY).roundToInt().coerceIn(screen.top, screen.top + availY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            // Hint the display to settle at 90 Hz when the panel supports it. The view's
            // frame scheduler still caps the animation at 90 FPS (or 60 FPS otherwise).
            preferredRefreshRate = DisplayUtils.preferredRefreshRate(this@FloatingAvatarService)
        }
        val view = AvatarView(this).apply {
            setListener(createListener())
            applyConfig(config, theme, haptics)
        }
        avatarView = view
        params = lp
        runCatching { windowManager.addView(view, lp) }.onFailure {
            avatarView = null
            params = null
            toast("Unable to show the floating avatar")
            stopSelf()
            return
        }
        view.setScreenOn(screenOn)
        view.setCharging(charging)
    }

    private fun applyToView() {
        val view = avatarView ?: return
        val lp = params ?: return
        val screen = computeBounds()
        bounds = screen
        val pad = (PAD_DP * density()).roundToInt()
        val newSize = (config.sizeDp * density()).roundToInt() + pad * 2
        if (newSize != viewSize) {
            val oldAvailX = (screen.width - viewSize).coerceAtLeast(1)
            val oldAvailY = (screen.height - screen.top - screen.bottom - viewSize).coerceAtLeast(1)
            xRatio = (lp.x.toFloat() / oldAvailX).coerceIn(0f, 1f)
            yRatio = ((lp.y - screen.top).toFloat() / oldAvailY).coerceIn(0f, 1f)
            viewSize = newSize
            lp.width = newSize
            lp.height = newSize
            val availX = (screen.width - viewSize).coerceAtLeast(0)
            val availY = (screen.height - screen.top - screen.bottom - viewSize).coerceAtLeast(0)
            lp.x = (xRatio * availX).roundToInt().coerceIn(0, availX)
            lp.y = (screen.top + yRatio * availY).roundToInt().coerceIn(screen.top, screen.top + availY)
            runCatching { windowManager.updateViewLayout(view, lp) }
        }
        view.applyConfig(config, theme, haptics)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val view = avatarView ?: return
        val lp = params ?: return
        bounds = computeBounds()
        val availX = (bounds.width - viewSize).coerceAtLeast(0)
        val availY = (bounds.height - bounds.top - bounds.bottom - viewSize).coerceAtLeast(0)
        lp.x = (xRatio * availX).roundToInt().coerceIn(0, availX)
        lp.y = (bounds.top + yRatio * availY).roundToInt().coerceIn(bounds.top, bounds.top + availY)
        runCatching { windowManager.updateViewLayout(view, lp) }
    }

    // ------------------------------------------------------------ Touch logic

    private fun createListener() = object : AvatarView.Listener {
        override fun onTap() = handleTap()

        override fun onDoubleTap() = handleDoubleTap()

        override fun onLongPress() = handleLongPress()

        override fun onDragStart() {
            snapAnimator?.cancel()
            snapAnimator = null
        }

        override fun onDrag(dx: Float, dy: Float) {
            val lp = params ?: return
            val b = bounds
            val maxX = (b.width - viewSize).coerceAtLeast(0)
            val minY = b.top
            val maxY = (b.height - b.bottom - viewSize).coerceAtLeast(minY)
            lp.x = (lp.x + dx.toInt()).coerceIn(0, maxX)
            lp.y = (lp.y + dy.toInt()).coerceIn(minY, maxY)
            val view = avatarView ?: return
            runCatching { windowManager.updateViewLayout(view, lp) }
        }

        override fun onDragEnd() = finishDrag()
    }

    private fun captureRatiosFromPosition() {
        val lp = params ?: return
        val b = bounds
        val availX = (b.width - viewSize).coerceAtLeast(1)
        val availY = (b.height - b.top - b.bottom - viewSize).coerceAtLeast(1)
        xRatio = (lp.x.toFloat() / availX).coerceIn(0f, 1f)
        yRatio = ((lp.y - b.top).toFloat() / availY).coerceIn(0f, 1f)
    }

    private fun persistPosition() {
        val rx = xRatio
        val ry = yRatio
        scope.launch {
            repository.update { s -> s.copy(avatar = s.avatar.copy(xRatio = rx, yRatio = ry)) }
        }
    }

    private fun finishDrag() {
        val lp = params ?: return
        bounds = computeBounds()
        captureRatiosFromPosition()
        if (!config.snapToEdges) {
            persistPosition()
            return
        }
        val margin = dp(4f)
        val maxX = (bounds.width - viewSize - margin).coerceAtLeast(margin)
        val centerX = lp.x + viewSize / 2f
        val targetX = (if (centerX < bounds.width / 2f) margin else maxX).toInt()
        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofInt(lp.x, targetX).apply {
            duration = 280L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { anim ->
                val cur = params ?: return@addUpdateListener
                cur.x = anim.animatedValue as Int
                avatarView?.let { v -> runCatching { windowManager.updateViewLayout(v, cur) } }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    snapAnimator = null
                    captureRatiosFromPosition()
                    persistPosition()
                }
            })
            start()
        }
    }

    private fun handleTap() {
        when (config.tapAction) {
            TapAction.OPEN_MENU -> toggleMenu()
            TapAction.HOME -> navigate(AccessibilityService.GLOBAL_ACTION_HOME)
            TapAction.BACK -> navigate(AccessibilityService.GLOBAL_ACTION_BACK)
            TapAction.NONE -> Unit
        }
    }

    /**
     * First activation opens the control menu; tapping the avatar again closes that same
     * menu instead of re-opening it. Applies in both normal and admin modes.
     */
    private fun toggleMenu() {
        if (MenuActivity.closeIfOpen()) return
        openMenu()
    }

    private fun navigate(action: Int) {
        if (!ActionDispatcher.performGlobal(action)) {
            toast("Enable Cyber Touch Accessibility for navigation actions")
        }
    }

    private fun handleDoubleTap() {
        when (config.doubleTapAction) {
            DoubleTapAction.LOCK_SCREEN -> lockOrHint()
            DoubleTapAction.OPEN_MENU -> toggleMenu()
            DoubleTapAction.HIDE_AVATAR -> hideAndStop()
            DoubleTapAction.NONE -> Unit
        }
    }

    private fun handleLongPress() {
        when (config.longPressAction) {
            LongPressAction.OPEN_MENU -> toggleMenu()
            LongPressAction.LOCK_SCREEN -> lockOrHint()
            LongPressAction.HIDE_AVATAR -> hideAndStop()
            LongPressAction.NONE -> Unit
        }
    }

    private fun syncShakeListener() {
        val want = adminMode && adminConfig.shakeToOpen
        if (want == shakeWanted) return
        shakeWanted = want
        val manager = getSystemService(SensorManager::class.java)
        if (want) {
            val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensor == null) {
                toast("This device has no accelerometer for shake gestures")
                return
            }
            sensorManager = manager
            shakeRegistered = runCatching {
                manager.registerListener(shakeListener, sensor, SensorManager.SENSOR_DELAY_GAME)
            }.getOrDefault(false)
            if (!shakeRegistered) toast("Shake gesture could not be started")
        } else {
            if (shakeRegistered) runCatching { sensorManager?.unregisterListener(shakeListener) }
            shakeRegistered = false
        }
    }

    private fun lockOrHint() {
        if (!ActionDispatcher.lockScreen(this)) {
            toast("Enable Accessibility or Device Admin to lock the screen")
        }
    }

    private fun openMenu() {
        val view = avatarView ?: return
        val lp = params ?: return
        if (config.menuReaction) view.playMenuPulse()
        val b = bounds
        val centerX = lp.x + viewSize / 2f
        val centerY = lp.y + viewSize / 2f
        val side = if (centerX < b.width / 2f) 0 else 1
        val intent = Intent(this, MenuActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MenuActivity.EXTRA_AVATAR_X, centerX.toInt())
            putExtra(MenuActivity.EXTRA_AVATAR_Y, centerY.toInt())
            putExtra(MenuActivity.EXTRA_SIDE, side)
            putExtra(MenuActivity.EXTRA_AVATAR_SIZE, (config.sizeDp * density()).toInt())
        }
        runCatching { startActivity(intent) }.onFailure { toast("Unable to open the control menu") }
    }

    private fun hideAndStop() {
        val repo = repository
        // Persist even though the service scope is cancelled in onDestroy().
        CoroutineScope(Dispatchers.IO).launch {
            repo.update { it.copy(overlayEnabled = false) }
        }
        stopSelf()
    }

    private fun toast(text: String) {
        Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        isRunning = false
        scope.cancel()
        snapAnimator?.cancel()
        snapAnimator = null
        if (shakeRegistered) runCatching { sensorManager?.unregisterListener(shakeListener) }
        shakeRegistered = false
        runCatching { unregisterReceiver(stateReceiver) }
        avatarView?.let { view ->
            runCatching { windowManager.removeView(view) }
            view.release()
        }
        avatarView = null
        params = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
