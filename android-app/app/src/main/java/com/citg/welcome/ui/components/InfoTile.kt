package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType
import com.google.zxing.common.BitMatrix

/**
 * One Hotel Info tile (screens.html `.tile`): a small red label, a value and an
 * optional detail line set a little apart below it, in grey (tile-options
 * design 15 "Divider", picked 2026-12-11, without its line: the user didn't
 * like the line).
 *
 * At least 150 tall; it grows when the detail takes two lines. The row gives
 * its tiles the same height (InfoScreen), so they stay level.
 *
 * Only to read (asked 2026-12-10): it takes no focus and nothing opens, so the
 * remote never stops on it. Back is the only thing to press on Hotel Info.
 *
 * With [qr] (the Dining tile: the branch's ordering site, moved here from
 * Welcome on 2026-12-16) the code sits on the tile's right with [qrLabel]
 * ("Order Food") under it, inside the tile's usual height.
 */
@Composable
fun InfoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    qr: BitMatrix? = null,
    qrLabel: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 150.dp)
            .clip(CitgShapes.SmallCard)
            .background(CitgColors.Tile)
            .border(width = 1.dp, color = TileOutline, shape = CitgShapes.SmallCard)
            .padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).align(Alignment.Top)) {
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
                    color = DetailColour,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
        if (qr != null) {
            Column(
                modifier = Modifier.padding(start = 16.dp).width(TileQrSize),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                QrCode(qr, size = TileQrSize)
                if (!qrLabel.isNullOrBlank()) {
                    // The tile's own red label style; a long translation shrinks to fit.
                    FitText(
                        text = AnnotatedString(qrLabel.uppercase()),
                        style = QrLabelStyle,
                        color = CitgColors.SoftRed,
                        minScale = 0.6f,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

// Fits the tile's usual height with the label under it.
private val TileQrSize = 96.dp
// The tile's label style; FitText needs a line height to scale.
private val QrLabelStyle = CitgType.TileKey.copy(lineHeight = 16.sp)

private val TileOutline = Color(0x14FFFFFF)    // white 8%
private val DetailColour = Color(0xFFA9A9AE)
