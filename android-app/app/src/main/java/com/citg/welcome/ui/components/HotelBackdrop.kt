package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.citg.welcome.ui.theme.CitgColors

/**
 * The hotel photo behind a screen (plan section 5).
 *
 * [Band] is the top strip used on Welcome, Vacant and Hotel Info: the photo
 * fades down into charcoal so the headline below it stays readable whatever the
 * photo looks like. PIN and Bill use [Dim], which darkens the whole frame so
 * the card on top carries the eye.
 *
 * Compose has no cheap blur below API 31, and these boxes are slow, so "blurred"
 * from the design is done with a heavy scrim instead. Same effect at 3 metres.
 */
@Composable
fun BoxScope.HotelBackdropBand(photoUrl: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.62f)
            .align(Alignment.TopCenter)
    ) {
        AsyncImage(
            model = photoUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to CitgColors.PhotoScrimTop,
                        0.25f to androidx.compose.ui.graphics.Color.Transparent,
                        0.78f to CitgColors.Charcoal.copy(alpha = 0.88f),
                        1.0f to CitgColors.Charcoal,
                    )
                )
        )
    }
}

@Composable
fun BoxScope.HotelBackdropDim(photoUrl: String?) {
    AsyncImage(
        model = photoUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CitgColors.Charcoal.copy(alpha = 0.92f))
    )
}
