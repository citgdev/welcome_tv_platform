package com.citg.welcome.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.InfoTile
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgType

/**
 * Dining on Welcome, opposite the welcome message (head dev, 2026-12-09; it
 * replaced the Dining button and its pop-up): a QR code to the branch's
 * ordering site ([orderUrl]) with, under it, the hotel's Dining label, "Scan
 * to order" and the Dining tile's value (its hours). The guest orders and pays on their own
 * phone. Nothing here takes focus: it is read, not pressed.
 *
 * Draws nothing when [orderUrl] is null or can't be encoded.
 */
@Composable
fun DiningQr(
    orderUrl: String?,
    tile: InfoTile?,
    modifier: Modifier = Modifier,
) {
    val qr = remember(orderUrl) { orderUrl?.let { runCatching { qrMatrix(it) }.getOrNull() } } ?: return

    // The QR code with its label under it, all centred on the code.
    Column(
        modifier = modifier.width(LabelWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        QrCode(qr, size = QrSize)
        Text(
            text = (tile?.key?.takeIf { it.isNotBlank() } ?: stringResource(R.string.btn_dining)).uppercase(),
            style = CitgType.PanelEyebrow,
            color = CitgColors.SoftRed,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(R.string.dining_scan),
            style = ScanStyle,
            color = CitgColors.Text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        tile?.value?.takeIf { it.isNotBlank() }?.let { hours ->
            Text(
                text = hours,
                style = CitgType.ButtonSub,
                color = CitgColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

// Big enough to scan from the bed, small enough to sit beside the message.
private val QrSize = 150.dp
// As wide as the code, so the code lines up with the clock and the buttons on
// the right; a longer translation ("Scannen und bestellen") takes two lines.
private val LabelWidth = QrSize
private val ScanStyle = CitgType.PanelTitle.copy(fontSize = 22.sp, lineHeight = 28.sp)
