package com.barcodesaver.app.ui.main

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.barcodesaver.app.R
import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.data.SavedBarcode
import com.barcodesaver.app.ui.components.BarcodeGraphic
import com.barcodesaver.app.ui.components.labelResId
import com.barcodesaver.app.ui.theme.BarcodeSaverTheme

/**
 * Home screen listing all saved barcodes with reordering support and a '+' FAB to launch the scanner.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    barcodes: List<SavedBarcode>,
    onScanClick: () -> Unit,
    onBarcodeClick: (String) -> Unit,
    onMoveBarcode: (fromIndex: Int, toIndex: Int) -> Unit,
    onDeleteBarcode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<SavedBarcode?>(null) }
    var isReordering by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    var draggedItemKey by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }

    val currentBarcodes by rememberUpdatedState(barcodes)
    val currentOnMove by rememberUpdatedState(onMoveBarcode)

    LaunchedEffect(barcodes.size) {
        if (barcodes.size <= 1) {
            isReordering = false
            draggedItemKey = null
            dragDelta = Offset.Zero
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isReordering) R.string.title_reorder_barcodes else R.string.app_name,
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    if (isReordering) {
                        TextButton(
                            onClick = {
                                isReordering = false
                                draggedItemKey = null
                                dragDelta = Offset.Zero
                            },
                        ) {
                            Text(stringResource(R.string.action_done))
                        }
                    } else if (barcodes.size > 1) {
                        IconButton(onClick = { isReordering = true }) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = stringResource(R.string.action_reorder_barcodes),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        floatingActionButton = {
            if (!isReordering) {
                FloatingActionButton(
                    onClick = onScanClick,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.action_scan_barcode),
                    )
                }
            }
        },
    ) { innerPadding ->
        if (barcodes.isEmpty()) {
            EmptyBarcodesState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 96.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    items = barcodes,
                    key = { _, item -> item.id },
                ) { index, barcode ->
                    val isDragging = draggedItemKey == barcode.id
                    val itemModifier = if (isDragging) {
                        Modifier
                            .zIndex(1f)
                            .graphicsLayer {
                                translationX = dragDelta.x
                                translationY = dragDelta.y
                                scaleX = 1.02f
                                scaleY = 1.02f
                                shadowElevation = 12f
                            }
                    } else {
                        Modifier.animateItem()
                    }

                    val dragHandleModifier = if (isReordering) {
                        Modifier.pointerInput(barcode.id) {
                            detectDragGestures(
                                onDragStart = {
                                    draggedItemKey = barcode.id
                                    dragDelta = Offset.Zero
                                },
                                onDragEnd = {
                                    draggedItemKey = null
                                    dragDelta = Offset.Zero
                                },
                                onDragCancel = {
                                    draggedItemKey = null
                                    dragDelta = Offset.Zero
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (draggedItemKey != barcode.id) return@detectDragGestures
                                    dragDelta += dragAmount
                                    val visibleItems = gridState.layoutInfo.visibleItemsInfo
                                    val draggedInfo = visibleItems.firstOrNull { it.key == barcode.id }
                                        ?: return@detectDragGestures
                                    val centerX = draggedInfo.offset.x + draggedInfo.size.width / 2f + dragDelta.x
                                    val centerY = draggedInfo.offset.y + draggedInfo.size.height / 2f + dragDelta.y
                                    val targetInfo = visibleItems.firstOrNull { item ->
                                        item.key != barcode.id &&
                                            centerX >= item.offset.x &&
                                            centerX <= item.offset.x + item.size.width &&
                                            centerY >= item.offset.y &&
                                            centerY <= item.offset.y + item.size.height
                                    }
                                    if (targetInfo != null) {
                                        val fromIdx = currentBarcodes.indexOfFirst { it.id == barcode.id }
                                        val toIdx = currentBarcodes.indexOfFirst { it.id == targetInfo.key }
                                        if (fromIdx in currentBarcodes.indices &&
                                            toIdx in currentBarcodes.indices &&
                                            fromIdx != toIdx
                                        ) {
                                            dragDelta += Offset(
                                                x = (draggedInfo.offset.x - targetInfo.offset.x).toFloat(),
                                                y = (draggedInfo.offset.y - targetInfo.offset.y).toFloat(),
                                            )
                                            currentOnMove(fromIdx, toIdx)
                                        }
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    }

                    SavedBarcodeCard(
                        barcode = barcode,
                        isReordering = isReordering,
                        canMoveUp = index > 0,
                        canMoveDown = index < barcodes.lastIndex,
                        onClick = { onBarcodeClick(barcode.id) },
                        onDeleteClick = { pendingDelete = barcode },
                        onMoveUp = { onMoveBarcode(index, index - 1) },
                        onMoveDown = { onMoveBarcode(index, index + 1) },
                        dragHandleModifier = dragHandleModifier,
                        modifier = itemModifier,
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_message, target.label)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBarcode(target.id)
                        pendingDelete = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun EmptyBarcodesState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            )
            Text(
                text = stringResource(R.string.empty_barcodes_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_barcodes_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SavedBarcodeCard(
    barcode: SavedBarcode,
    isReordering: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    dragHandleModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    val formatLabel = stringResource(barcode.format.labelResId())
    Card(
        onClick = { if (!isReordering) onClick() },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isReordering) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = stringResource(R.string.content_desc_drag_handle, barcode.label),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = dragHandleModifier
                        .padding(end = 8.dp)
                        .size(28.dp),
                )
            }

            if (barcode.format.displaysBarcode) {
                BarcodeGraphic(
                    rawValue = barcode.rawValue,
                    format = barcode.format,
                    contentDescription = stringResource(
                        R.string.content_desc_barcode_graphic,
                        barcode.label,
                        formatLabel,
                    ),
                    isThumbnail = true,
                    modifier = Modifier.size(width = 104.dp, height = 84.dp),
                )

                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = barcode.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = barcode.displayValue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                SuggestionChip(
                    onClick = { if (!isReordering) onClick() },
                    label = {
                        Text(
                            text = formatLabel,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    modifier = Modifier.height(28.dp),
                )
            }

            if (isReordering) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.content_desc_move_up, barcode.label),
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.content_desc_move_down, barcode.label),
                        )
                    }
                }
            } else {
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(
                            R.string.content_desc_delete_barcode,
                            barcode.label,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MainScreenEmptyPreview() {
    BarcodeSaverTheme {
        MainScreen(
            barcodes = emptyList(),
            onScanClick = {},
            onBarcodeClick = {},
            onMoveBarcode = { _, _ -> },
            onDeleteBarcode = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MainScreenPopulatedPreview() {
    BarcodeSaverTheme {
        MainScreen(
            barcodes = listOf(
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
            ),
            onScanClick = {},
            onBarcodeClick = {},
            onMoveBarcode = { _, _ -> },
            onDeleteBarcode = {},
        )
    }
}
