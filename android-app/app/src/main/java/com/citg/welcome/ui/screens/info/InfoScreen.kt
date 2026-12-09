package com.citg.welcome.ui.screens.info

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.ui.components.BackButton
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.InfoTile
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgType

/**
 * Six tiles of hotel information (plan section 4, docs/design cr-5). The
 * content is per hotel and comes from the dashboard, so nothing here is
 * hard-coded.
 *
 * The guest's own Check-out tile (from [checkOut], the stay's check-out from
 * Hotelogix) goes in fourth place; with no guest there is none.
 *
 * A Back button sits bottom-left, for
 * touchscreens and guests who don't think of the remote's Back key (which also
 * works). Focus starts on the first tile, or on Back if the hotel has no tiles.
 */
@Composable
fun InfoScreen(
    content: Content,
    checkOut: String?,
    onBack: () -> Unit,
) {
    val checkOutTile = rememberCheckOutTile(checkOut)
    val tiles = remember(content.infoTiles, checkOutTile) { withCheckOut(content.infoTiles, checkOutTile) }
    val firstTile = remember { FocusRequester() }
    val backButton = remember { FocusRequester() }
    LaunchedEffect(tiles.isEmpty()) {
        runCatching {
            if (tiles.isEmpty()) backButton.requestFocus() else firstTile.requestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
    ) {
        HotelBackdropBand(content.photoUrl, content.hotelId, height = 300.dp)

        LogoCorner(
            logoUrl = content.logoUrl,
            compact = true,
            modifier = Modifier.align(Alignment.TopStart),
        )

        Clock(
            showFullDate = false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = CitgLayout.SafeHorizontal, top = CitgLayout.ClockTop),
        )

        // .info-title — 64,178.
        Column(modifier = Modifier.padding(start = CitgLayout.SafeHorizontal, top = 178.dp)) {
            Text(
                text = stringResource(R.string.info_title),
                style = CitgType.Title,
                color = CitgColors.Text,
            )
            Text(
                text = stringResource(R.string.info_subtitle),
                style = CitgType.InfoSubtitle,
                color = CitgColors.TextSecondary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        // .grid — 270 from the top, three columns, 18 apart.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CitgLayout.SafeHorizontal, end = CitgLayout.SafeHorizontal, top = 270.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val rows = tiles.chunked(3)
            rows.forEachIndexed { rowIndex, row ->
                // Down from any tile on the last row goes to Back, which sits
                // under the first column only.
                val downToBack = if (rowIndex == rows.lastIndex) {
                    Modifier.focusProperties { down = backButton }
                } else {
                    Modifier
                }
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    row.forEachIndexed { columnIndex, tile ->
                        InfoTile(
                            label = tile.key,
                            value = tile.value,
                            detail = tile.detail,
                            focusRequester = if (rowIndex == 0 && columnIndex == 0) firstTile else null,
                            modifier = Modifier.weight(1f).then(downToBack),
                        )
                    }
                    // Keep a short last row on the same column widths.
                    repeat(3 - row.size) { Box(modifier = Modifier.weight(1f)) }
                }
            }
        }

        // Bottom-left, 30 from the bottom.
        BackButton(
            onClick = onBack,
            focusRequester = backButton,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = CitgLayout.SafeHorizontal, bottom = 30.dp),
        )
    }
}
