package com.barcodesaver.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.data.SavedBarcode
import com.barcodesaver.app.ui.detail.BarcodeDetailScreen
import com.barcodesaver.app.ui.theme.BarcodeSaverTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BarcodeDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBarcode = SavedBarcode(
        id = "detail-1",
        label = "Library Card",
        rawValue = "LIB987654",
        displayValue = "LIB987654",
        format = BarcodeFormatType.CODE_128,
        createdAtMillis = 1L,
    )

    @Test
    fun editDialogValidatesFormatsAsynchronouslyAndSupportsCode93() {
        var editedResult: Pair<String, BarcodeFormatType>? = null

        composeRule.setContent {
            BarcodeSaverTheme {
                BarcodeDetailScreen(
                    barcode = sampleBarcode,
                    onBack = {},
                    onEdit = { label, format -> editedResult = label to format },
                    onDelete = {},
                    foldGeometry = null,
                )
            }
        }

        composeRule.onNodeWithText("LIB987654").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Edit barcode").performClick()
        composeRule.onNodeWithText("Edit barcode").assertIsDisplayed()

        // Switch to an invalid format for alphanumeric payload (EAN-13) and verify Save disables
        composeRule.onNodeWithText("Barcode format").performClick()
        composeRule.onNodeWithText("EAN-13").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithText("EAN-13", substring = true).assertIsDisplayed()
                composeRule.onNodeWithText("Save").assertIsNotEnabled()
            }.isSuccess
        }

        // Switch to Code 93 (valid for LIB987654) and update label
        composeRule.onNodeWithText("Barcode format").performClick()
        composeRule.onNodeWithText("Code 93").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithText("Save").assertIsEnabled()
            }.isSuccess
        }

        composeRule.onNodeWithText("Name or label").performTextClearance()
        composeRule.onNodeWithText("Name or label").performTextInput("City Library")
        composeRule.onNodeWithText("Save").performClick()

        assertEquals("City Library" to BarcodeFormatType.CODE_93, editedResult)
    }

    @Test
    fun deleteDialogConfirmsDeletion() {
        var deleted = false

        composeRule.setContent {
            BarcodeSaverTheme {
                BarcodeDetailScreen(
                    barcode = sampleBarcode,
                    onBack = {},
                    onEdit = { _, _ -> },
                    onDelete = { deleted = true },
                    foldGeometry = null,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Delete barcode").performClick()
        composeRule.onNodeWithText("Delete barcode?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()
        assertTrue(deleted)
    }

    @Test
    fun noneFormatShowsNoBarcodeGraphicOnDetailScreen() {
        val noneBarcode = SavedBarcode(
            id = "detail-none",
            label = "Confirmation Code",
            rawValue = "ABC-999",
            displayValue = "ABC-999",
            format = BarcodeFormatType.NONE,
            createdAtMillis = 2L,
        )

        composeRule.setContent {
            BarcodeSaverTheme {
                BarcodeDetailScreen(
                    barcode = noneBarcode,
                    onBack = {},
                    onEdit = { _, _ -> },
                    onDelete = {},
                    foldGeometry = null,
                )
            }
        }

        composeRule.onNodeWithText("ABC-999").assertIsDisplayed()
        composeRule.onNodeWithText("None").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Confirmation Code None").assertDoesNotExist()
    }
}
