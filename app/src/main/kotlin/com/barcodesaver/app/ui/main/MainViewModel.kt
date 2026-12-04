package com.barcodesaver.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.data.BarcodeRepository
import com.barcodesaver.app.data.SavedBarcode
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel exposing saved barcodes and persistence actions backed by [BarcodeRepository].
 */
class BarcodeCollectionViewModel(
    private val repository: BarcodeRepository,
) : ViewModel() {

    val barcodes: StateFlow<List<SavedBarcode>> = repository.barcodes

    fun saveBarcode(
        label: String,
        rawValue: String,
        displayValue: String,
        format: BarcodeFormatType,
        onSaved: (SavedBarcode) -> Unit,
    ) {
        viewModelScope.launch {
            val saved = repository.addBarcode(
                label = label,
                rawValue = rawValue,
                displayValue = displayValue,
                format = format,
            )
            onSaved(saved)
        }
    }

    fun updateLabel(id: String, newLabel: String) {
        viewModelScope.launch {
            repository.updateLabel(id, newLabel)
        }
    }

    fun updateBarcode(id: String, newLabel: String, newFormat: BarcodeFormatType) {
        viewModelScope.launch {
            repository.updateBarcode(id, newLabel, newFormat)
        }
    }

    fun moveBarcode(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.moveBarcode(fromIndex, toIndex)
        }
    }

    fun deleteBarcode(id: String) {
        viewModelScope.launch {
            repository.deleteBarcode(id)
        }
    }

    companion object {
        fun factory(repository: BarcodeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BarcodeCollectionViewModel(repository) as T
                }
            }
    }
}
