package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgType
import com.google.zxing.common.BitMatrix

/**
 * A QR code opposite the message on Welcome and Vacant, with a short red line,
 * [label] in capitals and an optional [detail] line under it. Since 2026-12-16
 * it is the guest Wi-Fi (WifiQr); it was Dining's "Order Food" before, which
 * moved into Hotel Info's Dining tile. Nothing here takes focus: it is read,
 * not pressed.
 */
@Composable
fun LabelledQr(
    matrix: BitMatrix,
    label: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    // The QR code with its label under it, all centred on the code.
    Column(
        modifier = modifier.width(LabelWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        QrCode(matrix, size = QrSize)
        // A short red line, like the one under the welcome headline, then the label.
        Box(
            modifier = Modifier
                .padding(top = 14.dp)
                .size(width = 18.dp, height = 2.dp)
                .background(CitgColors.Red),
        )
        Text(
            text = label.uppercase(),
            // The welcome message's font and colour, smaller and bold, in
            // capitals with a little spacing.
            style = LabelStyle,
            color = CitgColors.TextSecondary,
            // Two lines for longer translations.
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        detail?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = CitgType.ButtonSub,
                color = CitgColors.TextSecondary,
                textAlign = TextAlign.Center,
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
