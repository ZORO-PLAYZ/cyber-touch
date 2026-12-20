package com.cybertouch.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cybertouch.core.InstalledApp
import com.cybertouch.data.ActionType
import com.cybertouch.data.AppSettings
import com.cybertouch.data.IconStyle
import com.cybertouch.data.MenuItemConfig
import com.cybertouch.data.MenuLayout
import com.cybertouch.data.ThemeConfig
import com.cybertouch.service.ActionDispatcher
import com.cybertouch.service.CaptureMode
import com.cybertouch.ui.components.AppPickerDialog
import com.cybertouch.ui.components.AvatarPreview
import com.cybertouch.ui.components.CyberDialog
import com.cybertouch.ui.components.DialogActions
import com.cybertouch.ui.components.DialogPrimaryButton
import com.cybertouch.ui.components.DialogTextButton
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.StatusPill
import com.cybertouch.ui.displayLabel
import com.cybertouch.ui.icon
import com.cybertouch.ui.mechanismNote
import com.cybertouch.ui.theme.CyberDim
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import com.cybertouch.ui.theme.LocalThemeConfig
import kotlin.math.roundToInt

enum class MenuDialog { ACCESSIBILITY, LOCK_SETUP, WRITE_SETTINGS, LEGACY_STORAGE }

/** The translucent, customisable AssistiveTouch control menu opened from the avatar. */
@Composable
fun MenuScreen(
    settings: AppSettings,
    side: Int,
    apps: List<InstalledApp>,
    appsLoading: Boolean,
    isRecording: Boolean,
    showAppDrawer: Boolean,
    showBrightness: Boolean,
    initialBrightness: Int,
    dialog: MenuDialog?,
    onAction: (MenuItemConfig) -> Unit,
    onDismiss: () -> Unit,
    onDismissAppDrawer: () -> Unit,
    onPickApp: (InstalledApp) -> Unit,
    onDismissBrightness: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onDismissDialog: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onEnableAdmin: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onRequestLegacyStorage: () -> Unit
) {
    val theme = settings.theme
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    val screenHeight = LocalConfiguration.current.screenHeightDp

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val visibleItems = remember(settings.menu) { settings.menu.filter { it.visible } }
    val gridItems = remember(visibleItems) {
        visibleItems.filter { it.type != ActionType.HIDE_AVATAR && it.type != ActionType.OPEN_SETTINGS }
    }
    val hideItem = visibleItems.firstOrNull { it.type == ActionType.HIDE_AVATAR }
    val settingsItem = visibleItems.firstOrNull { it.type == ActionType.OPEN_SETTINGS }
    val columns = theme.menuColumns.coerceIn(3, 5)
    val itemsMaxHeight = (screenHeight * if (theme.menuLayout == MenuLayout.GRID) 0.45f else 0.50f).dp
    val alignment = if (side == 0) Alignment.CenterStart else Alignment.CenterEnd
    val panelShape = RoundedCornerShape(theme.cornerRadius.dp)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.30f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(160)) + scaleIn(
                initialScale = 0.86f,
                animationSpec = tween(230, easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(tween(110)),
            modifier = Modifier
                .align(alignment)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 430.dp)
                .fillMaxWidth()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(panelShape)
                    .background(Color(theme.background).copy(alpha = (theme.glassAlpha + 0.16f).coerceIn(0.55f, 0.97f)))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.015f),
                                accent.copy(alpha = 0.055f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.12f),
                                secondary.copy(alpha = 0.35f)
                            )
                        ),
                        panelShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .padding(14.dp)
            ) {
                // ------------------------------------------------------ Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarPreview(settings.avatar, theme, displaySizeDp = 38)
                    Spacer(Modifier.width(2.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "CYBER TOUCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Text(
                            "Control Centre",
                            style = MaterialTheme.typography.titleLarge,
                            color = CyberWhite
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val navReady = ActionDispatcher.accessibilityConnected()
                            StatusPill(if (navReady) "NAV READY" else "NAV OFF", navReady)
                            if (isRecording) StatusPill("REC", true)
                        }
                    }
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close menu",
                            tint = CyberWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // ------------------------------------------------------- Items
                if (gridItems.isEmpty()) {
                    Text(
                        "No actions visible. Open Menu Studio in the Cyber Touch app to add or reveal actions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberMuted,
                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 6.dp)
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = itemsMaxHeight)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (theme.menuLayout == MenuLayout.GRID) {
                            MenuGrid(
                                items = gridItems,
                                columns = columns,
                                theme = theme,
                                isRecording = isRecording,
                                onAction = onAction
                            )
                        } else {
                            MenuList(
                                items = gridItems,
                                theme = theme,
                                isRecording = isRecording,
                                onAction = onAction
                            )
                        }
                    }
                }

                // ------------------------------------------------------ Footer
                if (hideItem != null || settingsItem != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hideItem != null) {
                            FooterChip(
                                icon = Icons.Rounded.VisibilityOff,
                                label = hideItem.displayLabel(),
                                accent = accent,
                                onClick = { onAction(hideItem) }
                            )
                        }
                        if (settingsItem != null) {
                            FooterChip(
                                icon = Icons.Rounded.Settings,
                                label = settingsItem.displayLabel(),
                                accent = accent,
                                onClick = { onAction(settingsItem) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${visibleItems.size} actions",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberDim
                        )
                    }
                }
            }
        }
    }

    if (showAppDrawer) {
        AppPickerDialog(
            apps = apps,
            loading = appsLoading,
            title = "Open an app",
            onPick = onPickApp,
            onDismiss = onDismissAppDrawer
        )
    }

    if (showBrightness) {
        var value by remember(initialBrightness) { mutableFloatStateOf(initialBrightness.toFloat()) }
        CyberDialog(
            title = "Brightness",
            message = "Slide to adjust display brightness. This switches the screen to manual brightness using Android's Write Settings permission.",
            onDismiss = onDismissBrightness
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BrightnessLow, null, tint = accent, modifier = Modifier.size(20.dp))
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    onValueChangeFinished = { onBrightnessChange(value.roundToInt()) },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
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
                DialogPrimaryButton("Done", onClick = onDismissBrightness)
            }
        }
    }

    when (dialog) {
        MenuDialog.ACCESSIBILITY -> CyberDialog(
            title = "Accessibility needed",
            message = "System navigation actions (Home, Back, Recents, Notifications, Quick Settings and Lock) use Android's AccessibilityService. Cyber Touch only performs the actions you tap and never reads screen content.",
            onDismiss = onDismissDialog
        ) {
            Text(
                "Enable \"Cyber Touch Navigation\" in the accessibility list, then return to the avatar.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
            DialogActions {
                DialogTextButton("Not now", onClick = onDismissDialog)
                DialogPrimaryButton("Open settings", onClick = onOpenAccessibility)
            }
        }

        MenuDialog.LOCK_SETUP -> CyberDialog(
            title = "Add a lock helper",
            message = "Locking the screen needs one of two Android mechanisms. Pick whichever you prefer — both can be revoked at any time.",
            onDismiss = onDismissDialog
        ) {
            GradientActionButton(
                text = "Enable Accessibility (Android 9+)",
                onClick = onOpenAccessibility,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            GradientActionButton(
                text = "Activate Device Admin",
                secondaryStyle = true,
                onClick = onEnableAdmin,
                modifier = Modifier.fillMaxWidth()
            )
            DialogActions {
                DialogTextButton("Not now", onClick = onDismissDialog)
            }
        }

        MenuDialog.WRITE_SETTINGS -> CyberDialog(
            title = "Allow brightness control",
            message = "Android guards system brightness behind the \"Modify system settings\" permission. Grant it in the next screen, then tap Brightness again.",
            onDismiss = onDismissDialog
        ) {
            DialogActions {
                DialogTextButton("Not now", onClick = onDismissDialog)
                DialogPrimaryButton("Open settings", onClick = onOpenWriteSettings)
            }
        }

        MenuDialog.LEGACY_STORAGE -> CyberDialog(
            title = "Allow gallery storage",
            message = "On Android 8 and 9, saving screenshots and recordings to Pictures/Movies needs storage permission. Grant it, then tap the action again.",
            onDismiss = onDismissDialog
        ) {
            DialogActions {
                DialogTextButton("Not now", onClick = onDismissDialog)
                DialogPrimaryButton("Allow storage", onClick = onRequestLegacyStorage)
            }
        }

        null -> Unit
    }
}

@Composable
private fun MenuGrid(
    items: List<MenuItemConfig>,
    columns: Int,
    theme: ThemeConfig,
    isRecording: Boolean,
    onAction: (MenuItemConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowItems.forEach { item ->
                    MenuActionTile(
                        item = item,
                        theme = theme,
                        isRecording = isRecording,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(item) }
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    item: MenuItemConfig,
    theme: ThemeConfig,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    val label = if (item.type == ActionType.SCREEN_RECORD && isRecording) "Stop Rec"
    else if (item.type == ActionType.SCREEN_RECORD) "Record"
    else item.displayLabel()
    val icon = item.type.icon()

    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (theme.iconStyle) {
            IconStyle.GLASS -> Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            IconStyle.SOLID -> Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accent, secondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color(0xFF02060A), modifier = Modifier.size(22.dp))
            }
            IconStyle.MINIMAL -> Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = CyberWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MenuList(
    items: List<MenuItemConfig>,
    theme: ThemeConfig,
    isRecording: Boolean,
    onAction: (MenuItemConfig) -> Unit
) {
    val accent = Color(theme.accent)
    val rowShape = RoundedCornerShape(14.dp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            val label = if (item.type == ActionType.SCREEN_RECORD && isRecording) "Stop recording"
            else item.displayLabel()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), rowShape)
                    .clickable { onAction(item) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(item.type.icon(), null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = CyberWhite)
                    Text(
                        item.type.mechanismNote(),
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    null,
                    tint = accent.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FooterChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = CyberWhite)
    }
}
