package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PriceEntry
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_ONLINE_APPS = listOf(
    "Amazon Fresh",
    "Zepto",
    "Blinkit",
    "Swiggy Instamart",
    "Flipkart Minutes",
    "BigBasket"
)

@Composable
fun SmartShoppingPlanCard(
    plan: Map<String, List<PriceTrackerHelper.SmartBuySuggestion>>,
    onSharePlan: (String) -> Unit
) {
    if (plan.isEmpty()) return
    val totalSavings = remember(plan) {
        plan.values.flatten().sumOf { it.savingsVsHighest }
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("smart_shopping_plan_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Shopping Assistant Plan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Best store/app for each item" +
                            if (totalSavings > 0.0) " · Est. Save ${PriceTrackerHelper.formatRupee(totalSavings)}" else "",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = StatusMastered
                    )
                }
                TextButton(
                    onClick = {
                        val text = buildString {
                            appendLine("Smart Shopping Plan")
                            plan.forEach { (store, items) ->
                                val prefix = if (items.firstOrNull()?.isOnline == true) "🌐 " else ""
                                appendLine("\n$prefix$store:")
                                items.forEach { s ->
                                    val priceStr = if (s.price > 0.0) " (${PriceTrackerHelper.formatRupee(s.price)})" else ""
                                    val brandStr = if (s.brand.isNotBlank()) " [${s.brand}]" else ""
                                    appendLine("• ${s.itemName}$brandStr$priceStr")
                                }
                            }
                        }.trim()
                        onSharePlan(text)
                    }
                ) {
                    Text("Share", maxLines = 1)
                }
            }
            plan.forEach { (store, items) ->
                val isOnline = items.firstOrNull()?.isOnline == true
                val names = items.joinToString(", ") { s ->
                    if (s.price > 0.0) "${s.itemName} (${PriceTrackerHelper.formatRupee(s.price)})" else s.itemName
                }
                Text(
                    text = "${if (isOnline) "🌐 " else "📍 "}$store: $names",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun PriceTrackerHeaderAndControls(
    entries: List<PriceEntry>,
    searchQuery: String,
    selectedStoreFilter: String,
    onSearchChange: (String) -> Unit,
    onSelectStoreFilter: (String) -> Unit,
    onOpenAddPrice: () -> Unit,
    onOpenScanBill: () -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit
) {
    val itemGroups = remember(entries) { PriceTrackerHelper.groupByItemAcrossBrands(entries) }
    val totalSavings = remember(itemGroups) { itemGroups.sumOf { it.maxSavingsAcrossBrands } }
    val uniqueStores = remember(entries) {
        entries.map { it.storeName.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val brandCount = remember(itemGroups) {
        itemGroups.sumOf { it.brandSummaries.size }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Smart Savings Summary Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("price_savings_summary_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Savings, contentDescription = null, tint = StatusMastered)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Smart Savings & Price Tracker", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${itemGroups.size} items · $brandCount brand packs · ${uniqueStores.size} stores · ${entries.size} records",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (totalSavings > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StatusMastered.copy(alpha = 0.18f)
                        ) {
                            Text(
                                "Save ${PriceTrackerHelper.formatRupee(totalSavings)}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = StatusMastered,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenAddPrice,
                        modifier = Modifier.weight(1f).testTag("price_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Price", maxLines = 1)
                    }
                    Button(
                        onClick = onOpenScanBill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.weight(1f).testTag("price_scan_bill_btn")
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan Bill", maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportCsv,
                        modifier = Modifier.weight(1f).testTag("price_import_csv_btn")
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import CSV", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = entries.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("price_export_csv_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export CSV", maxLines = 1)
                    }
                }
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Search item, brand, or store") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("price_search_input")
        )

        // Store & Channel filters
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("All", "Online", "Offline").forEach { key ->
                FilterChip(
                    selected = selectedStoreFilter.equals(key, ignoreCase = true),
                    onClick = { onSelectStoreFilter(key) },
                    label = { Text(key, maxLines = 1) }
                )
            }
            uniqueStores.forEach { store ->
                FilterChip(
                    selected = selectedStoreFilter.equals(store, ignoreCase = true),
                    onClick = { onSelectStoreFilter(if (selectedStoreFilter.equals(store, ignoreCase = true)) "All" else store) },
                    label = { Text(store, maxLines = 1) }
                )
            }
        }
    }
}

@Composable
fun MultiBrandPriceCard(
    group: MultiBrandItemGroup,
    onAddBrandPrice: (itemName: String, brand: String, packSize: String, category: String) -> Unit,
    onAddToGrocery: (itemName: String, brand: String, store: String, price: Double, category: String) -> Unit,
    onTrackAcrossWebsites: (itemName: String, brand: String, packSize: String, category: String) -> Unit = { _, _, _, _ -> },
    onDeleteEntry: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.itemName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${group.brandSummaries.size} brand${if (group.brandSummaries.size == 1) "" else "s"} · ${group.onlineCount} online · ${group.offlineCount} store · ${group.totalHistoryCount} history",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (group.maxSavingsAcrossBrands > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StatusMastered.copy(alpha = 0.16f)
                    ) {
                        Text(
                            "Save ${PriceTrackerHelper.formatRupee(group.maxSavingsAcrossBrands)}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = StatusMastered,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide price history" else "Show price history"
                    )
                }
            }

            // Best overall banner
            val best = group.cheapestOverall
            val bestBrandPack = listOf(best.brand, best.packSize).filter { it.isNotBlank() }.joinToString(" · ")
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BEST: ${PriceTrackerHelper.formatRupee(best.price)} @ ${if (best.isOnline) "🌐 " else ""}${best.storeName}" +
                            if (bestBrandPack.isNotBlank()) " ($bestBrandPack)" else "",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = StatusMastered,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onAddToGrocery(best.itemName, best.brand, best.storeName, best.price, best.category)
                        }
                    ) {
                        Icon(
                            Icons.Default.AddShoppingCart,
                            contentDescription = "Add cheapest option to Grocery List",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick multi-brand summary chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                group.brandSummaries.forEach { bs ->
                    val labelBrand = bs.brand.ifBlank { "Standard" }
                    val labelPack = if (bs.packSize.isNotBlank()) " ${bs.packSize}" else ""
                    val storePrefix = if (bs.cheapestEntry.isOnline) "🌐 " else ""
                    AssistChip(
                        onClick = { expanded = true },
                        label = {
                            Text(
                                "$labelBrand$labelPack: ${PriceTrackerHelper.formatRupee(bs.cheapestEntry.price)} @ $storePrefix${bs.cheapestEntry.storeName}",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.tabular()
                            )
                        }
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    group.brandSummaries.forEach { bs ->
                        val brandHeader = listOf(bs.brand.ifBlank { "Standard / Loose" }, bs.packSize)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    brandHeader,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        onAddBrandPrice(group.itemName, bs.brand, bs.packSize, group.category)
                                    }
                                ) {
                                    Text("+ Update", maxLines = 1)
                                }
                            }

                            // Per-store latest comparison
                            bs.latestByStore.forEachIndexed { idx, se ->
                                val diff = se.price - bs.cheapestEntry.price
                                val tag = if (idx == 0) "BEST" else "+${PriceTrackerHelper.formatRupee(diff)}"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp)
                                ) {
                                    Text(
                                        "${if (se.isOnline) "🌐 " else ""}${se.storeName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        PriceTrackerHelper.formatRupee(se.price),
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        tag,
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = if (idx == 0) StatusMastered else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "${dateFmt.format(Date(se.recordedAt))} (${se.source.lowercase().replace('_', ' ')})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(onClick = { onDeleteEntry(se.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete price record", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            // Live online & quick-commerce price check for this specific brand
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QUICK_ONLINE_APPS.forEach { site ->
                                    AssistChip(
                                        onClick = {
                                            val url = PriceTrackerHelper.buildOnlineSearchUrl(site, group.itemName, bs.brand, bs.packSize)
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure { onShowToast("Could not open $site") }
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                                        },
                                        label = { Text(site, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onAddBrandPrice(group.itemName, "", "", group.category)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Brand", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onTrackAcrossWebsites(group.itemName, best.brand, best.packSize, group.category)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.TrackChanges, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Auto-Track", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
