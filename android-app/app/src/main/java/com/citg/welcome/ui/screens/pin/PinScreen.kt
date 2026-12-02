package com.citg.welcome.ui.screens.pin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropDim
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/** What the PIN screen is currently telling the guest. */
enum class PinError { None, Wrong, Locked, Offline }

/**
 * The 4-digit gate in front of the bill (plan section 4).
 *
 * Digits come from the remote's number keys, so there is no on-screen keypad to
 * navigate. [pin] is held by the caller and cleared as soon as it is sent.
 */
@Composable
fun PinScreen(
    content: Content,
    pin: String,
    error: PinError,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.Zero, Key.NumPad0 -> { onDigit('0'); true }
                    Key.One, Key.NumPad1 -> { onDigit('1'); true }
                    Key.Two, Key.NumPad2 -> { onDigit('2'); true }
                    Key.Three, Key.NumPad3 -> { onDigit('3'); true }
                    Key.Four, Key.NumPad4 -> { onDigit('4'); true }
                    Key.Five, Key.NumPad5 -> { onDigit('5'); true }
                    Key.Six, Key.NumPad6 -> { onDigit('6'); true }
                    Key.Seven, Key.NumPad7 -> { onDigit('7'); true }
                    Key.Eight, Key.NumPad8 -> { onDigit('8'); true }
                    Key.Nine, Key.NumPad9 -> { onDigit('9'); true }
                    Key.Delete, Key.Backspace -> { onDelete(); true }
                    Key.Back, Key.Escape -> { onCancel(); true }
                    else -> false
                }
            }
    ) {
        HotelBackdropDim(content.photoUrl)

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
                .align(Alignment.Center)
                .width(760.dp)
                .clip(CitgShapes.Card)
                .background(CitgColors.Card)
                .border(1.dp, CitgColors.Border, CitgShapes.Card)
                .padding(horizontal = 60.dp, vertical = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.pin_title),
                style = CitgType.Title,
                color = CitgColors.Text,
            )

            Text(
                text = stringResource(R.string.pin_body),
                style = CitgType.Body,
                color = CitgColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp),
            )

            Row(
                modifier = Modifier.padding(top = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                repeat(PIN_LENGTH) { index ->
                    PinBox(
                        filled = index < pin.length,
                        current = index == pin.length && error != PinError.Locked,
                    )
                }
            }

            val message = when (error) {
                PinError.None -> stringResource(R.string.pin_hint)
                PinError.Wrong -> stringResource(R.string.pin_wrong)
                PinError.Locked -> stringResource(R.string.pin_locked)
                PinError.Offline -> stringResource(R.string.connecting)
            }

            Text(
                text = message,
                style = CitgType.Hint,
                color = if (error == PinError.None) CitgColors.TextHint else CitgColors.SoftRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 30.dp),
            )
        }
    }
}

@Composable
private fun PinBox(filled: Boolean, current: Boolean) {
    Box(
        modifier = Modifier
            .size(width = 84.dp, height = 100.dp)
            .clip(CitgShapes.PinBox)
            .background(CitgColors.Charcoal.copy(alpha = 0.55f))
            .border(
                width = 2.dp,
                color = when {
                    current -> CitgColors.Red
                    filled -> CitgColors.Text.copy(alpha = 0.7f)
                    else -> CitgColors.Border
                },
                shape = CitgShapes.PinBox,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (filled) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(CitgColors.Text)
            )
        }
    }
}

const val PIN_LENGTH = 4
