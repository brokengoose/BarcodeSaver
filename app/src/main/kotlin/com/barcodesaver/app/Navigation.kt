package com.barcodesaver.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.barcodesaver.app.data.BarcodeRepository
import com.barcodesaver.app.ui.detail.BarcodeDetailScreen
import com.barcodesaver.app.ui.main.BarcodeCollectionViewModel
import com.barcodesaver.app.ui.main.MainScreen
import com.barcodesaver.app.ui.scanner.ScannerScreen

@Composable
fun MainNavigation(repository: BarcodeRepository) {
    val backStack = rememberNavBackStack(MainRoute)
    val collectionViewModel: BarcodeCollectionViewModel = viewModel(
        factory = BarcodeCollectionViewModel.factory(repository),
    )
    val barcodes by collectionViewModel.barcodes.collectAsStateWithLifecycle()

    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = popBack,
        entryProvider = entryProvider {
            entry<MainRoute> {
                MainScreen(
                    barcodes = barcodes,
                    onScanClick = { backStack.add(ScannerRoute) },
                    onBarcodeClick = { barcodeId -> backStack.add(DetailRoute(barcodeId)) },
                    onMoveBarcode = { fromIndex, toIndex ->
                        collectionViewModel.moveBarcode(fromIndex, toIndex)
                    },
                    onDeleteBarcode = { barcodeId -> collectionViewModel.deleteBarcode(barcodeId) },
                )
            }

            entry<ScannerRoute> {
                ScannerScreen(
                    onCancel = popBack,
                    onSaveBarcode = { label, rawValue, displayValue, format ->
                        collectionViewModel.saveBarcode(
                            label = label,
                            rawValue = rawValue,
                            displayValue = displayValue,
                            format = format,
                        ) { saved ->
                            if (backStack.lastOrNull() == ScannerRoute) {
                                backStack[backStack.lastIndex] = DetailRoute(saved.id)
                            } else {
                                backStack.add(DetailRoute(saved.id))
                            }
                        }
                    },
                )
            }

            entry<DetailRoute> { route ->
                val barcode = barcodes.firstOrNull { it.id == route.barcodeId }
                BarcodeDetailScreen(
                    barcode = barcode,
                    onBack = popBack,
                    onEdit = { newLabel, newFormat ->
                        collectionViewModel.updateBarcode(route.barcodeId, newLabel, newFormat)
                    },
                    onDelete = {
                        collectionViewModel.deleteBarcode(route.barcodeId)
                        popBack()
                    },
                )
            }
        },
    )
}
