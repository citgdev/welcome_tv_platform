package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.InfoTile
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgType

/**
 * Dining on Welcome, opposite the welcome message (head dev, 2026-12-09; it
 * replaced the Dining button and its pop-up): a QR code to the branch's
 * ordering site ([orderUrl]) with, under it, "Order Food" and the Dining
 * tile's value (its hours). "Scan to order" was taken out on 2026-12-10
 * (user). The guest orders and pays on their own phone. Nothing here takes
 * focus: it is read, not pressed.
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
        // A short red line, like the one under the welcome headline, then the
        // label (restyled 2026-12-10: it was small spaced red capitals).
        Box(
            modifier = Modifier
                .padding(top = 14.dp)
                .size(width = 18.dp, height = 2.dp)
                .background(CitgColors.Red),
        )
        Text(
            // Always "Order Food" (2026-12-10): says what scanning does. The
            // hotel's own tile name ("Restaurant & Bar") no longer replaces it.
            text = stringResource(R.string.dining_order).uppercase(),
            // The welcome message's font and colour, smaller and bold, in
            // capitals with a little spacing (asked 2026-12-10).
            style = LabelStyle,
            color = CitgColors.TextSecondary,
            // Two lines for longer translations ("Mag-order ng Pagkain").
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        tile?.value?.takeIf { it.isNotBlank() }?.let { hours ->
            Text(
                text = hours,
                style = CitgType.ButtonSub,
                color = CitgColors.TextSecondary,
                textAlign = TextAlign.Center,
                // Up to 128 characters: three lines hold most hours.
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

// Big enough to scan from the bed, small enough to sit beside the message.
private val QrSize = 150.dp
// As wide as the code, so the code lines up with the clock and the buttons on
// the right; a longer label takes two lines.
private val LabelWidth = QrSize
private val LabelStyle = CitgType.Message.copy(
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.08.em,
)
