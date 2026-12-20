package com.cybertouch.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cybertouch.core.PermissionUtils
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.StatusPill
import com.cybertouch.ui.rememberPermissions
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.theme.blend
import com.cybertouch.ui.toast

@Composable
fun PermissionsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val theme = LocalThemeConfig.current
    val accent = Color(theme.accent)
    val handle = rememberPermissions()
    val perms = handle.perms

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            context.toast("Notifications stay off — the avatar still works")
        }
        handle.refresh()
    }
    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { handle.refresh() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "Permission Centre",
            subtitle = "Plain-language control over every capability",
            onBack = onBack
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = accent, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Privacy first", style = MaterialTheme.typography.titleMedium, color = CyberWhite)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Cyber Touch works entirely on-device. It has no INTERNET permission, never reads screen content, and asks for each capability only when a feature needs it. Where Android forbids direct toggling (Wi-Fi, Bluetooth, mobile data, airplane mode) the app opens the matching system settings screen instead of pretending to switch it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberMuted
                    )
                }
            }
        }

        SectionLabel("Floating avatar")
        PermissionCard(
            icon = Icons.Rounded.Layers,
            title = "Display over other apps",
            description = "Lets Cyber Touch draw the floating avatar above other apps. Without this permission the avatar cannot appear. You can revoke it at any time.",
            granted = perms.overlay,
            grantedText = "Granted",
            actionLabel = if (perms.overlay) "Manage permission" else "Grant access",
            onAction = { PermissionUtils.openOverlaySettings(context) }
        )
        Spacer(Modifier.height(10.dp))
        PermissionCard(
            icon = Icons.Rounded.AccessibilityNew,
            title = "Accessibility navigation",
            description = "Powers Home, Back, Recents, Notification shade, Quick Settings (Android 12+), Lock screen (Android 9+) and hardware screenshots (Android 11+). The service declares canRetrieveWindowContent=false and never reads what is on your screen.",
            granted = perms.accessibility,
            grantedText = "Connected",
            actionLabel = if (perms.accessibility) "Open accessibility settings" else "Enable service",
            onAction = {
                PermissionUtils.openAccessibilitySettings(context)
                context.toast("Choose Cyber Touch Navigation and turn it on")
            }
        )

        SectionLabel("Optional capabilities")
        PermissionCard(
            icon = Icons.Rounded.Notifications,
            title = "Notifications",
            description = "Android 13+ needs notification permission to show the ongoing \"Cyber Touch is active\" status and screen-capture progress. The floating avatar still works if you deny it.",
            granted = perms.notifications,
            grantedText = "Allowed",
            actionLabel = if (perms.notifications) "Manage notifications" else "Allow notifications",
            onAction = {
                if (Build.VERSION.SDK_INT >= 33 && !perms.notifications) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    PermissionUtils.openNotificationSettings(context)
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        PermissionCard(
            icon = Icons.Rounded.BrightnessMedium,
            title = "Modify system settings",
            description = "Needed only for the Brightness slider in the control menu. Without it, the Brightness action offers to open this permission instead of failing silently.",
            granted = perms.writeSettings,
            grantedText = "Allowed",
            actionLabel = if (perms.writeSettings) "Manage permission" else "Allow write settings",
            onAction = { PermissionUtils.openWriteSettings(context) }
        )
        Spacer(Modifier.height(10.dp))
        PermissionCard(
            icon = Icons.Rounded.AdminPanelSettings,
            title = "Device administrator",
            note = "Lock screen backup",
            description = "Android 8 has no accessibility lock action, so Cyber Touch can use the standard Device Admin force-lock policy. On Android 9+ the accessibility lock action is used first. Admin is never required for anything else.",
            granted = perms.deviceAdmin,
            grantedText = "Active",
            actionLabel = if (perms.deviceAdmin) "Deactivate admin" else "Activate device admin",
            onAction = {
                if (perms.deviceAdmin) {
                    PermissionUtils.removeDeviceAdmin(context)
                    context.toast("Device admin deactivated")
                    handle.refresh()
                } else {
                    PermissionUtils.requestDeviceAdmin(context)
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        PermissionCard(
            icon = Icons.Rounded.BatteryChargingFull,
            title = "Battery optimization",
            description = "Optional. Exempting Cyber Touch from battery optimization helps Android keep the overlay alive when memory is tight. Animations always pause while the screen is off, so the avatar stays battery-friendly either way.",
            granted = perms.batteryUnrestricted,
            grantedText = "Unrestricted",
            actionLabel = "Open battery settings",
            onAction = { PermissionUtils.openBatterySettings(context) }
        )

        SectionLabel("Per-session consent")
        PermissionCard(
            icon = Icons.Rounded.Screenshot,
            title = "Screen capture (MediaProjection)",
            description = "Screenshots on Android 11+ use the Accessibility screenshot API with no dialog. On Android 8–10 and for every screen recording, Android shows its own consent dialog. Cyber Touch cannot capture anything without that confirmation, and each session token is used once.",
            granted = null,
            grantedText = "",
            actionLabel = null,
            onAction = null,
            note = "System dialog each time"
        )

        if (Build.VERSION.SDK_INT <= 28) {
            Spacer(Modifier.height(10.dp))
            PermissionCard(
                icon = Icons.Rounded.Image,
                title = "Storage (Android 8–9 only)",
                description = "Older Android versions need storage permission to write screenshots to Pictures/CyberTouch and recordings to Movies/CyberTouch. Android 10+ uses scoped MediaStore and needs no storage permission.",
                granted = perms.legacyStorage,
                grantedText = "Allowed",
                actionLabel = if (perms.legacyStorage) null else "Allow storage",
                onAction = if (perms.legacyStorage) null else {
                    { legacyStorageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) }
                }
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Status refreshes automatically whenever you return from a system settings screen.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberMuted.blend(accent, 0.15f),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean?,
    grantedText: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    note: String? = null
) {
    val theme = LocalThemeConfig.current
    val accent = Color(theme.accent)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = if (granted == true) 0.16f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CyberWhite)
                if (note != null) {
                    Text(note, style = MaterialTheme.typography.bodySmall, color = CyberMuted)
                }
            }
            Spacer(Modifier.width(8.dp))
            when (granted) {
                true -> StatusPill(grantedText, active = true)
                false -> StatusPill("Not set", active = false)
                null -> StatusPill("Per session", active = true)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, color = CyberMuted)
        if (onAction != null && actionLabel != null) {
            Spacer(Modifier.height(12.dp))
            GradientActionButton(
                text = actionLabel,
                onClick = onAction,
                secondaryStyle = granted == true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
