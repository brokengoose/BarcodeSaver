package com.barcodesaver.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.data.SavedBarcode
import com.barcodesaver.app.ui.main.MainScreen
import com.barcodesaver.app.ui.theme.BarcodeSaverTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBarcodes = listOf(
        SavedBarcode(
            id = "1",
            label = "Gym Membership",
            rawValue = "84210099412",
            displayValue = "84210099412",
            format = BarcodeFormatType.CODE_128,
            createdAtMillis = 1L,
        ),
        SavedBarcode(
            id = "2",
            label = "Guest Wi-Fi",
            rawValue = "WIFI:T:WPA;S:GuestNet;P:welcome2026;;",
            displayValue = "WIFI:T:WPA;S:GuestNet;P:welcome2026;;",
            format = BarcodeFormatType.QR_CODE,
            createdAtMillis = 2L,
        ),
    )

    @Test
    fun emptyStateDisplaysPromptAndScanFabTriggersCallback() {
        var scanClicked = false

        composeRule.setContent {
            BarcodeSaverTheme {
                MainScreen(
                    barcodes = emptyList(),
                    onScanClick = { scanClicked = true },
                    onBarcodeClick = {},
                    onMoveBarcode = { _, _ -> },
                    onDeleteBarcode = {},
                )
            }
        }

        composeRule.onNodeWithText("No saved barcodes yet").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Scan barcode").performClick()
        assertTrue(scanClicked)
    }

    @Test
    fun populatedListSupportsClickDeleteAndReorder() {
        var clickedId: String? = null
        var deletedId: String? = null
        var movedPair: Pair<Int, Int>? = null

        composeRule.setContent {
            BarcodeSaverTheme {
                MainScreen(
                    barcodes = sampleBarcodes,
                    onScanClick = {},
                    onBarcodeClick = { clickedId = it },
                    onMoveBarcode = { from, to -> movedPair = from to to },
                    onDeleteBarcode = { deletedId = it },
                )
            }
        }

        composeRule.onNodeWithText("Gym Membership").assertIsDisplayed().performClick()
        assertEquals("1", clickedId)

        composeRule.onNodeWithContentDescription("Reorder barcodes").performClick()
        composeRule.onNodeWithContentDescription("Move Guest Wi-Fi up").performClick()
        assertEquals(1 to 0, movedPair)
        composeRule.onNodeWithText("Done").performClick()

        composeRule.onNodeWithContentDescription("Delete Gym Membership").performClick()
        composeRule.onNodeWithText("Delete barcode?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()
        assertEquals("1", deletedId)
    }

    @Test
    fun noneFormatShowsNoBarcodeGraphicOnMainCard() {
        val noneItem = SavedBarcode(
            id = "3",
            label = "Confirmation Code",
            rawValue = "ABC-999",
            displayValue = "ABC-999",
            format = BarcodeFormatType.NONE,
            createdAtMillis = 3L,
        )

        composeRule.setContent {
            BarcodeSaverTheme {
                MainScreen(
                    barcodes = listOf(noneItem),
                    onScanClick = {},
                    onBarcodeClick = {},
                    onMoveBarcode = { _, _ -> },
                    onDeleteBarcode = {},
                )
            }
        }

        composeRule.onNodeWithText("Confirmation Code").assertIsDisplayed()
        composeRule.onNodeWithText("ABC-999").assertIsDisplayed()
        composeRule.onNodeWithText("None").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Confirmation Code None").assertDoesNotExist()
    }
}
