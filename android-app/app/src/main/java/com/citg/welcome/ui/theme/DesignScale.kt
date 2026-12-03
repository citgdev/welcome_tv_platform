package com.citg.welcome.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

/** The approved screens (docs/design/screens.html) are drawn on a 1280x720 page. */
const val DESIGN_WIDTH = 1280f
const val DESIGN_HEIGHT = 720f

/**
 * How far the screen reaches past the centred 1280x720 design on each side, in
 * design pixels: zero on a 16:9 TV, sideways on a wider one (21:9), up and
 * down on a squarer one (4:3, 16:10).
 */
@Immutable
data class ScreenBleed(val horizontal: Dp = 0.dp, val vertical: Dp = 0.dp)

val LocalScreenBleed = staticCompositionLocalOf { ScreenBleed() }

/**
 * Makes 1.dp (and 1.sp) equal one pixel of the 1280x720 design, whatever the
 * TV's resolution or density, and centres that 1280x720 page on the screen.
 *
 * Without this, Android's own density decides how big a dp is: a 1080p box at
 * 320 dpi is only 960 dp wide, so the design's 1280 px layout came out a third
 * too big and the buttons truncated. With it, every size in the UI code can be
 * copied straight from screens.html, and the same layout fills a 720p and a
 * 1080p TV identically (plan section 5).
 *
 * On a screen that is not 16:9 the page is centred, so the layout keeps the
 * approved proportions instead of bunching to one side. The hotel photo
 * ([bleedToScreen]), the logo corner and the clock ([LocalScreenBleed]) still
 * reach the screen's real edges, so there are no bars.
 *
 * fontScale is pinned to 1: a TV's accessibility text size must not push the
 * fixed layout off screen.
 */
@Composable
fun DesignScale(content: @Composable () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal),
    ) {
        val scale = minOf(
            constraints.maxWidth / DESIGN_WIDTH,
            constraints.maxHeight / DESIGN_HEIGHT,
        )
        val bleed = ScreenBleed(
            horizontal = ((constraints.maxWidth / scale - DESIGN_WIDTH) / 2f).coerceAtLeast(0f).dp,
            vertical = ((constraints.maxHeight / scale - DESIGN_HEIGHT) / 2f).coerceAtLeast(0f).dp,
        )
        CompositionLocalProvider(
            LocalDensity provides Density(density = scale, fontScale = 1f),
            LocalScreenBleed provides bleed,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(DESIGN_WIDTH.dp, DESIGN_HEIGHT.dp),
            ) { content() }
        }
    }
}

/**
 * Grows a background layer past the centred 1280x720 page to the screen's
 * edges: left, right and top, and bottom unless [bottom] is false. Put it after
 * the layer's size modifiers; the layer still takes up only its design size.
 */
fun Modifier.bleedToScreen(bleed: ScreenBleed, bottom: Boolean = true): Modifier =
    layout { measurable, constraints ->
        val side = bleed.horizontal.roundToPx()
        val top = bleed.vertical.roundToPx()
        val below = if (bottom) top else 0
        val placeable = measurable.measure(constraints.offset(2 * side, top + below))
        layout(placeable.width - 2 * side, placeable.height - top - below) {
            placeable.place(-side, -top)
        }
    }

/** Moves a top-left element (the logo corner) out to the screen's own corner. */
fun Modifier.toScreenTopStart(bleed: ScreenBleed): Modifier =
    offset(x = -bleed.horizontal, y = -bleed.vertical)

/** Moves a top-right element (the clock) out to the screen's own corner. */
fun Modifier.toScreenTopEnd(bleed: ScreenBleed): Modifier =
    offset(x = bleed.horizontal, y = -bleed.vertical)
