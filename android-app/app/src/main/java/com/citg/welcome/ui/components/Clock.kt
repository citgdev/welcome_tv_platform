package com.citg.welcome.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgType
import com.citg.welcome.ui.theme.LocalScreenBleed
import com.citg.welcome.ui.theme.toScreenTopEnd
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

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
    /** Shown under the date, right-aligned with it (Welcome's Wi-Fi line). */
    below: @Composable () -> Unit = {},
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            // Sleep to the top of the next minute so the display flips on time.
            delay(60_000L - (System.currentTimeMillis() % 60_000L))
        }
    }

    // The guest's language (ProvideAppLanguage). English keeps the approved
    // "9:30 AM" and "Thursday, 3 December 2026"; other languages get their own
    // usual order and 12- or 24-hour clock ("9:30", "12月3日 星期四").
    val locale = LocalConfiguration.current.locales[0]
    val timeFormat = remember(locale) {
        val pattern = if (locale.language == "en") "h:mm a" else DateFormat.getBestDateTimePattern(locale, "jmm")
        SimpleDateFormat(pattern, locale)
    }
    val dateFormat = remember(locale, showFullDate) {
        val pattern = when {
            locale.language == "en" -> if (showFullDate) "EEEE, d MMMM yyyy" else "EEEE, d MMMM"
            else -> DateFormat.getBestDateTimePattern(locale, if (showFullDate) "EEEEdMMMMyyyy" else "EEEEdMMMM")
        }
        SimpleDateFormat(pattern, locale)
    }
    val date = remember(now) { Date(now) }
    // A box without a clock battery can come back from a power cut at a date
    // years ago, and with no internet it stays there. Show no time rather
    // than a wrong one; it appears within a minute of the box setting its time.
    val timeIsRight = now >= CLOCK_TRUSTED_FROM

    Column(
        modifier = modifier.toScreenTopEnd(LocalScreenBleed.current),
        horizontalAlignment = Alignment.End,
    ) {
        if (timeIsRight) {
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
        below()
    }
}

/**
 * "Good morning" / "Good afternoon" / "Good evening" (string resource) for the
 * eyebrow on Welcome and Vacant. Checks the hour once a minute, like [Clock], so
 * a screen left up all day changes greeting on time.
 */
@Composable
fun rememberGreeting(): Int {
    var hour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L - (System.currentTimeMillis() % 60_000L))
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    return greetingFor(hour)
}

/** The greeting for an hour of the day (0-23): morning to 11:59, afternoon to 17:59. */
fun greetingFor(hour: Int): Int = when (hour) {
    in 0..11 -> com.citg.welcome.R.string.greeting_morning
    in 12..17 -> com.citg.welcome.R.string.greeting_afternoon
    else -> com.citg.welcome.R.string.greeting_evening
}

/** 1 January 2026, 00:00 UTC: any earlier and the box's clock hasn't been set. */
private const val CLOCK_TRUSTED_FROM = 1_767_225_600_000L
