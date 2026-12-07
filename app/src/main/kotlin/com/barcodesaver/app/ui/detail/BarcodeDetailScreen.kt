package com.barcodesaver.app.ui.detail

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.barcodesaver.app.R
import com.barcodesaver.app.barcode.extractOpenableUrl
import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.data.SavedBarcode
import com.barcodesaver.app.ui.components.BarcodeFormatDropdown
import com.barcodesaver.app.ui.components.BarcodeGraphic
import com.barcodesaver.app.ui.components.labelResId
import com.barcodesaver.app.ui.components.rememberCanEncodeFormat
import com.barcodesaver.app.ui.foldable.FoldGeometry
import com.barcodesaver.app.ui.foldable.FoldOrientation
import com.barcodesaver.app.ui.foldable.FoldSplitLayout
import com.barcodesaver.app.ui.foldable.computeFoldSplit
import com.barcodesaver.app.ui.foldable.rememberFoldGeometry
import com.barcodesaver.app.ui.theme.BarcodeSaverTheme
import kotlinx.coroutines.launch

/**
 * Full-screen view for a saved barcode, showing its name, barcode graphic, and decoded contents.
 * On foldable devices, splits across the fold/hinge so the barcode never crosses the folding area.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeDetailScreen(
    barcode: SavedBarcode?,
    onBack: () -> Unit,
    onEdit: (newLabel: String, newFormat: BarcodeFormatType) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    foldGeometry: FoldGeometry? = rememberFoldGeometry(),
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var containerBounds by remember { mutableStateOf(Rect.Zero) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                title = {
                    Text(
                        text = barcode?.label ?: stringResource(R.string.detail_default_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    if (barcode != null) {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.action_edit_barcode),
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete_barcode),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (barcode == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.detail_not_found),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Button(onClick = onBack) {
                        Text(stringResource(R.string.action_back_to_barcodes))
                    }
                }
            }
            return@Scaffold
        }

        val copyAction: () -> Unit = {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText(barcode.label, barcode.rawValue))
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied))
            }
        }

        val openUrlAction: (String) -> Unit = { url ->
            val validatedUrl = extractOpenableUrl(url)
            if (validatedUrl == null) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_unable_to_open_link))
                }
            } else {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validatedUrl)).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                    }
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.snackbar_unable_to_open_link))
                    }
                } catch (_: Exception) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.snackbar_unable_to_open_link))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coordinates ->
                    containerBounds = coordinates.boundsInWindow()
                },
        ) {
            val split = if (barcode.format.displaysBarcode) {
                computeFoldSplit(
                    containerBounds = containerBounds,
                    fold = foldGeometry,
                )
            } else {
                FoldSplitLayout.SinglePane
            }
            val density = LocalDensity.current

            when (split) {
                FoldSplitLayout.SinglePane -> {
                    SinglePaneDetailContent(
                        barcode = barcode,
                        onCopyClick = copyAction,
                        onOpenUrl = openUrlAction,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is FoldSplitLayout.VerticalSplit -> {
                    val leftWidthDp = with(density) { split.leftWidthPx.toDp() }
                    val hingeWidthDp = with(density) { split.hingeWidthPx.toDp() }
                    val rightWidthDp = with(density) { split.rightWidthPx.toDp() }

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (split.barcodeOnLeft) {
                            BarcodePane(
                                barcode = barcode,
                                modifier = Modifier
                                    .width(leftWidthDp)
                                    .fillMaxHeight()
                                    .padding(16.dp),
                            )
                            Spacer(modifier = Modifier.width(hingeWidthDp))
                            BarcodeInfoPane(
                                barcode = barcode,
                                onCopyClick = copyAction,
                                onOpenUrl = openUrlAction,
                                modifier = Modifier
                                    .width(rightWidthDp)
                                    .fillMaxHeight()
                                    .padding(16.dp),
                            )
                        } else {
                            BarcodeInfoPane(
                                barcode = barcode,
                                onCopyClick = copyAction,
                                onOpenUrl = openUrlAction,
                                modifier = Modifier
                                    .width(leftWidthDp)
                                    .fillMaxHeight()
                                    .padding(16.dp),
                            )
                            Spacer(modifier = Modifier.width(hingeWidthDp))
                            BarcodePane(
                                barcode = barcode,
                                modifier = Modifier
                                    .width(rightWidthDp)
                                    .fillMaxHeight()
                                    .padding(16.dp),
                            )
                        }
                    }
                }

                is FoldSplitLayout.HorizontalSplit -> {
                    val topHeightDp = with(density) { split.topHeightPx.toDp() }
                    val hingeHeightDp = with(density) { split.hingeHeightPx.toDp() }
                    val bottomHeightDp = with(density) { split.bottomHeightPx.toDp() }

                    Column(modifier = Modifier.fillMaxSize()) {
                        if (split.barcodeOnTop) {
                            BarcodePane(
                                barcode = barcode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(topHeightDp)
                                    .padding(16.dp),
                            )
                            Spacer(modifier = Modifier.height(hingeHeightDp))
                            BarcodeInfoPane(
                                barcode = barcode,
                                onCopyClick = copyAction,
                                onOpenUrl = openUrlAction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(bottomHeightDp)
                                    .padding(16.dp),
                            )
                        } else {
                            BarcodeInfoPane(
                                barcode = barcode,
                                onCopyClick = copyAction,
                                onOpenUrl = openUrlAction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(topHeightDp)
                                    .padding(16.dp),
                            )
                            Spacer(modifier = Modifier.height(hingeHeightDp))
                            BarcodePane(
                                barcode = barcode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(bottomHeightDp)
                                    .padding(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && barcode != null) {
        EditBarcodeDialog(
            barcode = barcode,
            onDismiss = { showEditDialog = false },
            onConfirm = { newLabel, newFormat ->
                showEditDialog = false
                onEdit(newLabel, newFormat)
            },
        )
    }

    if (showDeleteDialog && barcode != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_message, barcode.label)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SinglePaneDetailContent(
    barcode: SavedBarcode,
    onCopyClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatLabel = stringResource(barcode.format.labelResId())
    val contentModifier = if (barcode.format.displaysBarcode) {
        modifier.padding(16.dp)
    } else {
        modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    }
    Column(
        modifier = contentModifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = barcode.label,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            AssistChip(
                onClick = {},
                label = { Text(formatLabel) },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        ContentsCard(
            barcode = barcode,
            onCopyClick = onCopyClick,
            onOpenUrl = onOpenUrl,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BarcodePane(
    barcode: SavedBarcode,
    modifier: Modifier = Modifier,
) {
    val formatLabel = stringResource(barcode.format.labelResId())
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        BarcodeGraphic(
            rawValue = barcode.rawValue,
            format = barcode.format,
            contentDescription = stringResource(
                R.string.content_desc_barcode_graphic,
                barcode.label,
                formatLabel,
            ),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun BarcodeInfoPane(
    barcode: SavedBarcode,
    onCopyClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatLabel = stringResource(barcode.format.labelResId())
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = barcode.label,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        AssistChip(
            onClick = {},
            label = { Text(formatLabel) },
        )

        ContentsCard(
            barcode = barcode,
            onCopyClick = onCopyClick,
            onOpenUrl = onOpenUrl,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ContentsCard(
    barcode: SavedBarcode,
    onCopyClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val openableUrl = remember(barcode.rawValue, barcode.displayValue) {
        extractOpenableUrl(barcode.rawValue) ?: extractOpenableUrl(barcode.displayValue)
    }
    val openLinkLabel = stringResource(R.string.action_open_link)

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.detail_contents_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(onClick = onCopyClick) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_copy))
                }
            }

            if (openableUrl != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = openLinkLabel) {
                            onOpenUrl(openableUrl)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = barcode.displayValue,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = openLinkLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(18.dp),
                    )
                }
            } else {
                SelectionContainer {
                    Text(
                        text = barcode.displayValue,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditBarcodeDialog(
    barcode: SavedBarcode,
    onDismiss: () -> Unit,
    onConfirm: (String, BarcodeFormatType) -> Unit,
) {
    var labelText by remember(barcode.id, barcode.label) { mutableStateOf(barcode.label) }
    var selectedFormat by remember(barcode.id, barcode.format) {
        mutableStateOf(
            if (barcode.format == BarcodeFormatType.UNKNOWN) BarcodeFormatType.QR_CODE else barcode.format,
        )
    }
    val formatValidation = rememberCanEncodeFormat(barcode.rawValue, selectedFormat)
    val isValidForFormat = formatValidation == true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_edit_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text(stringResource(R.string.field_label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                BarcodeFormatDropdown(
                    selectedFormat = selectedFormat,
                    onFormatSelected = { selectedFormat = it },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (selectedFormat.displaysBarcode) {
                    when (formatValidation) {
                        true -> {
                            val formatLabel = stringResource(selectedFormat.labelResId())
                            BarcodeGraphic(
                                rawValue = barcode.rawValue,
                                format = selectedFormat,
                                contentDescription = stringResource(
                                    R.string.content_desc_barcode_graphic,
                                    labelText.ifBlank { barcode.label },
                                    formatLabel,
                                ),
                                isThumbnail = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(96.dp),
                            )
                        }

                        false -> {
                            Text(
                                text = stringResource(
                                    R.string.error_invalid_for_format,
                                    stringResource(selectedFormat.labelResId()),
                                ),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        null -> Unit
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(labelText.trim(), selectedFormat) },
                enabled = labelText.isNotBlank() && isValidForFormat,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private val samplePreviewBarcode = SavedBarcode(
    id = "preview-1",
    label = "Concert Ticket",
    rawValue = "https://example.com/tickets/984321-VIP",
    displayValue = "https://example.com/tickets/984321-VIP",
    format = BarcodeFormatType.QR_CODE,
    createdAtMillis = 1L,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun BarcodeDetailPhonePreview() {
    BarcodeSaverTheme {
        BarcodeDetailScreen(
            barcode = samplePreviewBarcode,
            onBack = {},
            onEdit = { _, _ -> },
            onDelete = {},
            foldGeometry = null,
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 680)
@Composable
private fun BarcodeDetailVerticalFoldPreview() {
    BarcodeSaverTheme {
        BarcodeDetailScreen(
            barcode = samplePreviewBarcode,
            onBack = {},
            onEdit = { _, _ -> },
            onDelete = {},
            foldGeometry = FoldGeometry(
                boundsInWindow = Rect(left = 1050f, top = 0f, right = 1050f, bottom = 2000f),
                orientation = FoldOrientation.VERTICAL,
                isSeparating = false,
                isHalfOpened = false,
            ),
        )
    }
}

@Preview(showBackground = true, widthDp = 680, heightDp = 840)
@Composable
private fun BarcodeDetailHorizontalFoldPreview() {
    BarcodeSaverTheme {
        BarcodeDetailScreen(
            barcode = samplePreviewBarcode,
            onBack = {},
            onEdit = { _, _ -> },
            onDelete = {},
            foldGeometry = FoldGeometry(
                boundsInWindow = Rect(left = 0f, top = 1100f, right = 2000f, bottom = 1140f),
                orientation = FoldOrientation.HORIZONTAL,
                isSeparating = true,
                isHalfOpened = true,
            ),
        )
    }
}
