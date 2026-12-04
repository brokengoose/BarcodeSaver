package com.barcodesaver.app.data

import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Repository contract for storing and querying saved barcodes.
 */
interface BarcodeRepository {
    val barcodes: StateFlow<List<SavedBarcode>>

    suspend fun addBarcode(
        label: String,
        rawValue: String,
        displayValue: String,
        format: BarcodeFormatType,
    ): SavedBarcode

    suspend fun updateLabel(id: String, newLabel: String)

    suspend fun deleteBarcode(id: String)

    fun getBarcodeById(id: String): SavedBarcode?
}

/**
 * Default sample barcodes pre-populated on first launch.
 */
val DefaultSampleBarcodes: List<SavedBarcode> = listOf(
    SavedBarcode(
        id = "sample-ricks-place",
        label = "Rick's Place",
        rawValue = "https://youtu.be/dQw4w9WgXcQ",
        displayValue = "https://youtu.be/dQw4w9WgXcQ",
        format = BarcodeFormatType.QR_CODE,
        createdAtMillis = 1_700_000_000_000L,
    ),
)

/**
 * JSON file-backed [BarcodeRepository] using atomic file replacement and mutex synchronization.
 */
class FileBarcodeRepository(
    private val storageFile: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val initialBarcodes: List<SavedBarcode> = emptyList(),
) : BarcodeRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val mutex = Mutex()
    private val _barcodes = MutableStateFlow(loadFromDisk())
    override val barcodes: StateFlow<List<SavedBarcode>> = _barcodes.asStateFlow()

    override suspend fun addBarcode(
        label: String,
        rawValue: String,
        displayValue: String,
        format: BarcodeFormatType,
    ): SavedBarcode {
        val entry = SavedBarcode(
            id = UUID.randomUUID().toString(),
            label = label.trim(),
            rawValue = rawValue,
            displayValue = displayValue.ifBlank { rawValue },
            format = format,
            createdAtMillis = System.currentTimeMillis(),
        )
        mutateAndPersist { current ->
            listOf(entry) + current
        }
        return entry
    }

    override suspend fun updateLabel(id: String, newLabel: String) {
        val trimmed = newLabel.trim()
        if (trimmed.isEmpty()) return
        mutateAndPersist { current ->
            current.map { item ->
                if (item.id == id) item.copy(label = trimmed) else item
            }
        }
    }

    override suspend fun deleteBarcode(id: String) {
        mutateAndPersist { current ->
            current.filterNot { it.id == id }
        }
    }

    override fun getBarcodeById(id: String): SavedBarcode? =
        _barcodes.value.firstOrNull { it.id == id }

    private suspend fun mutateAndPersist(transform: (List<SavedBarcode>) -> List<SavedBarcode>) {
        mutex.withLock {
            val updated = transform(_barcodes.value)
            withContext(ioDispatcher) {
                writeAtomically(updated)
            }
            _barcodes.value = updated
        }
    }

    private fun loadFromDisk(): List<SavedBarcode> {
        if (!storageFile.exists()) {
            if (initialBarcodes.isEmpty()) return emptyList()
            val seeded = initialBarcodes.sortedByDescending { it.createdAtMillis }
            try {
                writeAtomically(seeded)
            } catch (_: Exception) {
                // Ignore write error during initial seed; in-memory state still holds seeded entries.
            }
            return seeded
        }
        return try {
            val content = storageFile.readText()
            if (content.isBlank()) {
                emptyList()
            } else {
                json.decodeFromString<List<SavedBarcode>>(content)
                    .sortedByDescending { it.createdAtMillis }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeAtomically(items: List<SavedBarcode>) {
        val parent = storageFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tempFile = File(parent ?: File("."), "${storageFile.name}.tmp")
        tempFile.writeText(json.encodeToString(items))
        if (!tempFile.renameTo(storageFile)) {
            tempFile.copyTo(storageFile, overwrite = true)
            tempFile.delete()
        }
    }
}
