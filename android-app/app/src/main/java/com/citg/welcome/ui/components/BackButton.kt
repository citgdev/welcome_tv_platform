package com.citg.welcome.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/**
 * Back on the PIN, Bill and Hotel Info screens: the ← mark and the word "Back",
 * with no box around them.
 *
 * Focus shows on the mark alone: it turns brand red and lifts a little, so a
 * remote user can still see where they are. The whole row (60 tall) takes the
 * click or tap.
 */
@Composable
fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val markBackground by animateColorAsState(
        targetValue = if (focused) CitgColors.Red else CitgColors.Text.copy(alpha = 0.08f),
        label = "backMarkBackground",
    )
    val lift by animateDpAsState(targetValue = if (focused) (-3).dp else 0.dp, label = "backMarkLift")

    Row(
        modifier = modifier
            .height(60.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,           // no grey box on focus or press
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(y = lift)
                .size(42.dp)
                .clip(CitgShapes.Glyph)
                .background(markBackground),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "←", style = CitgType.ButtonGlyph, color = CitgColors.Text)
        }
        Text(
            text = stringResource(R.string.btn_back),
            style = CitgType.ButtonLabel,
            color = CitgColors.Text,
        )
    }
}
