package com.cybertouch.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.cybertouch.data.AvatarConfig
import com.cybertouch.data.ThemeConfig
import com.cybertouch.overlay.AvatarView

/**
 * Live preview of the floating avatar using the real [AvatarView] renderer and animation
 * engine. [displaySizeDp] overrides the drawn size for hero previews without touching
 * the saved configuration.
 */
@Composable
fun AvatarPreview(
    config: AvatarConfig,
    theme: ThemeConfig,
    modifier: Modifier = Modifier,
    displaySizeDp: Int? = null
) {
    val previewConfig = remember(config, displaySizeDp) {
        if (displaySizeDp != null) config.copy(sizeDp = displaySizeDp) else config
    }
    val totalDp = previewConfig.sizeDp + 48
    // Fixed square box; outer modifier only controls alignment/offset.
    AndroidView(
        factory = { ctx ->
            AvatarView(ctx).apply {
                setPreviewMode(true)
                setHaptics(false)
                applyConfig(previewConfig, theme, false)
            }
        },
        update = { view -> view.applyConfig(previewConfig, theme, false) },
        modifier = modifier.layout { measurable, constraints ->
            val sizePx = totalDp.dp.roundToPx()
            val placeable = measurable.measure(constraints.copy(minWidth = sizePx, maxWidth = sizePx, minHeight = sizePx, maxHeight = sizePx))
            layout(sizePx, sizePx) { placeable.place(0, 0) }
        }
    )
}
