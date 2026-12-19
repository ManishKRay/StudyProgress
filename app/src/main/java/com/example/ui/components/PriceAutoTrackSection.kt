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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrackedPriceItem
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutoTrackWatchlistCard(
    trackedItems: List<TrackedPriceItem>,
    checkingIds: Set<String>,
    autoCheckEnabled: Boolean,
    intervalHours: Int,
    onToggleAutoCheck: (Boolean, Int) -> Unit,
    onAddTrackedItem: () -> Unit,
    onEditTrackedItem: (TrackedPriceItem) -> Unit,
    onDeleteTrackedItem: (String) -> Unit,
    onCheckItem: (String) -> Unit,
    onCheckAll: () -> Unit,
    onLogPriceForSite: (itemName: String, brand: String, packSize: String, category: String, storeName: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val anyChecking = checkingIds.isNotEmpty()
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("autotrack_watchlist_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.TrackChanges, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Auto-Track Every Website (${trackedItems.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (trackedItems.isEmpty()) "Add any item to check Amazon, Flipkart, Zepto, Blinkit & custom URLs"
                        else if (autoCheckEnabled) "Auto-checks every ${intervalHours}h in background"
                        else "Background auto-check paused",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoCheckEnabled,
                    onCheckedChange = { onToggleAutoCheck(it, intervalHours) },
                    modifier = Modifier.testTag("autotrack_master_switch")
                )
            }

            if (autoCheckEnabled) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Every:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    WebsitePriceTracker.INTERVAL_OPTIONS_HOURS.forEach { hrs ->
                        FilterChip(
                            selected = intervalHours == hrs,
                            onClick = { onToggleAutoCheck(true, hrs) },
                            label = { Text("${hrs}h", maxLines = 1) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddTrackedItem,
                    modifier = Modifier.weight(1f).testTag("autotrack_add_item_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Track Item", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCheckAll,
                    enabled = trackedItems.isNotEmpty() && !anyChecking,
                    modifier = Modifier.weight(1f).testTag("autotrack_check_all_btn")
                ) {
                    if (anyChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(if (anyChecking) "Checking..." else "Check All", maxLines = 1)
                }
            }

            if (trackedItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    trackedItems.forEach { item ->
                        TrackedItemRow(
                            item = item,
                            isChecking = item.id in checkingIds,
                            dateFmt = dateFmt,
                            onCheckNow = { onCheckItem(item.id) },
                            onEdit = { onEditTrackedItem(item) },
                            onDelete = { onDeleteTrackedItem(item.id) },
                            onOpenUrl = { url, siteName ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure { onShowToast("Could not open $siteName") }
                            },
                            onLogPrice = { siteName ->
                                onLogPriceForSite(item.itemName, item.brand, item.packSize, item.category, siteName)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackedItemRow(
    item: TrackedPriceItem,
    isChecking: Boolean,
    dateFmt: SimpleDateFormat,
    onCheckNow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onLogPrice: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val okStatuses = remember(item.siteStatuses) {
        item.siteStatuses.filter { it.status == WebsitePriceTracker.STATUS_OK && it.lastPrice > 0.0 }
            .sortedBy { it.lastPrice }
    }
    val bestStatus = okStatuses.firstOrNull()
    val targets = remember(item) { WebsitePriceTracker.buildTargetsForItem(item) }
    val statusByUrl = remember(item.siteStatuses) { item.siteStatuses.associateBy { it.url.lowercase(Locale.ROOT) } }
    val subtitleParts = listOfNotNull(
        item.brand.takeIf { it.isNotBlank() },
        item.packSize.takeIf { it.isNotBlank() },
        "${targets.size} sites"
    ).joinToString(" · ")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().testTag("autotrack_item_row_${item.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.itemName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        subtitleParts + if (item.lastCheckedAt > 0L) " · ${dateFmt.format(Date(item.lastCheckedAt))}" else " · Not checked yet",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.targetPrice > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            "≤ ${PriceTrackerHelper.formatRupee(item.targetPrice)}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(onClick = onCheckNow, enabled = !isChecking) {
                    if (isChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Check ${item.itemName} across websites", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide website statuses" else "Show website statuses"
                    )
                }
            }

            if (bestStatus != null) {
                val hitTarget = item.targetPrice > 0.0 && bestStatus.lastPrice <= item.targetPrice
                Text(
                    "Lowest live: ${PriceTrackerHelper.formatRupee(bestStatus.lastPrice)} @ ${bestStatus.siteName}" +
                        if (hitTarget) " · Target reached!" else "",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = StatusMastered
                )
            }

            // Quick status pills for all tracked websites
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                targets.forEach { (siteName, url) ->
                    val st = statusByUrl[url.lowercase(Locale.ROOT)]
                    val label = when {
                        st?.status == WebsitePriceTracker.STATUS_OK && st.lastPrice > 0.0 ->
                            "${PriceTrackerHelper.formatRupee(st.lastPrice)} · $siteName"
                        st?.status == WebsitePriceTracker.STATUS_BLOCKED -> "Open · $siteName"
                        else -> siteName
                    }
                    AssistChip(
                        onClick = { onOpenUrl(url, siteName) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (st?.status == WebsitePriceTracker.STATUS_OK) Icons.Default.Language else Icons.Default.OpenInBrowser,
                                contentDescription = null,
                                tint = when (st?.status) {
                                    WebsitePriceTracker.STATUS_OK -> StatusMastered
                                    WebsitePriceTracker.STATUS_BLOCKED -> StatusWeak
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall.tabular()) }
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider()
                    targets.forEach { (siteName, url) ->
                        val st = statusByUrl[url.lowercase(Locale.ROOT)]
                        val noteText = when {
                            st == null -> "Tap refresh to check"
                            st.statusNote.isNotBlank() -> st.statusNote
                            st.status == WebsitePriceTracker.STATUS_OK -> PriceTrackerHelper.formatRupee(st.lastPrice)
                            else -> "Tap Open to check"
                        }
                        val noteColor = when (st?.status) {
                            WebsitePriceTracker.STATUS_OK -> StatusMastered
                            WebsitePriceTracker.STATUS_BLOCKED, WebsitePriceTracker.STATUS_ERROR -> StatusWeak
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(siteName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(noteText, style = MaterialTheme.typography.labelSmall.tabular(), color = noteColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { onOpenUrl(url, siteName) }) {
                                Text("Open", maxLines = 1)
                            }
                            TextButton(onClick = { onLogPrice(siteName) }) {
                                Text("Log ₹", maxLines = 1)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", maxLines = 1)
                        }
                        TextButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = StatusWeak)
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", maxLines = 1, color = StatusWeak)
                        }
                    }
                }
            }
        }
    }
}
