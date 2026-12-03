package com.citg.welcome.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Headings in Playfair Display, body in Inter (plan section 5).
 *
 * The .ttf files are not in the repo. Until they are dropped into
 * `res/font/` (see android-app/FONTS.md), these fall back to the system serif and
 * sans families so the project still builds and runs.
 *
 * To switch to the real fonts, add the files and replace the two families below:
 *
 *     val Playfair = FontFamily(
 *         Font(R.font.playfair_display_medium, FontWeight.Medium),
 *         Font(R.font.playfair_display_medium_italic, FontWeight.Medium, FontStyle.Italic),
 *     )
 *     val Inter = FontFamily(
 *         Font(R.font.inter_regular, FontWeight.Normal),
 *         Font(R.font.inter_medium, FontWeight.Medium),
 *         Font(R.font.inter_semibold, FontWeight.SemiBold),
 *     )
 */
object CitgFonts {
    val Playfair: FontFamily = FontFamily.Serif
    val Inter: FontFamily = FontFamily.SansSerif
}

/**
 * Sizes are in sp at 1080p. Nothing is smaller than 24sp except the deliberate
 * hint lines, which sit above the 24px floor once scaled (plan section 5).
 */
object CitgType {

    /** "Welcome," — the non-italic half of the headline. */
    val Headline = TextStyle(
        fontFamily = CitgFonts.Playfair,
        fontWeight = FontWeight.Medium,
        fontSize = 68.sp,
        lineHeight = 76.sp,
    )

    /** The guest's name / "Crown Regency" — italic, per the approved screens. */
    val HeadlineItalic = Headline.copy(fontStyle = FontStyle.Italic)

    /** "Good evening" eyebrow above the headline. */
    val Eyebrow = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = 4.sp,
    )

    /** Screen titles on the Bill and Hotel Info screens. */
    val Title = TextStyle(
        fontFamily = CitgFonts.Playfair,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
    )

    val Body = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 36.sp,
    )

    val ButtonLabel = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
    )

    val ButtonSub = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
    )

    /** Clock in the top-right corner. */
    val Clock = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
    )

    val ClockDate = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
    )

    /** Column headers on the bill, tile keys on Hotel Info. */
    val Label = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        letterSpacing = 2.sp,
    )

    val TileValue = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
    )

    /** The balance-due figure. */
    val Amount = TextStyle(
        fontFamily = CitgFonts.Playfair,
        fontWeight = FontWeight.SemiBold,
        fontSize = 52.sp,
    )

    val Hint = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
    )
}
