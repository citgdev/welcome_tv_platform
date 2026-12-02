package com.citg.welcome.ui.screens.bill

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.Folio
import com.citg.welcome.data.model.FolioItem
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropDim
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.MenuButton
import com.citg.welcome.ui.formatPeso
import com.citg.welcome.ui.formatPesoSigned
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType

/** Payments read green so a guest can see at a glance what has been settled. */
private val PaymentGreen = Color(0xFF8FD6A6)

/**
 * The bill (plan section 4).
 *
 * [folio] is passed in and never written to disk; leaving this screen drops it
 * (plan section 8). No room number and no stay dates — see CLAUDE.md.
 */
@Composable
fun BillScreen(
    content: Content,
    folio: Folio,
    onBack: () -> Unit,
) {
    val backButton = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { backButton.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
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

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(
                    start = CitgLayout.SafeHorizontal,
                    end = CitgLayout.SafeHorizontal,
                    top = 170.dp,
                    bottom = 110.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            LineItems(folio = folio, modifier = Modifier.weight(2f))
            Summary(folio = folio, modifier = Modifier.weight(1f))
        }

        MenuButton(
            label = stringResource(R.string.btn_back),
            glyph = "←",
            onClick = onBack,
            focusRequester = backButton,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = CitgLayout.SafeHorizontal, bottom = 30.dp)
                .width(230.dp),
        )

        Text(
            text = stringResource(R.string.bill_idle),
            style = CitgType.Hint,
            color = CitgColors.TextHint,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = CitgLayout.SafeHorizontal, bottom = 46.dp),
        )
    }
}

@Composable
private fun LineItems(folio: Folio, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CitgShapes.Card)
            .background(CitgColors.Card)
            .border(1.dp, CitgColors.Border, CitgShapes.Card)
            .padding(horizontal = 36.dp, vertical = 30.dp)
    ) {
        Text(
            text = stringResource(R.string.bill_title),
            style = CitgType.Title,
            color = CitgColors.Text,
        )

        // Guest name and "updated" time only. Stay dates are deliberately absent.
        Text(
            text = listOf(folio.guestName, folio.updatedLabel)
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            style = CitgType.Hint,
            color = CitgColors.TextSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 10.dp)
        ) {
            Text(
                stringResource(R.string.bill_date),
                style = CitgType.Label,
                color = CitgColors.TextHint,
                modifier = Modifier.width(140.dp),
            )
            Text(
                stringResource(R.string.bill_description),
                style = CitgType.Label,
                color = CitgColors.TextHint,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.bill_amount),
                style = CitgType.Label,
                color = CitgColors.TextHint,
                textAlign = TextAlign.End,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CitgColors.Border)
        )

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(folio.lines) { line -> FolioRow(line) }
        }

        Text(
            text = stringResource(R.string.bill_scroll),
            style = CitgType.Hint,
            color = CitgColors.TextHint,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun FolioRow(line: FolioItem) {
    val tint = if (line.isPayment) PaymentGreen else CitgColors.Text

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = line.date,
                style = CitgType.Body,
                color = tint,
                modifier = Modifier.width(140.dp),
            )
            Row(modifier = Modifier.weight(1f)) {
                Text(text = line.description, style = CitgType.Body, color = tint)
                if (line.category.isNotBlank()) {
                    Text(
                        text = " · ${line.category}",
                        style = CitgType.Hint,
                        color = if (line.isPayment) PaymentGreen else CitgColors.TextHint,
                    )
                }
            }
            Text(
                text = formatPesoSigned(line.amount, line.isPayment),
                style = CitgType.Body,
                color = tint,
                textAlign = TextAlign.End,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CitgColors.Border.copy(alpha = 0.5f))
        )
    }
}

@Composable
private fun Summary(folio: Folio, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CitgShapes.Card)
            .background(CitgColors.Card)
            .border(1.dp, CitgColors.Border, CitgShapes.Card)
            .padding(horizontal = 30.dp, vertical = 30.dp)
    ) {
        SummaryRow(stringResource(R.string.bill_charges), formatPeso(folio.charges))
        SummaryRow(
            stringResource(R.string.bill_payments),
            formatPesoSigned(folio.payments, isPayment = true),
        )

        Box(modifier = Modifier.weight(1f))

        // Balance due: the one thing a guest opens this screen to see.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CitgShapes.SmallCard)
                .background(CitgColors.Red)
                .padding(horizontal = 26.dp, vertical = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.bill_balance),
                style = CitgType.Label,
                color = CitgColors.Text.copy(alpha = 0.85f),
            )
            Text(
                text = formatPeso(folio.balance),
                style = CitgType.Amount,
                color = CitgColors.Text,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = stringResource(R.string.bill_settle),
                style = CitgType.Hint,
                color = CitgColors.Text.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = CitgType.Body, color = CitgColors.TextSecondary)
        Text(text = value, style = CitgType.Body, color = CitgColors.Text)
    }
}
