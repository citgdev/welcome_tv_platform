package com.citg.welcome.ui.screens.vacant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
import com.citg.welcome.data.model.Language
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropBand
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgType

/**
 * Shown when the room is vacant, and whenever the server can't confirm it is
 * occupied (plan section 7). This is the safe screen: it carries no guest data,
 * so it is also what a box falls back to when the network drops.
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
) {
    val firstButton = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstButton.requestFocus() } }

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
                .padding(end = CitgLayout.SafeHorizontal, top = CitgLayout.SafeVertical)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = CitgLayout.SafeHorizontal,
                    end = CitgLayout.SafeHorizontal,
                    bottom = 40.dp,
                )
        ) {
            Text(
                text = content.hotelName.uppercase(),
                style = CitgType.Eyebrow,
                color = CitgColors.TextSecondary,
            )

            Text(
                text = vacantHeadline(content.hotelName),
                style = CitgType.Headline,
                color = CitgColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 10.dp),
            )

            if (content.languages.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content.languages.forEach { language ->
                        LanguageChip(
                            language = language,
                            selected = language.code == selectedLanguage,
                            onClick = { onSelectLanguage(language.code) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(top = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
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
                        modifier = Modifier.weight(1f),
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
                        modifier = Modifier.weight(1f),
                    )
                    first = false
                }
                MenuButton(
                    label = stringResource(R.string.btn_info),
                    sub = stringResource(R.string.btn_info_sub),
                    glyph = "i",
                    onClick = onInfo,
                    focusRequester = if (first) firstButton else null,
                    modifier = Modifier.weight(1f),
                )
                // Keeps the row from stretching when only one or two buttons show.
                if (youTubeAvailable && netflixAvailable) {
                    Box(modifier = Modifier.weight(2f))
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(
    language: Language,
    selected: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val active = selected || focused

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(if (active) CitgColors.Red.copy(alpha = 0.30f) else CitgColors.Card)
            .border(
                width = 1.dp,
                color = if (active) CitgColors.Red else CitgColors.Border,
                shape = RoundedCornerShape(30.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(
            text = language.label,
            style = CitgType.Hint,
            color = if (active) CitgColors.Text else CitgColors.TextSecondary,
        )
    }
}

private fun vacantHeadline(hotelName: String): AnnotatedString = buildAnnotatedString {
    append("Welcome to ")
    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
        append(hotelName)
    }
}
