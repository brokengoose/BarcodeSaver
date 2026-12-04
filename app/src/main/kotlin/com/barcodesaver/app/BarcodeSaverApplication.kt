package com.barcodesaver.app

import android.app.Application
import com.barcodesaver.app.data.BarcodeRepository
import com.barcodesaver.app.data.FileBarcodeRepository
import java.io.File

/**
 * Application class providing the local [BarcodeRepository] singleton.
 */
class BarcodeSaverApplication : Application() {
    val repository: BarcodeRepository by lazy {
        FileBarcodeRepository(File(filesDir, "saved_barcodes.json"))
    }
}
