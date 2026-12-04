package com.citg.welcome.ui.screens.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.ui.AppLanguage
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.FitText
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.LanguageMenu
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.components.WifiLine
import com.citg.welcome.ui.components.WifiQrDialog
import com.citg.welcome.ui.components.isShown
import com.citg.welcome.ui.components.greetingFor
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgType
import java.util.Calendar

/**
 * The occupied-room screen (plan section 4, docs/design cr-1). All sizes are
 * design pixels from screens.html.
 *
 * No room number, no stay dates, no "Dial 0" line — see CLAUDE.md.
 */
@Composable
fun WelcomeScreen(
    content: Content,
    guestName: String,
    onBill: () -> Unit,
    onYouTube: () -> Unit,
    onNetflix: () -> Unit,
    onInfo: () -> Unit,
    languages: List<AppLanguage>,
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    youTubeAvailable: Boolean,
    netflixAvailable: Boolean,
    languageLabel: String,
    /** False when the hotel has no Hotel Info tiles (a box on the standard content). */
    infoAvailable: Boolean = true,
) {
    val firstButton = remember { FocusRequester() }
    val languageButton = remember { FocusRequester() }

    // The language list opens over this screen (LanguageMenu): the guest never
    // leaves Welcome to change language. While it is open the buttons behind
    // can't take focus, and Back closes it.
    var languageMenuOpen by remember { mutableStateOf(false) }
    var focusLanguageButton by remember { mutableStateOf(false) }
    fun closeLanguageMenu() {
        focusLanguageButton = true
        languageMenuOpen = false
    }
    BackHandler(enabled = languageMenuOpen) { closeLanguageMenu() }
    LaunchedEffect(languageMenuOpen) {
        if (!languageMenuOpen && focusLanguageButton) {
            runCatching { languageButton.requestFocus() }
            focusLanguageButton = false
        }
    }

    // OK on the Wi-Fi line opens its QR code over this screen; Back closes it
    // and focus goes back to the Wi-Fi line.
    val wifiLine = remember { FocusRequester() }
    var wifiQrOpen by remember { mutableStateOf(false) }
    var focusWifiLine by remember { mutableStateOf(false) }
    fun closeWifiQr() {
        focusWifiLine = true
        wifiQrOpen = false
    }
    BackHandler(enabled = wifiQrOpen) { closeWifiQr() }
    LaunchedEffect(wifiQrOpen) {
        if (!wifiQrOpen && focusWifiLine) {
            runCatching { wifiLine.requestFocus() }
            focusWifiLine = false
        }
    }

    val overlayOpen = languageMenuOpen || wifiQrOpen
    val buttonFocus = Modifier.focusProperties { canFocus = !overlayOpen }

    // Focus must land somewhere the moment the screen appears (plan section 4).
    LaunchedEffect(Unit) { runCatching { firstButton.requestFocus() } }

    val greeting = stringResource(
        greetingFor(remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) })
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
    ) {
        HotelBackdropBand(content.photoUrl)

        LogoCorner(logoUrl = content.logoUrl, modifier = Modifier.align(Alignment.TopStart))

        val wifi = content.wifi

        // Guest Wi-Fi sits under the date, in the date's size: seen at a
        // glance, and Up from the buttons then OK shows its QR code.
        Clock(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = CitgLayout.SafeHorizontal, top = CitgLayout.ClockTop),
            below = {
                if (wifi.isShown()) {
                    WifiLine(
                        wifi = wifi!!,
                        onShowQr = { wifiQrOpen = true },
                        focusRequester = wifiLine,
                        // Down goes to Language, the button right under it.
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .then(buttonFocus)
                            .focusProperties { down = languageButton },
                    )
                }
            },
        )

        // The welcome block sits low, just above the button row (plan section 5).
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = CitgLayout.SafeHorizontal, end = CitgLayout.SafeHorizontal, bottom = 44.dp)
        ) {
            Text(
                text = greeting.uppercase(),
                style = CitgType.Eyebrow,
                color = CitgColors.Eyebrow,
            )

            FitText(
                text = welcomeHeadline(
                    prefix = stringResource(R.string.welcome_guest_prefix),
                    guestName = guestName,
                    suffix = stringResource(R.string.welcome_guest_suffix),
                ),
                style = CitgType.Headline,
                color = CitgColors.Text,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .widthIn(max = 900.dp),
            )

            // .rule — red accent line, 56x3, margin 18 0 14.
            Box(
                modifier = Modifier
                    .padding(top = 18.dp, bottom = 14.dp)
                    .size(width = 56.dp, height = 3.dp)
                    .background(CitgColors.Red, RoundedCornerShape(2.dp))
            )

            Text(
                text = content.welcomeMessage.ifBlank { stringResource(R.string.welcome_message) },
                style = CitgType.Message,
                color = CitgColors.TextSecondary,
                modifier = Modifier.widthIn(max = 660.dp),
            )

            Spacer(modifier = Modifier.height(77.dp))

            // .nav — five equal buttons, 14 apart, 84 tall.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MenuButton(
                    label = stringResource(R.string.btn_bill),
                    sub = stringResource(R.string.btn_bill_sub),
                    glyph = "₱",
                    onClick = onBill,
                    focusRequester = firstButton,
                    modifier = Modifier.weight(1f).then(buttonFocus),
                )
                if (youTubeAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_youtube),
                        sub = stringResource(R.string.btn_youtube_sub),
                        glyph = "▶",
                        glyphColor = CitgColors.SoftRed,
                        onClick = onYouTube,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                }
                if (netflixAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_netflix),
                        sub = stringResource(R.string.btn_netflix_sub),
                        glyph = "N",
                        glyphColor = CitgColors.Red,
                        onClick = onNetflix,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                }
                if (infoAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_info),
                        sub = stringResource(R.string.btn_info_sub),
                        glyph = "i",
                        onClick = onInfo,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                }
                MenuButton(
                    label = stringResource(R.string.btn_language),
                    sub = languageLabel,
                    glyph = "文",
                    onClick = { languageMenuOpen = true },
                    focusRequester = languageButton,
                    modifier = Modifier.weight(1f).then(buttonFocus),
                )
            }
        }

        if (wifiQrOpen && wifi != null) {
            WifiQrDialog(
                wifi = wifi,
                onClose = { closeWifiQr() },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (languageMenuOpen) {
            // Dims Welcome so the list stands out, but leaves it readable: the
            // guest sees it switch language the moment they pick.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
            )
            LanguageMenu(
                languages = languages,
                currentCode = currentLanguage,
                onChoose = { code ->
                    onSelectLanguage(code)
                    closeLanguageMenu()
                },
                // Right-aligned with the button row, its bottom 14 above the
                // Language button (row: 84 tall, 44 from the bottom).
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = CitgLayout.SafeHorizontal, bottom = 142.dp),
            )
        }
    }
}

/**
 * "Welcome, " upright, the guest's name italic — as approved. Some languages
 * put the greeting after the name (Japanese "… 様、ようこそ"), hence [suffix].
 */
private fun welcomeHeadline(prefix: String, guestName: String, suffix: String): AnnotatedString =
    buildAnnotatedString {
        append(prefix)
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
            append(guestName)
        }
        append(suffix)
    }
