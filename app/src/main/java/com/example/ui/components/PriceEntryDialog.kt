package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PriceEntry
import com.example.ui.theme.ReviseUnifiedDialog
import java.util.UUID

@Composable
fun PriceEntryDialog(
    initialItemName: String = "",
    initialBrand: String = "",
    initialPackSize: String = "",
    initialCategory: String = "",
    initialStoreName: String = "Reliance Smart",
    onSave: (PriceEntry) -> Unit,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var itemName by remember { mutableStateOf(initialItemName) }
    var brand by remember { mutableStateOf(initialBrand) }
    var packSize by remember { mutableStateOf(initialPackSize) }
    var priceText by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf(initialStoreName) }

    val catalogSuggestions = remember(itemName) {
        val q = itemName.trim()
        if (q.isBlank()) emptyList()
        else GroceryCatalogHelper.CATALOG
            .filter { e ->
                e.name.contains(q, ignoreCase = true) ||
                    e.aliases.any { it.contains(q, ignoreCase = true) }
            }
            .take(6)
    }

    val brandSuggestions = remember(itemName) {
        PriceTrackerHelper.suggestedBrandsForItem(itemName)
    }

    val resolvedCategory = remember(itemName, initialCategory) {
        initialCategory.ifBlank {
            GroceryCatalogHelper.findCatalogMatch(itemName)?.category ?: "Other"
        }
    }

    ReviseUnifiedDialog(
        title = "Add / Update Price",
        subtitle = "Compare multiple brands & stores (Offline + Online)",
        confirmLabel = "Save Price",
        onDismiss = onDismiss,
        onConfirm = {
            val cleanName = itemName.trim()
            val priceVal = priceText.trim().replace("₹", "").toDoubleOrNull()
            val cleanStore = storeName.trim()
            if (cleanName.isBlank()) {
                onShowToast("Enter item name")
                return@ReviseUnifiedDialog
            }
            if (priceVal == null || priceVal <= 0.0) {
                onShowToast("Enter a valid price in ₹")
                return@ReviseUnifiedDialog
            }
            if (cleanStore.isBlank()) {
                onShowToast("Pick or type a store name")
                return@ReviseUnifiedDialog
            }
            onSave(
                PriceEntry(
                    id = UUID.randomUUID().toString(),
                    itemName = cleanName,
                    brand = brand.trim(),
                    packSize = packSize.trim(),
                    price = priceVal,
                    storeName = cleanStore,
                    category = resolvedCategory,
                    isOnline = PriceTrackerHelper.isOnlineStore(cleanStore),
                    source = "MANUAL",
                    recordedAt = System.currentTimeMillis()
                )
            )
            onDismiss()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it },
                label = { Text("Item (e.g. Detergent Powder, Tata Tea Gold)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("price_entry_item_input")
            )
            if (catalogSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    catalogSuggestions.forEach { entry ->
                        AssistChip(
                            onClick = { itemName = entry.name },
                            label = { Text(entry.name, maxLines = 1) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("Brand (optional, e.g. Surf Excel, Ariel, Vim)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("price_entry_brand_input")
            )
            if (brandSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    brandSuggestions.forEach { b ->
                        FilterChip(
                            selected = brand.equals(b, ignoreCase = true),
                            onClick = { brand = b },
                            label = { Text(b, maxLines = 1) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = packSize,
                    onValueChange = { packSize = it },
                    label = { Text("Pack (e.g. 1 kg)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("price_entry_pack_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f).testTag("price_entry_price_input")
                )
            }

            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it },
                label = { Text("Store / App (Offline or Online)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("price_entry_store_input")
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PriceTrackerHelper.STORE_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = storeName.equals(preset.name, ignoreCase = true),
                        onClick = { storeName = preset.name },
                        label = { Text(if (preset.isOnline) "🌐 ${preset.name}" else preset.name, maxLines = 1) }
                    )
                }
            }

            if (itemName.isNotBlank()) {
                Text(
                    "Check live online price (opens store app/browser):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Amazon Fresh", "Zepto", "Blinkit", "Swiggy Instamart", "Flipkart Minutes", "BigBasket", "Google").forEach { site ->
                        AssistChip(
                            onClick = {
                                val url = PriceTrackerHelper.buildOnlineSearchUrl(site, itemName, brand, packSize)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure { onShowToast("Could not open $site") }
                            },
                            leadingIcon = {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text(site, maxLines = 1) }
                        )
                    }
                }
            }
        }
    }
}
