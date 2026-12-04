package com.barcodesaver.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.barcodesaver.app.barcode.encodeBarcodeMatrix
import com.barcodesaver.app.barcode.toBitmap
import com.barcodesaver.app.data.BarcodeFormatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a crisp, scannable barcode or QR code inside a white quiet-zone container.
 */
@Composable
fun BarcodeGraphic(
    rawValue: String,
    format: BarcodeFormatType,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isThumbnail: Boolean = false,
) {
    val targetWidth = if (isThumbnail) 320 else 900
    val targetHeight = when {
        format.isSquare2D && isThumbnail -> 320
        format.isSquare2D -> 900
        isThumbnail -> 160
        else -> 360
    }

    val rendered by produceState<Pair<ImageBitmap, BarcodeFormatType>?>(
        initialValue = null,
        rawValue,
        format,
        targetWidth,
        targetHeight,
    ) {
        value = withContext(Dispatchers.Default) {
            val encoded = encodeBarcodeMatrix(
                rawValue = rawValue,
                format = format,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
            )
            encoded?.let { it.matrix.toBitmap().asImageBitmap() to it.renderedFormat }
        }
    }

    val cornerRadius = if (isThumbnail) 12.dp else 20.dp
    val quietPadding = if (isThumbnail) 8.dp else 16.dp

    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(cornerRadius),
        tonalElevation = 0.dp,
        shadowElevation = if (isThumbnail) 1.dp else 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(quietPadding),
            contentAlignment = Alignment.Center,
        ) {
            val pair = rendered
            if (pair != null) {
                val (bitmap, renderedFormat) = pair
                val aspectModifier = if (renderedFormat.isSquare2D) {
                    Modifier.aspectRatio(1f, matchHeightConstraintsFirst = false)
                } else {
                    Modifier
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    modifier = aspectModifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxSize(0.5f),
                )
            }
        }
    }
}
