package com.barcodesaver.app.barcode

import android.graphics.Bitmap
import android.graphics.Color
import com.barcodesaver.app.data.BarcodeFormatType
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix

/**
 * Result of encoding a barcode payload into a [BitMatrix].
 */
data class EncodedBarcode(
    val matrix: BitMatrix,
    val renderedFormat: BarcodeFormatType,
    val usedFallback: Boolean,
)

/**
 * Encodes [rawValue] using [format], falling back to Code 128 or QR Code if ZXing cannot
 * encode the payload in the requested format (for example, malformed check digits or unknown format).
 */
fun encodeBarcodeMatrix(
    rawValue: String,
    format: BarcodeFormatType,
    targetWidth: Int,
    targetHeight: Int,
): EncodedBarcode? {
    if (!format.displaysBarcode || rawValue.isEmpty() || targetWidth <= 0 || targetHeight <= 0) {
        return null
    }

    val candidateFormats = buildList {
        add(format)
        if (format != BarcodeFormatType.UNKNOWN &&
            !format.isSquare2D &&
            format != BarcodeFormatType.CODE_128 &&
            format != BarcodeFormatType.PDF417
        ) {
            add(BarcodeFormatType.CODE_128)
        }
        if (format != BarcodeFormatType.QR_CODE) {
            add(BarcodeFormatType.QR_CODE)
        }
    }

    val writer = MultiFormatWriter()
    for (candidate in candidateFormats) {
        val zxingFormat = candidate.toZxingFormat() ?: continue
        val encoded = tryEncode(writer, rawValue, zxingFormat, targetWidth, targetHeight)
        if (encoded != null) {
            return EncodedBarcode(
                matrix = encoded,
                renderedFormat = candidate,
                usedFallback = candidate != format,
            )
        }
    }
    return null
}

/**
 * Returns `true` if [rawValue] is valid for [format] without falling back to another symbology.
 * [BarcodeFormatType.NONE] accepts any non-empty value because no barcode graphic is encoded.
 */
fun canEncodeFormat(rawValue: String, format: BarcodeFormatType): Boolean {
    if (rawValue.isEmpty()) return false
    if (!format.displaysBarcode) return true
    val zxingFormat = format.toZxingFormat() ?: return false
    return tryEncode(MultiFormatWriter(), rawValue, zxingFormat, targetWidth = 200, targetHeight = 200) != null
}

private fun tryEncode(
    writer: MultiFormatWriter,
    rawValue: String,
    zxingFormat: BarcodeFormat,
    targetWidth: Int,
    targetHeight: Int,
): BitMatrix? {
    val hints = buildMap<EncodeHintType, Any> {
        put(EncodeHintType.MARGIN, 1)
        if (zxingFormat == BarcodeFormat.QR_CODE ||
            zxingFormat == BarcodeFormat.AZTEC ||
            zxingFormat == BarcodeFormat.DATA_MATRIX ||
            zxingFormat == BarcodeFormat.PDF_417
        ) {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
    }
    return try {
        val width = if (isSquareFormat(zxingFormat)) minOf(targetWidth, targetHeight) else targetWidth
        val height = if (isSquareFormat(zxingFormat)) minOf(targetWidth, targetHeight) else targetHeight
        writer.encode(rawValue, zxingFormat, width, height, hints)
    } catch (_: WriterException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun isSquareFormat(format: BarcodeFormat): Boolean =
    format == BarcodeFormat.QR_CODE ||
        format == BarcodeFormat.AZTEC ||
        format == BarcodeFormat.DATA_MATRIX

/**
 * Converts a ZXing [BitMatrix] into a crisp black-on-white ARGB_8888 [Bitmap].
 */
fun BitMatrix.toBitmap(): Bitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            pixels[rowOffset + x] = if (get(x, y)) Color.BLACK else Color.WHITE
        }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
    }
}
