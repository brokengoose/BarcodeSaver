package com.barcodesaver.app.barcode

import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.ui.components.SelectableBarcodeFormats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeRendererTest {

    @Test
    fun `encodes standard 2D and 1D formats without fallback`() {
        val cases = listOf(
            BarcodeFormatType.QR_CODE to "https://example.com/qr",
            BarcodeFormatType.AZTEC to "AZTEC-PAYLOAD-123",
            BarcodeFormatType.DATA_MATRIX to "DATAMATRIX-123",
            BarcodeFormatType.PDF417 to "PDF417-BOARDING-PASS",
            BarcodeFormatType.CODE_128 to "CODE128-998877",
            BarcodeFormatType.CODE_39 to "CODE39TEST",
            BarcodeFormatType.CODE_93 to "CODE93TEST",
            BarcodeFormatType.EAN_13 to "4006381333931",
            BarcodeFormatType.UPC_A to "036000291452",
        )

        for ((format, payload) in cases) {
            val encoded = encodeBarcodeMatrix(payload, format, targetWidth = 400, targetHeight = 200)
            assertNotNull("Expected matrix for $format", encoded)
            assertEquals(format, encoded!!.renderedFormat)
            assertFalse("Did not expect fallback for valid $format", encoded.usedFallback)
            assertTrue(encoded.matrix.width > 0)
            assertTrue(encoded.matrix.height > 0)
        }
    }

    @Test
    fun `falls back gracefully when payload violates requested format`() {
        val encoded = encodeBarcodeMatrix(
            rawValue = "NOT-AN-EAN-13",
            format = BarcodeFormatType.EAN_13,
            targetWidth = 400,
            targetHeight = 200,
        )
        assertNotNull(encoded)
        assertTrue(encoded!!.usedFallback)
        assertEquals(BarcodeFormatType.CODE_128, encoded.renderedFormat)
    }

    @Test
    fun `unknown format falls back to QR code`() {
        val encoded = encodeBarcodeMatrix(
            rawValue = "Unknown format payload",
            format = BarcodeFormatType.UNKNOWN,
            targetWidth = 300,
            targetHeight = 300,
        )
        assertNotNull(encoded)
        assertTrue(encoded!!.usedFallback)
        assertEquals(BarcodeFormatType.QR_CODE, encoded.renderedFormat)
    }

    @Test
    fun `empty payload returns null`() {
        assertNull(encodeBarcodeMatrix("", BarcodeFormatType.QR_CODE, 300, 300))
    }

    @Test
    fun `canEncodeFormat validates direct format encoding without fallback`() {
        assertTrue(canEncodeFormat("9876543210", BarcodeFormatType.CODE_128))
        assertTrue(canEncodeFormat("https://example.com", BarcodeFormatType.QR_CODE))
        assertTrue(canEncodeFormat("4006381333931", BarcodeFormatType.EAN_13))
        assertTrue(canEncodeFormat("036000291452", BarcodeFormatType.UPC_A))
        assertTrue(canEncodeFormat("CODE39-123", BarcodeFormatType.CODE_39))
        assertTrue(canEncodeFormat("CODE93-123", BarcodeFormatType.CODE_93))
        assertTrue(canEncodeFormat("1234567890", BarcodeFormatType.CODABAR))

        assertFalse(canEncodeFormat("", BarcodeFormatType.CODE_128))
        assertFalse(canEncodeFormat("NOT-EAN", BarcodeFormatType.EAN_13))
        assertFalse(canEncodeFormat("12345", BarcodeFormatType.UPC_A))
        assertFalse(canEncodeFormat("https://example.com", BarcodeFormatType.UNKNOWN))
    }

    @Test
    fun `none format never renders a barcode matrix and accepts any non-empty payload`() {
        assertFalse(BarcodeFormatType.NONE.displaysBarcode)
        assertNull(BarcodeFormatType.NONE.toZxingFormat())
        assertNull(encodeBarcodeMatrix("ANY-TEXT-123", BarcodeFormatType.NONE, 400, 200))
        assertTrue(canEncodeFormat("ANY-TEXT-123", BarcodeFormatType.NONE))
        assertFalse(canEncodeFormat("", BarcodeFormatType.NONE))
    }

    @Test
    fun `selectable barcode formats include all user-selectable formats without duplicates`() {
        val expected = BarcodeFormatType.entries.filter { it != BarcodeFormatType.UNKNOWN }.toSet()
        assertEquals(expected.size, SelectableBarcodeFormats.size)
        assertEquals(expected, SelectableBarcodeFormats.toSet())
    }
}
