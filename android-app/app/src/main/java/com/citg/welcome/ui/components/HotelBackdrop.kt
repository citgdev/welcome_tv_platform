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
 * The photo built into the app: shown when the box has no hotel photo of its
 * own (it has never reached the server) or can't load the one it has.
 */
private val StandardPhoto = R.drawable.photo_fallback

/**
 * The hotel photo as a top band (screens.html `.photo`): Welcome and Vacant use
 * 426 px, Hotel Info 300 px. It fades into charcoal so the headline below stays
 * readable whatever the photo looks like. On a screen wider (or taller) than
 * 16:9 it reaches the screen's edges, past the centred design.
 */
@Composable
fun BoxScope.HotelBackdropBand(photoUrl: String?, height: Dp = 426.dp) {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(height)
            .bleedToScreen(LocalScreenBleed.current, bottom = false)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(photoUrl ?: StandardPhoto)
                .error(StandardPhoto)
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

/**
 * The whole photo, blurred and darkened, behind PIN and Bill (screens.html
 * `.blur`, an 18 px blur).
 *
 * The blur comes from loading the photo tiny (80x45) and stretching it to the
 * screen with smooth filtering, which looks the same as an 18 px blur once
 * the dark overlay is on top. Modifier.blur would only work on Android 12 and
 * newer, and most boxes (and the Android 11 emulator) are older.
 *
 * Covers the whole screen, past the centred design on a screen that isn't 16:9.
 */
@Composable
fun BoxScope.HotelBackdropDim(photoUrl: String?) {
    val bleed = LocalScreenBleed.current
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(photoUrl ?: StandardPhoto)
            .error(StandardPhoto)
            .size(80, 45)
            // Exact, or Coil hands back the full-size copy it already holds
            // from the Welcome screen and nothing gets blurred.
            .precision(Precision.EXACT)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        colorFilter = PhotoTone,
        filterQuality = FilterQuality.High,
        modifier = Modifier.fillMaxSize().bleedToScreen(bleed),
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .bleedToScreen(bleed)
            .background(
                Brush.verticalGradient(
                    0f to CitgColors.Charcoal.copy(alpha = 0.84f),
                    1f to CitgColors.Charcoal.copy(alpha = 0.94f),
                )
            )
    )
}
