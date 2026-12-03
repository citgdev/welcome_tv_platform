package com.citg.welcome.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** The approved screens (docs/design/screens.html) are drawn on a 1280x720 page. */
const val DESIGN_WIDTH = 1280f
const val DESIGN_HEIGHT = 720f

/**
 * Makes 1.dp (and 1.sp) equal one pixel of the 1280x720 design, whatever the
 * TV's resolution or density.
 *
 * Without this, Android's own density decides how big a dp is: a 1080p box at
 * 320 dpi is only 960 dp wide, so the design's 1280 px layout came out a third
 * too big and the buttons truncated. With it, every size in the UI code can be
 * copied straight from screens.html, and the same layout fills a 720p and a
 * 1080p TV identically (plan section 5).
 *
 * fontScale is pinned to 1: a TV's accessibility text size must not push the
 * fixed layout off screen.
 */
@Composable
fun DesignScale(content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val scale = minOf(
            constraints.maxWidth / DESIGN_WIDTH,
            constraints.maxHeight / DESIGN_HEIGHT,
        )
        CompositionLocalProvider(
            LocalDensity provides Density(density = scale, fontScale = 1f),
            content = content,
        )
    }
}
