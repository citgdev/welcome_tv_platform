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
import androidx.compose.ui.res.painterResource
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
import com.citg.welcome.data.model.InfoTile
import com.citg.welcome.ui.AppLanguage
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.DiningDialog
import com.citg.welcome.ui.components.FitText
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.LanguageMenuOverlay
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
    onYouTube: () -> Unit,
    onNetflix: () -> Unit,
    onInfo: () -> Unit,
    /** The hotel's Dining tile (hours), or null. */
    diningTile: InfoTile?,
    /** The branch's ordering site, shown as a QR code, or null. */
    diningUrl: String?,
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

    // Dining opens a pop-up like the Wi-Fi one (DiningDialog); Back closes it
    // and focus goes back to the Dining button, the first in the row.
    val showDining = diningTile != null || diningUrl != null
    var diningOpen by remember { mutableStateOf(false) }
    var focusDiningButton by remember { mutableStateOf(false) }
    fun closeDining() {
        focusDiningButton = true
        diningOpen = false
    }
    BackHandler(enabled = diningOpen) { closeDining() }
    LaunchedEffect(diningOpen) {
        if (!diningOpen && focusDiningButton) {
            runCatching { firstButton.requestFocus() }
            focusDiningButton = false
        }
    }

    val overlayOpen = languageMenuOpen || wifiQrOpen || diningOpen
    val buttonFocus = Modifier.focusProperties { canFocus = !overlayOpen }

    // Focus must land somewhere the moment the screen appears (plan section 4):
    // the first button in the row, which is Language only when it's alone.
    val languageFirst = !showDining && !youTubeAvailable && !netflixAvailable && !infoAvailable
    LaunchedEffect(Unit) {
        runCatching { (if (languageFirst) languageButton else firstButton).requestFocus() }
    }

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

            // .nav — equal buttons, 14 apart, 84 tall.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                var first = true
                if (showDining) {
                    // First, where My Bill was: the hotel's own restaurant
                    // before the streaming apps. Its line is the tile's value.
                    MenuButton(
                        label = stringResource(R.string.btn_dining),
                        sub = diningTile?.value?.takeIf { it.isNotBlank() },
                        icon = painterResource(R.drawable.ic_dining),
                        glyphColor = CitgColors.SoftRed,
                        onClick = { diningOpen = true },
                        focusRequester = firstButton,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                    first = false
                }
                if (youTubeAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_youtube),
                        sub = stringResource(R.string.btn_youtube_sub),
                        glyph = "▶",
                        glyphColor = CitgColors.SoftRed,
                        onClick = onYouTube,
                        focusRequester = if (first) firstButton else null,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                    first = false
                }
                if (netflixAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_netflix),
                        sub = stringResource(R.string.btn_netflix_sub),
                        glyph = "N",
                        glyphColor = CitgColors.Red,
                        onClick = onNetflix,
                        focusRequester = if (first) firstButton else null,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                    first = false
                }
                if (infoAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_info),
                        sub = stringResource(R.string.btn_info_sub),
                        glyph = "i",
                        onClick = onInfo,
                        focusRequester = if (first) firstButton else null,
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

        DiningDialog(
            visible = diningOpen && showDining,
            tile = diningTile,
            orderUrl = diningUrl,
            modifier = Modifier.fillMaxSize(),
        )

        if (wifi != null) {
            WifiQrDialog(
                visible = wifiQrOpen,
                wifi = wifi,
                modifier = Modifier.fillMaxSize(),
            )
        }

        LanguageMenuOverlay(
            visible = languageMenuOpen,
            languages = languages,
            currentCode = currentLanguage,
            onChoose = { code ->
                onSelectLanguage(code)
                closeLanguageMenu()
            },
        )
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
