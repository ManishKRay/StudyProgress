package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GroceryChecklistItem
import com.example.data.model.TaskRecurrence
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import java.util.UUID

data class GroceryListSavePayload(
    val title: String,
    val items: List<GroceryChecklistItem>,
    val dueEpochDay: Long,
    val recurrence: TaskRecurrence,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int
)

private fun readClipboard(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount == 0) return ""
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
}

fun shareGroceryListText(
    context: Context,
    title: String,
    items: List<GroceryChecklistItem>,
    preferWhatsApp: Boolean = false
) {
    val text = GroceryCatalogHelper.formatForShare(title, items)
    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Grocery List" })
        putExtra(Intent.EXTRA_TEXT, text)
    }
    if (preferWhatsApp) {
        val waIntent = Intent(baseIntent).apply { setPackage("com.whatsapp") }
        val launched = runCatching {
            context.startActivity(waIntent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
    runCatching {
        context.startActivity(Intent.createChooser(baseIntent, "Share list"))
    }
}

@Composable
fun GroceryChecklistDialog(
    initialTitle: String,
    initialItems: List<GroceryChecklistItem>,
    initialDueEpochDay: Long? = null,
    initialRecurrence: TaskRecurrence = TaskRecurrence.NONE,
    initialReminderEnabled: Boolean = false,
    initialReminderHour: Int = 9,
    initialReminderMinute: Int = 0,
    prefillPasteText: String? = null,
    onSaveList: (GroceryListSavePayload) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { SpacedRepetitionEngine.todayEpochDay() }
    val nextMonthDay = remember(today) {
        TodoTaskHelper.nextOccurrenceEpochDay(today, TaskRecurrence.MONTHLY) ?: (today + 30L)
    }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var listTitle by remember(initialTitle) {
        mutableStateOf(initialTitle.ifBlank { "Grocery List" })
    }
    var items by remember(initialItems, prefillPasteText) {
        val parsedPrefill = prefillPasteText
            ?.takeIf { it.isNotBlank() }
            ?.let { GroceryCatalogHelper.parseListText(it) }
            .orEmpty()
        mutableStateOf(if (parsedPrefill.isNotEmpty()) initialItems + parsedPrefill else initialItems)
    }
    var autoMonthly by remember(initialRecurrence) {
        mutableStateOf(initialRecurrence == TaskRecurrence.MONTHLY)
    }
    var dueEpochDay by remember(initialDueEpochDay, today) {
        mutableLongStateOf(initialDueEpochDay ?: today)
    }
    var reminderEnabled by remember(initialReminderEnabled) {
        mutableStateOf(initialReminderEnabled)
    }
    var reminderHour by remember(initialReminderHour) {
        mutableIntStateOf(initialReminderHour.coerceIn(0, 23))
    }
    var reminderMinute by remember(initialReminderMinute) {
        mutableIntStateOf(initialReminderMinute.coerceIn(0, 59))
    }
    var showTimePicker by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(GroceryCatalogHelper.CAT_ALL) }
    var customQty by remember { mutableStateOf("1") }
    var customUnit by remember { mutableStateOf("pcs") }
    var pasteInput by remember { mutableStateOf("") }
    var statusMessage by remember(prefillPasteText) {
        mutableStateOf(
            if (!prefillPasteText.isNullOrBlank()) "Imported items from shared message — review & save!"
            else null
        )
    }
    var activeSection by remember { mutableStateOf(0) } // 0 = My List, 1 = Add Catalog, 2 = WhatsApp Paste

    val catalogMatches = remember(searchQuery, selectedCategory) {
        GroceryCatalogHelper.searchCatalog(searchQuery, selectedCategory)
    }
    val checkedCount = remember(items) { items.count { it.isChecked } }

    fun addOrSkipItem(candidate: GroceryChecklistItem) {
        val existingIdx = items.indexOfFirst { it.name.equals(candidate.name, ignoreCase = true) }
        if (existingIdx >= 0) {
            statusMessage = "${candidate.name} is already in your list"
        } else {
            items = listOf(candidate) + items
            statusMessage = "Added ${candidate.name} (${candidate.qtyLabel})"
        }
    }

    fun loadMonthlyPantryPack() {
        val existing = items.map { it.name.lowercase() }.toMutableSet()
        val pack = GroceryCatalogHelper.monthlyPantryPack()
        val added = pack.filter { existing.add(it.name.lowercase()) }
        items = added + items
        autoMonthly = true
        dueEpochDay = nextMonthDay
        reminderEnabled = true
        if (listTitle.isBlank() || listTitle == "Grocery List") {
            listTitle = "Monthly Pantry & Grocery"
        }
        statusMessage = "Added ${added.size} monthly items (Oil, Masala, Dal, Grains, Salt, Sugar) · Scheduled for ${TodoTaskHelper.formatFullDate(nextMonthDay, today)}"
        activeSection = 0
    }

    fun addCustomFromSearch() {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) return
        val catalogHit = GroceryCatalogHelper.findCatalogMatch(trimmed)
        val entry = GroceryChecklistItem(
            id = UUID.randomUUID().toString(),
            name = catalogHit?.name ?: trimmed.replaceFirstChar { it.uppercase() },
            quantity = customQty.trim().ifBlank { catalogHit?.defaultQty ?: "1" },
            unit = customUnit.ifBlank { catalogHit?.defaultUnit ?: "pcs" },
            category = catalogHit?.category ?: "Other"
        )
        addOrSkipItem(entry)
        searchQuery = ""
        customQty = "1"
        customUnit = "pcs"
    }

    fun importPastedText(raw: String) {
        val parsed = GroceryCatalogHelper.parseListText(raw)
        if (parsed.isEmpty()) {
            statusMessage = "No items found. Paste text like '2 kg aloo, salt, 6 lemon'."
            return
        }
        val existingNames = items.map { it.name.lowercase() }.toMutableSet()
        val added = parsed.filter { existingNames.add(it.name.lowercase()) }
        items = added + items
        pasteInput = ""
        statusMessage = "Added ${added.size} item(s) with auto quantities!"
        activeSection = 0
    }

    ReviseUnifiedDialog(
        title = "Grocery & Checklist",
        subtitle = "${items.size} items · $checkedCount done · Oils, Masala, Dal, Grains, Veg & Monthly repeat",
        confirmLabel = "Save List",
        onDismiss = onDismiss,
        onConfirm = {
            onSaveList(
                GroceryListSavePayload(
                    title = listTitle.trim().ifBlank { "Grocery List" },
                    items = items,
                    dueEpochDay = dueEpochDay,
                    recurrence = if (autoMonthly) TaskRecurrence.MONTHLY else initialRecurrence.takeIf { it != TaskRecurrence.MONTHLY } ?: TaskRecurrence.NONE,
                    reminderEnabled = reminderEnabled,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute
                )
            )
            onDismiss()
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = listTitle,
                onValueChange = { listTitle = it },
                label = { Text("Task / List name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("grocery_title_input")
            )

            // Auto-Schedule Monthly Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (autoMonthly) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = BorderStroke(
                    1.dp,
                    if (autoMonthly) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Schedule Next Month", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (autoMonthly) "Keeps exact quantities & resets checks monthly"
                                else "Turn on to repeat Oil, Masala, Dal & Grains every month",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoMonthly,
                            onCheckedChange = { enabled ->
                                autoMonthly = enabled
                                if (enabled && dueEpochDay <= today) {
                                    reminderEnabled = true
                                }
                            },
                            modifier = Modifier.testTag("grocery_auto_monthly_switch")
                        )
                    }
                    AnimatedVisibility(visible = autoMonthly) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = dueEpochDay == today,
                                    onClick = { dueEpochDay = today },
                                    label = { Text("Start Today", maxLines = 1) },
                                    modifier = Modifier.testTag("grocery_schedule_today")
                                )
                                FilterChip(
                                    selected = dueEpochDay == nextMonthDay,
                                    onClick = { dueEpochDay = nextMonthDay },
                                    leadingIcon = {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Next Month (${TodoTaskHelper.dateBadgeLabel(nextMonthDay, today)})", maxLines = 1) },
                                    modifier = Modifier.testTag("grocery_schedule_next_month")
                                )
                                FilterChip(
                                    selected = reminderEnabled,
                                    onClick = { showTimePicker = true },
                                    leadingIcon = {
                                        Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = {
                                        Text(
                                            if (reminderEnabled) TodoTaskHelper.formatTime(reminderHour, reminderMinute, is24Hour)
                                            else "Set Time",
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("grocery_schedule_time_btn")
                                )
                            }
                            Text(
                                "Next auto-buy date: ${TodoTaskHelper.formatFullDate(dueEpochDay, today)}" +
                                    (if (reminderEnabled) " · ${TodoTaskHelper.formatTime(reminderHour, reminderMinute, is24Hour)}" else ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Share actions row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    enabled = items.isNotEmpty(),
                    onClick = { shareGroceryListText(context, listTitle, items, preferWhatsApp = true) },
                    modifier = Modifier.weight(1f).testTag("grocery_share_whatsapp_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp", maxLines = 1)
                }
                OutlinedButton(
                    enabled = items.isNotEmpty(),
                    onClick = { shareGroceryListText(context, listTitle, items, preferWhatsApp = false) },
                    modifier = Modifier.weight(1f).testTag("grocery_share_any_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1)
                }
            }

            // Mode switch chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    label = { Text("My List (${items.size})", maxLines = 1) },
                    modifier = Modifier.testTag("grocery_tab_list")
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    label = { Text("Auto-Add Catalog", maxLines = 1) },
                    modifier = Modifier.testTag("grocery_tab_catalog")
                )
                FilterChip(
                    selected = activeSection == 2,
                    onClick = { activeSection = 2 },
                    label = { Text("Copy / Paste", maxLines = 1) },
                    modifier = Modifier.testTag("grocery_tab_paste")
                )
            }

            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            when (activeSection) {
                0 -> {
                    if (items.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No items yet", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Load a full Monthly Pantry (Oils, Ghee, Masala, Dal, Grains, Salt & Sugar), browse the catalog, or paste from WhatsApp.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { loadMonthlyPantryPack() },
                                    modifier = Modifier.fillMaxWidth().testTag("grocery_add_monthly_pack_btn")
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Monthly Pantry Pack (Oil, Masala, Dal, Grains)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            val pack = GroceryCatalogHelper.essentialsStarterPack()
                                            items = pack
                                            statusMessage = "Added ${pack.size} essential items!"
                                        },
                                        modifier = Modifier.weight(1f).testTag("grocery_add_starter_pack_btn")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Essentials", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { activeSection = 1 },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Browse", maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else {
                        items.forEach { item ->
                            GroceryItemRow(
                                item = item,
                                onToggleCheck = {
                                    items = items.map {
                                        if (it.id == item.id) it.copy(isChecked = !it.isChecked) else it
                                    }
                                },
                                onChangeQty = { newQty ->
                                    items = items.map {
                                        if (it.id == item.id) it.copy(quantity = newQty) else it
                                    }
                                },
                                onCycleUnit = {
                                    val idx = GroceryCatalogHelper.UNITS.indexOf(item.unit)
                                    val nextUnit = GroceryCatalogHelper.UNITS[(idx + 1) % GroceryCatalogHelper.UNITS.size]
                                    items = items.map {
                                        if (it.id == item.id) it.copy(unit = nextUnit) else it
                                    }
                                },
                                onDelete = { items = items.filterNot { it.id == item.id } }
                            )
                        }
                    }
                }

                1 -> {
                    OutlinedButton(
                        onClick = { loadMonthlyPantryPack() },
                        modifier = Modifier.fillMaxWidth().testTag("grocery_catalog_monthly_pack_btn")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load Monthly Pack & Schedule Next Month", maxLines = 1)
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search oil, ghee, masala, dal, grain, salt, sugar…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("grocery_search_input")
                    )

                    if (searchQuery.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = customQty,
                                onValueChange = { raw -> customQty = raw.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                label = { Text("Qty") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(72.dp)
                            )
                            OutlinedButton(
                                onClick = {
                                    val idx = GroceryCatalogHelper.UNITS.indexOf(customUnit)
                                    customUnit = GroceryCatalogHelper.UNITS[(idx + 1) % GroceryCatalogHelper.UNITS.size]
                                }
                            ) {
                                Text(customUnit, maxLines = 1)
                            }
                            Button(
                                onClick = { addCustomFromSearch() },
                                modifier = Modifier.weight(1f).testTag("grocery_add_custom_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add \"${searchQuery.trim().take(12)}\"", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GroceryCatalogHelper.CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, maxLines = 1) },
                                modifier = Modifier.testTag("grocery_cat_${cat.lowercase().replace(" ", "_").replace("&", "and")}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${catalogMatches.size} items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                val existing = items.map { it.name.lowercase() }.toMutableSet()
                                val toAdd = catalogMatches
                                    .filter { existing.add(it.name.lowercase()) }
                                    .map(GroceryCatalogHelper::toChecklistItem)
                                items = toAdd + items
                                statusMessage = "Added ${toAdd.size} item(s) from $selectedCategory"
                            },
                            modifier = Modifier.testTag("grocery_add_all_btn")
                        ) {
                            Text("Auto-add All (${catalogMatches.size})")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        catalogMatches.take(50).forEach { entry ->
                            val alreadyAdded = items.any { it.name.equals(entry.name, ignoreCase = true) }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (alreadyAdded) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (alreadyAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { addOrSkipItem(GroceryCatalogHelper.toChecklistItem(entry)) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${entry.category} · Default ${entry.defaultQty} ${entry.defaultUnit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        if (alreadyAdded) "Added ✓" else "+ Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Text(
                        "Paste a list from WhatsApp, Notes, or SMS. Quantities & units are detected automatically (extras default to 1 pcs).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val clip = readClipboard(context)
                            if (clip.isBlank()) {
                                statusMessage = "Clipboard is empty"
                            } else {
                                pasteInput = clip
                                importPastedText(clip)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("grocery_paste_clipboard_btn")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste from WhatsApp / Clipboard")
                    }
                    OutlinedTextField(
                        value = pasteInput,
                        onValueChange = { pasteInput = it },
                        label = { Text("Example: 2 L mustard oil, 200g haldi, 2kg dal, salt") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("grocery_paste_input")
                    )
                    Button(
                        enabled = pasteInput.isNotBlank(),
                        onClick = { importPastedText(pasteInput) },
                        modifier = Modifier.fillMaxWidth().testTag("grocery_parse_import_btn")
                    ) {
                        Text("Auto-Detect Qty & Add Items")
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        "Tip: You can also share any text list directly from WhatsApp → Share → StudyProgress!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }

    if (showTimePicker) {
        TaskMaterialTimePickerDialog(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            onConfirmTime = { h, m ->
                reminderHour = h
                reminderMinute = m
                reminderEnabled = true
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
private fun GroceryItemRow(
    item: GroceryChecklistItem,
    onToggleCheck: () -> Unit,
    onChangeQty: (String) -> Unit,
    onCycleUnit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (item.isChecked) 0.2f else 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleCheck,
                modifier = Modifier.testTag("grocery_item_check_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isChecked) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = if (item.isChecked) "Uncheck item" else "Mark item done",
                    tint = if (item.isChecked) StatusMastered else MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    item.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = {
                    val cur = item.quantity.toDoubleOrNull() ?: 1.0
                    val next = if (cur >= 100) cur + 50 else if (cur >= 10) cur + 5 else cur + 1
                    val formatted = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
                    onChangeQty(formatted)
                },
                modifier = Modifier.testTag("grocery_item_qty_${item.id}")
            ) {
                Text(item.qtyLabel, style = MaterialTheme.typography.labelSmall.tabular(), maxLines = 1)
            }
            TextButton(onClick = onCycleUnit) {
                Text(item.unit, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = StatusWeak)
            }
        }
    }
}
