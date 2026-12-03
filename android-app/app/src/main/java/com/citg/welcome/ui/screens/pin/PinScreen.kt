package com.citg.welcome.ui.screens.pin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.ui.components.BackButton
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropDim
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.highlight
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.LocalScreenBleed
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType
import com.citg.welcome.ui.theme.toScreenTopStart

/** What the PIN screen is currently telling the guest. */
enum class PinError { None, Wrong, Locked, Offline }

/**
 * The 4-digit gate in front of the bill (plan section 4, docs/design cr-3).
 *
 * Digits come from the remote's number keys, or from the row of keys under the
 * card: tapped on a touchscreen, or picked with the arrows and OK on a remote
 * that has no number keys (many Android TV remotes don't). [pin] is held by the
 * caller and cleared as soon as it is sent.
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
    // Focus starts on the "1" key. Number keys on the remote still work from
    // there: the focused key ignores them and they reach the handler below.
    val firstKey = remember { FocusRequester() }
    val backButton = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstKey.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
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
                .padding(end = CitgLayout.SafeHorizontal, top = CitgLayout.ClockTop),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 160.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // .card.pin — 600 wide, 160 from the top, padding 44/48.
            Column(
                modifier = Modifier
                    .width(600.dp)
                    .clip(CitgShapes.Card)
                    .background(CitgColors.Card)
                    .border(1.dp, CitgColors.Border, CitgShapes.Card)
                    .padding(horizontal = 48.dp, vertical = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.pin_title),
                    style = CitgType.Title,
                    color = CitgColors.Text,
                )

                Text(
                    text = stringResource(R.string.pin_body),
                    style = CitgType.PinBody,
                    color = CitgColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )

                Row(
                    modifier = Modifier.padding(top = 32.dp, bottom = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    repeat(PIN_LENGTH) { index ->
                        PinBox(
                            filled = index < pin.length,
                            current = index == pin.length && error != PinError.Locked,
                        )
                    }
                }

                val message: AnnotatedString = when (error) {
                    PinError.None -> highlight(stringResource(R.string.pin_hint), CitgColors.SoftRed)
                    PinError.Wrong -> AnnotatedString(stringResource(R.string.pin_wrong))
                    PinError.Locked -> AnnotatedString(stringResource(R.string.pin_locked))
                    PinError.Offline -> AnnotatedString(stringResource(R.string.connecting))
                }

                Text(
                    text = message,
                    style = CitgType.Hint,
                    color = if (error == PinError.None) CitgColors.TextHint else CitgColors.SoftRed,
                    textAlign = TextAlign.Center,
                )
            }

            PinKeypad(
                onDigit = onDigit,
                onDelete = onDelete,
                firstKey = firstKey,
                backButton = backButton,
                modifier = Modifier.padding(top = 24.dp),
            )
        }

        // Back, top-left under the logo corner and level with the top of the
        // card. ▲ from any key reaches it, ▼ returns to "1".
        BackButton(
            onClick = onCancel,
            focusRequester = backButton,
            modifier = Modifier
                .align(Alignment.TopStart)
                .toScreenTopStart(LocalScreenBleed.current)
                .padding(start = CitgLayout.SafeHorizontal, top = 160.dp)
                .focusProperties { down = firstKey },
        )
    }
}

/** 1–9, 0 and delete in one row under the card: one line for the arrows to walk. */
@Composable
private fun PinKeypad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    firstKey: FocusRequester,
    backButton: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        "1234567890".forEach { digit ->
            PinKey(
                label = digit.toString(),
                onClick = { onDigit(digit) },
                focusRequester = if (digit == '1') firstKey else null,
                above = backButton,
            )
        }
        PinKey(label = "⌫", onClick = onDelete, width = 84.dp, above = backButton)
    }
}

/** One keypad key, styled like .btn: quiet when idle, brand red and raised when focused. */
@Composable
private fun PinKey(
    label: String,
    onClick: () -> Unit,
    width: Dp = 60.dp,
    focusRequester: FocusRequester? = null,
    above: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        targetValue = if (focused) CitgColors.Red else CitgColors.Card,
        label = "pinKeyBackground",
    )
    val lift by animateDpAsState(targetValue = if (focused) (-4).dp else 0.dp, label = "pinKeyLift")

    Box(
        modifier = Modifier
            .offset(y = lift)
            .size(width = width, height = 60.dp)
            .then(
                if (focused) {
                    Modifier.shadow(14.dp, CitgShapes.PinBox, ambientColor = CitgColors.Red, spotColor = CitgColors.Red)
                } else {
                    Modifier
                }
            )
            .clip(CitgShapes.PinBox)
            .background(background)
            .border(1.dp, if (focused) CitgColors.Red else CitgColors.Border, CitgShapes.PinBox)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(if (above != null) Modifier.focusProperties { up = above } else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = CitgType.ButtonLabel.copy(fontSize = 24.sp), color = CitgColors.Text)
    }
}

/** .boxes div — 72x86; .on has a light border, .cur a red one with a 5 px glow. */
@Composable
private fun PinBox(filled: Boolean, current: Boolean) {
    Box(
        modifier = Modifier
            .size(width = 72.dp, height = 86.dp)
            .drawBehind {
                if (current) {
                    // box-shadow: 0 0 0 5px rgba(210,35,42,.3) — a ring outside the box.
                    val ring = 5.dp.toPx()
                    drawRoundRect(
                        color = CitgColors.Red.copy(alpha = 0.3f),
                        topLeft = Offset(-ring / 2, -ring / 2),
                        size = Size(size.width + ring, size.height + ring),
                        cornerRadius = CornerRadius(14.dp.toPx() + ring / 2),
                        style = Stroke(width = ring),
                    )
                }
            }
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
            Text(text = "•", style = CitgType.PinDot, color = CitgColors.Text)
        }
    }
}

const val PIN_LENGTH = 4
