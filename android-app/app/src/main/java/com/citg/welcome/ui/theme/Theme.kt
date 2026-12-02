package com.citg.welcome.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/** Corner radii from plan section 5. */
object CitgShapes {
    val Button = RoundedCornerShape(16.dp)
    val Card = RoundedCornerShape(24.dp)
    val SmallCard = RoundedCornerShape(18.dp)
    val PinBox = RoundedCornerShape(14.dp)
}

/** Safe margin for TV overscan: 5% of 1920x1080 (plan section 5). */
object CitgLayout {
    val SafeHorizontal = 56.dp
    val SafeVertical = 32.dp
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
        content = content,
    )
}
