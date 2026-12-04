package com.citg.welcome.ui.screens.vacant

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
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
import com.citg.welcome.data.model.Wifi
import com.citg.welcome.ui.AppLanguage
import com.citg.welcome.ui.AppLanguages
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.FitText
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.LanguageMenu
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.components.WifiLine
import com.citg.welcome.ui.components.WifiQrDialog
import com.citg.welcome.ui.components.isShown
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/** Vacant's button row is 700 wide with three buttons 14 apart (screens.html). */
private val VacantButtonWidth = ((700 - 2 * 14) / 3).dp

/**
 * Shown when the room is vacant, and whenever the server can't confirm it is
 * occupied (plan section 7, docs/design cr-2). It carries no guest data, so it
 * is also what a box falls back to when the network drops.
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
    /**
     * The standard screen during an outage (plan section 7). It picks the
     * language the way Welcome does, with a Language button and its list, so
     * a guest still in the room finds it where they left it. The real Vacant
     * screen keeps the approved chips (cr-2).
     */
    standard: Boolean = false,
    languageLabel: String = "",
) {
    val languages = remember(content.languages) { AppLanguages.offered(content) }
    val firstButton = remember { FocusRequester() }
    // Again when the screen turns into the standard one (or back): its
    // buttons change, and focus must not be left on one that's gone.
    LaunchedEffect(standard) { runCatching { firstButton.requestFocus() } }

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

    // The language list (standard screen only), as on Welcome: opens over
    // this screen, Back closes it, focus goes back to the Language button.
    val languageButton = remember { FocusRequester() }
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
        HotelBackdropBand(content.photoUrl)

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
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .then(buttonFocus)
                            .then(
                                // Down goes to Language, the button right under it.
                                if (standard) Modifier.focusProperties { down = languageButton } else Modifier
                            ),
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
                text = content.brandName.ifBlank { content.hotelName }.uppercase(),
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

            if (!standard && languages.size > 1) {
                Row(
                    modifier = Modifier.padding(top = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    languages.forEach { language ->
                        LanguageChip(
                            language = language,
                            selected = language.code == selectedLanguage,
                            onClick = { onSelectLanguage(language.code) },
                        )
                    }
                }
            }

            if (standard) {
                // Welcome's gap and button row, without My Bill: the app can't
                // confirm who is in the room.
                Spacer(modifier = Modifier.height(77.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    var first = true
                    if (youTubeAvailable) {
                        MenuButton(
                            label = stringResource(R.string.btn_youtube),
                            sub = stringResource(R.string.btn_youtube_sub),
                            glyph = "▶",
                            glyphColor = CitgColors.SoftRed,
                            onClick = onYouTube,
                            focusRequester = firstButton,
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
                        first = false
                    }
                    MenuButton(
                        label = stringResource(R.string.btn_language),
                        sub = languageLabel,
                        glyph = "文",
                        onClick = { languageMenuOpen = true },
                        focusRequester = if (first) firstButton else languageButton,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                }
                return@Column
            }

            Spacer(modifier = Modifier.height(71.dp))

            // Buttons keep their approved width when YouTube or Netflix is
            // missing, rather than stretching across the screen.
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                var first = true
                if (youTubeAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_youtube),
                        sub = stringResource(R.string.btn_youtube_sub),
                        glyph = "▶",
                        glyphColor = CitgColors.SoftRed,
                        onClick = onYouTube,
                        focusRequester = firstButton,
                        modifier = Modifier.width(VacantButtonWidth),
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
                        modifier = Modifier.width(VacantButtonWidth),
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
                        modifier = Modifier.width(VacantButtonWidth),
                    )
                }
            }
        }

        if (languageMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
            )
            LanguageMenu(
                languages = languages,
                currentCode = selectedLanguage,
                onChoose = { code ->
                    onSelectLanguage(code)
                    closeLanguageMenu()
                },
                // Over the Language button, as on Welcome.
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = CitgLayout.SafeHorizontal, bottom = 142.dp),
            )
        }

        if (wifiQrOpen && wifi != null) {
            WifiQrDialog(
                wifi = wifi,
                onClose = { closeWifiQr() },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * .langs div. Selected: red outline on a red tint. Focused: solid red, like
 * every other focused control, so the remote's position is always obvious.
 * Padding 12/20 (screens.html says 9/18) matches the chip size in the
 * approved image, cr-2.
 */
@Composable
private fun LanguageChip(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }

    val background = when {
        focused -> CitgColors.Red
        selected -> CitgColors.Red.copy(alpha = 0.30f)
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .clip(CitgShapes.Chip)
            .background(background)
            .border(
                width = 1.dp,
                color = if (focused || selected) CitgColors.Red else CitgColors.Border,
                shape = CitgShapes.Chip,
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = language.nativeName,
            style = CitgType.Chip,
            color = if (focused || selected) CitgColors.Text else CitgColors.TextSecondary,
        )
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
