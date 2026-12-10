package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/**
 * One Hotel Info tile (screens.html `.tile`): a small red label, a value and an
 * optional detail line.
 *
 * Only to read (asked 2026-12-10): it takes no focus and nothing opens, so the
 * remote never stops on it. Back is the only thing to press on Hotel Info.
 */
@Composable
fun InfoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(CitgShapes.SmallCard)
            .background(CitgColors.Tile)
            .border(width = 1.dp, color = CitgColors.Border, shape = CitgShapes.SmallCard)
            .padding(22.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = CitgType.TileKey,
            color = CitgColors.SoftRed,
        )
        Text(
            text = value,
            style = CitgType.TileValue,
            color = CitgColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp),
        )
        if (detail != null) {
            Text(
                text = detail,
                style = CitgType.TileDetail,
                color = CitgColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
