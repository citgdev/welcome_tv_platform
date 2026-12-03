package com.citg.welcome.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The approved palette (plan section 5).
 *
 * Red is reserved for one thing at a time: the focused button, the focused
 * tile, the current PIN box, the accent line and the balance-due box. Using it
 * anywhere else breaks the "what is selected" cue on a 3-metre-away screen.
 */
object CitgColors {
    val Charcoal = Color(0xFF0E0E10)
    val Card = Color(0xCC1C1C1F)              // #1C1C1F at 80%
    val Border = Color(0x21FFFFFF)            // white 13%

    val Red = Color(0xFFD2232A)
    val SoftRed = Color(0xFFFF6A6F)           // small labels on dark

    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFC9C9CC)
    val TextHint = Color(0xFF8D8D93)

    /** Payment lines on the bill (--good). */
    val Payment = Color(0xFF8FD6A6)

    /** Hairline between bill rows: white 6%. */
    val RowLine = Color(0x0FFFFFFF)

    /** Tiles on Hotel Info: #1C1C1F at 78%. */
    val Tile = Color(0xC71C1C1F)

    /** .eyebrow: white 75%. */
    val Eyebrow = Color(0xBFFFFFFF)

    /** Text on red (focused button, tile, balance due): white 82–85%. */
    val OnRedSoft = Color(0xD1FFFFFF)

    /** Logo corner: white at 90%. */
    val LogoCorner = Color(0xE6FFFFFF)
}
