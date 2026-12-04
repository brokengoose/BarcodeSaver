package com.barcodesaver.app.data

import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class FileBarcodeRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `adds persists renames and deletes barcodes across repository instances`() = runTest {
        val storageFile = File(tempFolder.root, "saved_barcodes.json")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        val repo1 = FileBarcodeRepository(storageFile, dispatcher)
        assertTrue(repo1.barcodes.value.isEmpty())

        val first = repo1.addBarcode(
            label = "  Library Card  ",
            rawValue = "LIB-123456",
            displayValue = "LIB-123456",
            format = BarcodeFormatType.CODE_128,
        )
        val second = repo1.addBarcode(
            label = "Wi-Fi",
            rawValue = "WIFI:S:Home;;",
            displayValue = "WIFI:S:Home;;",
            format = BarcodeFormatType.QR_CODE,
        )

        assertEquals("Library Card", first.label)
        assertEquals(2, repo1.barcodes.value.size)

        // Reload from disk in a new repository instance
        val repo2 = FileBarcodeRepository(storageFile, dispatcher)
        assertEquals(2, repo2.barcodes.value.size)
        assertNotNull(repo2.getBarcodeById(first.id))
        assertNotNull(repo2.getBarcodeById(second.id))

        repo2.updateLabel(first.id, "City Library")
        assertEquals("City Library", repo2.getBarcodeById(first.id)?.label)

        val repo3 = FileBarcodeRepository(storageFile, dispatcher)
        assertEquals("City Library", repo3.getBarcodeById(first.id)?.label)

        repo3.updateBarcode(first.id, "Metro Library", BarcodeFormatType.CODABAR)
        val updated = repo3.getBarcodeById(first.id)
        assertEquals("Metro Library", updated?.label)
        assertEquals(BarcodeFormatType.CODABAR, updated?.format)

        val repo4 = FileBarcodeRepository(storageFile, dispatcher)
        val reloaded = repo4.getBarcodeById(first.id)
        assertEquals("Metro Library", reloaded?.label)
        assertEquals(BarcodeFormatType.CODABAR, reloaded?.format)

        repo4.deleteBarcode(second.id)
        assertNull(repo4.getBarcodeById(second.id))
        assertEquals(1, repo4.barcodes.value.size)
    }

    @Test
    fun `recovers cleanly from corrupt storage file`() = runTest {
        val storageFile = File(tempFolder.root, "corrupt.json")
        storageFile.writeText("{not valid json")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        val repo = FileBarcodeRepository(storageFile, dispatcher)
        assertTrue(repo.barcodes.value.isEmpty())

        val added = repo.addBarcode(
            label = "Ticket",
            rawValue = "TKT-999",
            displayValue = "TKT-999",
            format = BarcodeFormatType.QR_CODE,
        )
        assertEquals("Ticket", repo.getBarcodeById(added.id)?.label)
    }

    @Test
    fun `reorders barcodes and persists custom order across restarts`() = runTest {
        val storageFile = File(tempFolder.root, "ordered.json")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        val repo1 = FileBarcodeRepository(storageFile, dispatcher)
        repo1.addBarcode("First", "111", "111", BarcodeFormatType.CODE_128)
        repo1.addBarcode("Second", "222", "222", BarcodeFormatType.CODE_128)
        repo1.addBarcode("Third", "333", "333", BarcodeFormatType.CODE_128)
        assertEquals(listOf("Third", "Second", "First"), repo1.barcodes.value.map { it.label })

        // Move "First" (index 2) to top (index 0)
        repo1.moveBarcode(2, 0)
        assertEquals(listOf("First", "Third", "Second"), repo1.barcodes.value.map { it.label })

        // Invalid and no-op moves should keep order unchanged
        repo1.moveBarcode(1, 1)
        repo1.moveBarcode(-1, 0)
        repo1.moveBarcode(0, 99)
        assertEquals(listOf("First", "Third", "Second"), repo1.barcodes.value.map { it.label })

        // Fresh repository instance should preserve the custom order (not re-sort by timestamp)
        val repo2 = FileBarcodeRepository(storageFile, dispatcher)
        assertEquals(listOf("First", "Third", "Second"), repo2.barcodes.value.map { it.label })

        // Adding a new item prepends at index 0 while preserving previously rearranged items
        repo2.addBarcode("Fourth", "444", "444", BarcodeFormatType.CODE_128)
        val repo3 = FileBarcodeRepository(storageFile, dispatcher)
        assertEquals(listOf("Fourth", "First", "Third", "Second"), repo3.barcodes.value.map { it.label })
    }
}
