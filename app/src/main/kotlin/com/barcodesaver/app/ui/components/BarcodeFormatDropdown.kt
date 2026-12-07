package com.barcodesaver.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.barcodesaver.app.R
import com.barcodesaver.app.data.BarcodeFormatType

/**
 * Supported barcode formats ordered with the most common manual-entry symbologies first.
 */
val SelectableBarcodeFormats: List<BarcodeFormatType> = listOf(
    BarcodeFormatType.CODE_128,
    BarcodeFormatType.QR_CODE,
    BarcodeFormatType.CODE_39,
    BarcodeFormatType.CODE_93,
    BarcodeFormatType.CODABAR,
    BarcodeFormatType.UPC_A,
    BarcodeFormatType.EAN_13,
    BarcodeFormatType.EAN_8,
    BarcodeFormatType.UPC_E,
    BarcodeFormatType.ITF,
    BarcodeFormatType.PDF417,
    BarcodeFormatType.AZTEC,
    BarcodeFormatType.DATA_MATRIX,
    BarcodeFormatType.NONE,
)

/**
 * Dropdown selector for choosing a [BarcodeFormatType].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeFormatDropdown(
    selectedFormat: BarcodeFormatType,
    onFormatSelected: (BarcodeFormatType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = stringResource(selectedFormat.labelResId()),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.field_barcode_format)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            SelectableBarcodeFormats.forEach { format ->
                DropdownMenuItem(
                    text = { Text(stringResource(format.labelResId())) },
                    onClick = {
                        onFormatSelected(format)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
