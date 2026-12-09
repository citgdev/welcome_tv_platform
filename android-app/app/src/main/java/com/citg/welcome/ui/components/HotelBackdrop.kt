package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.citg.welcome.R
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.LocalScreenBleed
import com.citg.welcome.ui.theme.bleedToScreen

/**
 * Shows the top of the photo. The approved images (cr-1, cr-2, cr-5) crop
 * almost nothing off the top (screens.html says 20% down; the images win), so
 * a hotel frames its shot in the photo file itself: whatever is at the top of
 * a 16:9 hotel.webp is what guests see behind the clock.
 */
private val PhotoFocus = BiasAlignment(horizontalBias = 0f, verticalBias = -1f)

/**
 * The photo's tone in the approved images: about 57% as bright and a little
 * less saturated than the raw shot. It keeps the white clock and date
 * readable over a bright sky, whatever photo a hotel uploads.
 */
private val PhotoTone = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.8f)
        timesAssign(ColorMatrix().apply { setToScale(0.57f, 0.57f, 0.57f, 1f) })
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
 * The hotel photo as a top band (screens.html `.photo`): Welcome and Vacant use
 * 426 px, Hotel Info 300 px. It fades into charcoal so the headline below stays
 * readable whatever the photo looks like. On a screen wider (or taller) than
 * 16:9 it reaches the screen's edges, past the centred design.
 */
@Composable
fun BoxScope.HotelBackdropBand(photoUrl: String?, hotelId: Int?, height: Dp = 426.dp) {
    val builtIn = builtInPhoto(hotelId)
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(height)
            .bleedToScreen(LocalScreenBleed.current, bottom = false)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(photoUrl ?: builtIn)
                .error(builtIn)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = PhotoFocus,
            colorFilter = PhotoTone,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to CitgColors.Charcoal.copy(alpha = 0.50f),
                        0.22f to CitgColors.Charcoal.copy(alpha = 0.05f),
                        0.45f to CitgColors.Charcoal.copy(alpha = 0.20f),
                        0.80f to CitgColors.Charcoal.copy(alpha = 0.88f),
                        1.00f to CitgColors.Charcoal,
                    )
                )
        )
    }
}

