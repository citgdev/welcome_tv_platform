package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.citg.welcome.R
import com.citg.welcome.ui.theme.CitgColors

/**
 * White panel in the top-left with the hotel logo, its bottom edge cut at an
 * angle — the shape from the hotel's own banner (plan section 5).
 *
 * White sits at 90% opacity so a little of the photo shows through.
 */
private val AngledCorner = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * 0.72f)   // angled cut
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun LogoCorner(
    logoUrl: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    // 250x184 on Welcome/Vacant, 200x148 on sub-screens (plan section 5).
    val width = if (compact) 200.dp else 250.dp
    val height = if (compact) 148.dp else 184.dp

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(AngledCorner)
            .background(CitgColors.LogoCorner),
        contentAlignment = Alignment.TopCenter,
    ) {
        // The real logo comes from GET /content so marketing can change it per
        // property without a new APK. The bundled copy is what shows before the
        // first fetch, and on a box that can't reach the server.
        val bundled = painterResource(R.drawable.logo_fallback)

        AsyncImage(
            model = logoUrl,
            contentDescription = null,          // decorative; the hotel name is read out elsewhere
            contentScale = ContentScale.Fit,
            placeholder = bundled,
            error = bundled,
            fallback = bundled,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (compact) 28.dp else 36.dp,
                    end = if (compact) 44.dp else 56.dp,
                    top = if (compact) 12.dp else 18.dp,
                    bottom = if (compact) 34.dp else 44.dp,
                ),
        )
    }
}
