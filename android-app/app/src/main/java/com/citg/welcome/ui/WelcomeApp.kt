package com.citg.welcome.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.citg.welcome.device.StreamingAppCleaner
import com.citg.welcome.ui.screens.bill.BillScreen
import com.citg.welcome.ui.screens.info.InfoScreen
import com.citg.welcome.ui.screens.pin.PinScreen
import com.citg.welcome.ui.screens.setup.SetupScreen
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

    // Back returns to the welcome screen; on Welcome/Vacant it does nothing,
    // because there is nowhere above the home screen to go.
    BackHandler(enabled = ui.screen != Screen.Home && ui.screen != Screen.Setup) {
        viewModel.goHome()
    }

    CitgTheme {
        when (ui.screen) {
            Screen.Setup -> SetupScreen(
                busy = ui.registering,
                failed = ui.registerFailed,
                onSubmit = viewModel::register,
            )

            Screen.Home -> {
                val guest = room.guest
                if (room.state.isOccupied && guest != null) {
                    WelcomeScreen(
                        content = room.content,
                        guestName = guest.name,
                        onBill = viewModel::openBill,
                        onYouTube = { streamingApps.launch(youTubePackage) },
                        onNetflix = { streamingApps.launch(netflixPackage) },
                        onInfo = viewModel::openInfo,
                        onLanguage = { /* language picker lives on Vacant for now */ },
                        youTubeAvailable = youTubePackage != null,
                        netflixAvailable = netflixPackage != null,
                        languageLabel = viewModel.languageLabel(),
                    )
                } else {
                    VacantScreen(
                        content = room.content,
                        selectedLanguage = ui.languageCode,
                        onSelectLanguage = viewModel::selectLanguage,
                        onYouTube = { streamingApps.launch(youTubePackage) },
                        onNetflix = { streamingApps.launch(netflixPackage) },
                        onInfo = viewModel::openInfo,
                        youTubeAvailable = youTubePackage != null,
                        netflixAvailable = netflixPackage != null,
                    )
                }
            }

            Screen.Pin -> PinScreen(
                content = room.content,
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
                        content = room.content,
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
                content = room.content,
                onBack = viewModel::goHome,
            )
        }
    }
}
