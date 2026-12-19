package com.example.ui.components

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GroceryChecklistItem
import com.example.data.model.SavedPlace
import com.example.data.model.TaskRecurrence
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.tabular
import java.util.Calendar
import java.util.UUID

data class GroceryListSavePayload(
    val title: String,
    val items: List<GroceryChecklistItem>,
    val dueEpochDay: Long,
    val recurrence: TaskRecurrence,
    val monthlyWeekendOnly: Boolean,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val linkedPlace: SavedPlace? = null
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
    preferWhatsApp: Boolean = false,
    filterPlace: String? = null
) {
    val text = GroceryCatalogHelper.formatForShare(title, items, filterPlace)
    val subject = if (!filterPlace.isNullOrBlank()) "${title.ifBlank { "Grocery List" }} · $filterPlace" else title.ifBlank { "Grocery List" }
    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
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
    lastQuantities: Map<String, String> = emptyMap(),
    lastPlaces: Map<String, String> = emptyMap(),
    savedPlaces: List<SavedPlace> = emptyList(),
    priceEntries: List<com.example.data.model.PriceEntry> = emptyList(),
    initialDueEpochDay: Long? = null,
    initialRecurrence: TaskRecurrence = TaskRecurrence.NONE,
    initialMonthlyWeekendOnly: Boolean = true,
    initialReminderEnabled: Boolean = false,
    initialReminderHour: Int = 9,
    initialReminderMinute: Int = 0,
    prefillPasteText: String? = null,
    onOpenSavedPlaces: (() -> Unit)? = null,
    onSaveList: (GroceryListSavePayload) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { SpacedRepetitionEngine.todayEpochDay() }
    val nextMonthSat = remember(today) {
        TodoTaskHelper.nextMonthWeekendEpochDay(today, Calendar.SATURDAY)
    }
    val nextMonthSun = remember(today) {
        TodoTaskHelper.nextMonthWeekendEpochDay(today, Calendar.SUNDAY)
    }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val savedPlaceNames = remember(savedPlaces) { savedPlaces.map { it.name } }

    var listTitle by remember(initialTitle) {
        mutableStateOf(initialTitle.ifBlank { "Grocery List" })
    }
    val prefillReport = remember(prefillPasteText, lastQuantities, lastPlaces, savedPlaceNames) {
        prefillPasteText?.takeIf { it.isNotBlank() }?.let {
            GroceryCatalogHelper.parseListTextWithReport(it, lastQuantities, lastPlaces, savedPlaceNames)
        }
    }
    var items by remember(initialItems, prefillReport) {
        val parsed = prefillReport?.items.orEmpty()
        mutableStateOf(if (parsed.isNotEmpty()) initialItems + parsed else initialItems)
    }
    var autoMonthly by remember(initialRecurrence) {
        mutableStateOf(initialRecurrence == TaskRecurrence.MONTHLY)
    }
    var monthlyWeekendOnly by remember(initialMonthlyWeekendOnly) {
        mutableStateOf(initialMonthlyWeekendOnly)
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
    var linkedPlace by remember { mutableStateOf<SavedPlace?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(GroceryCatalogHelper.CAT_ALL) }
    var selectedMarketFilter by remember { mutableStateOf<String?>(null) }
    var placePickerItem by remember { mutableStateOf<GroceryChecklistItem?>(null) }
    var customQty by remember { mutableStateOf("") }
    var customUnit by remember { mutableStateOf("pcs") }
    var pasteInput by remember { mutableStateOf("") }
    var lastAutoFixes by remember(prefillReport) { mutableStateOf(prefillReport?.autoFixes.orEmpty()) }
    var statusMessage by remember(prefillReport) {
        mutableStateOf(
            if (prefillReport != null && prefillReport.items.isNotEmpty()) {
                val fixNote = if (prefillReport.autoFixes.isNotEmpty()) {
                    " · Auto-fixed: ${prefillReport.autoFixes.joinToString(", ")}"
                } else ""
                "Imported ${prefillReport.items.size} item(s) from WhatsApp$fixNote"
            } else null
        )
    }
    var activeSection by remember { mutableStateOf(0) } // 0 = My List, 1 = Indian Catalog, 2 = Copy / Paste

    val catalogMatches = remember(searchQuery, selectedCategory) {
        GroceryCatalogHelper.searchCatalog(searchQuery, selectedCategory)
    }
    val visibleItems = remember(items, selectedMarketFilter) {
        val filter = selectedMarketFilter
        when {
            filter.isNullOrBlank() -> items
            filter.equals(GroceryCatalogHelper.ANY_STORE_LABEL, ignoreCase = true) ->
                items.filter { it.preferredPlace.isBlank() }
            else -> items.filter { it.preferredPlace.equals(filter, ignoreCase = true) }
        }
    }
    val checkedCount = remember(items) { items.count { it.isChecked } }

    fun stepItemQuantity(itemId: String, deltaSign: Int) {
        items = items.map { item ->
            if (item.id == itemId) {
                val nextQty = GroceryCatalogHelper.stepQuantity(item.quantity, item.unit, deltaSign)
                item.copy(quantity = nextQty)
            } else {
                item
            }
        }
    }

    fun addOrBumpItem(candidate: GroceryChecklistItem) {
        val existingIdx = items.indexOfFirst { it.name.equals(candidate.name, ignoreCase = true) }
        if (existingIdx >= 0) {
            val existing = items[existingIdx]
            stepItemQuantity(existing.id, +1)
            val updatedQty = items.firstOrNull { it.id == existing.id }?.qtyLabel.orEmpty()
            statusMessage = "Increased ${existing.name}${if (updatedQty.isNotBlank()) " → $updatedQty" else ""}"
        } else {
            items = listOf(candidate) + items
            val label = candidate.qtyLabel.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: " (tap + to set qty)"
            statusMessage = "Added ${candidate.name}$label"
        }
    }

    fun loadMonthlyPantryPack() {
        val existing = items.map { it.name.lowercase() }.toMutableSet()
        val pack = GroceryCatalogHelper.monthlyPantryPack(lastQuantities, lastPlaces)
        val added = pack.filter { existing.add(it.name.lowercase()) }
        items = added + items
        autoMonthly = true
        monthlyWeekendOnly = true
        dueEpochDay = nextMonthSat
        reminderEnabled = true
        if (listTitle.isBlank() || listTitle == "Grocery List") {
            listTitle = "Monthly Pantry & Grocery"
        }
        statusMessage = "Added ${added.size} monthly items (remembered qty & market) · Scheduled for ${TodoTaskHelper.formatFullDate(nextMonthSat, today)}"
        activeSection = 0
    }

    fun addCustomFromSearch() {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) return
        val catalogHit = GroceryCatalogHelper.findCatalogMatch(trimmed)
        val finalName = catalogHit?.name ?: trimmed.replaceFirstChar { it.uppercase() }
        val remembered = GroceryCatalogHelper.decodeLastQty(lastQuantities[GroceryCatalogHelper.keyFor(finalName)])
        val rememberedPlace = GroceryCatalogHelper.placeForItem(lastPlaces, finalName).orEmpty()
        val entry = GroceryChecklistItem(
            id = UUID.randomUUID().toString(),
            name = finalName,
            quantity = customQty.trim().ifBlank { remembered?.first.orEmpty() },
            unit = customUnit.ifBlank { remembered?.second ?: catalogHit?.suggestedUnit ?: "pcs" },
            category = catalogHit?.category ?: "Other",
            preferredPlace = rememberedPlace
        )
        addOrBumpItem(entry)
        searchQuery = ""
        customQty = ""
    }

    fun importPastedText(raw: String) {
        val report = GroceryCatalogHelper.parseListTextWithReport(raw, lastQuantities, lastPlaces, savedPlaceNames)
        if (report.items.isEmpty()) {
            statusMessage = "No items found. Try '3 kg chana dal at sarai station' or '½ kg aloo, haldi @ Sarai'."
            return
        }
        val existingNames = items.map { it.name.lowercase() }.toMutableSet()
        val added = report.items.filter { existingNames.add(it.name.lowercase()) }
        items = added + items
        lastAutoFixes = report.autoFixes
        pasteInput = ""
        val fixSummary = if (report.autoFixes.isNotEmpty()) " · Auto-fixed: ${report.autoFixes.joinToString(", ")}" else ""
        statusMessage = "Added ${added.size} item(s)$fixSummary"
        activeSection = 0
    }

    val voiceGroceryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                importPastedText(spoken)
            }
        }
    }

    fun launchGroceryVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say e.g. '3 kg chana dal at sarai station'")
        }
        runCatching { voiceGroceryLauncher.launch(intent) }.onFailure {
            statusMessage = "Voice input is unavailable on this device"
        }
    }

    ReviseUnifiedDialog(
        title = "Indian Grocery & List",
        subtitle = "${items.size} items · $checkedCount done · Remembers qty & cheapest market",
        confirmLabel = "Save List",
        onDismiss = onDismiss,
        onConfirm = {
            val effectiveDue = if (autoMonthly && monthlyWeekendOnly && !TodoTaskHelper.isWeekend(dueEpochDay) && dueEpochDay > today) {
                TodoTaskHelper.nextMonthWeekendEpochDay(today, Calendar.SATURDAY)
            } else {
                dueEpochDay
            }
            onSaveList(
                GroceryListSavePayload(
                    title = listTitle.trim().ifBlank { "Grocery List" },
                    items = items,
                    dueEpochDay = effectiveDue,
                    recurrence = if (autoMonthly) TaskRecurrence.MONTHLY else initialRecurrence.takeIf { it != TaskRecurrence.MONTHLY } ?: TaskRecurrence.NONE,
                    monthlyWeekendOnly = autoMonthly,
                    reminderEnabled = reminderEnabled,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute,
                    linkedPlace = linkedPlace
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

            // Auto-Schedule Next Month (Saturday / Sunday only)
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
                            Text("Auto-Schedule Next Month (Sat / Sun)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (autoMonthly) "Repeats ONLY on Saturday / Sunday · keeps your last qty"
                                else "Turn on to auto-schedule next month on Sat or Sun",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoMonthly,
                            onCheckedChange = { enabled ->
                                autoMonthly = enabled
                                if (enabled) {
                                    monthlyWeekendOnly = true
                                    if (!TodoTaskHelper.isWeekend(dueEpochDay) && dueEpochDay != today) {
                                        dueEpochDay = nextMonthSat
                                    }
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
                                    selected = dueEpochDay == nextMonthSat,
                                    onClick = { dueEpochDay = nextMonthSat },
                                    leadingIcon = {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Sat · ${TodoTaskHelper.dateBadgeLabel(nextMonthSat, today)}", maxLines = 1) },
                                    modifier = Modifier.testTag("grocery_schedule_next_sat")
                                )
                                FilterChip(
                                    selected = dueEpochDay == nextMonthSun,
                                    onClick = { dueEpochDay = nextMonthSun },
                                    leadingIcon = {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Sun · ${TodoTaskHelper.dateBadgeLabel(nextMonthSun, today)}", maxLines = 1) },
                                    modifier = Modifier.testTag("grocery_schedule_next_sun")
                                )
                                FilterChip(
                                    selected = dueEpochDay == today,
                                    onClick = { dueEpochDay = today },
                                    label = { Text("Shop Today", maxLines = 1) },
                                    modifier = Modifier.testTag("grocery_schedule_today")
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
                                "Scheduled: ${TodoTaskHelper.formatFullDate(dueEpochDay, today)} (Monthly Sat/Sun)" +
                                    (if (reminderEnabled) " · ${TodoTaskHelper.formatTime(reminderHour, reminderMinute, is24Hour)}" else ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Voice + Share actions row (share respects active market filter!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { launchGroceryVoiceInput() },
                    modifier = Modifier.weight(1f).testTag("grocery_voice_btn")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak grocery items", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Voice", maxLines = 1)
                }
                val shareTargetLabel = selectedMarketFilter?.let { " ($it)" }.orEmpty()
                OutlinedButton(
                    enabled = visibleItems.isNotEmpty(),
                    onClick = { shareGroceryListText(context, listTitle, items, preferWhatsApp = true, filterPlace = selectedMarketFilter) },
                    modifier = Modifier.weight(1f).testTag("grocery_share_whatsapp_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp$shareTargetLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    enabled = visibleItems.isNotEmpty(),
                    onClick = { shareGroceryListText(context, listTitle, items, preferWhatsApp = false, filterPlace = selectedMarketFilter) },
                    modifier = Modifier.weight(0.9f).testTag("grocery_share_any_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    label = { Text("Catalog (${GroceryCatalogHelper.CATALOG.size})", maxLines = 1) },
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
                                    "Pick from ${GroceryCatalogHelper.CATALOG.size}+ Indian grocery items. No forced defaults — your last saved quantity is remembered automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { loadMonthlyPantryPack() },
                                    modifier = Modifier.fillMaxWidth().testTag("grocery_add_monthly_pack_btn")
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Monthly Pantry Pack (Sat/Sun)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            val pack = GroceryCatalogHelper.essentialsStarterPack(lastQuantities, lastPlaces)
                                            items = pack
                                            statusMessage = "Added ${pack.size} essentials! Tap + to set qty or Where? for market."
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
                        GroceryMarketFilterBar(
                            items = items,
                            selectedPlace = selectedMarketFilter,
                            onSelectPlace = { selectedMarketFilter = it },
                            onTagMasalaSarai = {
                                val (updated, count) = GroceryCatalogHelper.tagMasalaItemsWithPlace(
                                    items,
                                    GroceryCatalogHelper.DEFAULT_MASALA_PLACE
                                )
                                items = updated
                                statusMessage = if (count > 0) "Tagged $count masala item(s) → Sarai" else "All masala items already tagged!"
                            },
                            savedPlaces = savedPlaces,
                            onAttachPlaceAlert = { place ->
                                linkedPlace = place
                                statusMessage = "Linked GPS alert: ${place.name} (${TodoTaskHelper.formatRadius(place.defaultRadiusMeters)}) — tap Save List"
                            },
                            onOpenSavedPlaces = onOpenSavedPlaces
                        )
                        visibleItems.forEach { item ->
                            val cheapest = remember(priceEntries, item.name) {
                                PriceTrackerHelper.cheapestForItem(priceEntries, item.name)
                            }
                            val priceNote = cheapest?.let {
                                "Best ${PriceTrackerHelper.formatRupee(it.price)} @ ${if (it.isOnline) "🌐 " else ""}${it.storeName}"
                            }.orEmpty()
                            GroceryItemRow(
                                item = item,
                                onToggleCheck = {
                                    items = items.map {
                                        if (it.id == item.id) it.copy(isChecked = !it.isChecked) else it
                                    }
                                },
                                onStepMinus = { stepItemQuantity(item.id, -1) },
                                onStepPlus = { stepItemQuantity(item.id, +1) },
                                onCycleUnit = {
                                    val idx = GroceryCatalogHelper.UNITS.indexOf(item.unit)
                                    val nextUnit = GroceryCatalogHelper.UNITS[(idx + 1) % GroceryCatalogHelper.UNITS.size]
                                    items = items.map {
                                        if (it.id == item.id) it.copy(unit = nextUnit) else it
                                    }
                                },
                                onPickPlace = { placePickerItem = item },
                                onDelete = { items = items.filterNot { it.id == item.id } },
                                cheapestPriceNote = priceNote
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
                        Text("Load Monthly Pack (Next Sat/Sun)", maxLines = 1)
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search moong, dal, oil, masala, grain, veg…") },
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
                            "${catalogMatches.size} items · No defaults (remembers last qty)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                val existing = items.map { it.name.lowercase() }.toMutableSet()
                                val toAdd = catalogMatches
                                    .filter { existing.add(it.name.lowercase()) }
                                    .map { GroceryCatalogHelper.toChecklistItem(it, lastQuantities, lastPlaces) }
                                items = toAdd + items
                                statusMessage = "Added ${toAdd.size} item(s) from $selectedCategory"
                            },
                            modifier = Modifier.testTag("grocery_add_all_btn")
                        ) {
                            Text("Add All (${catalogMatches.size})")
                        }
                    }

                    if (selectedCategory == GroceryCatalogHelper.CAT_MASALA) {
                        OutlinedButton(
                            onClick = {
                                val existing = items.map { it.name.lowercase() }.toMutableSet()
                                val toAdd = catalogMatches
                                    .filter { existing.add(it.name.lowercase()) }
                                    .map {
                                        val base = GroceryCatalogHelper.toChecklistItem(it, lastQuantities, lastPlaces)
                                        if (base.preferredPlace.isBlank()) base.copy(preferredPlace = GroceryCatalogHelper.DEFAULT_MASALA_PLACE) else base
                                    }
                                val (updatedExisting, taggedCount) = GroceryCatalogHelper.tagMasalaItemsWithPlace(
                                    items,
                                    GroceryCatalogHelper.DEFAULT_MASALA_PLACE
                                )
                                items = toAdd + updatedExisting
                                statusMessage = if (toAdd.isNotEmpty()) "Added ${toAdd.size} masala item(s) tagged → Sarai"
                                else "Tagged $taggedCount masala item(s) → Sarai"
                            },
                            modifier = Modifier.fillMaxWidth().testTag("grocery_catalog_masala_sarai_btn")
                        ) {
                            Text("Tag All Masala → Sarai (cheap)", maxLines = 1)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        catalogMatches.take(120).forEach { entry ->
                            val existingItem = items.firstOrNull { it.name.equals(entry.name, ignoreCase = true) }
                            val rememberedLabel = GroceryCatalogHelper.formatLastQty(lastQuantities, entry.name)
                            val rememberedPlace = GroceryCatalogHelper.placeForItem(lastPlaces, entry.name)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (existingItem != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (existingItem != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        addOrBumpItem(GroceryCatalogHelper.toChecklistItem(entry, lastQuantities, lastPlaces))
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        val meta = buildString {
                                            append(entry.category)
                                            if (rememberedLabel != null) append(" · Last: $rememberedLabel")
                                            if (rememberedPlace != null) append(" · $rememberedPlace")
                                        }
                                        Text(
                                            meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rememberedLabel != null || rememberedPlace != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (existingItem != null) {
                                        IconButton(onClick = { stepItemQuantity(existingItem.id, -1) }) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                                        }
                                        Text(
                                            existingItem.qtyLabel.ifBlank { "—" },
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { stepItemQuantity(existingItem.id, +1) }) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase quantity", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    } else {
                                        IconButton(onClick = { addOrBumpItem(GroceryCatalogHelper.toChecklistItem(entry, lastQuantities, lastPlaces)) }) {
                                            Icon(Icons.Default.Add, contentDescription = "Add ${entry.name}", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Text(
                        "Paste messy WhatsApp messages — auto-fixes timestamps, formatting, Hinglish typos, ½/half/pao/dedh words, duplicates, and '@ Sarai' or section market headers.",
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
                        Text("Auto-Fix & Paste from WhatsApp")
                    }
                    OutlinedTextField(
                        value = pasteInput,
                        onValueChange = { pasteInput = it },
                        label = { Text("Example: Sarai: haldi 200g, ½ kg moong dal, 2kg alooo") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("grocery_paste_input")
                    )
                    val liveReport = remember(pasteInput, lastQuantities, lastPlaces, savedPlaceNames) {
                        if (pasteInput.isBlank()) null
                        else GroceryCatalogHelper.parseListTextWithReport(pasteInput, lastQuantities, lastPlaces, savedPlaceNames)
                    }
                    if (liveReport != null && liveReport.items.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "Auto-Fix Preview (${liveReport.items.size} items)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                if (liveReport.autoFixes.isNotEmpty()) {
                                    Text(
                                        "Fixed: ${liveReport.autoFixes.joinToString(" · ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    liveReport.cleanedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else if (lastAutoFixes.isNotEmpty()) {
                        Text(
                            "Last import fixed: ${lastAutoFixes.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            enabled = liveReport != null && liveReport.cleanedText.isNotBlank(),
                            onClick = {
                                liveReport?.let {
                                    pasteInput = it.cleanedText
                                    lastAutoFixes = it.autoFixes
                                    statusMessage = if (it.autoFixes.isNotEmpty()) {
                                        "Auto-fixed: ${it.autoFixes.joinToString(", ")}"
                                    } else {
                                        "Text cleaned & ready to import"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("grocery_autofix_btn")
                        ) {
                            Text("Auto-Fix Text", maxLines = 1)
                        }
                        Button(
                            enabled = pasteInput.isNotBlank(),
                            onClick = { importPastedText(pasteInput) },
                            modifier = Modifier.weight(1f).testTag("grocery_parse_import_btn")
                        ) {
                            Text("Import Items", maxLines = 1)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        "Tip: Share any WhatsApp message directly → Share → StudyProgress to auto-fix & import!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }

    placePickerItem?.let { target ->
        GroceryPlacePickerDialog(
            item = target,
            savedPlaces = savedPlaces,
            allItems = items,
            onSelectPlace = { newPlace, applyToCategory ->
                items = items.map { cur ->
                    when {
                        applyToCategory && cur.category == target.category -> cur.copy(preferredPlace = newPlace)
                        cur.id == target.id -> cur.copy(preferredPlace = newPlace)
                        else -> cur
                    }
                }
                statusMessage = when {
                    applyToCategory -> "Set all ${target.category} items → ${newPlace.ifBlank { "Any Store" }}"
                    newPlace.isBlank() -> "Cleared market for ${target.name}"
                    else -> "${target.name} → $newPlace (cheaper)"
                }
            },
            onDismiss = { placePickerItem = null }
        )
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
