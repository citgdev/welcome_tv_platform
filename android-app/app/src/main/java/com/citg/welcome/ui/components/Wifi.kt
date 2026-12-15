package com.citg.welcome.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.citg.welcome.R
import com.citg.welcome.data.model.Wifi
import com.google.zxing.common.BitMatrix

/*
 * Guest Wi-Fi on Welcome and Vacant: a QR code opposite the message, which a
 * phone camera turns into "Join network" (iPhone and Android both read the
 * standard WIFI: format). The network name and password are no longer written
 * on the screen (2026-12-16, user): the code replaced the line under the
 * clock and its pop-up, and took the place of Dining's "Order Food" code,
 * which moved into Hotel Info.
 */

/** True when the hotel has set a guest Wi-Fi to show. */
fun Wifi?.isShown(): Boolean = this != null && ssid.isNotBlank()

/**
 * The guest Wi-Fi's QR code with "Wi-Fi" and "Scan to connect" under it.
 * Draws nothing when the hotel has no Wi-Fi set or it can't be encoded.
 */
@Composable
fun WifiQr(wifi: Wifi?, modifier: Modifier = Modifier) {
    if (!wifi.isShown()) return
    val matrix = remember(wifi) { runCatching { wifiQr(wifi!!) }.getOrNull() } ?: return
    LabelledQr(
        matrix = matrix,
        label = stringResource(R.string.wifi_title),
        detail = stringResource(R.string.wifi_scan),
        modifier = modifier,
    )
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
