package com.citg.welcome.ui.screens.vacant

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.citg.welcome.data.model.Wifi
import com.citg.welcome.ui.AppLanguages
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.FitText
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.LanguageMenuOverlay
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.components.MenuRow
import com.citg.welcome.ui.components.WifiLine
import com.citg.welcome.ui.components.WifiQrDialog
import com.citg.welcome.ui.components.isShown
import com.citg.welcome.ui.components.rememberGreeting
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgType

/** Vacant's buttons: YouTube, Netflix, Hotel Info and Language, 14 apart. */
private const val VacantButtonSlots = 4
private val ButtonGap = 16.dp

/**
 * Shown when the room is vacant, and whenever the server can't confirm it is
 * occupied (plan section 7, docs/design cr-2). It carries no guest data, so it
 * is also what a box falls back to when the network drops.
 *
 * The language is picked as on Welcome: a Language button at the end of the
 * button row opens the language list over the screen (changed 2026-12-07 from
 * the approved row of language chips, at the user's request).
 */
@Composable
fun VacantScreen(
    content: Content,
    selectedLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onYouTube: () -> Unit,
    onNetflix: () -> Unit,
    onInfo: () -> Unit,
    youTubeAvailable: Boolean,
    netflixAvailable: Boolean,
    /** False when the hotel has no Hotel Info tiles (a box on the standard content). */
    infoAvailable: Boolean = true,
    /**
     * The hotel Wi-Fi, shown only while the server can't be reached: the room
     * may still have a guest in it (plan section 7, "Outages").
     */
    wifi: Wifi? = null,
    /** The chosen language's own name, under "Language" on its button. */
    languageLabel: String = "",
) {
    val languages = remember(content.languages) { AppLanguages.offered(content) }
    val firstButton = remember { FocusRequester() }
    val languageButton = remember { FocusRequester() }

    // Focus lands on the first button the moment the screen appears; that is
    // Language only when it's alone in the row.
    val languageFirst = !youTubeAvailable && !netflixAvailable && !infoAvailable
    LaunchedEffect(Unit) {
        runCatching { (if (languageFirst) languageButton else firstButton).requestFocus() }
    }

    // OK on the Wi-Fi line opens its QR code; Back closes it and focus goes
    // back to the line.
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

    // The language list, as on Welcome: opens over this screen, Back closes
    // it, focus goes back to the Language button.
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
    val buttonFocus = Modifier.focusProperties { canFocus = !languageMenuOpen && !wifiQrOpen }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
    ) {
        HotelBackdropBand(content.photoUrl, content.hotelId, fullScreen = true)

        LogoCorner(logoUrl = content.logoUrl, modifier = Modifier.align(Alignment.TopStart))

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

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = CitgLayout.SafeHorizontal, end = CitgLayout.SafeHorizontal, bottom = 44.dp)
        ) {
            Text(
                // Good morning / afternoon / evening, in the chosen language.
                text = stringResource(rememberGreeting()).uppercase(),
                style = CitgType.Eyebrow,
                color = CitgColors.Eyebrow,
            )

            FitText(
                text = vacantHeadline(
                    prefix = stringResource(R.string.welcome_hotel_prefix),
                    hotelName = content.hotelName,
                    suffix = stringResource(R.string.welcome_hotel_suffix),
                ),
                style = CitgType.Headline,
                color = CitgColors.Text,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .widthIn(max = 1152.dp),
            )

            Box(
                modifier = Modifier
                    .padding(top = 18.dp, bottom = 14.dp)
                    .size(width = 56.dp, height = 3.dp)
                    .background(CitgColors.Red, RoundedCornerShape(2.dp))
            )

            Text(
                text = stringResource(R.string.vacant_message),
                style = CitgType.Message,
                color = CitgColors.TextSecondary,
                modifier = Modifier.widthIn(max = 660.dp),
            )

            // Welcome's gap and button row, 14 apart. Each button is as wide as
            // when all four are shown, so with Netflix or Hotel Info missing the
            // rest keep their size rather than stretching across the screen.
            Spacer(modifier = Modifier.height(77.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val buttonWidth = (maxWidth - ButtonGap * (VacantButtonSlots - 1)) / VacantButtonSlots
                MenuRow(horizontalArrangement = Arrangement.spacedBy(ButtonGap)) {
                    var first = true
                    if (youTubeAvailable) {
                        MenuButton(
                            label = stringResource(R.string.btn_youtube),
                            icon = painterResource(R.drawable.ic_btn_play),
                            onClick = onYouTube,
                            focusRequester = firstButton,
                            modifier = Modifier.width(buttonWidth).then(buttonFocus),
                        )
                        first = false
                    }
                    if (netflixAvailable) {
                        MenuButton(
                            label = stringResource(R.string.btn_netflix),
                            icon = painterResource(R.drawable.ic_btn_netflix),
                            onClick = onNetflix,
                            focusRequester = if (first) firstButton else null,
                            modifier = Modifier.width(buttonWidth).then(buttonFocus),
                        )
                        first = false
                    }
                    if (infoAvailable) {
                        MenuButton(
                            label = stringResource(R.string.btn_info),
                            icon = painterResource(R.drawable.ic_btn_info),
                            onClick = onInfo,
                            focusRequester = if (first) firstButton else null,
                            modifier = Modifier.width(buttonWidth).then(buttonFocus),
                        )
                    }
                    MenuButton(
                        label = stringResource(R.string.btn_language),
                        value = languageLabel,
                        icon = painterResource(R.drawable.ic_btn_globe),
                        onClick = { languageMenuOpen = true },
                        focusRequester = languageButton,
                        modifier = Modifier.width(buttonWidth).then(buttonFocus),
                    )
                }
            }
        }

        LanguageMenuOverlay(
            visible = languageMenuOpen,
            languages = languages,
            currentCode = selectedLanguage,
            onChoose = { code ->
                onSelectLanguage(code)
                closeLanguageMenu()
            },
        )

        if (wifi != null) {
            WifiQrDialog(
                visible = wifiQrOpen,
                wifi = wifi,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** "Welcome to " upright, the hotel's name italic; [suffix] for languages that put it after. */
private fun vacantHeadline(prefix: String, hotelName: String, suffix: String): AnnotatedString =
    buildAnnotatedString {
        append(prefix)
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
            append(hotelName)
        }
        append(suffix)
    }
