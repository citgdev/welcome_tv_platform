package com.citg.welcome.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/**
 * One Hotel Info tile: a small red label, a big value, and an optional detail
 * line. Turns solid red when focused, like the menu buttons.
 *
 * Tiles are focusable even though nothing opens: the remote needs somewhere to
 * move, and a focus ring tells the guest the screen is responding.
 */
@Composable
fun InfoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }

    val background by animateColorAsState(
        targetValue = if (focused) CitgColors.Red else CitgColors.Card,
        label = "infoTileBackground",
    )
    val lift by animateDpAsState(
        targetValue = if (focused) (-4).dp else 0.dp,
        label = "infoTileLift",
    )

    Column(
        modifier = modifier
            .offset(y = lift)
            .fillMaxWidth()
            .height(220.dp)
            .clip(CitgShapes.SmallCard)
            .background(background)
            .border(
                width = 1.dp,
                color = if (focused) CitgColors.Red else CitgColors.Border,
                shape = CitgShapes.SmallCard,
            )
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable { /* nothing to open: tiles are read, not entered */ }
            .padding(horizontal = 28.dp, vertical = 26.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = CitgType.Label,
            color = if (focused) CitgColors.Text.copy(alpha = 0.85f) else CitgColors.SoftRed,
        )
        Text(
            text = value,
            style = CitgType.TileValue,
            color = CitgColors.Text,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (detail != null) {
            Text(
                text = detail,
                style = CitgType.Hint,
                color = if (focused) CitgColors.Text.copy(alpha = 0.85f) else CitgColors.TextSecondary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
