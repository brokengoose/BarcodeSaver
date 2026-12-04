package com.barcodesaver.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object MainRoute : NavKey

@Serializable
data object ScannerRoute : NavKey

@Serializable
data class DetailRoute(val barcodeId: String) : NavKey
