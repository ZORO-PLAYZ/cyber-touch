package com.cybertouch.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cybertouch.core.PermissionUtils
import com.cybertouch.data.AppSettings
import com.cybertouch.data.AvatarShape
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.AvatarPreview
import com.cybertouch.ui.components.CyberDialog
import com.cybertouch.ui.components.DialogActions
import com.cybertouch.ui.components.DialogPrimaryButton
import com.cybertouch.ui.components.DialogTextButton
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.StatusPill
import com.cybertouch.ui.components.ToggleRow
import com.cybertouch.ui.detectAnimationPreset
import com.cybertouch.ui.rememberPermissions
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class QuickTile(val title: String, val subtitle: String, val icon: ImageVector, val route: String)

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme = LocalThemeConfig.current
    val accent = Color(theme.accent)
    val shape = RoundedCornerShape(theme.cornerRadius.dp)
    val handle = rememberPermissions()
    val perms = handle.perms

    var showOverlayDialog by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf(false) }

    val refreshSoon = {
        scope.launch {
            delay(450)
            handle.refresh()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // The overlay works whether or not the notification permission is granted.
        if (pendingStart) {
            pendingStart = false
            viewModel.setOverlayEnabled(true)
            refreshSoon()
        }
    }

    fun launchAvatar() {
        if (!perms.overlay) {
            showOverlayDialog = true
            return
        }
        if (!perms.notifications && Build.VERSION.SDK_INT >= 33) {
            pendingStart = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setOverlayEnabled(true)
            refreshSoon()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "CYBER TOUCH",
            subtitle = "Assistive intelligence for your screen",
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (settings.adminMode) accent.copy(alpha = 0.18f) else Color.Transparent
                            )
                            .clickable { onNavigate("admin") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            if (settings.adminMode) "Admin signed in" else "Admin login",
                            tint = if (settings.adminMode) accent else CyberMuted
                        )
                    }
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onNavigate("permissions") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shield, "Permissions", tint = accent)
                    }
                }
            }
        )

        // ------------------------------------------------ Hero status card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarPreview(settings.avatar, settings.theme, displaySizeDp = 76)
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (perms.serviceRunning) "FLOATING · ACTIVE" else "FLOATING · STANDBY",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (perms.serviceRunning) "Avatar is live" else "Avatar is ready",
                        style = MaterialTheme.typography.titleLarge,
                        color = CyberWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap the avatar for controls. Drag it anywhere and it snaps to the nearest edge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberMuted
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill("OVERLAY", perms.overlay)
                StatusPill("NAV ACTIONS", perms.accessibility)
                if (settings.adminMode) StatusPill("ADMIN · AIZEN", true)
            }
            Spacer(Modifier.height(14.dp))
            if (perms.serviceRunning) {
                GradientActionButton(
                    text = "Hide floating avatar",
                    icon = Icons.Rounded.VisibilityOff,
                    secondaryStyle = true,
                    onClick = {
                        viewModel.setOverlayEnabled(false)
                        refreshSoon()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                GradientActionButton(
                    text = "Launch floating avatar",
                    icon = Icons.Rounded.PowerSettingsNew,
                    onClick = { launchAvatar() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (!perms.overlay || !perms.accessibility) {
            val missing = buildList {
                if (!perms.overlay) add("Display over other apps")
                if (!perms.accessibility) add("Accessibility navigation")
            }
            Spacer(Modifier.height(10.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlight = Color(0xFFFFD166)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Warning,
                        null,
                        tint = Color(0xFFFFD166),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Finish setting up",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyberWhite
                        )
                        Text(
                            "${missing.joinToString(" · ")} not enabled yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberMuted
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = "Open Permission Centre",
                    icon = Icons.Rounded.Shield,
                    secondaryStyle = true,
                    onClick = { onNavigate("permissions") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ----------------------------------------------------- Quick tiles
        SectionLabel("Studio")
        val quickTiles = listOf(
            QuickTile(
                "Menu Studio",
                "${settings.menu.count { it.visible }} actions · ${settings.theme.menuLayout.name.lowercase()}",
                Icons.Rounded.Apps,
                "menu"
            ),
            QuickTile(
                "Motion Engine",
                detectAnimationPreset(settings.avatar).title,
                Icons.Rounded.AutoAwesome,
                "motion"
            ),
            QuickTile(
                "Avatar Studio",
                "${settings.avatar.sizeDp} dp · ${avatarShapeLabel(settings.avatar.shape)}",
                Icons.Rounded.Face,
                "avatar"
            ),
            QuickTile(
                "Theme Studio",
                settings.theme.name,
                Icons.Rounded.Palette,
                "theme"
            )
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            quickTiles.chunked(2).forEach { rowTiles ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTiles.forEach { tile ->
                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .clickable { onNavigate(tile.route) },
                            padding = PaddingValues(14.dp)
                        ) {
                            Icon(tile.icon, null, tint = accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                tile.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberWhite
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberMuted,
                                maxLines = 1
                            )
                        }
                    }
                    if (rowTiles.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // ------------------------------------------------------- Preferences
        SectionLabel("Behaviour")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ToggleRow(
                title = "Start on boot",
                subtitle = "Restore the avatar after restarting your phone",
                checked = settings.startOnBoot,
                onCheckedChange = { viewModel.setStartOnBoot(it) },
                icon = Icons.Rounded.PowerSettingsNew
            )
            ToggleRow(
                title = "Haptic feedback",
                subtitle = "Short vibration when the avatar is touched",
                checked = settings.hapticsEnabled,
                onCheckedChange = { viewModel.setHaptics(it) },
                icon = Icons.Rounded.Vibration
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Cyber Touch runs entirely on-device. No analytics, no network access, no screen content is ever read.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }

    if (showOverlayDialog) {
        CyberDialog(
            title = "Display over other apps",
            message = "The floating avatar is drawn on top of other apps. Android protects this with the \"Display over other apps\" permission, which you grant manually in system settings.",
            onDismiss = { showOverlayDialog = false }
        ) {
            Text(
                "Find Cyber Touch in the list and switch it on, then come back and tap Launch again.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
            DialogActions {
                DialogTextButton("Not now") { showOverlayDialog = false }
                DialogPrimaryButton("Open settings") {
                    showOverlayDialog = false
                    PermissionUtils.openOverlaySettings(context)
                    context.toast("Enable Display over other apps, then return")
                }
            }
        }
    }
}

fun avatarShapeLabel(shape: AvatarShape): String = when (shape) {
    AvatarShape.CIRCLE -> "Circle"
    AvatarShape.ROUNDED_SQUARE -> "Rounded"
    AvatarShape.ORIGINAL -> "Original"
}
