package com.cybertouch.ui.menu

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cybertouch.CyberTouchApp
import com.cybertouch.core.AppShortcutLoader
import com.cybertouch.data.ActionType
import com.cybertouch.data.MenuItemConfig
import com.cybertouch.service.ActionDispatcher
import com.cybertouch.service.ActionOutcome
import com.cybertouch.service.CaptureMode
import com.cybertouch.service.FloatingAvatarService
import com.cybertouch.service.ScreenCaptureService
import com.cybertouch.ui.MainActivity
import com.cybertouch.ui.theme.CyberTouchTheme
import com.cybertouch.ui.theme.isLightTheme
import com.cybertouch.ui.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Translucent, edge-to-edge control menu launched from the floating avatar.
 * It is a real Activity so Android automatically grants it the ability to start
 * system settings screens, request runtime permissions and show MediaProjection consent.
 */
class MenuActivity : ComponentActivity() {

    companion object {
        const val EXTRA_AVATAR_X = "extra_avatar_x"
        const val EXTRA_AVATAR_Y = "extra_avatar_y"
        const val EXTRA_SIDE = "extra_side"
        const val EXTRA_AVATAR_SIZE = "extra_avatar_size"

        @Volatile
        private var current: java.lang.ref.WeakReference<MenuActivity>? = null

        /** True while the translucent control menu is on screen. */
        val isOpen: Boolean
            get() {
                val activity = current?.get() ?: return false
                return !activity.isFinishing && !activity.isDestroyed
            }

        /**
         * Finishes the open control menu, if any. Used by the floating avatar so a second
         * tap on the avatar closes the menu it just opened (admin and normal modes alike).
         */
        fun closeIfOpen(): Boolean {
            val activity = current?.get() ?: return false
            if (activity.isFinishing || activity.isDestroyed) return false
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) activity.finish()
            }
            return true
        }
    }

    private var sideState by mutableIntStateOf(1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = java.lang.ref.WeakReference(this)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        sideState = intent?.getIntExtra(EXTRA_SIDE, 1) ?: 1
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        val viewModel: MenuViewModel by viewModels()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val lightTheme = isLightTheme(settings.theme)
            val view = LocalView.current
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightTheme
                    isAppearanceLightNavigationBars = lightTheme
                }
            }
            CyberTouchTheme(settings.theme) {
                MenuActivityContent(
                    viewModel = viewModel,
                    side = sideState,
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sideState = intent.getIntExtra(EXTRA_SIDE, 1)
    }

    override fun onDestroy() {
        if (current?.get() === this) current = null
        super.onDestroy()
    }
}

@Composable
private fun MenuActivityContent(
    viewModel: MenuViewModel,
    side: Int,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()

    var isRecording by remember { mutableStateOf(ScreenCaptureService.isRecording) }
    LaunchedEffect(Unit) {
        while (true) {
            isRecording = ScreenCaptureService.isRecording
            delay(350)
        }
    }

    var showAppDrawer by remember { mutableStateOf(false) }
    var showBrightness by remember { mutableStateOf(false) }
    var initialBrightness by remember { mutableIntStateOf(readBrightness(context)) }
    var dialog by remember { mutableStateOf<MenuDialog?>(null) }
    var pendingCapture by remember { mutableStateOf<CaptureMode?>(null) }
    var pendingRetryItem by remember { mutableStateOf<MenuItemConfig?>(null) }

    var actionHandler: ((MenuItemConfig) -> Unit)? = null

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val mode = pendingCapture
        pendingCapture = null
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null && mode != null) {
            if (mode == CaptureMode.SCREENSHOT) {
                ScreenCaptureService.startScreenshot(context, result.resultCode, data)
            } else {
                ScreenCaptureService.startRecording(context, result.resultCode, data)
            }
            onDismiss()
        } else {
            context.toast("Screen capture was not started")
        }
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val item = pendingRetryItem
            pendingRetryItem = null
            if (item != null) actionHandler?.invoke(item)
        } else {
            context.toast("Storage permission is required on this Android version")
        }
    }

    fun openProjection(mode: CaptureMode) {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        if (manager == null) {
            context.toast("Screen capture is unavailable on this device")
            return
        }
        pendingCapture = mode
        runCatching { projectionLauncher.launch(manager.createScreenCaptureIntent()) }
            .onFailure {
                pendingCapture = null
                context.toast("Screen capture is unavailable on this device")
            }
    }

    val handler: (MenuItemConfig) -> Unit = { item ->
        when (val outcome = ActionDispatcher.execute(context, item)) {
            ActionOutcome.Done -> onDismiss()

            is ActionOutcome.Message -> {
                context.toast(outcome.text)
                val keepOpen = item.type == ActionType.VOLUME_UP ||
                    item.type == ActionType.VOLUME_DOWN ||
                    item.type == ActionType.FLASHLIGHT
                if (!keepOpen) onDismiss()
            }

            ActionOutcome.NeedsAccessibility -> dialog = MenuDialog.ACCESSIBILITY
            ActionOutcome.NeedsLockSetup -> dialog = MenuDialog.LOCK_SETUP

            is ActionOutcome.NeedsProjection -> openProjection(outcome.mode)

            ActionOutcome.NeedsWriteSettings -> dialog = MenuDialog.WRITE_SETTINGS

            ActionOutcome.NeedsLegacyStorage -> {
                pendingRetryItem = item
                dialog = MenuDialog.LEGACY_STORAGE
            }

            ActionOutcome.RecordingStopped -> onDismiss()

            ActionOutcome.OpenBrightness -> {
                initialBrightness = readBrightness(context)
                showBrightness = true
            }

            ActionOutcome.OpenApps -> {
                viewModel.loadApps()
                showAppDrawer = true
            }

            ActionOutcome.OpenSettings -> {
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
                onDismiss()
            }

            ActionOutcome.HideAvatar -> {
                val repo = (context.applicationContext as CyberTouchApp).settingsRepository
                scope.launch { repo.update { it.copy(overlayEnabled = false) } }
                FloatingAvatarService.stop(context)
                onDismiss()
            }

            ActionOutcome.NoFlash -> {
                context.toast("Flashlight is unavailable on this device")
                onDismiss()
            }
        }
    }
    actionHandler = handler

    BackHandler(enabled = true) {
        when {
            showAppDrawer -> showAppDrawer = false
            showBrightness -> showBrightness = false
            dialog != null -> dialog = null
            else -> onDismiss()
        }
    }

    MenuScreen(
        settings = settings,
        side = side,
        apps = apps,
        appsLoading = appsLoading,
        isRecording = isRecording,
        showAppDrawer = showAppDrawer,
        showBrightness = showBrightness,
        initialBrightness = initialBrightness,
        dialog = dialog,
        onAction = { handler(it) },
        onDismiss = onDismiss,
        onDismissAppDrawer = { showAppDrawer = false },
        onPickApp = { app ->
            val launched = AppShortcutLoader.launchApp(context, app.packageName)
            if (!launched) context.toast("${app.label} could not be opened")
            showAppDrawer = false
            onDismiss()
        },
        onDismissBrightness = { showBrightness = false },
        onBrightnessChange = { value ->
            val v = value.coerceIn(0, 255)
            runCatching {
                val resolver = context.contentResolver
                Settings.System.putInt(
                    resolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, v)
            }
        },
        onDismissDialog = { dialog = null },
        onOpenAccessibility = {
            dialog = null
            com.cybertouch.core.PermissionUtils.openAccessibilitySettings(context)
            onDismiss()
        },
        onEnableAdmin = {
            dialog = null
            com.cybertouch.core.PermissionUtils.requestDeviceAdmin(context)
            onDismiss()
        },
        onOpenWriteSettings = {
            dialog = null
            com.cybertouch.core.PermissionUtils.openWriteSettings(context)
            onDismiss()
        },
        onRequestLegacyStorage = {
            dialog = null
            legacyStorageLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    )
}

private fun readBrightness(context: Context): Int =
    runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            128
        )
    }.getOrDefault(128).coerceIn(0, 255)
