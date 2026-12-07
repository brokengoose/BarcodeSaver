package com.barcodesaver.app.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.barcodesaver.app.R
import com.barcodesaver.app.data.BarcodeFormatType
import com.barcodesaver.app.ui.components.BarcodeFormatDropdown
import com.barcodesaver.app.ui.components.BarcodeGraphic
import com.barcodesaver.app.ui.components.labelResId
import com.barcodesaver.app.ui.components.rememberCanEncodeFormat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch

/**
 * Decoded barcode awaiting user label confirmation.
 */
data class PendingBarcodeScan(
    val rawValue: String,
    val displayValue: String,
    val format: BarcodeFormatType,
)

/**
 * Live camera & image-picker barcode scanner screen with label prompt dialog.
 */
@Composable
fun ScannerScreen(
    onCancel: () -> Unit,
    onSaveBarcode: (label: String, rawValue: String, displayValue: String, format: BarcodeFormatType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var pendingScan by remember { mutableStateOf<PendingBarcodeScan?>(null) }
    var showManualEntry by remember { mutableStateOf(false) }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(barcodeScanner) {
        onDispose {
            barcodeScanner.close()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessingImage = true
        try {
            val image = InputImage.fromFilePath(context, uri)
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    isProcessingImage = false
                    val detected = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    if (detected != null) {
                        val raw = detected.rawValue.orEmpty()
                        pendingScan = PendingBarcodeScan(
                            rawValue = raw,
                            displayValue = detected.displayValue ?: raw,
                            format = BarcodeFormatType.fromMlKitFormat(detected.format),
                        )
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.scanner_error_no_barcode_in_image),
                            )
                        }
                    }
                }
                .addOnFailureListener { error ->
                    isProcessingImage = false
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            error.localizedMessage
                                ?: context.getString(R.string.scanner_error_scan_image_failed),
                        )
                    }
                }
        } catch (e: Exception) {
            isProcessingImage = false
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    e.localizedMessage
                        ?: context.getString(R.string.scanner_error_read_image_failed),
                )
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Black,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (hasCameraPermission) {
                LiveCameraPreview(
                    barcodeScanner = barcodeScanner,
                    torchEnabled = torchEnabled,
                    isPaused = pendingScan != null || showManualEntry || isProcessingImage,
                    onBarcodeDetected = { detected ->
                        if (pendingScan == null && !showManualEntry && !isProcessingImage) {
                            pendingScan = detected
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                ScannerViewfinderOverlay(
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CameraPermissionFallback(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                )
            }

            // Top bar with prompt & optional torch toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(
                        text = if (hasCameraPermission) {
                            stringResource(R.string.scanner_hint_point_camera)
                        } else {
                            stringResource(R.string.scanner_title)
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                if (hasCameraPermission) {
                    FilledTonalIconButton(
                        onClick = { torchEnabled = !torchEnabled },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = stringResource(
                                if (torchEnabled) R.string.scanner_flash_off else R.string.scanner_flash_on,
                            ),
                        )
                    }
                }
            }

            // Bottom action buttons: Choose Image, Enter Manually, & Cancel
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !isProcessingImage,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_choose_image),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        FilledTonalButton(
                            onClick = { showManualEntry = true },
                            enabled = !isProcessingImage,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_enter_manually),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_cancel),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (isProcessingImage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }
    }

    pendingScan?.let { scan ->
        LabelBarcodeDialog(
            scan = scan,
            onDismissRescan = { pendingScan = null },
            onSave = { label ->
                pendingScan = null
                onSaveBarcode(label, scan.rawValue, scan.displayValue, scan.format)
            },
        )
    }

    if (showManualEntry) {
        ManualEntryDialog(
            onDismiss = { showManualEntry = false },
            onSave = { label, rawValue, format ->
                showManualEntry = false
                onSaveBarcode(label, rawValue, rawValue, format)
            },
        )
    }
}

@Composable
private fun LiveCameraPreview(
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    torchEnabled: Boolean,
    isPaused: Boolean,
    onBarcodeDetected: (PendingBarcodeScan) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPaused by rememberUpdatedState(isPaused)
    val currentOnDetected by rememberUpdatedState(onBarcodeDetected)

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    LaunchedEffect(cameraController, torchEnabled) {
        cameraController.enableTorch(torchEnabled)
    }

    DisposableEffect(lifecycleOwner, cameraController, barcodeScanner) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        cameraController.initializationFuture.addListener(
            {
                if (!cameraController.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) &&
                    cameraController.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                ) {
                    cameraController.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                }
            },
            mainExecutor,
        )
        cameraController.setImageAnalysisAnalyzer(
            mainExecutor,
            MlKitAnalyzer(
                listOf(barcodeScanner),
                ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                mainExecutor,
            ) { result ->
                if (currentPaused) return@MlKitAnalyzer
                val barcodes = result?.getValue(barcodeScanner) ?: return@MlKitAnalyzer
                val detected = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return@MlKitAnalyzer
                val raw = detected.rawValue.orEmpty()
                currentOnDetected(
                    PendingBarcodeScan(
                        rawValue = raw,
                        displayValue = detected.displayValue ?: raw,
                        format = BarcodeFormatType.fromMlKitFormat(detected.format),
                    ),
                )
            },
        )
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
            cameraController.unbind()
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                controller = cameraController
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun ScannerViewfinderOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(260.dp),
            color = Color.Transparent,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.85f)),
        ) {}
    }
}

@Composable
private fun CameraPermissionFallback(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.VideocamOff,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(64.dp),
            )
            Text(
                text = stringResource(R.string.scanner_permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.scanner_permission_message),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onRequestPermission) {
                Text(stringResource(R.string.action_allow_camera))
            }
        }
    }
}

@Composable
private fun LabelBarcodeDialog(
    scan: PendingBarcodeScan,
    onDismissRescan: () -> Unit,
    onSave: (String) -> Unit,
) {
    var labelText by remember(scan) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val formatLabel = stringResource(scan.format.labelResId())

    LaunchedEffect(scan) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismissRescan,
        title = {
            Text(
                text = stringResource(R.string.dialog_label_title, formatLabel),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_label_scanned_contents),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = scan.displayValue,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text(stringResource(R.string.field_label_name)) },
                    placeholder = { Text(stringResource(R.string.field_placeholder_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (labelText.isNotBlank()) {
                                onSave(labelText.trim())
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(labelText.trim()) },
                enabled = labelText.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRescan) {
                Text(stringResource(R.string.action_scan_again))
            }
        },
    )
}

@Composable
private fun ManualEntryDialog(
    onDismiss: () -> Unit,
    onSave: (label: String, rawValue: String, format: BarcodeFormatType) -> Unit,
) {
    var labelText by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf(BarcodeFormatType.CODE_128) }
    val focusRequester = remember { FocusRequester() }

    val trimmedValue = valueText.trim()
    val formatValidation = rememberCanEncodeFormat(trimmedValue, selectedFormat)
    val isValidForFormat = formatValidation == true

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_manual_entry_title),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text(stringResource(R.string.field_label_name)) },
                    placeholder = { Text(stringResource(R.string.field_placeholder_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )

                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text(stringResource(R.string.field_barcode_value)) },
                    placeholder = { Text(stringResource(R.string.field_placeholder_value)) },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (labelText.isNotBlank() && isValidForFormat) {
                                onSave(labelText.trim(), trimmedValue, selectedFormat)
                            }
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                BarcodeFormatDropdown(
                    selectedFormat = selectedFormat,
                    onFormatSelected = { selectedFormat = it },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (trimmedValue.isNotEmpty() && selectedFormat.displaysBarcode) {
                    when (formatValidation) {
                        true -> {
                            val formatLabel = stringResource(selectedFormat.labelResId())
                            BarcodeGraphic(
                                rawValue = trimmedValue,
                                format = selectedFormat,
                                contentDescription = stringResource(
                                    R.string.content_desc_barcode_graphic,
                                    labelText.ifBlank { trimmedValue },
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
                onClick = { onSave(labelText.trim(), trimmedValue, selectedFormat) },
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
