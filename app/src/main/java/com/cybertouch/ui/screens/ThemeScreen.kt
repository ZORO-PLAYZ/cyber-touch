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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cybertouch.data.ActionType
import com.cybertouch.data.AppSettings
import com.cybertouch.data.IconStyle
import com.cybertouch.data.Profile
import com.cybertouch.data.ThemeConfig
import com.cybertouch.data.ThemePresets
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.ColorSwatchRow
import com.cybertouch.ui.components.ConfigSlider
import com.cybertouch.ui.components.CyberDialog
import com.cybertouch.ui.components.DialogActions
import com.cybertouch.ui.components.DialogPrimaryButton
import com.cybertouch.ui.components.DialogTextButton
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.SegmentedSelector
import com.cybertouch.ui.icon
import com.cybertouch.ui.theme.CyberDim
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.toast
import kotlin.math.roundToInt

@Composable
fun ThemeScreen(viewModel: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    val theme = settings.theme
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)

    var showSaveDialog by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Profile?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "Theme Studio",
            subtitle = "Neon palettes, glass surfaces and saved profiles"
        )

        // ------------------------------------------------------ Live preview
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("MENU PREVIEW", style = MaterialTheme.typography.labelSmall, color = accent)
            Spacer(Modifier.height(10.dp))
            val previewShape = RoundedCornerShape(theme.cornerRadius.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(previewShape)
                    .background(Color(theme.background).copy(alpha = theme.glassAlpha))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f), secondary.copy(alpha = 0.25f))
                        ),
                        previewShape
                    )
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val samples = listOf(
                    ActionType.HOME, ActionType.SCREENSHOT,
                    ActionType.BRIGHTNESS, ActionType.FLASHLIGHT
                )
                samples.forEach { type ->
                    MenuTilePreview(type.icon(), type.title, theme, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Preview reflects accent, secondary, background, glass opacity, corner radius and icon style.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
        }

        // ------------------------------------------------------------ Presets
        SectionLabel("Theme presets")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemePresets.presets.forEach { preset ->
                val selected = theme.name == preset.label
                val pAccent = Color(preset.theme.accent)
                val pSecondary = Color(preset.theme.secondary)
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    Modifier
                        .width(138.dp)
                        .clip(cardShape)
                        .background(Color(preset.theme.background).copy(alpha = 0.9f))
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) pAccent else Color.White.copy(alpha = 0.10f),
                            shape = cardShape
                        )
                        .clickable {
                            viewModel.applyThemePreset(preset.theme)
                            context.toast("${preset.label} applied")
                        }
                        .padding(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(pAccent))
                        Box(Modifier.size(22.dp).clip(CircleShape).background(pSecondary))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        preset.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = CyberWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (selected) "Active" else "Tap to apply",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) pAccent else CyberMuted
                    )
                }
            }
        }

        // ------------------------------------------------------------ Colours
        SectionLabel("Colours & glass")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ColorLabel("Accent")
            ColorSwatchRow(
                colors = ThemePresets.accentSwatches,
                selected = theme.accent,
                onSelect = { c ->
                    viewModel.updateTheme {
                        it.copy(
                            accent = c,
                            name = if (it.name == "Custom") "Custom" else "Custom"
                        )
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            ColorLabel("Secondary")
            ColorSwatchRow(
                colors = ThemePresets.secondarySwatches,
                selected = theme.secondary,
                onSelect = { c -> viewModel.updateTheme { it.copy(secondary = c, name = "Custom") } }
            )
            Spacer(Modifier.height(12.dp))
            ColorLabel("Background tint")
            ColorSwatchRow(
                colors = ThemePresets.backgrounds,
                selected = theme.background,
                onSelect = { c -> viewModel.updateTheme { it.copy(background = c, name = "Custom") } }
            )
            Spacer(Modifier.height(6.dp))
            ConfigSlider(
                label = "Glass opacity",
                value = theme.glassAlpha,
                valueRange = 0.25f..0.95f,
                valueText = { "${(it * 100).roundToInt()}%" },
                onCommit = { v -> viewModel.updateTheme { it.copy(glassAlpha = v) } }
            )
            ConfigSlider(
                label = "Corner radius",
                value = theme.cornerRadius.toFloat(),
                valueRange = 8f..40f,
                valueText = { "${it.roundToInt()} dp" },
                onCommit = { v -> viewModel.updateTheme { it.copy(cornerRadius = v.roundToInt()) } }
            )
            ConfigSlider(
                label = "Glow intensity",
                value = theme.glowIntensity,
                valueRange = 0f..2f,
                valueText = { "${(it * 100).roundToInt()}%" },
                onCommit = { v -> viewModel.updateTheme { it.copy(glowIntensity = v) } }
            )
        }

        // --------------------------------------------------------- Icon style
        SectionLabel("Icon style")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SegmentedSelector(
                options = IconStyle.entries.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                selectedIndex = theme.iconStyle.ordinal,
                onSelect = { idx ->
                    viewModel.updateTheme { it.copy(iconStyle = IconStyle.entries[idx]) }
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when (theme.iconStyle) {
                    IconStyle.GLASS -> "Outlined icons inside frosted rounded chips."
                    IconStyle.SOLID -> "Dark icons on vivid gradient circles."
                    IconStyle.MINIMAL -> "Icon-only tiles with no chip behind them."
                },
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
        }

        // ----------------------------------------------------------- Profiles
        SectionLabel("Profiles · ${settings.profiles.size}")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "A profile bundles your avatar, theme, animation settings and menu arrangement so you can switch complete looks in one tap.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
            Spacer(Modifier.height(12.dp))
            GradientActionButton(
                text = "Save current look as profile",
                icon = Icons.Rounded.Save,
                onClick = {
                    profileName = ""
                    showSaveDialog = true
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (settings.profiles.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                settings.profiles.forEach { profile ->
                    val pAccent = Color(profile.theme.accent)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(pAccent.copy(alpha = 0.20f))
                                .border(1.dp, pAccent.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(13.dp).clip(CircleShape).background(pAccent))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${profile.menu.count { it.visible }} actions · ${profile.theme.name} · ${profile.avatar.sizeDp} dp",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GradientActionButton(
                            text = "Apply",
                            onClick = {
                                viewModel.applyProfile(profile.id)
                                context.toast("Applied ${profile.name}")
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { pendingDelete = profile },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete profile",
                                tint = CyberMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        val fieldShape = RoundedCornerShape(14.dp)
        CyberDialog(
            title = "Save profile",
            message = "Give this look a name. Avatar, theme, animation and menu arrangement are captured together.",
            onDismiss = { showSaveDialog = false }
        ) {
            BasicTextField(
                value = profileName,
                onValueChange = { if (it.length <= 28) profileName = it },
                singleLine = true,
                textStyle = TextStyle(color = CyberWhite, fontSize = 15.sp),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(fieldShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), fieldShape)
                            .padding(14.dp)
                    ) {
                        if (profileName.isEmpty()) {
                            Text("Profile name", color = CyberDim, fontSize = 15.sp)
                        }
                        inner()
                    }
                }
            )
            DialogActions {
                DialogTextButton("Cancel") { showSaveDialog = false }
                DialogPrimaryButton("Save") {
                    viewModel.saveProfile(profileName)
                    showSaveDialog = false
                    context.toast("Profile saved")
                }
            }
        }
    }

    val deleteTarget = pendingDelete
    if (deleteTarget != null) {
        CyberDialog(
            title = "Delete profile?",
            message = "\"${deleteTarget.name}\" will be removed. Your current look stays unchanged.",
            onDismiss = { pendingDelete = null }
        ) {
            DialogActions {
                DialogTextButton("Keep") { pendingDelete = null }
                DialogPrimaryButton("Delete") {
                    viewModel.deleteProfile(deleteTarget.id)
                    pendingDelete = null
                }
            }
        }
    }
}

@Composable
private fun ColorLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = CyberMuted,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun MenuTilePreview(
    icon: ImageVector,
    label: String,
    theme: ThemeConfig,
    modifier: Modifier = Modifier
) {
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        when (theme.iconStyle) {
            IconStyle.GLASS -> Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(15.dp)),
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
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold),
            color = CyberMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
