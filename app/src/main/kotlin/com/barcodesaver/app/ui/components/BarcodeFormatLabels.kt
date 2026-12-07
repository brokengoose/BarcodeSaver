package com.barcodesaver.app.ui.components

import androidx.annotation.StringRes
import com.barcodesaver.app.R
import com.barcodesaver.app.data.BarcodeFormatType

/** Returns the localized string resource ID for this [BarcodeFormatType]. */
@StringRes
fun BarcodeFormatType.labelResId(): Int = when (this) {
    BarcodeFormatType.QR_CODE -> R.string.format_qr_code
    BarcodeFormatType.AZTEC -> R.string.format_aztec
    BarcodeFormatType.DATA_MATRIX -> R.string.format_data_matrix
    BarcodeFormatType.PDF417 -> R.string.format_pdf417
    BarcodeFormatType.EAN_13 -> R.string.format_ean_13
    BarcodeFormatType.EAN_8 -> R.string.format_ean_8
    BarcodeFormatType.UPC_A -> R.string.format_upc_a
    BarcodeFormatType.UPC_E -> R.string.format_upc_e
    BarcodeFormatType.CODE_128 -> R.string.format_code_128
    BarcodeFormatType.CODE_39 -> R.string.format_code_39
    BarcodeFormatType.CODE_93 -> R.string.format_code_93
    BarcodeFormatType.CODABAR -> R.string.format_codabar
    BarcodeFormatType.ITF -> R.string.format_itf
    BarcodeFormatType.NONE -> R.string.format_none
    BarcodeFormatType.UNKNOWN -> R.string.format_unknown
}
