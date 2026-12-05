package com.citg.welcome.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes

/**
 * A pop-up over the current screen: the Wi-Fi QR code and Dining. The screen
 * behind dims and the card sits in the middle.
 *
 * Opening, the dim fades in and the card grows into place; closing, both fade
 * back a little quicker. While it is open the remote stays inside it (arrows
 * never reach the screen behind); while it fades out nothing in it can take
 * focus, so the caller can put focus straight back on the button that opened
 * it. Neither pop-up has a button: each holds focus on its own card and
 * closes on the remote's Back key.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalAnimationApi::class)
@Composable
fun ModalPopup(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(OPEN_MS, easing = LinearOutSlowInEasing)),
        exit = fadeOut(tween(CLOSE_MS, easing = FastOutLinearInEasing)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .focusProperties {
                    if (visible) exit = { FocusRequester.Cancel } else enter = { FocusRequester.Cancel }
                }
                .focusGroup(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(tween(OPEN_MS, easing = LinearOutSlowInEasing), initialScale = 0.94f),
                        exit = scaleOut(tween(CLOSE_MS, easing = FastOutLinearInEasing), targetScale = 0.97f),
                    )
                    .clip(CitgShapes.Card)
                    .background(CitgColors.Charcoal.copy(alpha = 0.97f))
                    .border(1.dp, CitgColors.Border, CitgShapes.Card)
                    .padding(28.dp),
            ) {
                content()
            }
        }
    }
}

private const val OPEN_MS = 240
private const val CLOSE_MS = 170
