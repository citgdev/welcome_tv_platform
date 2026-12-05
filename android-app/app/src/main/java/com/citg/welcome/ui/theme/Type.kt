package com.citg.welcome.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.citg.welcome.R

/**
 * Headings in Playfair Display, body in Inter (plan section 5).
 *
 * One static file per weight, cut from the google/fonts variable fonts (SIL
 * OFL, licences in android-app/licenses/; see android-app/FONTS.md). Static
 * files rather than the variable ones because Android did not apply the
 * variable font's weight axis to a resource font here: SemiBold came out
 * Regular. Only the weights the design uses are included.
 */
object CitgFonts {

    val Playfair: FontFamily = FontFamily(
        Font(R.font.playfair_display_medium, FontWeight.Medium),
        Font(R.font.playfair_display_medium_italic, FontWeight.Medium, FontStyle.Italic),
        Font(R.font.playfair_display_semibold, FontWeight.SemiBold),
    )

    val Inter: FontFamily = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
    )
}

/** Keeps a set line height centred on the text, like CSS line-height. */
private val CssLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

/**
 * Every size is a pixel of the 1280x720 design (see [DesignScale]), copied from
 * docs/design/screens.html. Comments name the CSS rule each style comes from.
 */
object CitgType {

    // ---- Welcome / Vacant ------------------------------------------------

    /** .eyebrow — "GOOD EVENING". */
    val Eyebrow = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.22.em,
    )

    /** h1 — "Welcome," (the guest's name is the italic half). */
    val Headline = TextStyle(
        fontFamily = CitgFonts.Playfair,
        fontWeight = FontWeight.Medium,
        fontSize = 60.sp,
        lineHeight = 63.sp,
        lineHeightStyle = CssLineHeight,
    )

    /** .msg — "We're delighted to have you with us." */
    val Message = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 27.9.sp,
        lineHeightStyle = CssLineHeight,
    )

    /** .langs div — the language chips on Vacant. */
    val Chip = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
    )

    // ---- Buttons -----------------------------------------------------------

    /** .btn — label. */
    val ButtonLabel = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
    )

    /** .btn small — the line under the label. */
    val ButtonSub = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
    )

    /** .btn .ic — the glyph in the small square. */
    val ButtonGlyph = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
    )

    // ---- Clock ---------------------------------------------------------------

    private val ClockShadow = Shadow(
        color = Color.Black.copy(alpha = 0.5f),
        offset = Offset(0f, 2f),
        blurRadius = 12f,
    )

    /** .clock b */
    val Clock = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        shadow = ClockShadow,
    )

    /** .clock span */
    val ClockDate = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        shadow = ClockShadow,
    )

    // ---- Sub-screens -------------------------------------------------------

    /** h2 — "Hotel information". */
    val Title = TextStyle(
        fontFamily = CitgFonts.Playfair,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
    )

    /** .info-title p */
    val InfoSubtitle = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
    )

    /** .tile .k — "DINING". */
    val TileKey = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 0.14.em,
    )

    /** .tile .v — "Restaurant & Bar". */
    val TileValue = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
    )

    /** Small red label over a QR panel — "WI-FI", "ORDER". */
    val PanelEyebrow = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.18.em,
    )

    /** The line next to a QR code — "Scan with your phone camera to connect". */
    val PanelTitle = TextStyle(
        fontFamily = CitgFonts.Playfair,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 34.sp,
    )

    /** Dining pop-up — one line of the tile's details ("Breakfast 6:00–10:00 AM"). */
    val DiningLine = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        lineHeightStyle = CssLineHeight,
    )

    /** .tile .d */
    val TileDetail = TextStyle(
        fontFamily = CitgFonts.Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.3.sp,
        lineHeightStyle = CssLineHeight,
    )
}
