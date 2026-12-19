package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TaskRecurrence
import com.example.data.model.TodoTaskItem
import com.example.data.model.TrackedPriceItem
import com.example.domain.SpacedRepetitionEngine
import com.example.system.StudyNotificationHelper
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.AutoTrackWatchlistCard
import com.example.ui.components.BillScanDialog
import com.example.ui.components.GoogleMapsLinkParser
import com.example.ui.components.GroceryCatalogHelper
import com.example.ui.components.GroceryChecklistDialog
import com.example.ui.components.MultiBrandPriceCard
import com.example.ui.components.ParsedMapLocation
import com.example.ui.components.PriceAutoTrackDialog
import com.example.ui.components.PriceEntryDialog
import com.example.ui.components.PriceTrackerHeaderAndControls
import com.example.ui.components.PriceTrackerHelper
import com.example.ui.components.SavedPlacesDialog
import com.example.ui.components.SmartShoppingPlanCard
import com.example.ui.components.TodoFilterMode
import com.example.ui.components.TodoLocationHelper
import com.example.ui.components.TodoTaskEditorDialog
import com.example.ui.components.TodoTaskHelper
import com.example.ui.components.VoiceTaskDraft
import com.example.ui.components.VoiceTaskParser
import com.example.ui.components.shareGroceryListText
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

@Composable
fun TasksScreen(
    state: StudyUiState,
    viewModel: StudyViewModel
) {
    val context = LocalContext.current
    val today = remember { SpacedRepetitionEngine.todayEpochDay() }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val tasks = state.settings.todoTasks
    val places = state.settings.savedPlaces

    var activeFilter by remember { mutableStateOf(TodoFilterMode.TODAY) }
    var showEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TodoTaskItem?>(null) }
    var voiceDraft by remember { mutableStateOf<VoiceTaskDraft?>(null) }
    var sharedMapLocation by remember { mutableStateOf<ParsedMapLocation?>(null) }
    var showPlacesDialog by remember { mutableStateOf(false) }

    // Grocery / Checklist state
    var showChecklistDialog by remember { mutableStateOf(false) }
    var checklistTask by remember { mutableStateOf<TodoTaskItem?>(null) }
    var sharedGroceryText by remember { mutableStateOf<String?>(null) }

    // Price Tracker / Bill Scan / CSV / Auto-Track state
    val priceEntries = state.settings.priceEntries
    val trackedPriceItems = state.settings.trackedPriceItems
    val checkingTrackedIds by viewModel.checkingTrackedIds.collectAsStateWithLifecycle()
    var priceSearchQuery by remember { mutableStateOf("") }
    var priceStoreFilter by remember { mutableStateOf("All") }
    var showPriceEntryDialog by remember { mutableStateOf(false) }
    var pricePrefillItem by remember { mutableStateOf("") }
    var pricePrefillBrand by remember { mutableStateOf("") }
    var pricePrefillPack by remember { mutableStateOf("") }
    var pricePrefillCategory by remember { mutableStateOf("") }
    var pricePrefillStore by remember { mutableStateOf("Reliance Smart") }
    var showBillScanDialog by remember { mutableStateOf(false) }
    var showAutoTrackDialog by remember { mutableStateOf(false) }
    var editingTrackedItem by remember { mutableStateOf<TrackedPriceItem?>(null) }
    var autoTrackPrefillItem by remember { mutableStateOf("") }
    var autoTrackPrefillBrand by remember { mutableStateOf("") }
    var autoTrackPrefillPack by remember { mutableStateOf("") }
    var autoTrackPrefillCategory by remember { mutableStateOf("") }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val csv = PriceTrackerHelper.exportToCsv(priceEntries)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            }
            viewModel.showToast("Exported ${priceEntries.size} prices to CSV")
        }.onFailure {
            viewModel.showToast("CSV export failed: ${it.localizedMessage}")
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val report = PriceTrackerHelper.importFromCsv(text)
            if (report.entries.isNotEmpty()) {
                viewModel.addPriceEntries(report.entries)
                viewModel.showToast("Imported ${report.importedCount} prices (${report.skippedCount} skipped)")
            } else {
                viewModel.showToast("No valid price rows found in CSV")
            }
        }.onFailure {
            viewModel.showToast("CSV import failed: ${it.localizedMessage}")
        }
    }

    LaunchedEffect(state.pendingSharedMapText) {
        val raw = state.pendingSharedMapText ?: return@LaunchedEffect
        val parsedMap = GoogleMapsLinkParser.parseOrResolveShortLink(raw)
        if (parsedMap != null) {
            editingTask = null
            voiceDraft = null
            sharedMapLocation = parsedMap
            showEditor = true
        } else {
            // Treat shared WhatsApp/SMS text as a grocery or checklist import
            checklistTask = null
            sharedGroceryText = raw
            showChecklistDialog = true
        }
        viewModel.consumePendingSharedMapText()
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                voiceDraft = VoiceTaskParser.parse(spoken, places)
                showEditor = true
            }
        }
    }

    fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a task, time, or place")
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            viewModel.showToast("Voice input is unavailable on this device")
        }
    }

    fun triggerTestAlert(task: TodoTaskItem) {
        if (task.locationAlertEnabled) {
            val place = task.locationName.ifBlank { "Saved Place" }
            val radiusLabel = TodoTaskHelper.formatRadius(task.radiusMeters)
            val placeItems = GroceryCatalogHelper.itemsForPlaceAlert(place, tasks)
            val buyNote = if (placeItems.isNotEmpty()) {
                val preview = placeItems.take(3).joinToString(", ") { it.name.substringBefore(" (") }
                val more = if (placeItems.size > 3) " +${placeItems.size - 3} more" else ""
                " · Buy: $preview$more"
            } else ""
            StudyNotificationHelper.fireTodoNotification(
                context,
                task,
                "Test location alert · Arrived near $place ($radiusLabel radius)$buyNote"
            )
            val lat = task.latitude
            val lng = task.longitude
            if (lat != null && lng != null && TodoLocationHelper.hasLocationPermission(context)) {
                TodoLocationHelper.fetchCurrentLocation(
                    context = context,
                    onResult = { curLat, curLng ->
                        val dist = TodoTaskHelper.locationDistanceMeters(curLat, curLng, lat, lng).toInt()
                        val stateWord = if (dist <= task.radiusMeters) "inside" else "outside"
                        viewModel.showToast("Test location alert sent · ${dist}m away ($stateWord $radiusLabel)")
                    },
                    onError = {
                        viewModel.showToast("Sent test location alert for $place")
                    }
                )
            } else {
                viewModel.showToast("Sent test location alert for $place")
            }
        } else {
            val label = if (TodoTaskHelper.isUpcoming(task, today)) {
                "Test upcoming alert (${TodoTaskHelper.dateBadgeLabel(task.dueEpochDay, today)})"
            } else {
                "Test today task alert"
            }
            StudyNotificationHelper.fireTodoNotification(context, task, label)
            viewModel.showToast("Sent test notification")
        }
    }

    fun shareTask(task: TodoTaskItem) {
        if (task.checklistItems.isNotEmpty()) {
            shareGroceryListText(context, task.title, task.checklistItems, preferWhatsApp = false)
        } else {
            val body = buildString {
                append(task.title)
                if (task.notes.isNotBlank()) append("\n${task.notes}")
                task.dueEpochDay?.let { append("\nDue: ${TodoTaskHelper.dateBadgeLabel(it, today)}") }
                if (task.reminderEnabled && task.reminderHour != null && task.reminderMinute != null) {
                    append(" at ${TodoTaskHelper.formatTime(task.reminderHour, task.reminderMinute, is24Hour)}")
                }
                if (task.locationAlertEnabled && task.locationName.isNotBlank()) {
                    append("\nPlace: ${task.locationName} (${TodoTaskHelper.formatRadius(task.radiusMeters)})")
                }
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
            }
            runCatching { context.startActivity(Intent.createChooser(intent, "Share task")) }
        }
    }

    val todayCount = remember(tasks, today) { tasks.count { TodoTaskHelper.isTodayOrOverdue(it, today) } }
    val upcomingCount = remember(tasks, today) { tasks.count { TodoTaskHelper.isUpcoming(it, today) } }
    val doneCount = remember(tasks) { tasks.count { it.isDone } }
    val timedCount = remember(tasks) { tasks.count { !it.isDone && it.reminderEnabled } }
    val placeCount = remember(tasks) { tasks.count { !it.isDone && it.locationAlertEnabled } }
    val hasLocationPermission = remember(activeFilter, placeCount) {
        TodoLocationHelper.hasLocationPermission(context)
    }
    val marketGroups = remember(tasks) {
        val allUnchecked = tasks.filter { !it.isDone }
            .flatMap { it.checklistItems }
            .filter { !it.isChecked && it.preferredPlace.isNotBlank() }
            .distinctBy { it.name.lowercase() to it.preferredPlace.lowercase() }
        GroceryCatalogHelper.groupItemsByPlace(allUnchecked)
    }

    val filteredTasks = remember(tasks, activeFilter, today) {
        TodoTaskHelper.filterTasks(tasks, activeFilter, today)
    }
    val overdueTodayTasks = remember(filteredTasks, activeFilter, today) {
        if (activeFilter == TodoFilterMode.TODAY) filteredTasks.filter { TodoTaskHelper.isOverdue(it, today) } else emptyList()
    }
    val dueTodayTasks = remember(filteredTasks, activeFilter, today) {
        if (activeFilter == TodoFilterMode.TODAY) filteredTasks.filter { !TodoTaskHelper.isOverdue(it, today) } else emptyList()
    }
    val upcomingGroups = remember(tasks, activeFilter, today) {
        if (activeFilter == TodoFilterMode.UPCOMING) TodoTaskHelper.groupUpcomingTasks(tasks, today) else emptyList()
    }
    val trackedPriceGroupCount = remember(priceEntries) {
        PriceTrackerHelper.groupByItemAcrossBrands(priceEntries).size
    }
    val filteredPriceGroups = remember(priceEntries, priceSearchQuery, priceStoreFilter) {
        val scopedEntries = priceEntries.filter { entry ->
            when (priceStoreFilter.lowercase()) {
                "all" -> true
                "online" -> entry.isOnline
                "offline" -> !entry.isOnline
                else -> entry.storeName.equals(priceStoreFilter, ignoreCase = true)
            }
        }
        val q = priceSearchQuery.trim().lowercase()
        PriceTrackerHelper.groupByItemAcrossBrands(scopedEntries).filter { g ->
            q.isBlank() ||
                g.itemName.lowercase().contains(q) ||
                g.category.lowercase().contains(q) ||
                g.brandSummaries.any { bs ->
                    bs.brand.lowercase().contains(q) ||
                        bs.latestByStore.any { it.storeName.lowercase().contains(q) }
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text("Tasks & Grocery Lists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "$todayCount today · $upcomingCount upcoming · $timedCount timed · $placeCount places · $doneCount done",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                editingTask = null
                                voiceDraft = null
                                sharedMapLocation = null
                                showEditor = true
                            },
                            modifier = Modifier.weight(1f).testTag("tasks_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Task", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                checklistTask = null
                                sharedGroceryText = null
                                showChecklistDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.weight(1f).testTag("tasks_grocery_btn")
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Grocery", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { showPlacesDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("tasks_places_btn")
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Saved Places & Market GPS (${places.size})", maxLines = 1)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TodoFilterMode.entries.forEach { filter ->
                    val badgeCount = when (filter) {
                        TodoFilterMode.TODAY -> todayCount
                        TodoFilterMode.UPCOMING -> upcomingCount
                        TodoFilterMode.TIMED -> timedCount
                        TodoFilterMode.PLACES -> placeCount
                        TodoFilterMode.PRICES -> trackedPriceGroupCount
                        TodoFilterMode.DONE -> doneCount
                        TodoFilterMode.ALL -> tasks.size
                    }
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text("${filter.label} ($badgeCount)", maxLines = 1) },
                        modifier = Modifier.testTag("tasks_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (activeFilter == TodoFilterMode.PLACES) {
            item {
                val activePlaceTask = filteredTasks.firstOrNull()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasLocationPermission) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                    } else {
                        StatusWeak.copy(alpha = 0.12f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasLocationPermission) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        else StatusWeak.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasLocationPermission) Icons.Default.MyLocation else Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = if (hasLocationPermission) MaterialTheme.colorScheme.secondary else StatusWeak,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (hasLocationPermission) "GPS Location Alerts Ready" else "Location Permission Needed",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (hasLocationPermission) "Tap Test to preview arrival notification & check distance."
                                else "Open a task or Places and tap Use GPS to grant permission.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (activePlaceTask != null) {
                            OutlinedButton(
                                onClick = { triggerTestAlert(activePlaceTask) },
                                modifier = Modifier.testTag("tasks_places_test_btn")
                            ) {
                                Text("Test", maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (marketGroups.isNotEmpty()) {
                item(key = "places_grocery_markets") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().testTag("tasks_places_markets_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Grocery by Cheap Market",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { showPlacesDialog = true }) {
                                    Text("Saved GPS (${places.size})", maxLines = 1)
                                }
                            }
                            marketGroups.forEach { (marketName, list) ->
                                val hasSavedGps = places.any { it.name.equals(marketName, ignoreCase = true) }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (hasSavedGps) Icons.Default.MyLocation else Icons.Default.Place,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "$marketName (${list.size} items)${if (hasSavedGps) " · GPS on" else ""}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                list.joinToString(", ") { it.name.substringBefore(" (") },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                shareGroceryListText(
                                                    context = context,
                                                    title = "Grocery List",
                                                    items = list,
                                                    preferWhatsApp = true,
                                                    filterPlace = marketName
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share $marketName list")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeFilter == TodoFilterMode.PRICES) {
            item(key = "prices_header") {
                val allUncheckedGrocery = remember(tasks) {
                    tasks.filter { !it.isDone }.flatMap { it.checklistItems }.filter { !it.isChecked }
                }
                val smartPlan = remember(allUncheckedGrocery, priceEntries) {
                    PriceTrackerHelper.buildSmartShoppingPlan(allUncheckedGrocery, priceEntries)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PriceTrackerHeaderAndControls(
                        entries = priceEntries,
                        searchQuery = priceSearchQuery,
                        selectedStoreFilter = priceStoreFilter,
                        onSearchChange = { priceSearchQuery = it },
                        onSelectStoreFilter = { priceStoreFilter = it },
                        onOpenAddPrice = {
                            pricePrefillItem = ""
                            pricePrefillBrand = ""
                            pricePrefillPack = ""
                            pricePrefillCategory = ""
                            pricePrefillStore = "Reliance Smart"
                            showPriceEntryDialog = true
                        },
                        onOpenScanBill = { showBillScanDialog = true },
                        onImportCsv = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                        onExportCsv = { exportCsvLauncher.launch("studyprogress_prices.csv") }
                    )
                    AutoTrackWatchlistCard(
                        trackedItems = trackedPriceItems,
                        checkingIds = checkingTrackedIds,
                        autoCheckEnabled = state.settings.autoPriceCheckEnabled,
                        intervalHours = state.settings.autoPriceCheckIntervalHours,
                        onToggleAutoCheck = { enabled, hrs ->
                            viewModel.updateAutoPriceCheckSettings(enabled, hrs)
                        },
                        onAddTrackedItem = {
                            editingTrackedItem = null
                            autoTrackPrefillItem = ""
                            autoTrackPrefillBrand = ""
                            autoTrackPrefillPack = ""
                            autoTrackPrefillCategory = ""
                            showAutoTrackDialog = true
                        },
                        onEditTrackedItem = { tracked ->
                            editingTrackedItem = tracked
                            autoTrackPrefillItem = ""
                            autoTrackPrefillBrand = ""
                            autoTrackPrefillPack = ""
                            autoTrackPrefillCategory = ""
                            showAutoTrackDialog = true
                        },
                        onDeleteTrackedItem = { id -> viewModel.deleteTrackedPriceItem(id) },
                        onCheckItem = { id -> viewModel.checkTrackedItemNow(id) },
                        onCheckAll = { viewModel.checkAllTrackedItemsNow() },
                        onLogPriceForSite = { itemName, brand, packSize, category, storeName ->
                            pricePrefillItem = itemName
                            pricePrefillBrand = brand
                            pricePrefillPack = packSize
                            pricePrefillCategory = category
                            pricePrefillStore = storeName
                            showPriceEntryDialog = true
                        },
                        onShowToast = { msg -> viewModel.showToast(msg) }
                    )
                    SmartShoppingPlanCard(
                        plan = smartPlan,
                        onSharePlan = { text ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "Share shopping plan")) }
                        }
                    )
                }
            }
            if (filteredPriceGroups.isEmpty()) {
                item(key = "prices_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No prices tracked yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tap Add Price or Scan Bill (English / हिंदी) to record Reliance Smart, Vishal Mega Mart, DMart, Amazon & Kirana prices across multiple brands and compare savings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredPriceGroups, key = { "price_grp_${it.itemName.lowercase()}" }) { group ->
                    MultiBrandPriceCard(
                        group = group,
                        onAddBrandPrice = { itemName, brand, packSize, category ->
                            pricePrefillItem = itemName
                            pricePrefillBrand = brand
                            pricePrefillPack = packSize
                            pricePrefillCategory = category
                            pricePrefillStore = "Reliance Smart"
                            showPriceEntryDialog = true
                        },
                        onAddToGrocery = { itemName, brand, store, price, category ->
                            viewModel.addGroceryItemFromPriceTracker(itemName, brand, store, price, category)
                        },
                        onTrackAcrossWebsites = { itemName, brand, packSize, category ->
                            editingTrackedItem = null
                            autoTrackPrefillItem = itemName
                            autoTrackPrefillBrand = brand
                            autoTrackPrefillPack = packSize
                            autoTrackPrefillCategory = category
                            showAutoTrackDialog = true
                        },
                        onDeleteEntry = { id -> viewModel.deletePriceEntry(id) },
                        onShowToast = { msg -> viewModel.showToast(msg) }
                    )
                }
            }
        } else if (filteredTasks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val emptyTitle = when (activeFilter) {
                            TodoFilterMode.TODAY -> "No tasks due today"
                            TodoFilterMode.UPCOMING -> "No upcoming tasks scheduled"
                            TodoFilterMode.PLACES -> "No location reminders active"
                            else -> "No tasks here yet"
                        }
                        Text(emptyTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tap Task, Grocery, or Speak to add tasks, searchable dal/grains/masala/veg lists, or paste from WhatsApp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (activeFilter == TodoFilterMode.UPCOMING) {
            upcomingGroups.forEach { (bucket, groupItems) ->
                item(key = "hdr_${bucket.name}") {
                    TaskSectionHeader(
                        label = bucket.label,
                        count = groupItems.size,
                        accent = MaterialTheme.colorScheme.primary
                    )
                }
                items(groupItems, key = { it.id }) { task ->
                    TodoTaskCard(
                        task = task,
                        today = today,
                        is24Hour = is24Hour,
                        onToggleDone = { viewModel.toggleTodoTaskDone(task.id) },
                        onOpenChecklist = {
                            checklistTask = task
                            sharedGroceryText = null
                            showChecklistDialog = true
                        },
                        onShare = { shareTask(task) },
                        onEdit = {
                            editingTask = task
                            voiceDraft = null
                            sharedMapLocation = null
                            showEditor = true
                        },
                        onTestAlert = { triggerTestAlert(task) },
                        onDelete = { viewModel.deleteTodoTask(task.id) }
                    )
                }
            }
        } else if (activeFilter == TodoFilterMode.TODAY && overdueTodayTasks.isNotEmpty()) {
            item(key = "hdr_overdue") {
                TaskSectionHeader(label = "Overdue", count = overdueTodayTasks.size, accent = StatusWeak)
            }
            items(overdueTodayTasks, key = { it.id }) { task ->
                TodoTaskCard(
                    task = task,
                    today = today,
                    is24Hour = is24Hour,
                    onToggleDone = { viewModel.toggleTodoTaskDone(task.id) },
                    onOpenChecklist = {
                        checklistTask = task
                        sharedGroceryText = null
                        showChecklistDialog = true
                    },
                    onShare = { shareTask(task) },
                    onEdit = {
                        editingTask = task
                        voiceDraft = null
                        sharedMapLocation = null
                        showEditor = true
                    },
                    onTestAlert = { triggerTestAlert(task) },
                    onDelete = { viewModel.deleteTodoTask(task.id) }
                )
            }
            if (dueTodayTasks.isNotEmpty()) {
                item(key = "hdr_due_today") {
                    TaskSectionHeader(label = "Due Today", count = dueTodayTasks.size, accent = MaterialTheme.colorScheme.primary)
                }
                items(dueTodayTasks, key = { it.id }) { task ->
                    TodoTaskCard(
                        task = task,
                        today = today,
                        is24Hour = is24Hour,
                        onToggleDone = { viewModel.toggleTodoTaskDone(task.id) },
                        onOpenChecklist = {
                            checklistTask = task
                            sharedGroceryText = null
                            showChecklistDialog = true
                        },
                        onShare = { shareTask(task) },
                        onEdit = {
                            editingTask = task
                            voiceDraft = null
                            sharedMapLocation = null
                            showEditor = true
                        },
                        onTestAlert = { triggerTestAlert(task) },
                        onDelete = { viewModel.deleteTodoTask(task.id) }
                    )
                }
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                TodoTaskCard(
                    task = task,
                    today = today,
                    is24Hour = is24Hour,
                    onToggleDone = { viewModel.toggleTodoTaskDone(task.id) },
                    onOpenChecklist = {
                        checklistTask = task
                        sharedGroceryText = null
                        showChecklistDialog = true
                    },
                    onShare = { shareTask(task) },
                    onEdit = {
                        editingTask = task
                        voiceDraft = null
                        sharedMapLocation = null
                        showEditor = true
                    },
                    onTestAlert = { triggerTestAlert(task) },
                    onDelete = { viewModel.deleteTodoTask(task.id) }
                )
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }

    if (showEditor) {
        TodoTaskEditorDialog(
            initialTask = editingTask,
            voiceDraft = voiceDraft,
            sharedMapLocation = sharedMapLocation,
            savedPlaces = places,
            onStartVoice = { launchVoiceInput() },
            onSavePlace = { viewModel.upsertSavedPlace(it) },
            onSave = { viewModel.upsertTodoTask(it) },
            onDismiss = {
                showEditor = false
                editingTask = null
                voiceDraft = null
                sharedMapLocation = null
            }
        )
    }

    if (showChecklistDialog) {
        GroceryChecklistDialog(
            initialTitle = checklistTask?.title ?: if (sharedGroceryText != null) "Shared Grocery List" else "Grocery List",
            initialItems = checklistTask?.checklistItems.orEmpty(),
            lastQuantities = state.settings.lastGroceryQuantities,
            lastPlaces = state.settings.lastGroceryPlaces,
            savedPlaces = places,
            priceEntries = priceEntries,
            initialDueEpochDay = checklistTask?.dueEpochDay,
            initialRecurrence = checklistTask?.recurrence ?: TaskRecurrence.NONE,
            initialMonthlyWeekendOnly = checklistTask?.monthlyWeekendOnly ?: true,
            initialReminderEnabled = checklistTask?.reminderEnabled ?: false,
            initialReminderHour = checklistTask?.reminderHour ?: 9,
            initialReminderMinute = checklistTask?.reminderMinute ?: 0,
            prefillPasteText = sharedGroceryText,
            onOpenSavedPlaces = { showPlacesDialog = true },
            onSaveList = { payload ->
                viewModel.saveTodoChecklist(
                    existingTaskId = checklistTask?.id,
                    title = payload.title,
                    items = payload.items,
                    dueEpochDay = payload.dueEpochDay,
                    recurrence = payload.recurrence,
                    monthlyWeekendOnly = payload.monthlyWeekendOnly,
                    reminderEnabled = payload.reminderEnabled,
                    reminderHour = payload.reminderHour,
                    reminderMinute = payload.reminderMinute,
                    linkedPlace = payload.linkedPlace
                )
            },
            onDismiss = {
                showChecklistDialog = false
                checklistTask = null
                sharedGroceryText = null
            }
        )
    }

    if (showPlacesDialog) {
        SavedPlacesDialog(
            places = places,
            onAddPlace = { viewModel.upsertSavedPlace(it) },
            onDeletePlace = { viewModel.deleteSavedPlace(it) },
            onDismiss = { showPlacesDialog = false }
        )
    }

    if (showPriceEntryDialog) {
        PriceEntryDialog(
            initialItemName = pricePrefillItem,
            initialBrand = pricePrefillBrand,
            initialPackSize = pricePrefillPack,
            initialCategory = pricePrefillCategory,
            initialStoreName = pricePrefillStore,
            onSave = { entry -> viewModel.addPriceEntries(listOf(entry)) },
            onDismiss = { showPriceEntryDialog = false },
            onShowToast = { msg -> viewModel.showToast(msg) }
        )
    }

    if (showBillScanDialog) {
        BillScanDialog(
            onSavePrices = { entries, alsoAddToGrocery ->
                viewModel.addPriceEntries(entries, alsoAddToGrocery = alsoAddToGrocery)
            },
            onDismiss = { showBillScanDialog = false },
            onShowToast = { msg -> viewModel.showToast(msg) }
        )
    }

    if (showAutoTrackDialog) {
        PriceAutoTrackDialog(
            initialItem = editingTrackedItem,
            prefillItemName = autoTrackPrefillItem,
            prefillBrand = autoTrackPrefillBrand,
            prefillPackSize = autoTrackPrefillPack,
            prefillCategory = autoTrackPrefillCategory,
            onSave = { tracked -> viewModel.upsertTrackedPriceItem(tracked, checkImmediately = true) },
            onDismiss = {
                showAutoTrackDialog = false
                editingTrackedItem = null
            },
            onShowToast = { msg -> viewModel.showToast(msg) }
        )
    }
}

@Composable
private fun TaskSectionHeader(
    label: String,
    count: Int,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.copy(alpha = 0.14f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = accent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun TodoTaskCard(
    task: TodoTaskItem,
    today: Long,
    is24Hour: Boolean,
    onToggleDone: () -> Unit,
    onOpenChecklist: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onTestAlert: () -> Unit,
    onDelete: () -> Unit
) {
    val overdue = TodoTaskHelper.isOverdue(task, today)
    val dateLabel = TodoTaskHelper.dateBadgeLabel(task.dueEpochDay, today)
    val recurrenceLabel = TodoTaskHelper.recurrenceLabel(task)
    val totalChecklist = task.checklistItems.size
    val checkedChecklist = task.checklistItems.count { it.isChecked }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (overdue) StatusWeak.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().testTag("todo_card_${task.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (task.notes.isNotBlank()) {
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dateColor = if (overdue) StatusWeak else MaterialTheme.colorScheme.onSurfaceVariant
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = dateColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(12.dp), tint = dateColor)
                                Spacer(Modifier.width(3.dp))
                                Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = dateColor)
                            }
                        }
                        if (task.reminderEnabled && task.reminderHour != null && task.reminderMinute != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        TodoTaskHelper.formatTime(task.reminderHour, task.reminderMinute, is24Hour),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (recurrenceLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.tertiary)
                                    Spacer(Modifier.width(3.dp))
                                    Text(recurrenceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                        if (totalChecklist > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusMastered.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(13.dp), tint = StatusMastered)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        "$checkedChecklist/$totalChecklist items",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = StatusMastered
                                    )
                                }
                            }
                        }
                        if (task.locationAlertEnabled && task.locationName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        "${task.locationName} · ${TodoTaskHelper.formatRadius(task.radiusMeters)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        val marketCounts = remember(task.checklistItems) {
                            GroceryCatalogHelper.groupItemsByPlace(task.checklistItems)
                                .filter { it.first != GroceryCatalogHelper.ANY_STORE_LABEL }
                        }
                        marketCounts.forEach { (market, list) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        "$market (${list.size})",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Prominent Done / Undo button
                if (task.isDone) {
                    OutlinedButton(
                        onClick = onToggleDone,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("todo_done_${task.id}")
                    ) {
                        Text("Undo", maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onToggleDone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusMastered,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("todo_done_${task.id}")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (task.recurrence != TaskRecurrence.NONE) "Done ↻" else "Done",
                            maxLines = 1
                        )
                    }
                }
            }

            // Secondary action row (List, Share, Test Alert, Edit, Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenChecklist,
                        modifier = Modifier.testTag("todo_list_${task.id}")
                    ) {
                        Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (totalChecklist > 0) "List ($totalChecklist)" else "Add Items", maxLines = 1)
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("todo_share_${task.id}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share task or list", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!task.isDone) {
                        IconButton(
                            onClick = onTestAlert,
                            modifier = Modifier.testTag("todo_test_${task.id}")
                        ) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = if (task.locationAlertEnabled) "Test location reminder" else "Test task alert",
                                tint = if (task.locationAlertEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit task", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = StatusWeak)
                    }
                }
            }
        }
    }
}
