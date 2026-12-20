package com.cybertouch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cybertouch.data.AppSettings
import com.cybertouch.data.MenuLayout
import com.cybertouch.ui.MainViewModel
import com.cybertouch.ui.components.AppPickerDialog
import com.cybertouch.ui.components.ConfigSlider
import com.cybertouch.ui.components.CyberDialog
import com.cybertouch.ui.components.GlassCard
import com.cybertouch.ui.components.GradientActionButton
import com.cybertouch.ui.components.ScreenHeader
import com.cybertouch.ui.components.SectionLabel
import com.cybertouch.ui.components.SegmentedSelector
import com.cybertouch.ui.displayLabel
import com.cybertouch.ui.icon
import com.cybertouch.ui.mechanismNote
import com.cybertouch.ui.theme.CyberDim
import com.cybertouch.ui.theme.CyberDanger
import com.cybertouch.ui.theme.CyberMuted
import com.cybertouch.ui.theme.CyberWhite
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.toast

@Composable
fun MenuEditorScreen(viewModel: MainViewModel, settings: AppSettings) {
    val theme = settings.theme
    val menu = settings.menu
    val accent = Color(theme.accent)

    val context = LocalContext.current
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadInstalledApps() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        ScreenHeader(
            title = "Menu Studio",
            subtitle = "Arrange the controls shown in the assistive menu"
        )

        // ------------------------------------------------------------- Layout
        SectionLabel("Panel layout")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SegmentedSelector(
                options = listOf("Grid", "List"),
                selectedIndex = theme.menuLayout.ordinal,
                onSelect = { idx -> viewModel.updateTheme { it.copy(menuLayout = MenuLayout.entries[idx]) } }
            )
            if (theme.menuLayout == MenuLayout.GRID) {
                Spacer(Modifier.height(6.dp))
                ConfigSlider(
                    label = "Columns",
                    value = theme.menuColumns.toFloat(),
                    valueRange = 3f..5f,
                    valueText = { "${it.toInt()} columns" },
                    onCommit = { v -> viewModel.updateTheme { it.copy(menuColumns = v.toInt().coerceIn(3, 5)) } },
                    steps = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (theme.menuLayout == MenuLayout.GRID)
                    "Glass tiles with icon and label. Choose 3 to 5 columns depending on your screen width."
                else
                    "Full-width rows with icon, name and how each action is powered.",
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuted
            )
        }

        // -------------------------------------------------------------- Items
        SectionLabel("Actions · ${menu.size}")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            menu.forEachIndexed { index, item ->
                val rowShape = RoundedCornerShape(16.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(Color.White.copy(alpha = if (item.visible) 0.05f else 0.025f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), rowShape)
                        .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = if (item.visible) 0.16f else 0.05f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            item.type.icon(),
                            contentDescription = null,
                            tint = if (item.visible) accent else CyberDim,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.displayLabel(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (item.visible) CyberWhite else CyberDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (!item.visible) "Hidden · ${item.type.mechanismNote()}"
                            else item.type.mechanismNote(),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SmallIconButton(
                        icon = Icons.Rounded.ArrowUpward,
                        description = "Move up",
                        enabled = index > 0,
                        tint = CyberMuted,
                        onClick = { viewModel.moveItem(index, -1) }
                    )
                    SmallIconButton(
                        icon = Icons.Rounded.ArrowDownward,
                        description = "Move down",
                        enabled = index < menu.lastIndex,
                        tint = CyberMuted,
                        onClick = { viewModel.moveItem(index, 1) }
                    )
                    SmallIconButton(
                        icon = if (item.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        description = if (item.visible) "Hide" else "Show",
                        tint = if (item.visible) accent else CyberDim,
                        onClick = { viewModel.toggleItemVisible(index) }
                    )
                    SmallIconButton(
                        icon = Icons.Rounded.Delete,
                        description = "Remove",
                        tint = CyberDanger.copy(alpha = 0.85f),
                        onClick = { viewModel.removeItem(index) }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Use the eye icon to keep an action configured but hidden. Removing a built-in action is reversible: add it again from Add action.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GradientActionButton(
                text = "Add action",
                icon = Icons.Rounded.Add,
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f)
            )
            GradientActionButton(
                text = "Add app",
                icon = Icons.Rounded.Android,
                secondaryStyle = true,
                onClick = {
                    viewModel.loadInstalledApps()
                    showAppPicker = true
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        GradientActionButton(
            text = "Reset to default menu",
            icon = Icons.Rounded.Refresh,
            secondaryStyle = true,
            onClick = {
                viewModel.resetMenu()
                context.toast("Menu reset to defaults")
            },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showAddDialog) {
        val available = remember(menu) { viewModel.availableActions(menu) }
        CyberDialog(
            title = "Add action",
            message = "Pick a system control or shortcut to add to your menu.",
            onDismiss = { showAddDialog = false }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                available.forEach { type ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.addAction(type)
                                showAddDialog = false
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(type.icon(), null, tint = accent, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(type.title, style = MaterialTheme.typography.titleSmall, color = CyberWhite)
                            Text(
                                "${type.category} · ${type.mechanismNote()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.Add, null, tint = accent)
                    }
                }
                if (available.isEmpty()) {
                    Text(
                        "Every built-in action is already in your menu. Use Add app to create an app shortcut instead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberMuted
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            apps = installedApps,
            loading = appsLoading,
            title = "Add app shortcut",
            onPick = { app ->
                viewModel.addCustomApp(app.packageName, app.label)
                showAppPicker = false
                context.toast("Added ${app.label} to the menu")
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

@Composable
private fun SmallIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = CyberMuted
) {
    Box(
        Modifier
            .size(31.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (enabled) tint else tint.copy(alpha = 0.28f),
            modifier = Modifier.size(17.dp)
        )
    }
}
