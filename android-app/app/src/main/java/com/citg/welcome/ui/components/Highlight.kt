package com.citg.welcome.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Turns "Closes after *3 minutes* idle" into text with the starred part in
 * [color] and medium weight, like the `<b>` spans in screens.html. Keeps the
 * emphasis inside the string resource, so a translation can move it.
 */
fun highlight(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    text.split('*').forEachIndexed { index, part ->
        if (index % 2 == 1) {
            withStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium)) { append(part) }
        } else {
            append(part)
        }
    }
}
