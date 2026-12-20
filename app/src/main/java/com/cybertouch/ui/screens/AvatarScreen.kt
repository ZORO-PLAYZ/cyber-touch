package com.cybertouch.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cybertouch.core.ImageStore
import com.cybertouch.data.AppSettings
import com.cybertouch.data.AvatarShape
import com.cybertouch.data.DoubleTapAction
import com.cybertouch.data.LongPressAction
import com.cybertouch.data.TapAction
import com.cybertouch.data.ThemePresets
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.AvatarPreview
import com.cybertouch.ui.components.ColorSwatchRow
import com.cybertouch.ui.components.ConfigSlider
import com.cybertouch.ui.components.DropdownSetting
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.SegmentedSelector
import com.cybertouch.ui.components.ToggleRow
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun AvatarScreen(viewModel: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val avatar = settings.avatar
    val theme = settings.theme

    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { ImageStore.importImage(context, uri) }
                if (path != null) {
                    viewModel.updateAvatar { it.copy(imagePath = path) }
                    context.toast("Avatar updated")
                } else {
                    context.toast("Could not import that image")
                }
            }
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
            title = "Avatar Studio",
            subtitle = "Shape, size and presence of your floating touch"
        )

        // ------------------------------------------------------------ Preview
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 4.dp)) {
            Box(
                Modifier.fillMaxWidth().height(188.dp),
                contentAlignment = Alignment.Center
            ) {
                AvatarPreview(
                    avatar,
                    theme,
                    displaySizeDp = avatar.sizeDp.coerceIn(52, 112)
                )
            }
            val sourceLabel = when {
                avatar.imagePath == null -> "CYBER GLYPH"
                ImageStore.isGif(avatar.imagePath) -> "ANIMATED GIF · ${avatar.sizeDp} dp"
                else -> "CUSTOM IMAGE · ${avatar.sizeDp} dp"
            }
            Text(
                "LIVE PREVIEW · $sourceLabel",
                style = MaterialTheme.typography.labelSmall,
                color = CyberMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp)
            )
        }

        // -------------------------------------------------------------- Image
        SectionLabel("Avatar image")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            GradientActionButton(
                text = if (avatar.imagePath != null) "Change image" else "Choose from gallery",
                icon = Icons.Rounded.Image,
                onClick = {
                    pickLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (avatar.imagePath != null) {
                Spacer(Modifier.height(8.dp))
                GradientActionButton(
                    text = "Remove custom image",
                    icon = Icons.Rounded.Delete,
                    secondaryStyle = true,
                    onClick = { viewModel.updateAvatar { it.copy(imagePath = null) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "PNG, JPG, WEBP or animated GIF via the Android photo picker (no storage permission needed). The file is copied into private app storage so the overlay keeps working after the picker closes.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
        }

        // --------------------------------------------------------- Appearance
        SectionLabel("Appearance")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ConfigSlider(
                label = "Avatar size",
                value = avatar.sizeDp.toFloat(),
                valueRange = 40f..120f,
                valueText = { "${it.roundToInt()} dp" },
                onCommit = { v -> viewModel.updateAvatar { it.copy(sizeDp = v.roundToInt()) } },
                steps = 15
            )
            ConfigSlider(
                label = "Transparency",
                value = avatar.opacity,
                valueRange = 0.2f..1f,
                valueText = { "${(it * 100).roundToInt()}%" },
                onCommit = { v -> viewModel.updateAvatar { it.copy(opacity = v) } }
            )
            Spacer(Modifier.height(4.dp))
            Text("Shape", style = MaterialTheme.typography.bodyMedium, color = CyberMuted)
            Spacer(Modifier.height(6.dp))
            SegmentedSelector(
                options = listOf("Circle", "Rounded", "Original"),
                selectedIndex = avatar.shape.ordinal,
                onSelect = { idx ->
                    viewModel.updateAvatar { it.copy(shape = AvatarShape.entries[idx]) }
                }
            )
            if (avatar.shape == AvatarShape.ROUNDED_SQUARE) {
                ConfigSlider(
                    label = "Corner radius",
                    value = avatar.cornerRadius.toFloat(),
                    valueRange = 4f..40f,
                    valueText = { "${it.roundToInt()} dp" },
                    onCommit = { v -> viewModel.updateAvatar { it.copy(cornerRadius = v.roundToInt()) } }
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Original keeps the full artwork inside a rounded frame; Circle and Rounded crop it with a centre focus.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
        }

        // -------------------------------------------------------------- Effects
        SectionLabel("Effects")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ConfigSlider(
                label = "Border width",
                value = avatar.borderWidth.toFloat(),
                valueRange = 0f..6f,
                valueText = { if (it < 0.5f) "None" else "${it.roundToInt()} dp" },
                onCommit = { v -> viewModel.updateAvatar { it.copy(borderWidth = v.roundToInt()) } },
                steps = 5
            )
            Text("Border gradient start", style = MaterialTheme.typography.bodyMedium, color = CyberMuted)
            Spacer(Modifier.height(8.dp))
            ColorSwatchRow(
                colors = ThemePresets.accentSwatches,
                selected = avatar.borderColor,
                onSelect = { c -> viewModel.updateAvatar { it.copy(borderColor = c) } }
            )
            Spacer(Modifier.height(10.dp))
            ToggleRow(
                title = "Neon glow",
                subtitle = "Soft halo that pulses when charging or opening the menu",
                checked = avatar.glowEnabled,
                onCheckedChange = { on -> viewModel.updateAvatar { it.copy(glowEnabled = on) } },
                icon = Icons.Rounded.AutoAwesome
            )
            if (avatar.glowEnabled) {
                Text("Glow colour", style = MaterialTheme.typography.bodyMedium, color = CyberMuted)
                Spacer(Modifier.height(8.dp))
                ColorSwatchRow(
                    colors = ThemePresets.accentSwatches,
                    selected = avatar.glowColor,
                    onSelect = { c -> viewModel.updateAvatar { it.copy(glowColor = c) } }
                )
                Spacer(Modifier.height(4.dp))
                ConfigSlider(
                    label = "Glow intensity",
                    value = theme.glowIntensity,
                    valueRange = 0f..2f,
                    valueText = { "${(it * 100).roundToInt()}%" },
                    onCommit = { v -> viewModel.updateTheme { it.copy(glowIntensity = v) } }
                )
            }
            ToggleRow(
                title = "Drop shadow",
                subtitle = "Soft grounded shadow beneath the avatar",
                checked = avatar.shadowEnabled,
                onCheckedChange = { on -> viewModel.updateAvatar { it.copy(shadowEnabled = on) } }
            )
        }

        // ------------------------------------------------------ Touch behaviour
        SectionLabel("Touch behaviour")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            DropdownSetting(
                label = "Single tap",
                options = TapAction.entries,
                selected = avatar.tapAction,
                optionLabel = { it.title },
                onSelect = { v -> viewModel.updateAvatar { it.copy(tapAction = v) } }
            )
            Spacer(Modifier.height(10.dp))
            DropdownSetting(
                label = "Double tap",
                options = DoubleTapAction.entries,
                selected = avatar.doubleTapAction,
                optionLabel = { it.title },
                onSelect = { v -> viewModel.updateAvatar { it.copy(doubleTapAction = v) } }
            )
            Spacer(Modifier.height(10.dp))
            DropdownSetting(
                label = "Long press",
                options = LongPressAction.entries,
                selected = avatar.longPressAction,
                optionLabel = { it.title },
                onSelect = { v -> viewModel.updateAvatar { it.copy(longPressAction = v) } }
            )
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Snap to screen edges",
                subtitle = "Glide to the nearest side after a drag",
                checked = avatar.snapToEdges,
                onCheckedChange = { on -> viewModel.updateAvatar { it.copy(snapToEdges = on) } }
            )
            Text(
                "When double tap is assigned, a single tap fires after Android's double-tap timeout (~300 ms) so both gestures can coexist.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
