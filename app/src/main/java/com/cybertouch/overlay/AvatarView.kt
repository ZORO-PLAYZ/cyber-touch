package com.cybertouch.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.cybertouch.core.DisplayUtils
import com.cybertouch.data.AvatarConfig
import com.cybertouch.data.AvatarShape
import com.cybertouch.data.DoubleTapAction
import com.cybertouch.data.ThemeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.droidsonroids.gif.GifDrawable
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The floating avatar itself. Draws a customisable image / GIF / built-in glyph with
 * glow, border, shadow and a lightweight procedural animation engine driven by
 * [Choreographer] (one frame callback per frame, zero allocations for glow/shadow).
 */
class AvatarView(context: Context) : View(context) {

    interface Listener {
        fun onTap()
        fun onDoubleTap()
        fun onLongPress()
        fun onDragStart()
        fun onDrag(dx: Float, dy: Float)
        fun onDragEnd()
    }

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val doubleTapWindow = ViewConfiguration.getDoubleTapTimeout().toLong()

    private var config = AvatarConfig()
    private var theme = ThemeConfig()
    private var haptics = true
    private var previewMode = false
    private var listener: Listener? = null

    // Image state
    private var imagePath: String? = null
    private var bitmap: Bitmap? = null
    private var gif: GifDrawable? = null
    private var loading = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loadJob: Job? = null

    // Animation state
    private var animating = false
    private var attached = false
    private var screenOn = true
    private var lastFrameNanos = 0L
    private var frameIntervalNanos = 0L
    private var renderAccumulatorNanos = 0L
    private var animTimeMs = 0f
    private var pressScale = 1f
    private var pressTarget = 1f
    private var tilt = 0f
    private var tiltTarget = 0f
    private var pulseStartMs = -1f
    private var charging = false

    // Touch state
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var dragging = false
    private var longPressFired = false
    private var longPressRunnable: Runnable? = null
    private var pendingTapRunnable: Runnable? = null
    private var lastTapUpTime = 0L

    // Paints / paths (reused every frame)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val path = Path()
    private val rect = RectF()
    private val srcRect = Rect()
    private var borderShader: Shader? = null
    private var borderShaderKey: String = ""
    private var glyphShader: Shader? = null
    private var glyphShaderKey: String = ""

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    // ------------------------------------------------------------------ API

    fun setListener(l: Listener?) { listener = l }

    fun setPreviewMode(enabled: Boolean) {
        previewMode = enabled
        if (enabled) stopDragState()
    }

    fun setHaptics(enabled: Boolean) { haptics = enabled }

    fun applyConfig(newConfig: AvatarConfig, newTheme: ThemeConfig, hapticsEnabled: Boolean = haptics) {
        val pathChanged = newConfig.imagePath != imagePath
        config = newConfig
        theme = newTheme
        haptics = hapticsEnabled
        if (pathChanged) loadImage(newConfig.imagePath)
        if (!newConfig.animationsEnabled) {
            pressScale = 1f; pressTarget = 1f; tilt = 0f; tiltTarget = 0f; pulseStartMs = -1f
        }
        updateAnimatorState()
        invalidate()
    }

    fun playMenuPulse() {
        if (!config.animationsEnabled || !config.menuReaction) return
        pulseStartMs = animTimeMs
        invalidate()
    }

    fun setCharging(value: Boolean) {
        if (charging != value) {
            charging = value
            if (!value) pulseStartMs = -1f
            invalidate()
        }
    }

    fun setScreenOn(value: Boolean) {
        if (screenOn == value) return
        screenOn = value
        updateAnimatorState()
    }

    fun release() {
        stopAnimator()
        loadJob?.cancel()
        stopGif()
        scope.cancel()
        bitmap?.let { if (!it.isRecycled) it.recycle() }
        bitmap = null
    }

    // ------------------------------------------------------------ Lifecycle

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        gif?.callback = this
        updateAnimatorState()
    }

    override fun onDetachedFromWindow() {
        attached = false
        stopAnimator()
        stopGif()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateAnimatorState()
    }

    private fun updateAnimatorState() {
        val shouldAnimate = attached && screenOn && visibility == VISIBLE && config.animationsEnabled
        if (shouldAnimate) {
            startAnimator()
            startGif()
        } else {
            stopAnimator()
            stopGif()
        }
    }

    private fun startGif() {
        if (!attached || !screenOn || !config.animationsEnabled) return
        val g = gif ?: return
        runCatching {
            g.callback = this
            g.loopCount = -1
            g.start()
        }
    }

    private fun stopGif() {
        runCatching { gif?.stop() }
    }

    private val frameCallback: Choreographer.FrameCallback = Choreographer.FrameCallback { frameTimeNanos ->
        if (!animating) return@FrameCallback
        if (lastFrameNanos == 0L) lastFrameNanos = frameTimeNanos
        val elapsed = frameTimeNanos - lastFrameNanos
        lastFrameNanos = frameTimeNanos
        if (elapsed > 0L) renderAccumulatorNanos += elapsed

        // Target 90 FPS when the panel supports it, otherwise 60 FPS. The accumulator
        // avoids resetting the remainder each frame so 90 FPS is also reachable on a
        // 120 Hz panel (3 rendered frames per 4 vsyncs) instead of rounding down to 60.
        val interval = frameIntervalNanos
        if (interval > 0L && renderAccumulatorNanos + 500_000L < interval) {
            Choreographer.getInstance().postFrameCallback(frameCallback)
            return@FrameCallback
        }
        val dt = (renderAccumulatorNanos / 1_000_000f).coerceIn(0f, 64f)
        if (interval > 0L) renderAccumulatorNanos -= interval else renderAccumulatorNanos = 0L
        animTimeMs += dt
        step(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun startAnimator() {
        if (animating) return
        animating = true
        lastFrameNanos = 0L
        renderAccumulatorNanos = 0L
        frameIntervalNanos = 1_000_000_000L / DisplayUtils.targetFps(context)
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopAnimator() {
        if (!animating) return
        animating = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        lastFrameNanos = 0L
        renderAccumulatorNanos = 0L
    }

    private fun step(dt: Float) {
        val k = 1f - exp(-dt * 0.018f)
        pressScale += (pressTarget - pressScale) * k
        val kt = 1f - exp(-dt * 0.010f)
        tilt += (tiltTarget - tilt) * kt
        if (pulseStartMs >= 0f && animTimeMs - pulseStartMs > 900f) {
            pulseStartMs = -1f
        }
    }

    // --------------------------------------------------------- Image loading

    private sealed interface Loaded {
        class Bmp(val bitmap: Bitmap) : Loaded
        class Gif(val drawable: GifDrawable) : Loaded
        data object None : Loaded
    }

    private fun loadImage(path: String?) {
        loadJob?.cancel()
        stopGif()
        gif?.callback = null
        bitmap?.let { if (!it.isRecycled) it.recycle() }
        bitmap = null
        gif = null
        imagePath = path
        loading = false
        if (path.isNullOrBlank()) {
            invalidate()
            return
        }
        loading = true
        loadJob = scope.launch {
            val loaded = withContext(Dispatchers.IO) { decode(path) }
            if (imagePath != path) {
                when (loaded) {
                    is Loaded.Bmp -> loaded.bitmap.recycle()
                    is Loaded.Gif -> runCatching { loaded.drawable.recycle() }
                    Loaded.None -> Unit
                }
                return@launch
            }
            loading = false
            when (loaded) {
                is Loaded.Bmp -> bitmap = loaded.bitmap
                is Loaded.Gif -> {
                    gif = loaded.drawable
                    loaded.drawable.callback = this@AvatarView
                }
                Loaded.None -> Unit
            }
            updateAnimatorState()
            requestLayout()
            invalidate()
        }
    }

    private fun decode(path: String): Loaded {
        return runCatching {
            val isGif = path.endsWith(".gif", ignoreCase = true)
            if (isGif) {
                Loaded.Gif(GifDrawable(path))
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    Loaded.None
                } else {
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val bmp = BitmapFactory.decodeFile(path, opts)
                    if (bmp != null) Loaded.Bmp(bmp) else Loaded.None
                }
            }
        }.getOrElse { Loaded.None }
    }

    // ------------------------------------------------------ Drawable callback

    override fun invalidateDrawable(who: Drawable) {
        if (who === gif) postInvalidateOnAnimation() else super.invalidateDrawable(who)
    }

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {
        if (who === gif) {
            postDelayed(what, (`when` - SystemClock.uptimeMillis()).coerceAtLeast(0L))
        } else {
            super.scheduleDrawable(who, what, `when`)
        }
    }

    override fun unscheduleDrawable(who: Drawable, what: Runnable) {
        if (who === gif) removeCallbacks(what) else super.unscheduleDrawable(who, what)
    }

    // ---------------------------------------------------------------- Drawing

    private fun dp(v: Float): Float = v * density

    private fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    private fun buildShape(half: Float, out: Path) {
        out.reset()
        when (config.shape) {
            AvatarShape.CIRCLE -> out.addCircle(0f, 0f, half, Path.Direction.CW)
            AvatarShape.ROUNDED_SQUARE -> {
                val r = min(config.cornerRadius * density, half)
                out.addRoundRect(-half, -half, half, half, r, r, Path.Direction.CW)
            }
            AvatarShape.ORIGINAL -> {
                val r = min(dp(10f), half)
                out.addRoundRect(-half, -half, half, half, r, r, Path.Direction.CW)
            }
        }
    }

    private fun ensureBorderShader(half: Float): Shader {
        val accent = config.borderColor.toInt()
        val end = theme.secondary.toInt()
        val key = "${accent}_${end}_$half"
        if (key != borderShaderKey || borderShader == null) {
            borderShaderKey = key
            borderShader = LinearGradient(-half, -half, half, half, accent, end, Shader.TileMode.CLAMP)
        }
        return borderShader!!
    }

    private fun ensureGlyphShader(half: Float): Shader {
        val a = theme.accent.toInt()
        val b = theme.secondary.toInt()
        val key = "${a}_${b}_$half"
        if (key != glyphShaderKey || glyphShader == null) {
            glyphShaderKey = key
            glyphShader = LinearGradient(-half, -half, half, half, a, b, Shader.TileMode.CLAMP)
        }
        return glyphShader!!
    }

    override fun onDraw(canvas: Canvas) {
        val cfg = config
        val d = density
        val sizePx = cfg.sizeDp * d
        val half = sizePx / 2f
        val cx = width / 2f
        val cy = height / 2f
        val anim = cfg.animationsEnabled
        val t = animTimeMs
        val speed = cfg.floatSpeed
        val sleeping = anim && cfg.sleeping
        val animOn = cfg.animationsEnabled

        // Motion layers
        var offsetY = 0f
        var breathe = 1f
        var blinkScaleY = 1f
        var alphaMul = 1f

        if (animOn) {
            if (cfg.idleAnimation) {
                offsetY = if (sleeping) sin(t * 0.0007f * speed) * dp(1.6f)
                else sin(t * 0.0017f * speed) * dp(3.2f)
            }
            if (cfg.breathing) {
                breathe = 1f + sin(t * 0.0012f * speed + if (sleeping) 0f else 0.7f) *
                    (if (sleeping) 0.035f else 0.022f)
            }
            if (cfg.blink && !sleeping) {
                val cycle = 4600f
                val phase = (t % cycle) / cycle
                if (phase > 0.93f) {
                    val p = (phase - 0.93f) / 0.07f
                    blinkScaleY = 1f - 0.90f * sin(p * PI.toFloat()).coerceIn(0f, 1f)
                }
            }
            if (sleeping) alphaMul = 0.62f
        }

        val press = if (cfg.touchReaction) pressScale else 1f
        val totalScale = breathe * press
        val opacity = cfg.opacity * alphaMul

        // ---- Shadow (stacked soft ovals, no blur layer needed) ----
        if (cfg.shadowEnabled) {
            val sy = cy + offsetY + half * 0.78f
            for (i in 3 downTo 1) {
                fillPaint.shader = null
                fillPaint.color = Color.argb((26 * opacity).toInt().coerceIn(0, 255), 0, 0, 0)
                val w = half * (0.55f + i * 0.13f)
                val h = half * (0.10f + i * 0.035f)
                canvas.drawOval(cx - w, sy - h, cx + w, sy + h, fillPaint)
            }
        }

        // ---- Glow ----
        val glowOn = cfg.glowEnabled
        val glowIntensity = theme.glowIntensity
        var glowPulse = 1f
        if (animOn && charging && cfg.chargingReaction) {
            glowPulse = 1f + 0.35f * (0.5f + 0.5f * sin(t * 0.005f * speed))
        }
        if (glowOn && glowIntensity > 0.01f) {
            val glowColor = cfg.glowColor.toInt()
            fillPaint.shader = null
            val rings = 6
            for (i in rings downTo 1) {
                val frac = i / rings.toFloat()
                val radius = half + dp(2f) + dp(11f) * glowIntensity * glowPulse * frac
                val a = 0.055f * glowIntensity * glowPulse * (1f - frac * 0.55f) * opacity
                fillPaint.color = withAlpha(glowColor, a.coerceAtMost(0.5f))
                canvas.drawCircle(cx, cy + offsetY, radius, fillPaint)
            }
            // thin orbit ring + charging halo
            val ringRadius = half + dp(4f) * (0.8f + 0.2f * glowIntensity)
            strokePaint.shader = null
            strokePaint.strokeWidth = dp(1.1f)
            strokePaint.color = withAlpha(glowColor, (0.50f * opacity * glowPulse).coerceIn(0f, 1f))
            canvas.drawCircle(cx, cy + offsetY, ringRadius, strokePaint)
        }

        // ---- Main avatar ----
        canvas.save()
        canvas.translate(cx, cy + offsetY)
        canvas.rotate(tilt)
        canvas.scale(totalScale, totalScale)

        buildShape(half, path)

        // Image or placeholder
        val bmp = bitmap
        val g = gif
        if (bmp != null && !bmp.isRecycled) {
            canvas.save()
            canvas.clipPath(path)
            if (blinkScaleY != 1f) canvas.scale(1f, blinkScaleY)
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            val side = min(bw, bh)
            srcRect.set(
                ((bw - side) / 2f).toInt(),
                ((bh - side) / 2f).toInt(),
                ((bw + side) / 2f).toInt(),
                ((bh + side) / 2f).toInt()
            )
            rect.set(-half, -half, half, half)
            imagePaint.alpha = (opacity * 255f).toInt().coerceIn(0, 255)
            canvas.drawBitmap(bmp, srcRect, rect, imagePaint)
            canvas.restore()
        } else if (g != null) {
            canvas.save()
            canvas.clipPath(path)
            if (blinkScaleY != 1f) canvas.scale(1f, blinkScaleY)
            val b = half.toInt()
            g.setBounds(-b, -b, b, b)
            g.alpha = (opacity * 255f).toInt().coerceIn(0, 255)
            runCatching { g.draw(canvas) }
            canvas.restore()
        } else {
            // Built-in Cyber glyph placeholder
            canvas.save()
            canvas.clipPath(path)
            fillPaint.shader = ensureGlyphShader(half)
            fillPaint.alpha = (opacity * 255f).toInt().coerceIn(0, 255)
            rect.set(-half, -half, half, half)
            canvas.drawRect(rect, fillPaint)
            fillPaint.shader = null
            fillPaint.alpha = 255
            // soft inner highlight
            fillPaint.color = Color.argb((opacity * 40).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawCircle(-half * 0.3f, -half * 0.35f, half * 0.55f, fillPaint)
            fillPaint.color = Color.argb((opacity * 255).toInt().coerceIn(0, 255), 5, 7, 12)
            canvas.drawCircle(0f, 0f, half * 0.62f, fillPaint)
            strokePaint.shader = null
            strokePaint.strokeWidth = dp(2.6f)
            strokePaint.color = Color.argb((opacity * 255).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawCircle(0f, 0f, half * 0.40f, strokePaint)
            fillPaint.color = Color.argb((opacity * 255).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawCircle(0f, 0f, half * 0.14f, fillPaint)
            canvas.restore()
        }

        // Border
        if (cfg.borderWidth > 0) {
            strokePaint.shader = ensureBorderShader(half)
            strokePaint.strokeWidth = cfg.borderWidth * d
            strokePaint.alpha = (opacity * 255f).toInt().coerceIn(0, 255)
            canvas.drawPath(path, strokePaint)
            strokePaint.shader = null
            strokePaint.alpha = 255
        }

        canvas.restore()

        // ---- Menu-open pulse rings ----
        if (animOn && pulseStartMs >= 0f && cfg.menuReaction) {
            val elapsed = animTimeMs - pulseStartMs
            if (elapsed in 0f..800f) {
                for (ringIndex in 0..1) {
                    val p = ((elapsed - ringIndex * 110f) / 620f)
                    if (p in 0f..1f) {
                        val radius = half + dp(3f) + dp(26f) * p * (0.7f + 0.3f * glowIntensity)
                        val a = (1f - p) * (1f - p) * 0.75f
                        strokePaint.shader = null
                        strokePaint.strokeWidth = dp(2f) * (1f - p * 0.5f)
                        strokePaint.color = withAlpha(theme.accent.toInt(), a)
                        canvas.drawCircle(cx, cy + offsetY, radius, strokePaint)
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------------- Touch

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (previewMode) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                dragging = false
                longPressFired = false
                if (config.animationsEnabled && config.touchReaction) {
                    pressTarget = 0.90f
                }
                if (haptics) {
                    performHapticFeedback(
                        HapticFeedbackConstants.KEYBOARD_TAP,
                        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                    )
                }
                val lp = Runnable {
                    if (!dragging && !longPressFired) {
                        longPressFired = true
                        if (haptics) {
                            performHapticFeedback(
                                HapticFeedbackConstants.LONG_PRESS,
                                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                            )
                        }
                        invalidate()
                        listener?.onLongPress()
                    }
                }
                longPressRunnable = lp
                postDelayed(lp, ViewConfiguration.getLongPressTimeout().toLong())
                invalidate()
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastRawX
                val dy = event.rawY - lastRawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                if (!dragging && hypot(event.rawX - downRawX, event.rawY - downRawY) > touchSlop) {
                    dragging = true
                    longPressRunnable?.let { removeCallbacks(it) }
                    longPressRunnable = null
                    pressTarget = 1f
                    pressScale = 1f
                    listener?.onDragStart()
                }
                if (dragging) {
                    if (config.animationsEnabled && config.dragReaction) {
                        tiltTarget = (dx * 1.4f).coerceIn(-13f, 13f)
                    }
                    listener?.onDrag(dx, dy)
                    invalidate()
                }
            }

            MotionEvent.ACTION_UP -> {
                longPressRunnable?.let { removeCallbacks(it) }
                longPressRunnable = null
                if (dragging) {
                    dragging = false
                    tiltTarget = 0f
                    listener?.onDragEnd()
                    invalidate()
                    return true
                }
                if (config.animationsEnabled && config.touchReaction) {
                    pressScale = 1.07f
                    pressTarget = 1f
                }
                if (longPressFired) {
                    invalidate()
                    return true
                }
                val now = SystemClock.uptimeMillis()
                val pending = pendingTapRunnable
                if (pending != null && now - lastTapUpTime <= doubleTapWindow) {
                    removeCallbacks(pending)
                    pendingTapRunnable = null
                    performClick()
                    when (config.doubleTapAction) {
                        DoubleTapAction.OPEN_MENU, DoubleTapAction.LOCK_SCREEN, DoubleTapAction.HIDE_AVATAR ->
                            listener?.onDoubleTap()
                        DoubleTapAction.NONE -> listener?.onTap()
                    }
                } else {
                    lastTapUpTime = now
                    if (config.doubleTapAction == DoubleTapAction.NONE) {
                        performClick()
                        listener?.onTap()
                    } else {
                        val r = Runnable {
                            pendingTapRunnable = null
                            performClick()
                            listener?.onTap()
                        }
                        pendingTapRunnable = r
                        postDelayed(r, doubleTapWindow)
                    }
                }
                invalidate()
            }

            MotionEvent.ACTION_CANCEL -> {
                longPressRunnable?.let { removeCallbacks(it) }
                longPressRunnable = null
                if (dragging) {
                    dragging = false
                    tiltTarget = 0f
                    listener?.onDragEnd()
                }
                pressTarget = 1f
                if (config.touchReaction) pressScale = 1f
                invalidate()
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun stopDragState() {
        dragging = false
        longPressRunnable?.let { removeCallbacks(it) }
        longPressRunnable = null
        pendingTapRunnable?.let { removeCallbacks(it) }
        pendingTapRunnable = null
        pressScale = 1f
        pressTarget = 1f
        tilt = 0f
        tiltTarget = 0f
    }
}
