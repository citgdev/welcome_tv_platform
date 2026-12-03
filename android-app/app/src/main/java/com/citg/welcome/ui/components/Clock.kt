package com.citg.welcome.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgType
import com.citg.welcome.ui.theme.LocalScreenBleed
import com.citg.welcome.ui.theme.toScreenTopEnd
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Time and date, top-right on every screen: callers align it TopEnd, and on a
 * screen that isn't 16:9 it moves out to the screen's own corner.
 *
 * Ticks once a minute, not once a second: a seconds display would keep the box
 * awake redrawing for no benefit on a wall-mounted TV.
 */
@Composable
fun Clock(
    modifier: Modifier = Modifier,
    showFullDate: Boolean = true,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            // Sleep to the top of the next minute so the display flips on time.
            delay(60_000L - (System.currentTimeMillis() % 60_000L))
        }
    }

    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val dateFormat = remember {
        SimpleDateFormat(
            if (showFullDate) "EEEE, d MMMM yyyy" else "EEEE, d MMMM",
            Locale.getDefault(),
        )
    }
    val date = remember(now) { Date(now) }

    Column(
        modifier = modifier.toScreenTopEnd(LocalScreenBleed.current),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = timeFormat.format(date),
            style = CitgType.Clock,
            color = CitgColors.Text,
        )
        Text(
            text = dateFormat.format(date),
            style = CitgType.ClockDate,
            color = CitgColors.TextSecondary,
        )
    }
}

/** "Good morning" / "Good afternoon" / "Good evening" for the Welcome eyebrow. */
fun greetingFor(hour: Int): Int = when (hour) {
    in 0..11 -> com.citg.welcome.R.string.greeting_morning
    in 12..17 -> com.citg.welcome.R.string.greeting_afternoon
    else -> com.citg.welcome.R.string.greeting_evening
}
