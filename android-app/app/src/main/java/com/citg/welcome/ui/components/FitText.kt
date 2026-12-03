package com.citg.welcome.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.isSpecified
import androidx.tv.material3.Text
import kotlin.math.roundToInt

/**
 * One line of text that shrinks until it fits its width, for headlines with a
 * guest's name in them (plan section 5: "Long names shrink to fit on one
 * line"). It never draws the oversized attempts, so there is no flicker.
 *
 * The line takes exactly the style's line height, with the glyphs centred on
 * it, as a CSS line box does. Without that, a line height smaller than the
 * font's own height (the headline: 63 px for a 60 px Playfair) was ignored on
 * the TV and the line stood about 18 px taller than in the design, pushing the
 * eyebrow above it too high.
 */
@Composable
fun FitText(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minScale: Float = 0.5f,
) {
    var scale by remember(text, style) { mutableStateOf(1f) }
    var settled by remember(text, style) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        style = style.copy(
            fontSize = style.fontSize * scale,
            lineHeight = style.lineHeight * scale,
        ),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if (result.didOverflowWidth && scale > minScale) {
                scale = (scale * 0.92f).coerceAtLeast(minScale)
            } else {
                settled = true
            }
        },
        modifier = modifier
            .layout { measurable, constraints ->
                val line = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                val box = if (style.lineHeight.isSpecified) {
                    (style.lineHeight.toPx() * scale).roundToInt()
                } else {
                    line.height
                }
                layout(line.width, box) { line.place(0, (box - line.height) / 2) }
            }
            .drawWithContent { if (settled) drawContent() },
    )
}
