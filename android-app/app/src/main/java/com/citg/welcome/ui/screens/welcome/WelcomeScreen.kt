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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.GuestMessage
import com.citg.welcome.data.model.InfoTile
import com.citg.welcome.ui.AppLanguage
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.Confetti
import com.citg.welcome.ui.components.DiningQr
import com.citg.welcome.ui.components.FitText
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.WELCOME_PHOTO_BRIGHTNESS
import com.citg.welcome.ui.components.LanguageMenuOverlay
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.components.MenuRow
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
 *
 * On the guest's birthday ([birthday], switched on by staff for the day) the
 * small line says "Welcome", the big line "Happy Birthday, name" and the
 * message is the hotel's birthday message, with confetti falling behind the
 * text (docs/superpowers/specs/2026-12-04-birthday-screen-design.md).
 *
 * The hotel's own Welcome message ([hotelWelcome], its first hours after
 * check-in) gives the big line and the message, and its Check-out Reminder
 * ([checkoutReminder], the last hours before check-out) the small line and
 * the message. Both are English: in another language the reminder shows the
 * app's own text, and the welcome the app's usual one. A birthday keeps its
 * greeting; the reminder still takes the small line and the message.
 *
 * Dining is a QR code to the ordering site opposite the message (DiningQr),
 * not a button: Netflix took the Dining button's place (head dev, 2026-12-09).
 */
@Composable
fun WelcomeScreen(
    content: Content,
    guestName: String,
    onYouTube: () -> Unit,
    onNetflix: () -> Unit,
    onInfo: () -> Unit,
    /** The hotel's Dining tile (its label and hours, beside the QR code), or null. */
    diningTile: InfoTile?,
    /** The branch's ordering site, shown as a QR code opposite the message, or null. */
    diningUrl: String?,
    languages: List<AppLanguage>,
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    youTubeAvailable: Boolean,
    netflixAvailable: Boolean,
    languageLabel: String,
    /** False when the hotel has no Hotel Info tiles (a box on the standard content). */
    infoAvailable: Boolean = true,
    /** Today is the guest's birthday: greet them and show the confetti. */
    birthday: Boolean = false,
    /** The name staff typed to greet on the birthday; null or blank greets [guestName]. */
    birthdayName: String? = null,
    /** The hotel's Welcome message, while it shows; null = the app's own welcome. */
    hotelWelcome: GuestMessage? = null,
    /** The hotel's Check-out Reminder, in its last hours before check-out. */
    checkoutReminder: GuestMessage? = null,
    /** The hotel's birthday title and message, on the birthday; null = the app's own. */
    birthdayGreeting: GuestMessage? = null,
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

    // Focus must land somewhere the moment the screen appears (plan section 4):
    // the first button in the row, which is Language only when it's alone.
    val languageFirst = !youTubeAvailable && !netflixAvailable && !infoAvailable
    LaunchedEffect(Unit) {
        runCatching { (if (languageFirst) languageButton else firstButton).requestFocus() }
    }

    // The hotel writes its messages in English only.
    val english = currentLanguage == "en"
    val welcomeTitle = hotelWelcome?.title?.trim()?.takeIf { english && it.isNotEmpty() }
    val welcomeText = hotelWelcome?.message?.trim()?.takeIf { english && it.isNotEmpty() }
    val birthdayGuest = birthdayName?.trim()?.takeIf { it.isNotEmpty() } ?: guestName
    val birthdayTitle = birthdayGreeting?.title?.trim()?.takeIf { birthday && english && it.isNotEmpty() }
    val birthdayText = birthdayGreeting?.message?.trim()?.takeIf { birthday && english && it.isNotEmpty() }

    val greeting = when {
        checkoutReminder != null ->
            checkoutReminder.title.trim().takeIf { english && it.isNotEmpty() }
                ?: stringResource(R.string.checkout_reminder_title)
        birthday -> stringResource(R.string.birthday_eyebrow)
        else -> stringResource(greetingFor(remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }))
    }
    val headline = if (birthdayTitle != null) {
        hotelHeadline(birthdayTitle, birthdayGuest)
    } else if (birthday) {
        welcomeHeadline(
            prefix = stringResource(R.string.birthday_guest_prefix),
            guestName = birthdayGuest,
            suffix = stringResource(R.string.birthday_guest_suffix),
        )
    } else if (welcomeTitle != null) {
        hotelHeadline(welcomeTitle, guestName)
    } else {
        welcomeHeadline(
            prefix = stringResource(R.string.welcome_guest_prefix),
            guestName = guestName,
            suffix = stringResource(R.string.welcome_guest_suffix),
        )
    }
    // The hotel writes its birthday message in English only: other languages
    // get the app's own message in the guest's language.
    val message = when {
        checkoutReminder != null ->
            checkoutReminder.message.trim().takeIf { english && it.isNotEmpty() }?.let { withName(it, guestName) }
                ?: stringResource(R.string.checkout_reminder_message)
        birthdayText != null -> withName(birthdayText, birthdayGuest)
        birthday ->
            content.birthdayMessage?.trim()?.takeIf { it.isNotEmpty() && english }?.let { withName(it, birthdayGuest) }
                ?: stringResource(R.string.birthday_message)
        welcomeText != null -> withName(welcomeText, guestName)
        else -> content.welcomeMessage.ifBlank { stringResource(R.string.welcome_message) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
    ) {
        HotelBackdropBand(content.photoUrl, content.hotelId, brightness = WELCOME_PHOTO_BRIGHTNESS, fullScreen = true)

        // Over the photo, under the logo, the text and the buttons: it never
        // covers a focused button's glow.
        if (birthday) Confetti(modifier = Modifier.fillMaxSize())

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
            // The welcome text on the left; Dining's QR code opposite it, its
            // bottom in line with the message's.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
            Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting.uppercase(),
                style = CitgType.Eyebrow,
                color = CitgColors.Eyebrow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            FitText(
                text = headline,
                style = CitgType.Headline,
                color = CitgColors.Text,
                // Below the usual half size: a long name with a long greeting
                // (Japanese "… 様、お誕生日おめでとうございます", German
                // "Alles Gute zum Geburtstag, …") was cut off at half size.
                minScale = 0.35f,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .widthIn(max = HeadlineMaxWidth),
            )

            // .rule — red accent line, 56x3, margin 18 0 14.
            Box(
                modifier = Modifier
                    .padding(top = 18.dp, bottom = 14.dp)
                    .size(width = 56.dp, height = 3.dp)
                    .background(CitgColors.Red, RoundedCornerShape(2.dp))
            )

            Text(
                text = message,
                style = CitgType.Message,
                color = CitgColors.TextSecondary,
                // The hotel's text can be up to 300 characters. As wide as the
                // headline can be (HeadlineMaxWidth), so the two line up on the
                // right; up to 5 lines, never more, so the guest's name stays
                // clear of the logo.
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = HeadlineMaxWidth),
            )
            }

            DiningQr(
                orderUrl = diningUrl,
                tile = diningTile,
                modifier = Modifier.padding(start = 40.dp),
            )
            }

            // Was 77 (screens.html); tightened 2026-12-10 so the text sits
            // closer to the buttons.
            Spacer(modifier = Modifier.height(58.dp))

            // Red, refined buttons (button-options design 5), 16 apart, 75 tall;
            // the red pill slides between them.
            MenuRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                var first = true
                // First, where Dining was (and My Bill before it).
                if (netflixAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_netflix),
                        icon = painterResource(R.drawable.ic_btn_netflix),
                        onClick = onNetflix,
                        focusRequester = firstButton,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                    first = false
                }
                if (youTubeAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_youtube),
                        icon = painterResource(R.drawable.ic_btn_play),
                        onClick = onYouTube,
                        focusRequester = if (first) firstButton else null,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                    first = false
                }
                if (infoAvailable) {
                    MenuButton(
                        label = stringResource(R.string.btn_info),
                        icon = painterResource(R.drawable.ic_btn_info),
                        onClick = onInfo,
                        focusRequester = if (first) firstButton else null,
                        modifier = Modifier.weight(1f).then(buttonFocus),
                    )
                }
                MenuButton(
                    label = stringResource(R.string.btn_language),
                    value = languageLabel,
                    icon = painterResource(R.drawable.ic_btn_globe),
                    onClick = { languageMenuOpen = true },
                    focusRequester = languageButton,
                    modifier = Modifier.weight(1f).then(buttonFocus),
                )
            }
        }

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

/** Where the hotel's text says {GuestName} (any spacing inside the braces). */
private val GuestNamePlaceholder = Regex("""\{\s*GuestName\s*\}""")

private fun withName(text: String, guestName: String): String =
    text.replace(GuestNamePlaceholder, Regex.escapeReplacement(guestName))

/**
 * The hotel's title, e.g. "Welcome, {GuestName}": the name in italics where
 * {GuestName} is, as in the app's own headline. No {GuestName}: the title as
 * it is.
 */
private fun hotelHeadline(title: String, guestName: String): AnnotatedString {
    val match = GuestNamePlaceholder.find(title) ?: return AnnotatedString(title)
    return welcomeHeadline(
        prefix = title.substring(0, match.range.first),
        guestName = guestName,
        suffix = withName(title.substring(match.range.last + 1), guestName),
    )
}

/**
 * "Welcome, " (or "Happy Birthday, ") upright, the guest's name italic — as
 * approved. Some languages put the greeting after the name (Japanese
 * "… 様、ようこそ"), hence [suffix].
 */
private fun welcomeHeadline(prefix: String, guestName: String, suffix: String): AnnotatedString =
    buildAnnotatedString {
        append(prefix)
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
            append(guestName)
        }
        append(suffix)
    }

/** The widest the headline and the message under it may be. */
private val HeadlineMaxWidth = 900.dp
