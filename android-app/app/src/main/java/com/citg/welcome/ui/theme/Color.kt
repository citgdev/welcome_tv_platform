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

    /** Logo corner: white at 90%. */
    val LogoCorner = Color(0xE6FFFFFF)

    /** Darkens the hotel photo so white text stays readable over it. */
    val PhotoScrimTop = Color(0x80000000)
    val PhotoScrimBottom = Charcoal
}
