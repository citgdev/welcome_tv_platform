package com.citg.welcome.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgFonts
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The row of [MenuButton]s along the bottom of Welcome and Vacant. One red pill
 * sits behind the row and slides to whichever button has the focus (asked
 * 2026-12-10), so moving left and right reads as one smooth motion rather than
 * one button going dark and the next lighting up.
 *
 * The pill appears where the focus lands when it enters the row (no slide in
 * from the side) and fades out when the focus leaves it (the Wi-Fi line, the
 * language list).
 *
 * Left and Right go round (asked 2026-12-10, like a TV's own menus): Right on
 * the last button goes to the first, Left on the first to the last.
 */
@Composable
fun MenuRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    val slide = remember { FocusSlide() }
    Box(
        modifier = modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val forward = when (event.key) {
                Key.DirectionRight -> true
                Key.DirectionLeft -> false
                else -> return@onPreviewKeyEvent false
            }
            // The buttons left to right, as they are on screen.
            val order = slide.requesters.keys.sortedBy { slide.bounds[it]?.left ?: 0f }
            val at = order.indexOf(slide.focused)
            val wrapTo = when {
                order.size < 2 || at < 0 -> null
                forward && at == order.lastIndex -> order.first()
                !forward && at == 0 -> order.last()
                else -> null
            } ?: return@onPreviewKeyEvent false
            runCatching { slide.requesters[wrapTo]?.requestFocus() }.isSuccess
        },
    ) {
        SlidingPill(slide)
        CompositionLocalProvider(LocalFocusSlide provides slide) {
            Row(
                horizontalArrangement = horizontalArrangement,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * A button of [MenuRow]: design 5 "Red, refined" of
 * docs/superpowers/button-options (picked 2026-12-10, after trying 3 Hairline
 * and 13 Outline card). Back is the plainer [BackButton].
 *
 * A thin outlined pill with a line icon and the name; Language shows the
 * current language on the right ([value]). Focused: brand red with white text.
 * Inside a [MenuRow] the red is the row's sliding pill; on its own the button
 * fills itself.
 */
@Composable
fun MenuButton(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    height: Dp = 75.dp,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val slide = LocalFocusSlide.current
    val key = remember { Any() }
    // The row's own handle on this button, for going round at the ends.
    val rowRequester = remember { FocusRequester() }
    DisposableEffect(slide, key) {
        slide?.requesters?.set(key, rowRequester)
        onDispose {
            slide?.requesters?.remove(key)
            slide?.bounds?.remove(key)
            if (slide?.focused == key) slide.focused = null
        }
    }

    // With the sliding pill behind, the button itself stays clear.
    val ownRed = if (slide == null) CitgColors.Red else Color.Transparent
    val outline by animateColorAsState(
        targetValue = if (focused) ownRed else IdleOutline,
        label = "menuButtonOutline",
    )
    val fill by animateColorAsState(
        targetValue = if (focused) ownRed else Color.Transparent,
        label = "menuButtonFill",
    )
    val content by animateColorAsState(
        targetValue = if (focused) CitgColors.Text else IdleContent,
        animationSpec = tween(SlideMillis),
        label = "menuButtonContent",
    )
    val valueColor by animateColorAsState(
        targetValue = if (focused) FocusedValue else CitgColors.TextHint,
        animationSpec = tween(SlideMillis),
        label = "menuButtonValue",
    )

    Row(
        modifier = modifier
            .height(height)
            .then(
                if (slide == null) Modifier
                else Modifier.onGloballyPositioned { coordinates ->
                    // Where this button sits in the row, for the pill.
                    coordinates.parentLayoutCoordinates?.let { row ->
                        slide.bounds[key] = row.localBoundingBoxOf(coordinates, clipBounds = false)
                    }
                }
            )
            .clip(Pill)
            .background(fill)
            .border(width = 1.5.dp, color = outline, shape = Pill)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(if (slide != null) Modifier.focusRequester(rowRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (slide != null) {
                    if (it.isFocused) slide.focused = key
                    else if (slide.focused == key) slide.focused = null
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 27.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = icon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(content),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = LabelStyle,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Takes the free space, so the language sits at the right end; a
            // long name ends in "…" before it reaches it.
            modifier = Modifier.padding(start = 11.dp).weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                style = ValueStyle,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/** Which button of a [MenuRow] has the focus, and where each button sits. */
private class FocusSlide {
    val bounds = mutableStateMapOf<Any, Rect>()
    val requesters = mutableMapOf<Any, FocusRequester>()
    var focused by mutableStateOf<Any?>(null)
}

private val LocalFocusSlide = staticCompositionLocalOf<FocusSlide?> { null }

@Composable
private fun BoxScope.SlidingPill(slide: FocusSlide) {
    val x = remember { Animatable(0f) }
    val width = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    var top by remember { mutableStateOf(0f) }
    var height by remember { mutableStateOf(0f) }

    LaunchedEffect(slide) {
        snapshotFlow { slide.focused?.let { slide.bounds[it] } }.collectLatest { target ->
            if (target == null) {
                // Focus left the row. Wait a moment in case it is only moving
                // to the next button, then fade out where it is.
                delay(60)
                alpha.animateTo(0f, tween(FadeMillis))
                return@collectLatest
            }
            top = target.top
            height = target.height
            if (alpha.value == 0f) {
                // Coming into the row: appear on the button, no slide.
                x.snapTo(target.left)
                width.snapTo(target.width)
                alpha.animateTo(1f, tween(FadeMillis))
            } else {
                coroutineScope {
                    launch { x.animateTo(target.left, tween(SlideMillis, easing = FastOutSlowInEasing)) }
                    launch { width.animateTo(target.width, tween(SlideMillis, easing = FastOutSlowInEasing)) }
                    launch { alpha.animateTo(1f, tween(FadeMillis)) }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .layout { measurable, _ ->
                val w = width.value.roundToInt().coerceAtLeast(0)
                val h = height.roundToInt().coerceAtLeast(0)
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(0, 0) { placeable.place(x.value.roundToInt(), top.roundToInt()) }
            }
            .graphicsLayer { this.alpha = alpha.value }
            .clip(Pill)
            .background(CitgColors.Red),
    )
}

private const val SlideMillis = 280
private const val FadeMillis = 150

// The mockup's sizes (1920 px wide) at the app's 1280 design width.
// Rounded corners, not a full capsule (asked 2026-12-11); 16 like the
// app's other buttons. The sliding red highlight uses the same shape.
private val Pill = RoundedCornerShape(16.dp)
private val IdleOutline = Color(0x1FFFFFFF)   // white 12%
private val IdleContent = Color(0xD9FFFFFF)   // white 85%
private val FocusedValue = Color(0xBFFFFFFF)  // white 75%, the language on red

private val LabelStyle = TextStyle(
    fontFamily = CitgFonts.Inter,
    fontWeight = FontWeight.Medium,
    fontSize = 20.sp,
    letterSpacing = (-0.1).sp,
)

private val ValueStyle = TextStyle(
    fontFamily = CitgFonts.Inter,
    fontWeight = FontWeight.Normal,
    fontSize = 17.sp,
)
