package com.cybertouch.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cybertouch.data.AnimationPreset
import com.cybertouch.data.AppSettings
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.AvatarPreview
import com.cybertouch.ui.components.ConfigSlider
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.ToggleRow
import com.cybertouch.ui.detectAnimationPreset
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import java.util.Locale

@Composable
fun AnimationScreen(viewModel: MainViewModel, settings: AppSettings) {
    val avatar = settings.avatar
    val theme = settings.theme
    val accent = Color(theme.accent)
    val preset = detectAnimationPreset(avatar)
    val on = avatar.animationsEnabled

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "Motion Engine",
            subtitle = "Lightweight reactions driven by a single frame loop"
        )

        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 4.dp)) {
            Box(
                Modifier.fillMaxWidth().height(176.dp),
                contentAlignment = Alignment.Center
            ) {
                AvatarPreview(avatar, theme, displaySizeDp = 82)
            }
            Text(
                "LIVE PREVIEW · ${preset.title.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = CyberMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp)
            )
        }

        SectionLabel("Presets")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimationPreset.entries.forEach { p ->
                PresetChip(
                    title = p.title,
                    selected = p == preset,
                    accent = accent,
                    onClick = { viewModel.applyAnimationPreset(p) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            preset.description,
            style = MaterialTheme.typography.bodySmall,
            color = CyberMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        SectionLabel("Effects")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ToggleRow(
                title = "Animations",
                subtitle = "Master switch for every motion effect",
                checked = avatar.animationsEnabled,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(animationsEnabled = value) } },
                icon = Icons.Rounded.AutoAwesome
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
            ToggleRow(
                title = "Idle float",
                subtitle = "Gentle vertical bobbing",
                checked = avatar.idleAnimation,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(idleAnimation = value) } },
                icon = Icons.Rounded.Visibility
            )
            ToggleRow(
                title = "Blink",
                subtitle = "Quick squash every few seconds",
                checked = avatar.blink,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(blink = value) } },
                icon = Icons.Rounded.Grain
            )
            ToggleRow(
                title = "Breathing",
                subtitle = "Slow, steady scale pulse",
                checked = avatar.breathing,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(breathing = value) } },
                icon = Icons.Rounded.Favorite
            )
            ToggleRow(
                title = "Touch reaction",
                subtitle = "Squash on press, bounce on release",
                checked = avatar.touchReaction,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(touchReaction = value) } },
                icon = Icons.Rounded.TouchApp
            )
            ToggleRow(
                title = "Drag tilt",
                subtitle = "Lean into the direction you drag",
                checked = avatar.dragReaction,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(dragReaction = value) } },
                icon = Icons.Rounded.DragIndicator
            )
            ToggleRow(
                title = "Menu pulse",
                subtitle = "Expanding rings when the menu opens",
                checked = avatar.menuReaction,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(menuReaction = value) } },
                icon = Icons.Rounded.AutoAwesome
            )
            ToggleRow(
                title = "Charging pulse",
                subtitle = "Glow breathes while the phone is plugged in",
                checked = avatar.chargingReaction,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(chargingReaction = value) } },
                icon = Icons.Rounded.Bolt
            )
            ToggleRow(
                title = "Sleep mode",
                subtitle = "Dimmed, drowsy drift with slower breathing",
                checked = avatar.sleeping,
                enabled = on,
                onCheckedChange = { value -> viewModel.updateAvatar { it.copy(sleeping = value) } },
                icon = Icons.Rounded.Bedtime
            )
        }

        SectionLabel("Speed")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ConfigSlider(
                label = "Float speed",
                value = avatar.floatSpeed,
                valueRange = 0.2f..2.5f,
                valueText = { String.format(Locale.US, "%.1f×", it) },
                onCommit = { v -> viewModel.updateAvatar { it.copy(floatSpeed = v) } }
            )
            Text(
                "The animation loop pauses automatically when the screen turns off and resumes on wake, so it never burns battery in the background.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Animated GIF avatars play frame-by-frame using their own decoder and respond to the same touch, drag and charging reactions.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun PresetChip(title: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
            .border(1.dp, if (selected) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f), shape)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else CyberMuted
        )
    }
}
