package com.citg.welcome.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.citg.welcome.device.AdminPin
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgFonts
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType
import kotlinx.coroutines.delay

/**
 * Asks for the hotel's admin PIN before the hidden Settings open (hold OK for
 * 5 s, MainActivity), so a guest can't get into Android Settings. Digits come
 * from the pad (D-pad and OK) or the remote's number keys. Back, or a minute
 * with no key, closes it. English only: it is for IT, not the guest.
 *
 * [pinHash] null: no PIN is set on Hotel Content, so it only says so.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AdminPinPad(
    pinHash: String?,
    hotelId: Int?,
    onRight: () -> Unit,
    onClose: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var lastKeyAt by remember { mutableLongStateOf(System.nanoTime()) }
    val first = remember { FocusRequester() }
    val pinSet = !pinHash.isNullOrBlank() && hotelId != null

    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    LaunchedEffect(lastKeyAt) {
        delay(IDLE_CLOSE_MS)
        onClose()
    }

    fun lockedText() = "Too many wrong PINs. Try again in ${(AdminPin.lockedForMs() / 60_000L) + 1} min."

    fun submit() {
        if (pin.length < AdminPin.MIN_LENGTH) {
            message = "The PIN has ${AdminPin.MIN_LENGTH} to ${AdminPin.MAX_LENGTH} digits."
            return
        }
        when (AdminPin.tryPin(pinHash, hotelId, pin)) {
            AdminPin.Result.Right -> onRight()
            AdminPin.Result.Wrong -> message = "Wrong PIN."
            AdminPin.Result.Locked -> message = lockedText()
        }
        pin = ""
    }

    fun press(key: String) {
        lastKeyAt = System.nanoTime()
        if (!pinSet) return
        if (AdminPin.lockedForMs() > 0) {
            message = lockedText()
            return
        }
        when (key) {
            DELETE -> pin = pin.dropLast(1)
            DONE -> submit()
            else -> if (pin.length < AdminPin.MAX_LENGTH) {
                pin += key
                message = null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            // The screens behind are still there: keep the focus in the pad, so a
            // D-pad press can't move to a hidden button, and take it back if a
            // screen change behind (a guest arriving) grabs it.
            .onFocusChanged { if (!it.hasFocus) runCatching { first.requestFocus() } }
            .focusProperties { exit = { FocusRequester.Cancel } }
            .focusGroup()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                lastKeyAt = System.nanoTime()
                val digit = DIGIT_KEYS[event.key]
                when {
                    digit != null -> { press(digit); true }
                    event.key == Key.Backspace || event.key == Key.Delete -> { press(DELETE); true }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Design E (picked 2026-12-21): red "TV SETTINGS", a small grey "ADMIN PIN",
        // the PIN as dashes that turn into red dots, and a keypad of plain numbers
        // where only the focused key gets a red circle.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TV SETTINGS",
                style = CitgType.PanelEyebrow.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = CitgColors.Red,
            )
            Spacer(Modifier.height(10.dp))
            if (pinSet) {
                Text(
                    text = "ADMIN PIN",
                    style = CitgType.PanelEyebrow.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.em),
                    color = CitgColors.TextHint,
                )
                Spacer(Modifier.height(30.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) {
                    repeat(maxOf(pin.length, AdminPin.MIN_LENGTH)) { i ->
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            if (i < pin.length) {
                                Box(Modifier.size(20.dp).background(CitgColors.Red, CircleShape))
                            } else {
                                Box(Modifier.size(width = 32.dp, height = 3.dp).background(Color.White.copy(alpha = 0.35f)))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    KEYS.forEachIndexed { row, keys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            keys.forEachIndexed { col, key ->
                                PadKey(
                                    label = LABELS[key] ?: key,
                                    quiet = key == DELETE || key == DONE,
                                    modifier = if (row == 0 && col == 0) Modifier.focusRequester(first) else Modifier,
                                    onClick = { press(key) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                // Only a wrong or locked PIN shows a line here; the space stays so nothing jumps.
                Text(
                    text = message.orEmpty(),
                    style = CitgType.InfoSubtitle.copy(fontSize = 16.sp),
                    color = CitgColors.SoftRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(640.dp).height(24.dp),
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "No admin PIN is set",
                    style = CitgType.PanelTitle.copy(fontSize = 30.sp, lineHeight = 40.sp),
                    color = CitgColors.Text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Set one on the back office: Guest TV > Hotel Content > TV Settings PIN.",
                    style = CitgType.InfoSubtitle,
                    color = CitgColors.TextHint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(640.dp),
                )
                Spacer(Modifier.height(28.dp))
                // Something to hold focus, so the screen behind can't be used while this shows.
                CloseKey(modifier = Modifier.focusRequester(first), onClick = onClose)
            }
        }
    }
}

/** A plain number; focused, it sits in a red circle. ⌫ and OK ([quiet]) are grey. */
@Composable
private fun PadKey(label: String, quiet: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .size(56.dp)
            .background(if (focused) CitgColors.Red else Color.Transparent, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = CitgFonts.Inter,
                fontWeight = FontWeight.Normal,
                fontSize = if (label == "OK") 15.sp else 24.sp,
                letterSpacing = if (label == "OK") 0.1.em else 0.em,
            ),
            color = if (focused || !quiet) CitgColors.Text else CitgColors.TextHint,
        )
    }
}

@Composable
private fun CloseKey(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .size(width = 180.dp, height = 52.dp)
            .background(if (focused) CitgColors.Red else Color.Transparent, CitgShapes.Button)
            .border(1.dp, if (focused) CitgColors.Red else Color.White.copy(alpha = 0.12f), CitgShapes.Button)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "Close", style = CitgType.ButtonLabel.copy(fontSize = 20.sp), color = CitgColors.Text)
    }
}

private const val DELETE = "del"
private const val DONE = "ok"
private const val IDLE_CLOSE_MS = 60_000L

private val KEYS = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf(DELETE, "0", DONE),
)
private val LABELS = mapOf(DELETE to "⌫", DONE to "OK")

private val DIGIT_KEYS: Map<Key, String> = mapOf(
    Key.Zero to "0", Key.One to "1", Key.Two to "2", Key.Three to "3", Key.Four to "4",
    Key.Five to "5", Key.Six to "6", Key.Seven to "7", Key.Eight to "8", Key.Nine to "9",
    Key.NumPad0 to "0", Key.NumPad1 to "1", Key.NumPad2 to "2", Key.NumPad3 to "3", Key.NumPad4 to "4",
    Key.NumPad5 to "5", Key.NumPad6 to "6", Key.NumPad7 to "7", Key.NumPad8 to "8", Key.NumPad9 to "9",
)
