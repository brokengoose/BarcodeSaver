package com.barcodesaver.app.data

import kotlinx.serialization.Serializable

/**
 * Persisted barcode entry with user-assigned label, decoded content, and format metadata.
 */
@Serializable
data class SavedBarcode(
    val id: String,
    val label: String,
    val rawValue: String,
    val displayValue: String,
    val format: BarcodeFormatType,
    val createdAtMillis: Long,
)
