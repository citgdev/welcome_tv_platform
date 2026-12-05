package com.citg.welcome.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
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
 * What Welcome's Dining button opens, laid out like the Wi-Fi pop-up:
 *  - left: a QR code to the branch's ordering site ([orderUrl], one per
 *    branch), "Scan to order" and the address under it, for a phone that
 *    can't scan. The guest browses, orders and pays on their own phone;
 *  - right: the hotel's Dining tile (marked `"role": "dining"`) — its label,
 *    its value as the title, each line of its details.
 *
 * Either side may be missing. There is no Back button: nothing in it is
 * pressed, and the remote's Back key closes it (the caller's BackHandler).
 * The card itself holds focus while it is open, without showing it, so the
 * remote always has somewhere to be.
 */
@Composable
fun DiningDialog(
    visible: Boolean,
    tile: InfoTile?,
    orderUrl: String?,
    modifier: Modifier = Modifier,
) {
    ModalPopup(visible = visible, modifier = modifier) {
        val qr = remember(orderUrl) { orderUrl?.let { runCatching { qrMatrix(it) }.getOrNull() } }
        val lines = remember(tile?.detail) {
            tile?.detail.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        }
        val holder = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { holder.requestFocus() } }

        Row(
            modifier = Modifier
                .focusRequester(holder)
                .focusable(),
            horizontalArrangement = Arrangement.spacedBy(36.dp),
        ) {
            if (qr != null && orderUrl != null) {
                Column(
                    modifier = Modifier.width(QrSize),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    QrCode(qr, size = QrSize)
                    Text(
                        text = stringResource(R.string.dining_scan),
                        style = CitgType.PanelTitle,
                        color = CitgColors.Text,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 18.dp),
                    )
                    // A long address shrinks to fit rather than being cut off.
                    FitText(
                        text = AnnotatedString(displayAddress(orderUrl)),
                        style = AddressStyle,
                        color = CitgColors.TextHint,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            // Centred on the QR code, not on the code plus its caption.
            Column(
                modifier = Modifier
                    .widthIn(min = 260.dp, max = 380.dp)
                    .heightIn(min = if (qr != null) QrSize else 0.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = (tile?.key?.takeIf { it.isNotBlank() } ?: stringResource(R.string.btn_dining)).uppercase(),
                    style = CitgType.PanelEyebrow,
                    color = CitgColors.SoftRed,
                )
                val title = tile?.value?.takeIf { it.isNotBlank() }
                if (title != null) {
                    Text(
                        text = title,
                        style = CitgType.PanelTitle,
                        color = CitgColors.Text,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (lines.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        lines.forEach { line ->
                            Text(text = line, style = CitgType.DiningLine, color = CitgColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

/** "https://dining.crownregency.online/" -> "dining.crownregency.online". */
private fun displayAddress(url: String): String =
    url.substringAfter("://").removePrefix("www.").trimEnd('/')

// The Wi-Fi pop-up's code is 300; this one leaves room for the caption under it.
private val QrSize = 260.dp
// FitText scales the line height with the size, so it must be set.
private val AddressStyle = CitgType.InfoSubtitle.copy(lineHeight = 22.sp, textAlign = TextAlign.Center)
