package com.barcodesaver.app.barcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BarcodeUrlUtilsTest {

    @Test
    fun `accepts valid http and https URLs`() {
        assertEquals(
            "https://barcodesaver.example/pass/VIP-2026",
            extractOpenableUrl("https://barcodesaver.example/pass/VIP-2026"),
        )
        assertEquals(
            "http://example.com/path?a=1&b=2",
            extractOpenableUrl("  http://example.com/path?a=1&b=2  "),
        )
        assertEquals(
            "https://localhost:8080/login",
            extractOpenableUrl("https://localhost:8080/login"),
        )
    }

    @Test
    fun `normalizes www prefix to https`() {
        assertEquals(
            "https://www.example.com/tickets",
            extractOpenableUrl("www.example.com/tickets"),
        )
    }

    @Test
    fun `rejects non-url text, numeric barcodes, and unsafe schemes`() {
        assertNull(extractOpenableUrl(""))
        assertNull(extractOpenableUrl("   "))
        assertNull(extractOpenableUrl("036000291452"))
        assertNull(extractOpenableUrl("WIFI:T:WPA;S:GuestNet;P:welcome2026;;"))
        assertNull(extractOpenableUrl("https://example.com/has space"))
        assertNull(extractOpenableUrl("javascript:alert(1)"))
        assertNull(extractOpenableUrl("file:///etc/passwd"))
        assertNull(extractOpenableUrl("https://invalidhost"))
    }
}
