package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import com.citg.welcome.ui.theme.LocalScreenBleed
import com.citg.welcome.ui.theme.toScreenTopStart

/**
 * White panel in the top-left with the hotel logo, its bottom edge cut at an
 * angle (plan section 5, screens.html `.panel`). White sits at 90% opacity so a
 * little of the photo shows through. It sits in the screen's own top-left
 * corner, also on a screen that isn't 16:9.
 */
private class AngledCorner(private val rightEdge: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * rightEdge)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

private val FullCorner = AngledCorner(0.72f)
private val SlimCorner = AngledCorner(0.78f)

@Composable
fun LogoCorner(
    logoUrl: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    // .panel 250x184 (logo 153x126 at 46,22); .panel.slim 200x148 (logo 119x98 at 36,14).
    Box(
        modifier = modifier
            .toScreenTopStart(LocalScreenBleed.current)
            .size(width = if (compact) 200.dp else 250.dp, height = if (compact) 148.dp else 184.dp)
            .clip(if (compact) SlimCorner else FullCorner)
            .background(CitgColors.LogoCorner),
    ) {
        // The real logo comes from GET /content so marketing can change it per
        // property without a new APK. The bundled copy shows before the first
        // fetch, and on a box that can't reach the server.
        val bundled = painterResource(R.drawable.logo_fallback)

        AsyncImage(
            model = logoUrl,
            contentDescription = null,          // decorative; the hotel name is read out elsewhere
            contentScale = ContentScale.Fit,
            placeholder = bundled,
            error = bundled,
            fallback = bundled,
            modifier = Modifier
                .offset(x = if (compact) 36.dp else 46.dp, y = if (compact) 14.dp else 22.dp)
                .size(width = if (compact) 119.dp else 153.dp, height = if (compact) 98.dp else 126.dp),
        )
    }
}
