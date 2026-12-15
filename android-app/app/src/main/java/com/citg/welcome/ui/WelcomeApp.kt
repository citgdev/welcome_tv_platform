package com.citg.welcome.ui

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.citg.welcome.BuildConfig
import com.citg.welcome.device.StreamingAppCleaner
import com.citg.welcome.data.model.GuestMessage
import com.citg.welcome.data.model.diningOrderUrl
import com.citg.welcome.data.model.diningTile
import com.citg.welcome.data.repo.localIpAddress
import com.citg.welcome.ui.screens.info.InfoScreen
import com.citg.welcome.ui.screens.info.parseCheckOut
import com.citg.welcome.ui.screens.vacant.VacantScreen
import com.citg.welcome.ui.screens.welcome.WelcomeScreen
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgTheme
import com.citg.welcome.ui.theme.CitgType

/**
 * Decides which screen is on the TV (plan section 4).
 *
 * Welcome vs Vacant is never a local choice: it follows the server's state, so
 * a box that cannot reach the server falls to Vacant and shows no guest data.
 */
// focusProperties.enter is still marked experimental in this Compose version.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WelcomeApp(
    viewModel: TvViewModel,
    streamingApps: StreamingAppCleaner,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val room by viewModel.room.collectAsStateWithLifecycle()

    val youTubePackage = remember { streamingApps.youTubePackage() }
    val netflixPackage = remember { streamingApps.netflixPackage() }

    // A guest's TV hides a button whose app isn't installed. The demo build
    // shows both on any phone or box, and opens the website when the app is
    // missing, so the whole design can be seen.
    val context = LocalView.current.context
    val youTubeAvailable = BuildConfig.DEMO || youTubePackage != null
    val netflixAvailable = BuildConfig.DEMO || netflixPackage != null
    // With no network at all the streaming apps can only show their own
    // error, so the guest gets a short note on our screen instead.
    var notice by remember { mutableStateOf<StreamingNotice?>(null) }
    fun openApp(appName: String, packageName: String?, website: String) {
        if (!hasNetwork(context)) {
            notice = StreamingNotice(appName)
            return
        }
        if (streamingApps.launch(packageName) || !BuildConfig.DEMO) return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(website)))
        } catch (e: Exception) {
            // No browser on the box: nothing to open.
        }
    }
    val onYouTube = { openApp("YouTube", youTubePackage, "https://www.youtube.com/") }
    val onNetflix = { openApp("Netflix", netflixPackage, "https://www.netflix.com/") }

    // Back returns to the welcome screen; on Welcome/Vacant it does nothing, because there is nowhere above the home screen to go. The handler
    // stays enabled on those screens so Back is swallowed rather than passed to
    // the system, which would drop the guest onto the bare Android launcher.
    BackHandler {
        if (ui.screen != Screen.Home) viewModel.goHome()
    }

    // Keep the soft keyboard out of the key path: the app has no text fields.
    // With a phone-style keyboard selected (Gboard on the emulator, and possibly
    // on some boxes) the keyboard takes the arrow and OK keys before the app sees
    // them, so the remote could not move between or press the buttons.
    val window = (LocalView.current.context as? Activity)?.window
    LaunchedEffect(window) {
        window?.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
    }

    // The hotel's own text (welcome line, Hotel Info tiles) in the guest's
    // language where the hotel has entered it; the app's text follows
    // ProvideAppLanguage below.
    val content = remember(room.content, ui.languageCode) {
        room.content.copy(
            welcomeMessage = room.content.welcomeMessageIn(ui.languageCode).orEmpty(),
            infoTiles = room.content.infoTiles.map { it.inLanguage(ui.languageCode) },
        )
    }

    // The guest's Check-out tile alone is enough for Hotel Info.
    val infoAvailable = content.infoTiles.isNotEmpty() ||
        room.guest?.checkOut?.let(::parseCheckOut) != null

    ProvideAppLanguage(ui.languageCode) { CitgTheme { Box(modifier = Modifier.fillMaxSize()) {
        val guest = room.guest
        val page = when {
            ui.screen == Screen.Info -> Page.Info
            room.state.isOccupied && guest != null ->
                Page.Welcome(guest.name, guest.birthday, guest.birthdayName, guest.welcome, guest.reminder,
                    guest.birthdayGreeting)
            else -> Page.Vacant
        }
        AnimatedContent(
            targetState = page,
            transitionSpec = { pageTransition(initialState, targetState) },
            // A new guest name or the outage screen redraws the page in place;
            // only a change of page animates.
            contentKey = { it::class },
            label = "page",
        ) { shown ->
            // The page on its way out can't take focus, so a quick press of
            // the remote during the change can't land on it.
            val leaving = transition.targetState != EnterExitState.Visible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties { if (leaving) enter = { FocusRequester.Cancel } }
                    .focusGroup(),
            ) {
                when (shown) {
                    is Page.Welcome -> WelcomeScreen(
                        content = content,
                        guestName = shown.guestName,
                        onYouTube = onYouTube,
                        onNetflix = onNetflix,
                        onInfo = viewModel::openInfo,
                        diningTile = content.diningTile,
                        diningUrl = content.diningOrderUrl,
                        languages = AppLanguages.offered(content),
                        currentLanguage = ui.languageCode,
                        onSelectLanguage = viewModel::selectLanguage,
                        youTubeAvailable = youTubeAvailable,
                        netflixAvailable = netflixAvailable,
                        languageLabel = AppLanguages.find(ui.languageCode).nativeName,
                        infoAvailable = infoAvailable,
                        birthday = shown.birthday,
                        birthdayName = shown.birthdayName,
                        hotelWelcome = shown.welcome,
                        checkoutReminder = shown.reminder,
                        birthdayGreeting = shown.birthdayGreeting,
                    )

                    Page.Vacant -> VacantScreen(
                        content = content,
                        selectedLanguage = ui.languageCode,
                        onSelectLanguage = viewModel::selectLanguage,
                        onYouTube = onYouTube,
                        onNetflix = onNetflix,
                        onInfo = viewModel::openInfo,
                        youTubeAvailable = youTubeAvailable,
                        netflixAvailable = netflixAvailable,
                        infoAvailable = infoAvailable,
                        // The standard screen during an outage: a guest may
                        // still be in the room, so the Wi-Fi stays on it.
                        wifi = if (room.offline) content.wifi else null,
                        languageLabel = AppLanguages.find(ui.languageCode).nativeName,
                    )

                    Page.Info -> InfoScreen(
                        content = content,
                        checkOut = room.guest?.checkOut,
                        onBack = viewModel::goHome,
                    )
                }
            }
        }

        // Staff warnings (the head dev's checks), on every screen, through
        // outages and restarts, until the problem is fixed (RoomUi). English:
        // they are for IT, not the guest.
        val staffWarnings = remember(room.registerProblem, room.noIp, room.ipShared) {
            buildList {
                if (room.registerProblem) {
                    add(SETUP_WARNING to "This TV box has no Box ID in the system (not registered).")
                }
                if (room.noIp) {
                    add(NETWORK_WARNING to "This TV box has no IP address.")
                } else if (room.ipShared) {
                    add(NETWORK_WARNING to "Another TV box uses this IP address" +
                        (localIpAddress()?.let { " ($it)" } ?: "") + ".")
                }
            }
        }
        if (staffWarnings.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                staffWarnings.forEach { (label, text) ->
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(label) }
                            append(": ")
                            append(text)
                        },
                        style = CitgType.TileDetail,
                        color = CitgColors.Text,
                        modifier = Modifier
                            .clip(CitgShapes.Button)
                            .background(CitgColors.Red.copy(alpha = 0.92f))
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
        }

        notice?.let { shown ->
            LaunchedEffect(shown) {
                delay(NOTICE_MS)
                if (notice === shown) notice = null
            }
            Text(
                text = stringResource(R.string.streaming_offline, shown.appName),
                style = CitgType.Message,
                color = CitgColors.Text,
                modifier = Modifier
                    // Top centre, between the logo and the clock: clear of the
                    // buttons on every screen.
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp + 46.dp * staffWarnings.size)
                    .clip(CitgShapes.Button)
                    .background(CitgColors.Charcoal.copy(alpha = 0.95f))
                    .border(1.dp, CitgColors.Border, CitgShapes.Button)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            )
        }
    } } }
}

private const val SETUP_WARNING = "SETUP WARNING"
private const val NETWORK_WARNING = "NETWORK WARNING"

/**
 * The page on the TV. Welcome keeps its guest's name (and birthday) so it can
 * still be drawn while it fades out.
 */
private sealed interface Page {
    data class Welcome(
        val guestName: String,
        val birthday: Boolean = false,
        val birthdayName: String? = null,
        val welcome: GuestMessage? = null,
        val reminder: GuestMessage? = null,
        val birthdayGreeting: GuestMessage? = null,
    ) : Page
    data object Vacant : Page
    data object Info : Page
}

/**
 * The new page fades in on top while the old one stays put under it (every
 * page has its own solid background, so the picture never dips to black).
 *  - Hotel Info rises in a little; Back brings Welcome/Vacant down into place.
 *  - Check-in, check-out and outages (Welcome <-> Vacant) are a slower plain
 *    fade: nobody pressed anything, so the change should be calm.
 */
private fun pageTransition(from: Page, to: Page): ContentTransform {
    val ease = LinearOutSlowInEasing
    val enter = when {
        to is Page.Info -> fadeIn(tween(PAGE_MS, easing = ease)) +
            slideInVertically(tween(PAGE_MS, easing = ease)) { it / 24 }
        from is Page.Info -> fadeIn(tween(PAGE_MS, easing = ease)) +
            slideInVertically(tween(PAGE_MS, easing = ease)) { -it / 24 }
        else -> fadeIn(tween(STATE_MS))
    }
    val length = if (to is Page.Info || from is Page.Info) PAGE_MS else STATE_MS
    // Hidden under the new page by then; gone once the new one is opaque.
    val exit = fadeOut(tween(durationMillis = 1, delayMillis = length))
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = 1f,
        sizeTransform = null,
    )
}

private const val PAGE_MS = 320
private const val STATE_MS = 600

/** One "YouTube isn't available right now" note; a new one each press, so it stays up 5 s from the last press. */
private class StreamingNotice(val appName: String)

private const val NOTICE_MS = 5_000L

/**
 * False only when the box has no network connection at all. A network that
 * Android hasn't confirmed reaches the internet still counts: some hotel
 * networks block Android's check while YouTube and Netflix work fine.
 */
private fun hasNetwork(context: Context): Boolean {
    val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val network = connectivity.activeNetwork ?: return false
    val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
