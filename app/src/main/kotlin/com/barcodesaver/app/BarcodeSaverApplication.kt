package com.barcodesaver.app

import android.app.Application
import com.barcodesaver.app.data.BarcodeRepository
import com.barcodesaver.app.data.DefaultSampleBarcodes
import com.barcodesaver.app.data.FileBarcodeRepository
import java.io.File

/**
 * Application class providing the local [BarcodeRepository] singleton.
 */
class BarcodeSaverApplication : Application() {
    val repository: BarcodeRepository by lazy {
        FileBarcodeRepository(
            storageFile = File(filesDir, "saved_barcodes.json"),
            initialBarcodes = DefaultSampleBarcodes,
        )
    }
}
