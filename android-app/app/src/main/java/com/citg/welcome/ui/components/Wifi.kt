package com.citg.welcome.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Wifi
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgFonts
import com.citg.welcome.ui.theme.CitgType
import com.google.zxing.common.BitMatrix

/*
 * Guest Wi-Fi on Welcome, in two parts:
 *  - WifiLine: the network name and password under the clock's date,
 *    readable at a glance without covering the hotel photo;
 *  - WifiQrDialog: what OK on the chip opens, a large QR code a phone camera
 *    turns into "Join network" (iPhone and Android both read the standard
 *    WIFI: format). The remote's Back key closes it.
 */

/** True when the hotel has set a guest Wi-Fi to show. */
fun Wifi?.isShown(): Boolean = this != null && ssid.isNotBlank()

/**
 * The network and password in two short lines under the clock's date, in the
 * date's size and shadow, with the name and password a little bolder. It takes
 * focus like the buttons (Up from the button row reaches it): a red pill
 * appears behind it, and OK opens the QR code.
 *
 * The pill's padding is pushed back out to the right, so at rest the lines
 * end exactly where the date ends.
 */
@Composable
fun WifiLine(
    wifi: Wifi,
    onShowQr: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        targetValue = if (focused) CitgColors.Red else Color.Transparent,
        label = "wifiLineBackground",
    )
    val lift by animateDpAsState(targetValue = if (focused) (-2).dp else 0.dp, label = "wifiLineLift")

    Column(
        modifier = modifier
            .offset(x = LinePadding, y = lift)
            .clip(LineShape)
            .background(background)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onShowQr,
            )
            .padding(horizontal = LinePadding, vertical = 5.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WifiIcon(color = CitgColors.Text, iconSize = 15.dp)
            Text(
                text = wifi.ssid,
                style = LineValue,
                color = CitgColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .widthIn(max = 300.dp),
            )
        }
        if (!wifi.isOpen()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.wifi_pass_short),
                    style = CitgType.ClockDate,
                    color = if (focused) CitgColors.OnRedSoft else CitgColors.TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 6.dp),
                )
                Text(
                    text = wifi.password,
                    style = LineValue,
                    color = CitgColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 300.dp),
                )
            }
        }
    }
}

private val LinePadding = 12.dp
private val LineShape = RoundedCornerShape(12.dp)

/**
 * The QR code, large, in a pop-up over the screen ([ModalPopup]). Like the
 * Dining pop-up it has no Back button: the remote's Back key closes it (the
 * caller's BackHandler). The card holds focus while it is open, without
 * showing it, so the remote always has somewhere to be.
 */
@Composable
fun WifiQrDialog(visible: Boolean, wifi: Wifi, modifier: Modifier = Modifier) {
    ModalPopup(visible = visible, modifier = modifier) {
        val qr = remember(wifi) { runCatching { wifiQr(wifi) }.getOrNull() }
        val holder = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { holder.requestFocus() } }

        Row(
            modifier = Modifier
                .focusRequester(holder)
                .focusable(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            if (qr != null) QrCode(qr, size = 300.dp)

            Column(modifier = Modifier.widthIn(min = 240.dp, max = 380.dp)) {
                Text(
                    text = stringResource(R.string.wifi_title).uppercase(),
                    style = CitgType.PanelEyebrow,
                    color = CitgColors.SoftRed,
                )
                Text(
                    text = stringResource(R.string.wifi_scan),
                    style = Header,
                    color = CitgColors.Text,
                    modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
                )
                Field(label = stringResource(R.string.wifi_network), value = wifi.ssid)
                if (!wifi.isOpen()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Field(label = stringResource(R.string.wifi_password), value = wifi.password)
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Text(text = label, style = FieldLabel, color = CitgColors.TextHint, maxLines = 1)
    // Long names and passwords shrink to fit rather than being cut off.
    FitText(text = AnnotatedString(value), style = FieldValue, color = CitgColors.Text)
}

/** Three arcs and a dot. */
@Composable
private fun WifiIcon(color: Color, iconSize: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val stroke = Stroke(width = size.width * 0.11f, cap = StrokeCap.Round)
        val centre = Offset(size.width / 2, size.height * 0.86f)
        listOf(0.95f, 0.64f, 0.33f).forEach { r ->
            val radius = size.width * r * 0.82f
            drawArc(
                color = color,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(centre.x - radius, centre.y - radius),
                size = Size(radius * 2, radius * 2),
                style = stroke,
            )
        }
        drawCircle(color = color, radius = size.width * 0.08f, center = centre)
    }
}

private fun Wifi.isOpen(): Boolean = security.equals("nopass", ignoreCase = true) || password.isEmpty()

/** The standard Wi-Fi QR text: WIFI:T:WPA;S:name;P:password;; */
private fun wifiQr(wifi: Wifi): BitMatrix {
    val type = when {
        wifi.isOpen() -> "nopass"
        wifi.security.equals("WEP", ignoreCase = true) -> "WEP"
        else -> "WPA"
    }
    val text = buildString {
        append("WIFI:T:").append(type)
        append(";S:").append(escape(wifi.ssid))
        if (type != "nopass") append(";P:").append(escape(wifi.password))
        if (wifi.hidden) append(";H:true")
        append(";;")
    }
    return qrMatrix(text)
}

/** \ ; , : and " are escaped with a backslash in the WIFI: format. */
private fun escape(value: String): String = buildString {
    value.forEach { c ->
        if (c in "\\;,:\"") append('\\')
        append(c)
    }
}

/** The date's style (size, shadow), a little bolder. */
private val LineValue = CitgType.ClockDate.copy(fontWeight = FontWeight.SemiBold)

/** "Scan to connect": the pop-up's heading, clearly larger than the network and password under it. */
private val Header = CitgType.PanelTitle.copy(fontSize = 34.sp, lineHeight = 42.sp)

private val FieldLabel = TextStyle(
    fontFamily = CitgFonts.Inter,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
)

private val FieldValue = TextStyle(
    fontFamily = CitgFonts.Inter,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,   // FitText scales the line height with the size, so it must be set
)
