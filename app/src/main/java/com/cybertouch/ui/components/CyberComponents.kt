package com.cybertouch.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cybertouch.ui.theme.CyberDim
import com.cybertouch.ui.theme.LocalCyberPalette
import com.cybertouch.ui.theme.LocalThemeConfig
import com.cybertouch.ui.theme.blend

/** Full-screen themed canvas with neon/aurora glows and a faint technical grid. */
@Composable
fun CyberBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    val glow = if (palette.isLight) 0.5f else 1f
    Box(modifier.fillMaxSize().background(Color(theme.background))) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.07f * glow),
                        Color.Transparent,
                        secondary.copy(alpha = 0.07f * glow)
                    )
                )
            )
            val c1 = Offset(size.width * 0.12f, size.height * 0.06f)
            val r1 = size.width * 0.95f
            drawCircle(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.22f * glow), Color.Transparent),
                    center = c1, radius = r1
                ),
                radius = r1, center = c1
            )
            val c2 = Offset(size.width * 0.94f, size.height * 0.44f)
            val r2 = size.width * 0.85f
            drawCircle(
                Brush.radialGradient(
                    listOf(secondary.copy(alpha = 0.13f * glow), Color.Transparent),
                    center = c2, radius = r2
                ),
                radius = r2, center = c2
            )
            val c3 = Offset(size.width * 0.45f, size.height * 0.98f)
            val r3 = size.width * 0.95f
            drawCircle(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.09f * glow), Color.Transparent),
                    center = c3, radius = r3
                ),
                radius = r3, center = c3
            )
            val step = 46.dp.toPx()
            var x = step / 2f
            while (x < size.width) {
                drawLine(palette.gridLine, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = step / 2f
            while (y < size.height) {
                drawLine(palette.gridLine, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = LocalThemeConfig.current.cornerRadius,
    highlight: Color? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = highlight ?: Color(theme.accent)
    val shape = RoundedCornerShape(cornerRadius.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.glassFill)
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.glassHighlight,
                        Color.Transparent,
                        accent.copy(alpha = 0.05f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.42f),
                        palette.glassBorder,
                        Color.Transparent
                    )
                ),
                shape = shape
            )
            .padding(padding),
        content = content
    )
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    secondaryStyle: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    val shape = RoundedCornerShape(18.dp)
    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(listOf(palette.chipFill, palette.chipFill))
        secondaryStyle -> Brush.horizontalGradient(listOf(palette.chipFill, palette.chipFill))
        else -> Brush.horizontalGradient(listOf(accent, secondary))
    }
    val fg = when {
        !enabled -> palette.onSurfaceDim
        secondaryStyle -> palette.onSurface
        else -> palette.onAccent
    }
    Row(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(
                1.dp,
                if (secondaryStyle) palette.chipBorder else Color.Transparent,
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalCyberPalette.current
    val accent = Color(LocalThemeConfig.current.accent)
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.chipFill)
                    .border(1.dp, palette.chipBorder, CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.onSurface)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        Spacer(Modifier.width(0.dp))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val accent = Color(LocalThemeConfig.current.accent)
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        modifier = modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp)
    )
}

@Composable
fun StatusPill(text: String, active: Boolean, modifier: Modifier = Modifier) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val pillShape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(pillShape)
            .background(if (active) accent.copy(alpha = 0.16f) else palette.chipFill)
            .border(1.dp, if (active) accent.copy(alpha = 0.46f) else palette.chipBorder, pillShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) accent else palette.onSurfaceDim)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
            color = if (active) accent else palette.onSurfaceMuted,
            maxLines = 1
        )
    }
}

@Composable
fun ConfigSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: (Float) -> String,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0
) {
    val accent = Color(LocalThemeConfig.current.accent)
    val palette = LocalCyberPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
            Text(valueText(local), style = MaterialTheme.typography.labelLarge, color = accent)
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = { onCommit(local) },
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = palette.trackInactive,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (checked) palette.activeFill else Color.Transparent)
            .border(
                1.dp,
                if (checked) palette.activeBorder else Color.Transparent,
                shape
            )
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 7.dp, horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (checked) 0.22f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (enabled) accent else palette.onSurfaceDim,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) palette.onSurface else palette.onSurfaceDim
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (checked) "ON" else "OFF",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = if (checked) accent else palette.onSurfaceDim
        )
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = accent,
                uncheckedThumbColor = palette.onSurfaceMuted,
                uncheckedTrackColor = palette.trackInactive,
                uncheckedBorderColor = palette.chipBorder,
                checkedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun SegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCyberPalette.current
    val accent = Color(LocalThemeConfig.current.accent)
    val outer = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outer)
            .background(palette.chipFill)
            .border(1.dp, palette.chipBorder, outer)
            .padding(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.activeFill else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) palette.activeBorder else Color.Transparent,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) accent else palette.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ColorSwatchRow(
    colors: List<Long>,
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCyberPalette.current
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        colors.forEach { argb ->
            val isSelected = argb == selected
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) palette.onSurface else palette.chipBorder,
                        shape = CircleShape
                    )
                    .clickable { onSelect(argb) }
            )
        }
    }
}

@Composable
fun <T> DropdownSetting(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val palette = LocalCyberPalette.current
    val accent = Color(LocalThemeConfig.current.accent)
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
        Spacer(Modifier.height(6.dp))
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.chipFill)
                    .border(1.dp, palette.chipBorder, RoundedCornerShape(14.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    optionLabel(selected),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ExpandMore, null, tint = accent)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(palette.glassFillStrong)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option), color = palette.onSurface) },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CyberDialog(
    title: String,
    onDismiss: () -> Unit,
    message: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val shape = RoundedCornerShape(theme.cornerRadius.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.glassFillStrong)
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.55f), palette.glassBorder)
                    ),
                    shape
                )
                .padding(20.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun DialogActions(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun DialogTextButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalCyberPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = palette.onSurfaceMuted,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

@Composable
fun DialogPrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = LocalThemeConfig.current
    val palette = LocalCyberPalette.current
    val accent = Color(theme.accent)
    val secondary = Color(theme.secondary)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(accent, secondary)))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = palette.onAccent,
            fontWeight = FontWeight.Bold
        )
    }
}

/** A named badge + value pair used across dashboard and permission cards. */
@Composable
fun MetaRow(label: String, value: String, valueColor: Color? = null, modifier: Modifier = Modifier) {
    val palette = LocalCyberPalette.current
    Row(
        modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor ?: palette.onSurface,
            maxLines = 1
        )
    }
}
