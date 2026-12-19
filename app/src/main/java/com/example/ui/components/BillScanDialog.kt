package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PriceEntry
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.UUID

/**
 * On-device English + Hindi (Devanagari) bill scanner using ML Kit + zero-permission Photo Picker.
 * Parses Reliance Smart, Vishal Mega Mart, DMart, Amazon, and local Hindi kirana bills.
 */
@Composable
fun BillScanDialog(
    onSavePrices: (entries: List<PriceEntry>, alsoAddToGrocery: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(false) }
    var rawBillText by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("Reliance Smart") }
    var parsedItems by remember { mutableStateOf<List<ScannedBillItem>>(emptyList()) }
    var alsoAddToGrocery by remember { mutableStateOf(false) }
    var scanStatusNote by remember { mutableStateOf("") }

    fun applyParsedText(text: String) {
        val result = PriceTrackerHelper.parseBillText(text, fallbackStore = "")
        if (result.detectedStore.isNotBlank()) storeName = result.detectedStore
        parsedItems = result.items
        scanStatusNote = if (result.items.isNotEmpty()) {
            "Found ${result.items.size} items from ${result.rawLineCount} lines · Store: $storeName"
        } else {
            "No prices matched yet. Paste or edit lines like \"Amul Paneer 200g 95\" or \"पनीर 200g 95\"."
        }
    }

    fun scanBitmapEnglishAndHindi(bitmap: Bitmap) {
        isScanning = true
        scanStatusNote = "Scanning English & Hindi text on-device…"
        val image = InputImage.fromBitmap(bitmap, 0)
        val latinRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val devanagariRecognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())

        latinRecognizer.process(image)
            .addOnCompleteListener { latinTask ->
                val latinText = if (latinTask.isSuccessful) latinTask.result?.text.orEmpty() else ""
                devanagariRecognizer.process(image)
                    .addOnCompleteListener { hindiTask ->
                        val hindiText = if (hindiTask.isSuccessful) hindiTask.result?.text.orEmpty() else ""
                        val merged = mergeOcrTexts(latinText, hindiText)
                        rawBillText = merged
                        isScanning = false
                        if (merged.isBlank()) {
                            scanStatusNote = "Could not read text clearly. Try a brighter photo or paste text below."
                        } else {
                            applyParsedText(merged)
                        }
                        runCatching { latinRecognizer.close() }
                        runCatching { devanagariRecognizer.close() }
                    }
            }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bitmap = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
        }.getOrNull()
        if (bitmap != null) {
            scanBitmapEnglishAndHindi(bitmap)
        } else {
            onShowToast("Could not open selected image")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            scanBitmapEnglishAndHindi(bitmap)
        }
    }

    ReviseUnifiedDialog(
        title = "Scan Bill (English + हिंदी)",
        subtitle = "On-device ML Kit OCR for Reliance, Vishal Mega Mart, DMart & Hindi bills",
        confirmLabel = if (parsedItems.any { it.selected }) {
            "Save ${parsedItems.count { it.selected }} Prices"
        } else {
            "Save Prices"
        },
        onDismiss = onDismiss,
        onConfirm = {
            val selected = parsedItems.filter { it.selected && it.itemName.isNotBlank() && it.price > 0.0 }
            if (selected.isEmpty()) {
                onShowToast("Scan or parse at least one priced item first")
                return@ReviseUnifiedDialog
            }
            val now = System.currentTimeMillis()
            val online = PriceTrackerHelper.isOnlineStore(storeName)
            val entries = selected.map { item ->
                PriceEntry(
                    id = UUID.randomUUID().toString(),
                    itemName = item.itemName.trim(),
                    brand = item.brand.trim(),
                    packSize = item.packSize.trim(),
                    price = item.price,
                    storeName = storeName.trim().ifBlank { "Reliance Smart" },
                    category = item.category.ifBlank { "Other" },
                    isOnline = online,
                    source = "BILL_SCAN",
                    recordedAt = now
                )
            }
            onSavePrices(entries, alsoAddToGrocery)
            onDismiss()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Capture buttons (zero-permission photo picker + camera preview)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f).testTag("bill_scan_gallery_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Pick Bill", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        runCatching { cameraLauncher.launch(null) }.onFailure {
                            onShowToast("Camera unavailable on this device")
                        }
                    },
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f).testTag("bill_scan_camera_btn")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Camera", maxLines = 1)
                }
            }

            if (isScanning) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(scanStatusNote, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (scanStatusNote.isNotBlank()) {
                Text(
                    scanStatusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Store selector
            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it },
                label = { Text("Store Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("bill_scan_store_input")
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PriceTrackerHelper.STORE_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = storeName.equals(preset.name, ignoreCase = true),
                        onClick = { storeName = preset.name },
                        label = { Text(preset.name, maxLines = 1) }
                    )
                }
            }

            // Paste / edit raw bill text
            OutlinedTextField(
                value = rawBillText,
                onValueChange = { rawBillText = it },
                label = { Text("Bill Text (English / हिंदी)") },
                placeholder = { Text("Reliance Smart\nAmul Paneer 200g 95\nEggs 12 pcs 84\nटाटा टी गोल्ड 1kg 870") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("bill_scan_raw_text")
            )
            TextButton(
                onClick = { applyParsedText(rawBillText) },
                enabled = rawBillText.isNotBlank(),
                modifier = Modifier.align(Alignment.End).testTag("bill_scan_parse_btn")
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Extract Prices")
            }

            // Editable parsed items preview
            if (parsedItems.isNotEmpty()) {
                Text(
                    "Detected Items (${parsedItems.count { it.selected }} selected)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                parsedItems.forEachIndexed { idx, item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        parsedItems = parsedItems.mapIndexed { i, it ->
                                            if (i == idx) it.copy(selected = !it.selected) else it
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (item.selected) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = "Toggle item",
                                        tint = if (item.selected) StatusMastered else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    val sub = listOf(item.brand, item.packSize, item.category).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                OutlinedTextField(
                                    value = if (item.price % 1.0 == 0.0) item.price.toInt().toString() else item.price.toString(),
                                    onValueChange = { txt ->
                                        val v = txt.toDoubleOrNull() ?: 0.0
                                        parsedItems = parsedItems.mapIndexed { i, it ->
                                            if (i == idx) it.copy(price = v) else it
                                        }
                                    },
                                    label = { Text("₹") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.width(86.dp)
                                )
                                IconButton(onClick = { parsedItems = parsedItems.filterIndexed { i, _ -> i != idx } }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove row", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = alsoAddToGrocery,
                        onCheckedChange = { alsoAddToGrocery = it }
                    )
                    Text("Also add selected items to Grocery List", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun mergeOcrTexts(latin: String, hindi: String): String {
    val lines = linkedSetOf<String>()
    latin.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { lines.add(it) }
    hindi.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { hLine ->
        // Add Devanagari lines that contain Hindi characters or numbers not already captured identically
        val hasDevanagari = hLine.any { ch -> ch in '\u0900'..'\u097F' }
        if (hasDevanagari || hLine !in lines) {
            lines.add(hLine)
        }
    }
    return lines.joinToString("\n")
}
