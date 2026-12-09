package com.citg.welcome.ui.screens.info

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.citg.welcome.R
import com.citg.welcome.data.model.InfoTile
import java.text.SimpleDateFormat
import java.util.Calendar

/**
 * The guest's own Check-out tile on Hotel Info, made from the check-out
 * Hotelogix gives for this stay (`/guest` `check_out`): the date as the value
 * and the time, when there is one, as the detail line, in the guest's
 * language. Null when there is no guest or no readable check-out, so Vacant
 * and the outage screen never show one.
 *
 * Only Hotel Info shows it: stay dates never go on Welcome.
 */
@Composable
fun rememberCheckOutTile(checkOut: String?): InfoTile? {
    val label = stringResource(R.string.info_checkout)
    val locale = LocalConfiguration.current.locales[0]
    return remember(checkOut, label, locale) {
        val parsed = checkOut?.let(::parseCheckOut) ?: return@remember null
        val datePattern = if (locale.language == "en") "EEEE, d MMMM"
            else DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        val timePattern = if (locale.language == "en") "h:mm a"
            else DateFormat.getBestDateTimePattern(locale, "jmm")
        InfoTile(
            key = label,
            value = SimpleDateFormat(datePattern, locale).format(parsed.at.time),
            detail = if (parsed.hasTime) SimpleDateFormat(timePattern, locale).format(parsed.at.time) else null,
        )
    }
}

/**
 * Hotel Info's tiles with the Check-out tile in its usual place, fourth
 * (after Dining, Pool & Gym and Spa), or last when the hotel has fewer tiles.
 */
fun withCheckOut(tiles: List<InfoTile>, checkOut: InfoTile?): List<InfoTile> =
    if (checkOut == null) tiles
    else tiles.toMutableList().apply { add(minOf(CHECK_OUT_PLACE, size), checkOut) }

private const val CHECK_OUT_PLACE = 3

internal class CheckOut(val at: Calendar, val hasTime: Boolean)

/**
 * "2026-12-07" or "2026-12-07T12:00" (seconds and a zone offset after it are
 * ignored): the hotel's own date and time, shown as given, never converted.
 */
internal fun parseCheckOut(text: String): CheckOut? {
    val match = CHECK_OUT.matchEntire(text.trim()) ?: return null
    val (year, month, day, hour, minute) = match.destructured
    val month0 = month.toInt() - 1
    if (month0 !in 0..11 || day.toInt() !in 1..31) return null
    val hasTime = hour.isNotEmpty()
    if (hasTime && (hour.toInt() > 23 || minute.toInt() > 59)) return null
    val at = Calendar.getInstance().apply {
        clear()
        isLenient = false
        set(year.toInt(), month0, day.toInt(), if (hasTime) hour.toInt() else 0, if (hasTime) minute.toInt() else 0)
    }
    return runCatching { at.timeInMillis; CheckOut(at, hasTime) }.getOrNull()
}

private val CHECK_OUT = Regex("""(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?)?""")
