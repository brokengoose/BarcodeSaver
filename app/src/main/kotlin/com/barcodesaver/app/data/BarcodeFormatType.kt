package com.barcodesaver.app.data

import com.google.mlkit.vision.barcode.common.Barcode
import com.google.zxing.BarcodeFormat
import kotlinx.serialization.Serializable

/**
 * Supported barcode and 2D matrix formats for scanning, persistence, and rendering.
 */
@Serializable
enum class BarcodeFormatType(
    val displayName: String,
    val isSquare2D: Boolean,
) {
    QR_CODE("QR Code", isSquare2D = true),
    AZTEC("Aztec", isSquare2D = true),
    DATA_MATRIX("Data Matrix", isSquare2D = true),
    PDF417("PDF417", isSquare2D = false),
    EAN_13("EAN-13", isSquare2D = false),
    EAN_8("EAN-8", isSquare2D = false),
    UPC_A("UPC-A", isSquare2D = false),
    UPC_E("UPC-E", isSquare2D = false),
    CODE_128("Code 128", isSquare2D = false),
    CODE_39("Code 39", isSquare2D = false),
    CODE_93("Code 93", isSquare2D = false),
    CODABAR("Codabar", isSquare2D = false),
    ITF("ITF", isSquare2D = false),
    NONE("None", isSquare2D = false),
    UNKNOWN("Barcode", isSquare2D = false);

    /** Returns `true` when this format renders a visual barcode graphic. */
    val displaysBarcode: Boolean
        get() = this != NONE

    /** Maps this format to its corresponding ZXing [BarcodeFormat], or null if unknown. */
    fun toZxingFormat(): BarcodeFormat? = when (this) {
        QR_CODE -> BarcodeFormat.QR_CODE
        AZTEC -> BarcodeFormat.AZTEC
        DATA_MATRIX -> BarcodeFormat.DATA_MATRIX
        PDF417 -> BarcodeFormat.PDF_417
        EAN_13 -> BarcodeFormat.EAN_13
        EAN_8 -> BarcodeFormat.EAN_8
        UPC_A -> BarcodeFormat.UPC_A
        UPC_E -> BarcodeFormat.UPC_E
        CODE_128 -> BarcodeFormat.CODE_128
        CODE_39 -> BarcodeFormat.CODE_39
        CODE_93 -> BarcodeFormat.CODE_93
        CODABAR -> BarcodeFormat.CODABAR
        ITF -> BarcodeFormat.ITF
        NONE, UNKNOWN -> null
    }

    companion object {
        /** Maps an ML Kit [Barcode] format integer constant to [BarcodeFormatType]. */
        fun fromMlKitFormat(mlKitFormat: Int): BarcodeFormatType = when (mlKitFormat) {
            Barcode.FORMAT_QR_CODE -> QR_CODE
            Barcode.FORMAT_AZTEC -> AZTEC
            Barcode.FORMAT_DATA_MATRIX -> DATA_MATRIX
            Barcode.FORMAT_PDF417 -> PDF417
            Barcode.FORMAT_EAN_13 -> EAN_13
            Barcode.FORMAT_EAN_8 -> EAN_8
            Barcode.FORMAT_UPC_A -> UPC_A
            Barcode.FORMAT_UPC_E -> UPC_E
            Barcode.FORMAT_CODE_128 -> CODE_128
            Barcode.FORMAT_CODE_39 -> CODE_39
            Barcode.FORMAT_CODE_93 -> CODE_93
            Barcode.FORMAT_CODABAR -> CODABAR
            Barcode.FORMAT_ITF -> ITF
            else -> UNKNOWN
        }
    }
}
