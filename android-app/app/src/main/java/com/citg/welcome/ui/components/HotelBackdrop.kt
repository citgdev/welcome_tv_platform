package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.citg.welcome.R
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.DESIGN_HEIGHT
import com.citg.welcome.ui.theme.LocalScreenBleed
import com.citg.welcome.ui.theme.bleedToScreen

/**
 * The photo's tone: about 80% as bright and a little less saturated than the
 * raw shot (57% in the approved images; made lighter 2026-12-18). It keeps
 * the white clock and date readable over a bright sky, whatever photo a hotel
 * uploads.
 */
const val STANDARD_PHOTO_BRIGHTNESS = 0.80f

/** Welcome's photo: full brightness, a little lighter than the other screens (2026-12-10, 2026-12-18). */
const val WELCOME_PHOTO_BRIGHTNESS = 1.00f

private fun photoTone(brightness: Float) = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.8f)
        timesAssign(ColorMatrix().apply { setToScale(brightness, brightness, brightness, 1f) })
    }
)

/**
 * The photo built into the app: shown when the hotel has no photo uploaded on
 * Hotel Content (no photo_url), when the box has never reached the server, or
 * when it can't load the uploaded one.
 */
private val StandardPhoto = R.drawable.photo_fallback

/**
 * Branches with their own built-in photo, by hotel ID ([Content.hotelId], the
 * branch's ID in the dining system); every other branch, CRHT (85) included,
 * gets [StandardPhoto] (Crown Regency Hotel & Towers, Cebu). The logo is the
 * same for every branch.
 */
private val BranchPhotos: Map<Int, Int> = mapOf(
    // Makati: the lit building on its night sky, placed on the right of a
    // 16:9 frame so the logo and the welcome text keep the dark side.
    MAKATI_HOTEL_ID to R.drawable.photo_makati,
)

/**
 * Crown Regency Hotel Makati's hotel ID: its branch ID in the dining system
 * (M_Branch 87, code CRHM; Manila and Makati are one branch).
 */
private const val MAKATI_HOTEL_ID = 87

/** The built-in photo for this branch. */
private fun builtInPhoto(hotelId: Int?): Int =
    hotelId?.takeIf { it > 0 }?.let(BranchPhotos::get) ?: StandardPhoto

/**
 * The hotel photo as a top band (screens.html `.photo`): Hotel Info uses 300 px.
 * It fades into charcoal so the headline below stays readable whatever the
 * photo looks like. On a screen wider (or taller) than 16:9 it reaches the
 * screen's edges, past the centred design.
 *
 * [fullScreen] (Welcome and Vacant, 2026-12-10): the photo fills the whole
 * screen instead. The fade then darkens it behind the text and the buttons.
 *
 * The photo is never cropped (2026-12-16; uploaded 3:2 camera photos looked
 * zoomed in): [WholePhoto] shows all of it, as large as the screen allows. The
 * band is the top of that same full-screen picture, so Hotel Info shows the
 * photo at the same size as Welcome. A 16:9 photo, like the built-in ones,
 * fills the screen exactly and looks as before.
 */
@Composable
fun BoxScope.HotelBackdropBand(
    photoUrl: String?,
    hotelId: Int?,
    height: Dp = 426.dp,
    brightness: Float = STANDARD_PHOTO_BRIGHTNESS,
    fullScreen: Boolean = false,
) {
    val builtIn = builtInPhoto(hotelId)
    val bleed = LocalScreenBleed.current
    // The whole screen's height, past the centred design on a screen taller than 16:9.
    val screenHeight = DESIGN_HEIGHT.dp + bleed.vertical * 2
    Box(
        modifier = if (fullScreen) {
            Modifier.fillMaxSize().bleedToScreen(bleed, bottom = true)
        } else {
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(height)
                .bleedToScreen(bleed, bottom = false)
                .clipToBounds()
        }
    ) {
        WholePhoto(
            data = photoUrl ?: builtIn,
            fallback = builtIn,
            brightness = brightness,
            // A screen-sized picture; the band shows its top part.
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .height(screenHeight),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (fullScreen) FullScreenFade else BandFade)
        )
    }
}

/**
 * The whole photo, as large as fits [modifier]'s area, centred. Where the
 * photo's shape leaves room (a 3:2 or 4:3 photo on a 16:9 TV), a soft, darker,
 * blurred copy of it fills the sides, and the photo's edges fade into it, so
 * there are no black bars.
 */
@Composable
private fun WholePhoto(data: Any, fallback: Int, brightness: Float, modifier: Modifier) {
    val context = LocalContext.current
    val tone = remember(brightness) { photoTone(brightness) }
    val fillTone = remember(brightness) { photoTone(brightness * FILL_DIMMING) }
    // The photo's width / height, once it has loaded; null until then.
    var ratio by remember(data) { mutableStateOf<Float?>(null) }
    Box(modifier) {
        // A tiny copy stretched over the whole area: bilinear scaling turns it
        // into a soft blur (Modifier.blur needs Android 12; the boxes are 9).
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(data)
                .error(fallback)
                .size(FILL_WIDTH_PX, FILL_HEIGHT_PX)
                .precision(Precision.EXACT)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = fillTone,
            filterQuality = FilterQuality.Low,
            modifier = Modifier.fillMaxSize(),
        )
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(data)
                .error(fallback)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center,
            colorFilter = tone,
            onState = { state ->
                val size = state.painter?.intrinsicSize
                if (size != null && size.isSpecified && size.width > 0f && size.height > 0f) {
                    ratio = size.width / size.height
                }
            },
            modifier = Modifier.fillMaxSize().fadeEdges(ratio),
        )
    }
}

/** How much darker the blurred fill is than the photo, so the photo stands out. */
private const val FILL_DIMMING = 0.6f

/** The blurred fill's decoded size: small enough to blur when stretched. */
private const val FILL_WIDTH_PX = 32
private const val FILL_HEIGHT_PX = 18

/** How far into the photo its edges fade into the fill: 6% of its width or height. */
private const val EDGE_FADE = 0.06f

/**
 * Fades the edges of a [ContentScale.Fit] photo of this [ratio] (width /
 * height) to transparent where it doesn't reach the area's edges, so it melts
 * into the blurred fill behind. Nothing changes when it fills the area.
 */
private fun Modifier.fadeEdges(ratio: Float?): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (ratio == null || size.width <= 0f || size.height <= 0f) return@drawWithContent
        val areaRatio = size.width / size.height
        val keep = Color.Black
        val gone = Color.Transparent
        when {
            // Narrower than the area: bands left and right.
            ratio < areaRatio * 0.99f -> {
                val width = size.height * ratio
                val left = (size.width - width) / 2f
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to gone, EDGE_FADE to keep, 1f - EDGE_FADE to keep, 1f to gone,
                        startX = left, endX = left + width,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            // Wider than the area: bands above and below.
            ratio > areaRatio * 1.01f -> {
                val height = size.width / ratio
                val top = (size.height - height) / 2f
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to gone, EDGE_FADE to keep, 1f - EDGE_FADE to keep, 1f to gone,
                        startY = top, endY = top + height,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }

/** The band's fade: clear at the top, solid charcoal at its bottom edge. */
private val BandFade = Brush.verticalGradient(
    0.00f to CitgColors.Charcoal.copy(alpha = 0.50f),
    0.22f to CitgColors.Charcoal.copy(alpha = 0.05f),
    0.45f to CitgColors.Charcoal.copy(alpha = 0.20f),
    0.80f to CitgColors.Charcoal.copy(alpha = 0.88f),
    1.00f to CitgColors.Charcoal,
)

/**
 * The full-screen fade: like the band's over the top 40% of the screen, then
 * dark enough behind the welcome text (from about 53% down) and the buttons
 * for white text, while the rest of the photo still shows through. Lighter
 * since 2026-12-18, so more of the photo shows; the text and button part a
 * little darker again the same day (asked).
 */
private val FullScreenFade = Brush.verticalGradient(
    0.00f to CitgColors.Charcoal.copy(alpha = 0.40f),
    0.13f to CitgColors.Charcoal.copy(alpha = 0.00f),
    0.30f to CitgColors.Charcoal.copy(alpha = 0.10f),
    0.48f to CitgColors.Charcoal.copy(alpha = 0.62f),
    0.60f to CitgColors.Charcoal.copy(alpha = 0.75f),
    1.00f to CitgColors.Charcoal.copy(alpha = 0.85f),
)
