package com.citg.welcome.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/**
 * The button used along the bottom of Welcome and Vacant (screens.html
 * `.btn`). Back is the plainer [BackButton].
 *
 * Focused: solid brand red, white text, raised 6 px (plan section 5). No
 * glow: a plain red fill reads clearly on every box. Unfocused buttons stay
 * quiet so the focused one reads from across the room.
 *
 * [glyph] is a text mark (▶, N, i, 文, ←), as in the approved screens. Dining
 * has no text mark, so it passes an [icon] (a vector drawable) instead, tinted
 * the same way.
 */
@Composable
fun MenuButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sub: String? = null,
    glyph: String? = null,
    icon: Painter? = null,
    glyphColor: Color = CitgColors.Text,
    height: Dp = 84.dp,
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
            .height(height)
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
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (glyph != null || icon != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CitgShapes.Glyph)
                    .background(CitgColors.Text.copy(alpha = if (focused) 0.18f else 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                val tint = if (focused) CitgColors.Text else glyphColor
                if (icon != null) {
                    Image(
                        painter = icon,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(tint),
                        modifier = Modifier.size(22.dp),
                    )
                } else if (glyph != null) {
                    Text(
                        text = glyph,
                        style = CitgType.ButtonGlyph,
                        color = tint,
                    )
                }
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
                    color = if (focused) CitgColors.OnRedSoft else CitgColors.TextHint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
