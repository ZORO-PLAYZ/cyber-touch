package com.cybertouch.ui.admin

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Choreographer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cybertouch.core.AppShortcutLoader
import com.cybertouch.core.DisplayUtils
import com.cybertouch.core.InstalledApp
import com.cybertouch.core.PermissionUtils
import com.cybertouch.data.ActionType
import com.cybertouch.data.AppSettings
import com.cybertouch.data.MenuItemConfig
import com.cybertouch.service.ActionDispatcher
import com.cybertouch.service.ActionOutcome
import com.cybertouch.service.CaptureMode
import com.cybertouch.service.FlashlightController
import com.cybertouch.service.ScreenCaptureService
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.AvatarPreview
import com.cybertouch.ui.components.CyberDialog
import com.cybertouch.ui.components.DialogActions
import com.cybertouch.ui.components.DialogPrimaryButton
import com.cybertouch.ui.components.DialogTextButton
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.MetaRow
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.StatusPill
import com.cybertouch.ui.components.ToggleRow
import com.cybertouch.ui.displayLabel
import com.cybertouch.ui.icon
import com.cybertouch.ui.menu.MenuActivity
import com.cybertouch.ui.rememberPermissions
import com.cybertouch.ui.theme.LocalCyberPalette
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private enum class AdminDialog { OVERLAY, ACCESSIBILITY, LOCK_SETUP, WRITE_SETTINGS, LEGACY_STORAGE }

/** Simple mutable holder so launcher callbacks always reach the latest composition's handler. */
private class FunctionRef<T> {
    var value: T? = null
}

private val quickActions = listOf(
    ActionType.HOME,
    ActionType.BACK,
    ActionType.RECENTS,
    ActionType.NOTIFICATIONS,
    ActionType.QUICK_SETTINGS,
    ActionType.SCREENSHOT,
    ActionType.SCREEN_RECORD,
    ActionType.LOCK_SCREEN,
    ActionType.FLASHLIGHT,
    ActionType.BRIGHTNESS,
    ActionType.WIFI,
    ActionType.BLUETOOTH,
    ActionType.MOBILE_DATA,
    ActionType.AIRPLANE,
    ActionType.HIDE_AVATAR
)

/**
 * Owner-only console: voice automation, one-tap power grid, live FPS diagnostics and
 * admin automations. Only reachable after the device-local admin login.
 */
@Composable
fun AdminPanelScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val handle = rememberPermissions()
    val perms = handle.perms
    val scope = rememberCoroutineScope()

    val targetFps = remember(context) { DisplayUtils.targetFps(context) }
    val maxHz = remember(context) { DisplayUtils.maxRefreshRate(context) }
    val liveFps = rememberLiveFps()

    // ----------------------------------------------------------- Live state
    var isRecording by remember { mutableStateOf(ScreenCaptureService.isRecording) }
    LaunchedEffect(Unit) {
        while (true) {
            isRecording = ScreenCaptureService.isRecording
            delay(350)
        }
    }

    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) {
            AppShortcutLoader.loadLaunchableApps(context)
        }
    }

    // ------------------------------------------------------------ TTS voice
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val spokenFeedback by rememberUpdatedState(settings.admin.spokenFeedback)
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { ttsEngine?.language = Locale.getDefault() }
                ttsReady = true
            }
        }
        ttsEngine = engine
        onDispose {
            runCatching { engine.stop() }
            runCatching { engine.shutdown() }
        }
    }

    // --------------------------------------------------------- Voice console
    var typedCommand by rememberSaveable { mutableStateOf("") }
    var lastHeard by remember { mutableStateOf<String?>(null) }
    var lastResult by remember { mutableStateOf("Speak or type a command to begin.") }
    val history = remember { mutableStateListOf<String>() }

    var dialog by remember { mutableStateOf<AdminDialog?>(null) }
    var pendingCapture by remember { mutableStateOf<CaptureMode?>(null) }
    var pendingHeard by remember { mutableStateOf("") }
    var pendingRetryItem by remember { mutableStateOf<MenuItemConfig?>(null) }
    var showBrightness by remember { mutableStateOf(false) }
    var brightness by remember { mutableIntStateOf(readAdminBrightness(context)) }

    val executeRef = remember { FunctionRef<(MenuItemConfig, String) -> Unit>() }
    val processRef = remember { FunctionRef<(String) -> Unit>() }

    fun speakResult(text: String) {
        if (!spokenFeedback || !ttsReady) return
        runCatching { ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cyber_touch") }
    }

    fun report(heard: String, result: String) {
        lastHeard = heard.takeIf { it.isNotBlank() }
        lastResult = result
        val line = if (heard.isBlank()) result else "$heard  →  $result"
        history.add(0, line)
        while (history.size > 4) history.removeAt(history.size - 1)
        speakResult(result)
    }

    // ------------------------------------------------------------ Launchers
    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val mode = pendingCapture
        val heard = pendingHeard
        pendingCapture = null
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null && mode != null) {
            if (mode == CaptureMode.SCREENSHOT) {
                ScreenCaptureService.startScreenshot(context, result.resultCode, data)
                report(heard, "Screenshot requested")
            } else {
                ScreenCaptureService.startRecording(context, result.resultCode, data)
                report(heard, "Screen recording started (video only)")
            }
        } else {
            report(heard, "Screen capture permission was not granted")
        }
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val item = pendingRetryItem
        val heard = pendingHeard
        pendingRetryItem = null
        if (granted) {
            if (item != null) executeRef.value?.invoke(item, heard)
        } else {
            report(heard, "Storage permission is required on this Android version")
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) processRef.value?.invoke(text)
        } else if (result.resultCode != Activity.RESULT_CANCELED) {
            context.toast("Voice recognition did not return a result")
        }
    }

    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Cyber Touch admin command")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            context.toast("No speech recognizer found — type a command below")
        }
    }

    fun finishProjection(outcome: ActionOutcome.NeedsProjection, heard: String) {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        if (manager == null) {
            report(heard, "Screen capture is unavailable on this device")
            return
        }
        pendingHeard = heard
        pendingCapture = outcome.mode
        runCatching { projectionLauncher.launch(manager.createScreenCaptureIntent()) }
            .onFailure {
                pendingCapture = null
                report(heard, "Screen capture is unavailable on this device")
            }
    }

    // -------------------------------------------------------- Action runner
    fun executeItem(item: MenuItemConfig, heard: String) {
        val label = item.displayLabel()
        when (val outcome = ActionDispatcher.execute(context, item)) {
            ActionOutcome.Done -> {
                handle.refresh()
                report(heard, "Done: $label")
            }
            is ActionOutcome.Message -> {
                context.toast(outcome.text)
                report(heard, outcome.text)
            }
            ActionOutcome.NeedsAccessibility -> {
                dialog = AdminDialog.ACCESSIBILITY
                report(heard, "Accessibility is needed for $label")
            }
            ActionOutcome.NeedsLockSetup -> {
                dialog = AdminDialog.LOCK_SETUP
                report(heard, "Choose an accessibility or device-admin lock helper")
            }
            is ActionOutcome.NeedsProjection -> finishProjection(outcome, heard)
            ActionOutcome.NeedsWriteSettings -> {
                dialog = AdminDialog.WRITE_SETTINGS
                report(heard, "Modify system settings permission is needed")
            }
            ActionOutcome.NeedsLegacyStorage -> {
                pendingRetryItem = item
                pendingHeard = heard
                dialog = AdminDialog.LEGACY_STORAGE
                report(heard, "Storage permission is needed on this Android version")
            }
            ActionOutcome.RecordingStopped -> {
                isRecording = false
                report(heard, "Recording stopped and saved to gallery")
            }
            ActionOutcome.OpenBrightness -> {
                brightness = readAdminBrightness(context)
                showBrightness = true
                report(heard, "Brightness control ready")
            }
            ActionOutcome.OpenApps -> report(heard, "Open the control menu to use the app drawer")
            ActionOutcome.OpenSettings -> report(heard, "Open the dashboard to manage Cyber Touch")
            ActionOutcome.HideAvatar -> {
                viewModel.setOverlayEnabled(false)
                handle.refresh()
                report(heard, "Floating avatar hidden")
            }
            ActionOutcome.NoFlash -> {
                context.toast("Flashlight is unavailable on this device")
                report(heard, "Flashlight is unavailable on this device")
            }
        }
    }
    executeRef.value = { item, heard -> executeItem(item, heard) }

    fun launchMatchingApp(query: String, heard: String) {
        val apps = installedApps
        val match = apps.firstOrNull { it.label.equals(query, ignoreCase = true) }
            ?: apps.firstOrNull { it.label.contains(query, ignoreCase = true) }
            ?: apps.firstOrNull { query.length > 2 && query.contains(it.label, ignoreCase = true) }
        if (match == null) {
            report(heard, "No installed app matches \"$query\"")
            return
        }
        val launched = AppShortcutLoader.launchApp(context, match.packageName)
        report(heard, if (launched) "Opening ${match.label}" else "${match.label} could not be opened")
    }

    fun processVoice(raw: String) {
        val heard = raw.trim()
        if (heard.isEmpty()) return
        val parsed = VoiceCommandParser.parse(heard)
        if (parsed == null) {
            report(heard, "I couldn't match that command. Try \"take a screenshot\" or \"open youtube\".")
            return
        }
        val mapped = parsed.action.actionType
        if (mapped != null) {
            executeItem(MenuItemConfig(mapped), heard)
            return
        }
        when (parsed.action) {
            VoiceAction.SHOW_AVATAR -> {
                if (!PermissionUtils.canDrawOverlays(context)) {
                    dialog = AdminDialog.OVERLAY
                    report(heard, "Display over other apps permission is needed to show the avatar")
                } else {
                    viewModel.setOverlayEnabled(true)
                    handle.refresh()
                    report(heard, "Floating avatar shown")
                }
            }
            VoiceAction.OPEN_MENU -> {
                report(heard, "Opening the control menu")
                openMenuFromContext(context)
            }
            VoiceAction.SYSTEM_SETTINGS -> {
                val ok = PermissionUtils.openSettingsIntent(context, Settings.ACTION_SETTINGS)
                report(heard, if (ok) "Opening system settings" else "System settings are unavailable")
            }
            VoiceAction.OPEN_APP -> {
                val query = parsed.appQuery.orEmpty()
                if (installedApps.isEmpty()) {
                    scope.launch {
                        installedApps = withContext(Dispatchers.IO) {
                            AppShortcutLoader.loadLaunchableApps(context)
                        }
                        launchMatchingApp(query, heard)
                    }
                } else {
                    launchMatchingApp(query, heard)
                }
            }
            else -> report(heard, "That voice action is not available")
        }
    }
    processRef.value = { processVoice(it) }

    fun refreshOverlay() {
        handle.refresh()
        scope.launch {
            delay(300)
            handle.refresh()
        }
    }

    // ------------------------------------------------------------------ UI
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "ADMIN CONSOLE",
            subtitle = "Welcome back, Aizen · White Gold",
            onBack = onBack,
            trailing = {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AdminPanelSettings,
                        contentDescription = "Admin",
                        tint = accent
                    )
                }
            }
        )

        // ------------------------------------------------------------- Hero
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarPreview(settings.avatar, settings.theme, displaySizeDp = 64)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "AIZEN · OWNER",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Command deck",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Voice, motion and power tools, unlocked only for you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill("ADMIN", true)
                StatusPill("OVERLAY", perms.overlay && perms.serviceRunning)
                StatusPill("NAV", perms.accessibility)
                if (isRecording) StatusPill("REC", true)
            }
            Spacer(Modifier.height(12.dp))
            MetaRow(
                label = "Live UI frame rate",
                value = if (liveFps > 0) "$liveFps FPS" else "Measuring…",
                valueColor = accent
            )
            MetaRow(
                label = "Animation target",
                value = "$targetFps FPS · ${maxHz.roundToInt()} Hz panel"
            )
            MetaRow(
                label = "Flashlight",
                value = if (FlashlightController.isAvailable(context)) {
                    if (FlashlightController.isOn) "On" else "Ready"
                } else "Unavailable"
            )
            MetaRow(
                label = "Device",
                value = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
            )
            Spacer(Modifier.height(14.dp))
            if (perms.serviceRunning) {
                GradientActionButton(
                    text = "Hide floating avatar",
                    icon = Icons.Rounded.VisibilityOff,
                    secondaryStyle = true,
                    onClick = {
                        viewModel.setOverlayEnabled(false)
                        report("", "Floating avatar hidden")
                        refreshOverlay()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                GradientActionButton(
                    text = "Show floating avatar",
                    icon = Icons.Rounded.Visibility,
                    onClick = {
                        if (!perms.overlay) {
                            dialog = AdminDialog.OVERLAY
                            report("", "Display over other apps permission is needed first")
                        } else {
                            viewModel.setOverlayEnabled(true)
                            report("", "Floating avatar shown")
                            refreshOverlay()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ------------------------------------------------------- Voice console
        SectionLabel("Voice automation")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f))
                        .border(1.dp, accent.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Mic, null, tint = accent, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Say it, Cyber Touch does it",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSurface
                    )
                    Text(
                        "Voice runs through your phone's speech service. No audio is stored by this app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            GradientActionButton(
                text = "Speak a command",
                icon = Icons.Rounded.Mic,
                onClick = { startVoice() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = typedCommand,
                onValueChange = { typedCommand = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Or type a command…") },
                leadingIcon = { Icon(Icons.Rounded.Keyboard, null, tint = palette.onSurfaceMuted) },
                trailingIcon = {
                    IconButton(
                        enabled = typedCommand.isNotBlank(),
                        onClick = {
                            val command = typedCommand
                            typedCommand = ""
                            processVoice(command)
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Send,
                            contentDescription = "Run typed command",
                            tint = if (typedCommand.isNotBlank()) accent else palette.onSurfaceDim
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (typedCommand.isNotBlank()) {
                            val command = typedCommand
                            typedCommand = ""
                            processVoice(command)
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = palette.chipBorder,
                    focusedTextColor = palette.onSurface,
                    unfocusedTextColor = palette.onSurface,
                    focusedContainerColor = palette.chipFill,
                    unfocusedContainerColor = palette.chipFill,
                    focusedLabelColor = accent,
                    unfocusedLabelColor = palette.onSurfaceMuted,
                    cursorColor = accent,
                    focusedPlaceholderColor = palette.onSurfaceMuted,
                    unfocusedPlaceholderColor = palette.onSurfaceMuted
                )
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "take a screenshot",
                    "open menu",
                    "lock the screen",
                    "toggle flashlight",
                    "open youtube"
                ).forEach { example ->
                    val chipShape = RoundedCornerShape(50)
                    Box(
                        Modifier
                            .clip(chipShape)
                            .background(palette.chipFill)
                            .border(1.dp, palette.chipBorder, chipShape)
                            .clickable { processVoice(example) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            "\"$example\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val resultShape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(resultShape)
                    .background(palette.chipFill)
                    .border(1.dp, palette.chipBorder, resultShape)
                    .padding(12.dp)
            ) {
                Text(
                    "LAST COMMAND",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                if (lastHeard != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "\"${lastHeard}\"",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSurface
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    lastResult,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted
                )
                if (history.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    history.drop(1).forEach { line ->
                        Text(
                            "• $line",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.onSurfaceDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // --------------------------------------------------------- Power grid
        SectionLabel("One-tap power grid")
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(10.dp)) {
            quickActions.chunked(4).forEachIndexed { rowIndex, rowItems ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { type ->
                        val active = when (type) {
                            ActionType.SCREEN_RECORD -> isRecording
                            ActionType.FLASHLIGHT -> FlashlightController.isOn
                            else -> false
                        }
                        AdminQuickTile(
                            type = type,
                            active = active,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                executeItem(MenuItemConfig(type), type.title)
                            }
                        )
                    }
                    repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
                if (rowIndex < quickActions.chunked(4).lastIndex) {
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        // --------------------------------------------------------- Automation
        SectionLabel("Admin automation")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ToggleRow(
                title = "Shake to toggle menu",
                subtitle = "Shake the phone to open or close the control menu. Works while admin mode is on and the avatar is running.",
                checked = settings.admin.shakeToOpen,
                onCheckedChange = { enabled ->
                    viewModel.setShakeToOpen(enabled)
                    if (enabled) context.toast("Shake gesture armed · requires floating avatar")
                },
                icon = Icons.Rounded.Vibration
            )
            Spacer(Modifier.height(6.dp))
            ToggleRow(
                title = "Spoken voice replies",
                subtitle = "Read each voice command result aloud with Android TextToSpeech.",
                checked = settings.admin.spokenFeedback,
                onCheckedChange = { enabled ->
                    viewModel.setSpokenFeedback(enabled)
                    if (enabled) {
                        context.toast("Spoken replies on")
                        speakResult("Spoken replies enabled")
                    }
                },
                icon = Icons.Rounded.RecordVoiceOver
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Animation loop targets 90 FPS on 90 Hz+ panels, otherwise 60 FPS. The meter above updates live while this console is open.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted
                )
            }
        }

        // --------------------------------------------------- Voice command list
        SectionLabel("Voice command reference")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            val rows = VoiceAction.entries.chunked(2)
            rows.forEachIndexed { index, pair ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { action ->
                        Column(Modifier.weight(1f)) {
                            Text(
                                action.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                action.example,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                if (index < rows.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.divider)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        GradientActionButton(
            text = "Sign out & restore theme",
            icon = Icons.Rounded.Lock,
            secondaryStyle = true,
            onClick = {
                viewModel.logoutAdmin()
                context.toast("Signed out · previous theme restored")
                onBack()
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))
    }

    // -------------------------------------------------------------- Dialogs
    when (dialog) {
        AdminDialog.OVERLAY -> CyberDialog(
            title = "Display over other apps",
            message = "The floating avatar is drawn on top of other apps. Android protects this with the \"Display over other apps\" permission, which you grant manually in system settings.",
            onDismiss = { dialog = null }
        ) {
            Text(
                "Find Cyber Touch in the list, switch it on, then come back and tap Show floating avatar.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted
            )
            DialogActions {
                DialogTextButton("Not now") { dialog = null }
                DialogPrimaryButton("Open settings") {
                    dialog = null
                    PermissionUtils.openOverlaySettings(context)
                }
            }
        }

        AdminDialog.ACCESSIBILITY -> CyberDialog(
            title = "Accessibility needed",
            message = "Home, Back, Recents, Notifications, Quick Settings and Lock use Android's AccessibilityService. Cyber Touch only performs the actions you trigger and never reads screen content.",
            onDismiss = { dialog = null }
        ) {
            Text(
                "Enable \"Cyber Touch Navigation\" in the accessibility list, then return.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted
            )
            DialogActions {
                DialogTextButton("Not now") { dialog = null }
                DialogPrimaryButton("Open settings") {
                    dialog = null
                    PermissionUtils.openAccessibilitySettings(context)
                }
            }
        }

        AdminDialog.LOCK_SETUP -> CyberDialog(
            title = "Add a lock helper",
            message = "Locking the screen needs one of two Android mechanisms. Pick whichever you prefer — both can be revoked at any time.",
            onDismiss = { dialog = null }
        ) {
            GradientActionButton(
                text = "Enable Accessibility (Android 9+)",
                onClick = {
                    dialog = null
                    PermissionUtils.openAccessibilitySettings(context)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            GradientActionButton(
                text = "Activate Device Admin",
                secondaryStyle = true,
                onClick = {
                    dialog = null
                    PermissionUtils.requestDeviceAdmin(context)
                },
                modifier = Modifier.fillMaxWidth()
            )
            DialogActions {
                DialogTextButton("Not now") { dialog = null }
            }
        }

        AdminDialog.WRITE_SETTINGS -> CyberDialog(
            title = "Allow brightness control",
            message = "Android guards system brightness behind the \"Modify system settings\" permission. Grant it in the next screen, then trigger Brightness again.",
            onDismiss = { dialog = null }
        ) {
            DialogActions {
                DialogTextButton("Not now") { dialog = null }
                DialogPrimaryButton("Open settings") {
                    dialog = null
                    PermissionUtils.openWriteSettings(context)
                }
            }
        }

        AdminDialog.LEGACY_STORAGE -> CyberDialog(
            title = "Allow gallery storage",
            message = "On Android 8 and 9, saving screenshots and recordings needs storage permission. Grant it, then trigger the action again.",
            onDismiss = { dialog = null }
        ) {
            DialogActions {
                DialogTextButton("Not now") { dialog = null }
                DialogPrimaryButton("Allow storage") {
                    dialog = null
                    legacyStorageLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }

        null -> Unit
    }

    if (showBrightness) {
        var value by remember(brightness) { mutableFloatStateOf(brightness.toFloat()) }
        CyberDialog(
            title = "Brightness",
            message = "Slide to adjust display brightness. This switches the screen to manual brightness using Android's Write Settings permission.",
            onDismiss = { showBrightness = false }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BrightnessLow, null, tint = accent, modifier = Modifier.size(20.dp))
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    onValueChangeFinished = { writeAdminBrightness(context, value.roundToInt()) },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = palette.trackInactive
                    ),
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                )
                Icon(Icons.Rounded.BrightnessHigh, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Text(
                "${(value / 255f * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                modifier = Modifier.align(Alignment.End)
            )
            DialogActions {
                DialogPrimaryButton("Done", onClick = { showBrightness = false })
            }
        }
    }
}

@Composable
private fun AdminQuickTile(
    type: ActionType,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (active) accent.copy(alpha = 0.20f) else palette.chipFill)
            .border(1.dp, if (active) accent.copy(alpha = 0.55f) else palette.chipBorder, shape)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            type.icon(),
            contentDescription = type.title,
            tint = if (active) accent else palette.onSurfaceMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            type.title,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (active) accent else palette.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun rememberLiveFps(): Int {
    val lifecycleOwner = LocalLifecycleOwner.current
    var fps by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        var running = false
        var frames = 0
        var startNanos = 0L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!running) return
                if (startNanos == 0L) {
                    startNanos = frameTimeNanos
                    frames = 0
                }
                frames++
                val elapsed = frameTimeNanos - startNanos
                if (elapsed >= 500_000_000L) {
                    fps = ((frames * 1_000_000_000L) / elapsed).toInt()
                    startNanos = frameTimeNanos
                    frames = 0
                }
                Choreographer.getInstance().postFrameCallback(this)
            }
        }

        fun start() {
            if (running) return
            running = true
            startNanos = 0L
            frames = 0
            Choreographer.getInstance().postFrameCallback(callback)
        }

        fun stop() {
            if (!running) return
            running = false
            Choreographer.getInstance().removeFrameCallback(callback)
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stop()
        }
    }
    return fps
}

private fun openMenuFromContext(context: Context) {
    val dm = context.resources.displayMetrics
    val intent = Intent(context, MenuActivity::class.java).apply {
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        putExtra(MenuActivity.EXTRA_AVATAR_X, (dm.widthPixels * 0.9f).toInt())
        putExtra(MenuActivity.EXTRA_AVATAR_Y, (dm.heightPixels * 0.5f).toInt())
        putExtra(MenuActivity.EXTRA_SIDE, 1)
        putExtra(MenuActivity.EXTRA_AVATAR_SIZE, (64 * dm.density).toInt())
    }
    runCatching { context.startActivity(intent) }
        .onFailure { context.toast("Unable to open the control menu") }
}

private fun readAdminBrightness(context: Context): Int =
    runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            128
        )
    }.getOrDefault(128).coerceIn(0, 255)

private fun writeAdminBrightness(context: Context, value: Int) {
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
}
