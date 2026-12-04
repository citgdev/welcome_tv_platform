package com.citg.welcome.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.ui.AppLanguage
import com.citg.welcome.ui.rememberResourcesFor
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgFonts
import com.citg.welcome.ui.theme.CitgType

/**
 * The language list that opens over the Welcome screen, just above its
 * Language button. Picking happens here, without leaving Welcome:
 *  - focus starts on the language in use (ticked);
 *  - the arrows move, OK switches the whole TV at once and closes the list,
 *    so the guest sees Welcome change language behind it;
 *  - Back closes it without changing anything (the caller handles Back).
 *
 * Each language shows its own name, so a guest finds theirs without reading
 * the current one, with its name in the current language under it. The
 * heading follows the remote: on 日本語 it reads "言語を選択".
 */
@Composable
fun LanguageMenu(
    languages: List<AppLanguage>,
    currentCode: String,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { current.requestFocus() } }

    var focusedCode by remember { mutableStateOf(currentCode) }
    val uiLocale = LocalConfiguration.current.locales[0]

    Column(
        modifier = modifier
            .width(MenuWidth)
            .clip(MenuShape)
            .background(CitgColors.Charcoal.copy(alpha = 0.97f))
            .border(1.dp, CitgColors.Border, MenuShape)
            .padding(16.dp),
    ) {
        Crossfade(
            targetState = focusedCode,
            animationSpec = tween(durationMillis = 150),
            label = "languageMenuHeading",
            modifier = Modifier.padding(start = 6.dp, bottom = 12.dp),
        ) { code ->
            Text(
                text = rememberResourcesFor(code).getString(R.string.language_title),
                style = Heading.copy(localeList = LocaleList(code)),
                color = CitgColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            languages.chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { language ->
                        val isCurrent = language.code == currentCode
                        LanguageItem(
                            language = language,
                            nameInUi = language.displayName(uiLocale),
                            isCurrent = isCurrent,
                            onFocused = { focusedCode = language.code },
                            onClick = { onChoose(language.code) },
                            focusRequester = if (isCurrent) current else null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(COLUMNS - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun LanguageItem(
    language: AppLanguage,
    nameInUi: String,
    isCurrent: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        targetValue = if (focused) CitgColors.Red else CitgColors.Text.copy(alpha = 0.05f),
        label = "languageItemBackground",
    )
    // Han characters are drawn the Japanese or Chinese way depending on the
    // text's language, so each name gets its own.
    val locale = remember(language.code) { LocaleList(language.code) }

    Row(
        modifier = modifier
            .height(60.dp)
            .clip(ItemShape)
            .background(background)
            .border(
                width = 1.dp,
                color = when {
                    focused -> CitgColors.Red
                    isCurrent -> CitgColors.Red.copy(alpha = 0.7f)
                    else -> CitgColors.Border
                },
                shape = ItemShape,
            )
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = language.nativeName,
                style = ItemName.copy(localeList = locale),
                color = CitgColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Left out when it only repeats the name above ("English" in English).
            if (!nameInUi.equals(language.nativeName, ignoreCase = true)) {
                Text(
                    text = nameInUi,
                    style = CitgType.ButtonSub,
                    color = if (focused) CitgColors.OnRedSoft else CitgColors.TextHint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (focused) CitgColors.Text else CitgColors.Red),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✓",
                    style = CheckMark,
                    color = if (focused) CitgColors.Red else CitgColors.Text,
                )
            }
        }
    }
}

private const val COLUMNS = 2
private val MenuWidth = 470.dp
private val MenuShape = RoundedCornerShape(20.dp)
private val ItemShape = RoundedCornerShape(12.dp)

private val Heading = TextStyle(
    fontFamily = CitgFonts.Playfair,
    fontWeight = FontWeight.Medium,
    fontSize = 24.sp,
    lineHeight = 32.sp,
)

private val ItemName = TextStyle(
    fontFamily = CitgFonts.Inter,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
)

private val CheckMark = TextStyle(
    fontFamily = CitgFonts.Inter,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 13.sp,
)
