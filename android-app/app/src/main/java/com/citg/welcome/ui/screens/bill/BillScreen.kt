package com.citg.welcome.ui.screens.bill

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.citg.welcome.R
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.Folio
import com.citg.welcome.data.model.FolioItem
import com.citg.welcome.ui.components.BackButton
import com.citg.welcome.ui.components.Clock
import com.citg.welcome.ui.components.HotelBackdropDim
import com.citg.welcome.ui.components.LogoCorner
import com.citg.welcome.ui.components.highlight
import com.citg.welcome.ui.formatPeso
import com.citg.welcome.ui.formatPesoSigned
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgLayout
import com.citg.welcome.ui.theme.CitgShapes
import com.citg.welcome.ui.theme.CitgType
import kotlinx.coroutines.launch

/** Width of the DATE column ("30 Nov" plus the gap to DESCRIPTION). */
private val DateColumn = 88.dp

/** How far one ▲/▼ press scrolls the line items. */
private const val SCROLL_STEP_PX = 140f

/**
 * OK presses this soon after the bill opens are ignored. Guests often press OK
 * after the 4th PIN digit, or hold it, and Back has the focus: without this
 * the bill would close the moment it opened.
 */
private const val OK_GUARD_MS = 1_500L

private val OkKeys = setOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter)

/**
 * The bill (plan section 4, docs/design cr-4).
 *
 * [folio] is passed in and never written to disk; leaving this screen drops it
 * (plan section 8). No room number and no stay dates — see CLAUDE.md. (The
 * design mock-up shows stay dates in the meta line; the privacy rule wins.)
 */
@Composable
fun BillScreen(
    content: Content,
    folio: Folio,
    onBack: () -> Unit,
) {
    val backButton = remember { FocusRequester() }
    val openedAt = remember { SystemClock.uptimeMillis() }
    val okPressAccepted = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { backButton.requestFocus() } }

    // Focus stays on Back; ▲ ▼ scroll the line items (plan section 4, remote keys).
    val lines = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal)
            .onPreviewKeyEvent { event ->
                if (event.key in OkKeys) {
                    // Back clicks on the key's release, so a guarded press has
                    // its release swallowed too, as has a release whose press
                    // happened on the PIN screen.
                    return@onPreviewKeyEvent when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                okPressAccepted.value = SystemClock.uptimeMillis() - openedAt >= OK_GUARD_MS
                            }
                            !okPressAccepted.value
                        }
                        KeyEventType.KeyUp -> !okPressAccepted.value.also { okPressAccepted.value = false }
                        else -> false
                    }
                }
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> { scope.launch { lines.animateScrollBy(SCROLL_STEP_PX) }; true }
                    Key.DirectionUp -> { scope.launch { lines.animateScrollBy(-SCROLL_STEP_PX) }; true }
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

        // .card.bill — at the side margin, 172 down, 780x432.
        LineItems(
            folio = folio,
            state = lines,
            modifier = Modifier
                .padding(start = CitgLayout.SafeHorizontal, top = 172.dp)
                .size(width = 780.dp, height = 432.dp),
        )

        // .card.sum — 860,172, 364x432.
        Summary(
            folio = folio,
            modifier = Modifier
                .padding(start = 860.dp, top = 172.dp)
                .size(width = 364.dp, height = 432.dp),
        )

        // .back — the ← mark and "Back", 30 from the bottom.
        BackButton(
            onClick = onBack,
            focusRequester = backButton,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = CitgLayout.SafeHorizontal, bottom = 30.dp),
        )

        Text(
            text = highlight(stringResource(R.string.bill_idle), CitgColors.SoftRed),
            style = CitgType.Hint,
            color = CitgColors.TextHint,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = CitgLayout.SafeHorizontal, bottom = 46.dp),
        )
    }
}

@Composable
private fun Card(modifier: Modifier, padding: Dp, vertical: Dp = padding, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(CitgShapes.Card)
            .background(CitgColors.Card)
            .border(1.dp, CitgColors.Border, CitgShapes.Card)
            .padding(horizontal = padding, vertical = vertical)
    ) { content() }
}

@Composable
private fun LineItems(folio: Folio, state: LazyListState, modifier: Modifier) {
    Card(modifier = modifier, padding = 36.dp, vertical = 32.dp) {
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
            style = CitgType.BillMeta,
            color = CitgColors.TextSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )

        // th — padding-bottom 10, then a 13% line.
        Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp)) {
            Text(stringResource(R.string.bill_date), style = CitgType.TableHead, color = CitgColors.TextHint, modifier = Modifier.width(DateColumn))
            Text(stringResource(R.string.bill_description), style = CitgType.TableHead, color = CitgColors.TextHint, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.bill_amount), style = CitgType.TableHead, color = CitgColors.TextHint, textAlign = TextAlign.End)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CitgColors.Border))

        LazyColumn(state = state, modifier = Modifier.weight(1f)) {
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

/** td — 12 px above and below, a 6% hairline under each row; payments in green. */
@Composable
private fun FolioRow(line: FolioItem) {
    val tint = if (line.isPayment) CitgColors.Payment else CitgColors.Text
    val description = listOf(line.description, line.category).filter { it.isNotBlank() }.joinToString(" · ")

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = line.date, style = CitgType.TableCell, color = tint, modifier = Modifier.width(DateColumn))
            Text(
                text = description,
                style = CitgType.TableCell,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 16.dp),
            )
            Text(
                text = formatPesoSigned(line.amount, line.isPayment),
                style = CitgType.TableCell,
                color = tint,
                textAlign = TextAlign.End,
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CitgColors.RowLine))
    }
}

@Composable
private fun Summary(folio: Folio, modifier: Modifier) {
    Card(modifier = modifier, padding = 28.dp) {
        SummaryRow(stringResource(R.string.bill_charges), formatPeso(folio.charges))
        SummaryRow(stringResource(R.string.bill_payments), formatPesoSigned(folio.payments, isPayment = true))

        Box(modifier = Modifier.weight(1f))

        // .due — the balance, the one thing a guest opens this screen to see.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CitgShapes.SmallCard)
                .background(CitgColors.Red)
                .padding(22.dp)
        ) {
            Text(text = stringResource(R.string.bill_balance), style = CitgType.DueLabel, color = CitgColors.OnRedSoft)
            Text(
                text = formatPeso(folio.balance),
                style = CitgType.Amount,
                color = CitgColors.Text,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = stringResource(R.string.bill_settle),
                style = CitgType.DueNote,
                color = CitgColors.OnRedSoft,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** .sum .row — label in grey, value in white, a 6% hairline below. */
@Composable
private fun SummaryRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = CitgType.TableCell, color = CitgColors.TextSecondary)
            Text(text = value, style = CitgType.TableCell.copy(fontWeight = FontWeight.Medium), color = CitgColors.Text)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CitgColors.RowLine))
    }
}
