package com.citg.welcome.ui.screens.bill

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.citg.welcome.R
import com.citg.welcome.data.model.Folio
import com.citg.welcome.data.model.FolioItem
import kotlinx.coroutines.delay
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * The bill's own words in the guest's language: line dates, categories and the
 * "Updated …" line. The server sends these as data (a date, a category code, a
 * time) and the app writes them out, so they follow the language like the rest
 * of the screen. Item names ("Room – Deluxe King") are hotel text and stay as
 * the hotel typed them.
 *
 * Older servers sent ready-made English ("30 Nov", "Accommodation",
 * "Updated just now"); anything the app can't read is shown as received.
 */

/** A line's date, "2026-11-30" -> "30 Nov" / "11月30日" / "30 нояб.". */
@Composable
fun billDate(raw: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(raw, locale) {
        val date = parseOrNull(raw, "yyyy-MM-dd") ?: return@remember raw
        SimpleDateFormat(shortDatePattern(locale), locale).format(date)
    }
}

/** "Room – Deluxe King · Accommodation", with the category in the guest's language. */
@Composable
fun billDescription(line: FolioItem): String {
    val category = categoryLabel(line.category)?.let { stringResource(it) } ?: line.category
    return listOf(line.description, category).filter { it.isNotBlank() }.joinToString(" · ")
}

/**
 * "Updated just now" / "Updated 5 min ago" / "Updated at 10:15", from the
 * server's `updated_at`, refreshed every 30 s while the bill is open.
 */
@Composable
fun billUpdated(folio: Folio): String {
    val updatedAt = remember(folio.updatedAt) {
        folio.updatedAt?.let { parseOrNull(it, "yyyy-MM-dd'T'HH:mm:ssXXX") }
    } ?: return folio.updatedLabel

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            now = System.currentTimeMillis()
        }
    }

    val minutes = ((now - updatedAt.time) / 60_000L).coerceAtLeast(0L)
    val locale = LocalConfiguration.current.locales[0]
    return when {
        minutes < 1 -> stringResource(R.string.bill_updated_now)
        minutes < 60 -> stringResource(R.string.bill_updated_minutes, minutes.toInt())
        else -> {
            val pattern = if (locale.language == "en") "h:mm a" else DateFormat.getBestDateTimePattern(locale, "jmm")
            stringResource(R.string.bill_updated_at, SimpleDateFormat(pattern, locale).format(updatedAt))
        }
    }
}

/** English keeps the approved "30 Nov"; other languages their own short date. */
private fun shortDatePattern(locale: Locale): String =
    if (locale.language == "en") "d MMM" else DateFormat.getBestDateTimePattern(locale, "dMMM")

private fun parseOrNull(text: String, pattern: String): Date? = try {
    SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(text.trim())
} catch (e: ParseException) {
    null
} catch (e: IllegalArgumentException) {
    null
}

/**
 * Category codes the server sends, and the English names older servers sent,
 * to the app's own text. Anything else is shown as it came.
 */
@StringRes
private fun categoryLabel(category: String): Int? = when (category.trim().lowercase(Locale.ROOT)) {
    "room", "accommodation" -> R.string.bill_cat_room
    "restaurant", "dining", "food" -> R.string.bill_cat_restaurant
    "bar", "beverage" -> R.string.bill_cat_bar
    "minibar" -> R.string.bill_cat_minibar
    "laundry" -> R.string.bill_cat_laundry
    "spa" -> R.string.bill_cat_spa
    "services", "service" -> R.string.bill_cat_services
    "tax", "taxes" -> R.string.bill_cat_tax
    "payment", "payments" -> R.string.bill_cat_payment
    "other", "misc" -> R.string.bill_cat_other
    else -> null
}
