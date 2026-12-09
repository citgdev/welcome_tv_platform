package com.citg.welcome.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.runtime.withFrameNanos
import kotlin.math.floor
import kotlin.random.Random

/**
 * Confetti falling over the screen, for the guest's birthday on Welcome
 * (docs/superpowers/specs/2026-12-04-birthday-screen-design.md, mockup
 * occasions-confetti-v4.html).
 *
 * About 40 small strips in gold, brand red, soft red and white fall slowly
 * from above the top edge to below the bottom, turning one and a half times on
 * the way, each at its own speed (7.3–10.3 s), and start again. Sizes are
 * shares of the screen width: 0.55% wide, 1% tall (the mockup's 0.8% x 1.4%
 * made smaller on 2026-12-09).
 *
 * It falls for [CONFETTI_MINUTES] minutes from when it appears. After that no
 * piece starts again: those in the air finish their fall, so the screen
 * clears within about 10 s, and then the animation stops (no more frames).
 * Welcome shown again (back from Hotel Info or YouTube) starts it again.
 *
 * One Canvas: every piece is placed from a fixed seed and the time, so nothing
 * is allocated per frame. Only the drawing repeats each frame (the time is read
 * in the draw phase), never the layout. It takes no focus and draws nothing
 * but the strips.
 */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember { confettiPieces() }

    // Time since the confetti appeared, in ns. Read only inside the Canvas, so
    // a new frame redraws the Canvas without recomposing the screen around it.
    val elapsedNanos = remember { mutableLongStateOf(0L) }
    if (!LocalInspectionMode.current) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it }
            while (elapsedNanos.longValue < CONFETTI_END_NANOS) {
                withFrameNanos { elapsedNanos.longValue = it - start }
            }
        }
    }

    Canvas(modifier = modifier) {
        val seconds = elapsedNanos.longValue / 1_000_000_000.0
        if (elapsedNanos.longValue >= CONFETTI_END_NANOS) return@Canvas
        val pieceSize = Size(size.width * 0.0055f, size.width * 0.01f)
        val corner = CornerRadius(pieceSize.width * 0.15f)
        // From just above the top edge to just below the bottom one.
        val top = -pieceSize.height * 2f
        val travel = size.height + pieceSize.height * 4f

        for (piece in pieces) {
            val fall = (seconds + piece.offsetSeconds) / piece.durationSeconds
            // A fall that would start after the time is up never starts.
            val fallStart = floor(fall) * piece.durationSeconds - piece.offsetSeconds
            if (fallStart >= CONFETTI_STOP_SECONDS) continue
            val progress = (fall % 1.0).toFloat()
            val x = piece.x * size.width
            val y = top + progress * travel
            val centre = Offset(x + pieceSize.width / 2f, y + pieceSize.height / 2f)
            rotate(degrees = piece.turn * progress * 540f, pivot = centre) {
                drawRoundRect(
                    color = piece.color,
                    topLeft = Offset(x, y),
                    size = pieceSize,
                    cornerRadius = corner,
                    alpha = 0.9f,
                )
            }
        }
    }
}

private class ConfettiPiece(
    /** Where it falls, as a share of the screen width. */
    val x: Float,
    val color: Color,
    val durationSeconds: Double,
    /** Where in its fall it starts, so the screen opens already full of confetti. */
    val offsetSeconds: Double,
    /** 1 or -1: which way it turns. */
    val turn: Float,
)

private val ConfettiColors = listOf(
    Color(0xFFE3C27A), // gold
    Color(0xFFD2232A), // brand red
    Color(0xFFFF6A6F), // soft red
    Color(0xFFFFFFFF), // white
)

private const val CONFETTI_COUNT = 40

/** How long the confetti falls before it stops. */
private const val CONFETTI_MINUTES = 10
private const val CONFETTI_STOP_SECONDS = CONFETTI_MINUTES * 60.0

/** The last piece's fall (at most 10.3 s) has ended by then, so the frames stop. */
private const val CONFETTI_END_NANOS = (CONFETTI_MINUTES * 60L + 12L) * 1_000_000_000L

private fun confettiPieces(): List<ConfettiPiece> {
    val random = Random(20261209)
    return List(CONFETTI_COUNT) { i ->
        val duration = 7.3 + random.nextDouble() * 3.0
        ConfettiPiece(
            // Spread evenly across the width, each a little off its slot.
            x = ((i + random.nextFloat() * 0.8f) / CONFETTI_COUNT).coerceIn(0f, 0.99f),
            color = ConfettiColors[i % ConfettiColors.size],
            durationSeconds = duration,
            offsetSeconds = random.nextDouble() * duration,
            turn = if (random.nextBoolean()) 1f else -1f,
        )
    }
}
