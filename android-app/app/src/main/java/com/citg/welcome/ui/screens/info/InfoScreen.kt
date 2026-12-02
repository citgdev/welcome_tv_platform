package com.citg.welcome.ui.screens.info

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.InfoTile
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgType

/**
 * Six tiles of hotel information (plan section 4). The content is per hotel and
 * comes from the dashboard, so nothing here is hard-coded.
 */
@Composable
fun InfoScreen(
    content: Content,
    onBack: () -> Unit,
) {
    val firstTile = remember { FocusRequester() }
    LaunchedEffect(content.infoTiles) {
        if (content.infoTiles.isNotEmpty()) runCatching { firstTile.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
    ) {
        HotelBackdropBand(content.photoUrl)

        LogoCorner(
            logoUrl = content.logoUrl,
            compact = true,
            modifier = Modifier.align(Alignment.TopStart),
        )

        Clock(
            showFullDate = false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = CitgLayout.SafeHorizontal, top = CitgLayout.SafeVertical),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = CitgLayout.SafeHorizontal,
                    end = CitgLayout.SafeHorizontal,
                    top = 170.dp,
                    bottom = 30.dp,
                )
        ) {
            Text(
                text = stringResource(R.string.info_title),
                style = CitgType.Title,
                color = CitgColors.Text,
            )
            Text(
                text = stringResource(R.string.info_subtitle),
                style = CitgType.Body,
                color = CitgColors.TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                itemsIndexed(content.infoTiles) { index, tile ->
                    InfoTile(
                        label = tile.key,
                        value = tile.value,
                        detail = tile.detail,
                        focusRequester = if (index == 0) firstTile else null,
                    )
                }
            }

            MenuButton(
                label = stringResource(R.string.btn_back),
                glyph = "←",
                onClick = onBack,
                modifier = Modifier
                    .padding(top = 18.dp)
                    .width(230.dp),
            )
        }
    }
}
