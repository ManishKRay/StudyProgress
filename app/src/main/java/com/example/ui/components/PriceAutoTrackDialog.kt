package com.example.ui.components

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrackedPriceItem
import com.example.ui.theme.ReviseUnifiedDialog
import java.util.UUID

@Composable
fun PriceAutoTrackDialog(
    initialItem: TrackedPriceItem? = null,
    prefillItemName: String = "",
    prefillBrand: String = "",
    prefillPackSize: String = "",
    prefillCategory: String = "",
    onSave: (TrackedPriceItem) -> Unit,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var itemName by remember { mutableStateOf(initialItem?.itemName ?: prefillItemName) }
    var brand by remember { mutableStateOf(initialItem?.brand ?: prefillBrand) }
    var packSize by remember { mutableStateOf(initialItem?.packSize ?: prefillPackSize) }
    var targetPriceText by remember {
        mutableStateOf(
            initialItem?.targetPrice?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var selectedSites by remember {
        mutableStateOf(
            initialItem?.trackedSites?.toSet()
                ?: WebsitePriceTracker.DEFAULT_TRACKED_WEBSITES.toSet()
        )
    }
    var customUrlInput by remember { mutableStateOf("") }
    var customUrls by remember { mutableStateOf(initialItem?.customUrls.orEmpty()) }
    var autoCheckEnabled by remember { mutableStateOf(initialItem?.autoCheckEnabled ?: true) }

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

    val resolvedCategory = remember(itemName, initialItem, prefillCategory) {
        initialItem?.category?.takeIf { it.isNotBlank() && it != "Other" }
            ?: prefillCategory.ifBlank {
                GroceryCatalogHelper.findCatalogMatch(itemName)?.category ?: "Other"
            }
    }

    ReviseUnifiedDialog(
        title = if (initialItem == null) "Track Item Across Websites" else "Edit Auto-Tracked Item",
        subtitle = "Checks all selected websites & custom links automatically",
        confirmLabel = if (initialItem == null) "Start Tracking" else "Save Changes",
        onDismiss = onDismiss,
        onConfirm = {
            val cleanName = itemName.trim()
            if (cleanName.isBlank()) {
                onShowToast("Enter item name to track")
                return@ReviseUnifiedDialog
            }
            // Also include any URL left sitting in the input box if valid
            val finalCustomUrls = if (customUrlInput.isNotBlank()) {
                val normalized = WebsitePriceTracker.normalizeCustomUrl(customUrlInput)
                if (normalized.isNotBlank() && normalized !in customUrls) {
                    customUrls + normalized
                } else {
                    customUrls
                }
            } else {
                customUrls
            }
            if (selectedSites.isEmpty() && finalCustomUrls.isEmpty()) {
                onShowToast("Select at least one website or add a product URL")
                return@ReviseUnifiedDialog
            }
            val parsedTarget = targetPriceText.trim().replace("₹", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val saved = TrackedPriceItem(
                id = initialItem?.id ?: UUID.randomUUID().toString(),
                itemName = cleanName,
                brand = brand.trim(),
                packSize = packSize.trim(),
                category = resolvedCategory,
                targetPrice = parsedTarget,
                trackedSites = WebsitePriceTracker.DEFAULT_TRACKED_WEBSITES.filter { it in selectedSites },
                customUrls = finalCustomUrls,
                autoCheckEnabled = autoCheckEnabled,
                siteStatuses = initialItem?.siteStatuses.orEmpty(),
                lastCheckedAt = initialItem?.lastCheckedAt ?: 0L,
                createdAt = initialItem?.createdAt ?: System.currentTimeMillis()
            )
            onSave(saved)
            onDismiss()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it },
                label = { Text("Item (e.g. Tata Tea Gold, Basmati Rice)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("autotrack_item_input")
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
                label = { Text("Brand (optional, e.g. India Gate, Surf Excel)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("autotrack_brand_input")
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
                    modifier = Modifier.weight(1f).testTag("autotrack_pack_input")
                )
                OutlinedTextField(
                    value = targetPriceText,
                    onValueChange = { targetPriceText = it },
                    label = { Text("Alert ≤ ₹ (opt.)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f).testTag("autotrack_target_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Websites (${selectedSites.size}/${WebsitePriceTracker.DEFAULT_TRACKED_WEBSITES.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row {
                    TextButton(onClick = { selectedSites = WebsitePriceTracker.DEFAULT_TRACKED_WEBSITES.toSet() }) {
                        Text("All", maxLines = 1)
                    }
                    TextButton(onClick = { selectedSites = emptySet() }) {
                        Text("None", maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WebsitePriceTracker.DEFAULT_TRACKED_WEBSITES.forEach { site ->
                    val checked = site in selectedSites
                    FilterChip(
                        selected = checked,
                        onClick = {
                            selectedSites = if (checked) selectedSites - site else selectedSites + site
                        },
                        label = { Text(site, maxLines = 1) }
                    )
                }
            }

            Text(
                "Add any product URL (optional — works for any website)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = customUrlInput,
                    onValueChange = { customUrlInput = it },
                    label = { Text("https://... product link") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("autotrack_custom_url_input")
                )
                IconButton(
                    onClick = {
                        val normalized = WebsitePriceTracker.normalizeCustomUrl(customUrlInput)
                        if (normalized.isBlank()) {
                            onShowToast("Enter a valid http/https URL")
                        } else if (normalized in customUrls) {
                            onShowToast("URL already added")
                        } else {
                            customUrls = customUrls + normalized
                            customUrlInput = ""
                        }
                    },
                    modifier = Modifier.testTag("autotrack_add_url_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add custom URL")
                }
            }

            customUrls.forEach { url ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${WebsitePriceTracker.labelForCustomUrl(url)} · $url",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { customUrls = customUrls - url }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove URL", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Check automatically in background", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Free on-device HTML/JSON-LD check. JS/bot-protected apps show a 1-tap Open & Log ₹ button.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoCheckEnabled,
                    onCheckedChange = { autoCheckEnabled = it },
                    modifier = Modifier.testTag("autotrack_bg_switch")
                )
            }
        }
    }
}
