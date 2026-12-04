package com.citg.welcome.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.citg.welcome.BuildConfig
import com.citg.welcome.device.StreamingAppCleaner
import com.citg.welcome.ui.screens.bill.BillScreen
import com.citg.welcome.ui.screens.info.InfoScreen
import com.citg.welcome.ui.screens.pin.PinScreen
import com.citg.welcome.ui.screens.vacant.VacantScreen
import com.citg.welcome.ui.screens.welcome.WelcomeScreen
import com.citg.welcome.ui.theme.CitgTheme

/**
 * Decides which screen is on the TV (plan section 4).
 *
 * Welcome vs Vacant is never a local choice: it follows the server's state, so
 * a box that cannot reach the server falls to Vacant and shows no guest data.
 */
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
    fun openApp(packageName: String?, website: String) {
        if (streamingApps.launch(packageName) || !BuildConfig.DEMO) return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(website)))
        } catch (e: Exception) {
            // No browser on the box: nothing to open.
        }
    }
    val onYouTube = { openApp(youTubePackage, "https://www.youtube.com/") }
    val onNetflix = { openApp(netflixPackage, "https://www.netflix.com/") }

    // Back returns to the welcome screen; on Welcome/Vacant it does nothing, because there is nowhere above the home screen to go. The handler
    // stays enabled on those screens so Back is swallowed rather than passed to
    // the system, which would drop the guest onto the bare Android launcher.
    BackHandler {
        if (ui.screen != Screen.Home) viewModel.goHome()
    }

    // Keep the soft keyboard out of the key path: the app has no text fields.
    // With a phone-style keyboard selected (Gboard on the emulator, and possibly
    // on some boxes) the keyboard takes the arrow and OK keys before the app sees
    // them, so the remote could not move between or press the buttons. Number
    // keys still reach the PIN screen either way.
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

    ProvideAppLanguage(ui.languageCode) { CitgTheme {
        when (ui.screen) {
            Screen.Home -> {
                val guest = room.guest
                if (room.state.isOccupied && guest != null) {
                    WelcomeScreen(
                        content = content,
                        guestName = guest.name,
                        onBill = viewModel::openBill,
                        onYouTube = onYouTube,
                        onNetflix = onNetflix,
                        onInfo = viewModel::openInfo,
                        languages = AppLanguages.offered(content),
                        currentLanguage = ui.languageCode,
                        onSelectLanguage = viewModel::selectLanguage,
                        youTubeAvailable = youTubeAvailable,
                        netflixAvailable = netflixAvailable,
                        languageLabel = AppLanguages.find(ui.languageCode).nativeName,
                    )
                } else {
                    VacantScreen(
                        content = content,
                        selectedLanguage = ui.languageCode,
                        onSelectLanguage = viewModel::selectLanguage,
                        onYouTube = onYouTube,
                        onNetflix = onNetflix,
                        onInfo = viewModel::openInfo,
                        youTubeAvailable = youTubeAvailable,
                        netflixAvailable = netflixAvailable,
                    )
                }
            }

            Screen.Pin -> PinScreen(
                content = content,
                pin = ui.pin,
                error = ui.pinError,
                onDigit = viewModel::onPinDigit,
                onDelete = viewModel::onPinDelete,
                onCancel = viewModel::goHome,
            )

            Screen.Bill -> {
                val folio = ui.folio
                if (folio != null) {
                    BillScreen(
                        content = content,
                        folio = folio,
                        onBack = viewModel::goHome,
                    )
                } else {
                    // Shouldn't happen, but a Bill screen with no bill must not
                    // sit there blank: bounce back rather than render nothing.
                    LaunchedEffect(Unit) { viewModel.goHome() }
                }
            }

            Screen.Info -> InfoScreen(
                content = content,
                onBack = viewModel::goHome,
            )
        }
    } }
}
