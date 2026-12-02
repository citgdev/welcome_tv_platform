package com.citg.welcome.ui.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/**
 * One-time install screen (plan section 11, step "Enter the room setup code").
 *
 * Only IT sees this, on a box that has no token yet. A USB keyboard makes it
 * quick; the remote's on-screen keyboard also works.
 */
@Composable
fun SetupScreen(
    busy: Boolean,
    failed: Boolean,
    onSubmit: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { field.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(720.dp)
                .clip(CitgShapes.Card)
                .background(CitgColors.Card)
                .border(1.dp, CitgColors.Border, CitgShapes.Card)
                .padding(horizontal = 56.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.setup_title),
                style = CitgType.Title,
                color = CitgColors.Text,
            )
            Text(
                text = stringResource(R.string.setup_body),
                style = CitgType.Body,
                color = CitgColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )

            BasicTextField(
                value = code,
                onValueChange = { code = it.uppercase().take(32) },
                singleLine = true,
                enabled = !busy,
                textStyle = CitgType.TileValue.copy(
                    color = CitgColors.Text,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(CitgColors.Red),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit(code) }),
                modifier = Modifier
                    .padding(top = 32.dp)
                    .fillMaxWidth()
                    .clip(CitgShapes.Button)
                    .background(CitgColors.Charcoal.copy(alpha = 0.6f))
                    .border(2.dp, CitgColors.Red, CitgShapes.Button)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .focusRequester(field),
            )

            if (failed) {
                Text(
                    text = stringResource(R.string.setup_failed),
                    style = CitgType.Hint,
                    color = CitgColors.SoftRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            MenuButton(
                label = if (busy) stringResource(R.string.connecting) else "Register this TV",
                onClick = { if (!busy) onSubmit(code) },
                modifier = Modifier
                    .padding(top = 28.dp)
                    .width(320.dp),
            )
        }
    }
}
