package com.citg.welcome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * A QR code a phone camera reads from across the room: black modules on
 * white with a quiet zone, which cameras need. Used for the guest Wi-Fi on
 * Welcome and Vacant, and for Order Food in Hotel Info's Dining tile.
 */
@Composable
fun QrCode(matrix: BitMatrix, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            // Corner 14 at the Wi-Fi pop-up's 300, in proportion at other sizes.
            .clip(RoundedCornerShape(size * (14f / 300f)))
            .background(Color.White)
            .padding(size / 16)
            .drawWithCache {
                val cell = this.size.width / matrix.width
                val path = Path()
                for (y in 0 until matrix.height) {
                    for (x in 0 until matrix.width) {
                        if (matrix[x, y]) {
                            // A hair wider than a cell, so no seams show between modules.
                            path.addRect(Rect(x * cell, y * cell, (x + 1) * cell + 0.5f, (y + 1) * cell + 0.5f))
                        }
                    }
                }
                onDrawBehind { drawPath(path, Color.Black) }
            }
    )
}

/** Encodes [text] (UTF-8, error correction M, no margin: [QrCode] draws its own). */
fun qrMatrix(text: String): BitMatrix {
    val hints = mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.MARGIN to 0,
    )
    return QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
}
