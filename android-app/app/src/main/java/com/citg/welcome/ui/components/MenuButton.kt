package com.citg.welcome.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/**
 * The button used along the bottom of Welcome and Vacant.
 *
 * Focused: solid brand red, white text, lifted 6 dp (plan section 5). Unfocused
 * buttons stay near-invisible so the focused one is obvious from across a room.
 *
 * [glyph] is a text mark (₱, ▶, N, i, 文) rather than an icon asset, matching
 * the approved screens and keeping the APK free of icon artwork.
 */
@Composable
fun MenuButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sub: String? = null,
    glyph: String? = null,
    glyphColor: androidx.compose.ui.graphics.Color = CitgColors.Text,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }

    val background by animateColorAsState(
        targetValue = if (focused) CitgColors.Red else CitgColors.Card,
        label = "menuButtonBackground",
    )
    val lift by animateDpAsState(
        targetValue = if (focused) (-6).dp else 0.dp,
        label = "menuButtonLift",
    )

    Row(
        modifier = modifier
            .offset(y = lift)
            .heightIn(min = 84.dp)
            .clip(CitgShapes.Button)
            .background(background)
            .border(
                width = 1.dp,
                color = if (focused) CitgColors.Red else CitgColors.Border,
                shape = CitgShapes.Button,
            )
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (glyph != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (focused) CitgColors.Text.copy(alpha = 0.18f)
                        else CitgColors.Text.copy(alpha = 0.06f)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = glyph,
                    style = CitgType.ButtonLabel,
                    color = if (focused) CitgColors.Text else glyphColor,
                )
            }
        }

        Column {
            Text(
                text = label,
                style = CitgType.ButtonLabel,
                color = CitgColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub != null) {
                Text(
                    text = sub,
                    style = CitgType.ButtonSub,
                    color = if (focused) CitgColors.Text.copy(alpha = 0.82f) else CitgColors.TextHint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
