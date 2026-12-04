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

        repo3.deleteBarcode(second.id)
        assertNull(repo3.getBarcodeById(second.id))
        assertEquals(1, repo3.barcodes.value.size)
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
    fun `seeds initial barcodes once and does not re-seed after deletion`() = runTest {
        val storageFile = File(tempFolder.root, "seeded.json")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        val repo1 = FileBarcodeRepository(
            storageFile = storageFile,
            ioDispatcher = dispatcher,
            initialBarcodes = DefaultSampleBarcodes,
        )
        assertEquals(1, repo1.barcodes.value.size)
        assertEquals("Rick's Place", repo1.barcodes.value.first().label)
        assertEquals("https://youtu.be/dQw4w9WgXcQ", repo1.barcodes.value.first().rawValue)
        assertTrue(storageFile.exists())

        repo1.deleteBarcode(repo1.barcodes.value.first().id)
        assertTrue(repo1.barcodes.value.isEmpty())

        val repo2 = FileBarcodeRepository(
            storageFile = storageFile,
            ioDispatcher = dispatcher,
            initialBarcodes = DefaultSampleBarcodes,
        )
        assertTrue(repo2.barcodes.value.isEmpty())
    }
}
