package com.citg.welcome.ui.screens.info

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.InfoTile as InfoTileData
import com.citg.welcome.data.model.diningOrderUrl
import com.citg.welcome.ui.components.BackButton
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.InfoTile
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.qrMatrix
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
 * The Dining tile (the one staff marked as Dining) also carries the QR code to
 * the branch's ordering site, labelled "Order Food" (moved here from Welcome,
 * 2026-12-16, user). With no Dining tile or no ordering site there is none.
 *
 * A Back button sits bottom-left, for
 * touchscreens and guests who don't think of the remote's Back key (which also
 * works). The tiles are only to read and take no focus (2026-12-10), so the
 * focus sits on Back from the start.
 */
@Composable
fun InfoScreen(
    content: Content,
    checkOut: String?,
    onBack: () -> Unit,
) {
    val checkOutTile = rememberCheckOutTile(checkOut)
    val tiles = remember(content.infoTiles, checkOutTile) { withCheckOut(content.infoTiles, checkOutTile) }
    val orderUrl = content.diningOrderUrl
    val orderQr = remember(orderUrl) { orderUrl?.let { runCatching { qrMatrix(it) }.getOrNull() } }
    val orderLabel = stringResource(R.string.dining_order)
    val backButton = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { backButton.requestFocus() }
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
            rows.forEach { row ->
                // As tall as its tallest tile, so a tile with a two-line detail
                // doesn't leave the others in its row short.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.height(IntrinsicSize.Min),
                ) {
                    row.forEach { tile ->
                        InfoTile(
                            label = tile.key,
                            value = tile.value,
                            detail = tile.detail,
                            qr = orderQr?.takeIf { tile.role == InfoTileData.ROLE_DINING },
                            qrLabel = orderLabel,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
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
