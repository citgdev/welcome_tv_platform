package com.citg.welcome.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/** Corner radii from screens.html (plan section 5: buttons 16, cards 18–24). */
object CitgShapes {
    val Button = RoundedCornerShape(16.dp)      // .btn
    val Card = RoundedCornerShape(22.dp)        // .card (PIN, bill, summary)
    val SmallCard = RoundedCornerShape(18.dp)   // .tile, .due
    val PinBox = RoundedCornerShape(14.dp)      // .boxes div
    val Chip = RoundedCornerShape(30.dp)        // .langs div
    val Glyph = RoundedCornerShape(12.dp)       // .btn .ic
}

/**
 * Screen edges, in design pixels (see [DesignScale]). The approved screen
 * images (cr-1 to cr-5) keep 56 px from each side; screens.html still says 64,
 * and the images win. Either sits inside the overscan-safe area.
 */
object CitgLayout {
    val SafeHorizontal = 56.dp
    val ClockTop = 40.dp
}

@Composable
fun CitgTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = CitgColors.Red,
            onPrimary = CitgColors.Text,
            background = CitgColors.Charcoal,
            onBackground = CitgColors.Text,
            surface = CitgColors.Charcoal,
            onSurface = CitgColors.Text,
        ),
    ) {
        DesignScale(content)
    }
}
