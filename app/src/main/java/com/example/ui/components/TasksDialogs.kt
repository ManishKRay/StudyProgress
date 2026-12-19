package com.example.ui.components

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.SavedPlace
import com.example.data.model.TaskRecurrence
import com.example.data.model.TodoTaskItem
import com.example.domain.SpacedRepetitionEngine
import com.example.system.StudyNotificationHelper
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import kotlinx.coroutines.launch
import java.util.UUID

private fun readClipboardText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount == 0) return ""
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
}

@Composable
private fun EditableRadiusSelector(
    radiusMeters: Int,
    onRadiusChange: (Int) -> Unit,
    tagPrefix: String
) {
    var radiusInput by remember(radiusMeters) { mutableStateOf(radiusMeters.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Alert Radius (${TodoTaskHelper.formatRadius(radiusMeters)} · editable 25m–5000m)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TodoTaskHelper.RADIUS_PRESETS.forEach { r ->
                FilterChip(
                    selected = radiusMeters == r,
                    onClick = {
                        onRadiusChange(r)
                        radiusInput = r.toString()
                    },
                    label = { Text("${r}m", maxLines = 1) },
                    modifier = Modifier.testTag("${tagPrefix}_radius_${r}m")
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    val next = TodoTaskHelper.clampRadius(radiusMeters - 50)
                    onRadiusChange(next)
                    radiusInput = next.toString()
                },
                modifier = Modifier.testTag("${tagPrefix}_radius_minus_btn")
            ) {
                Text("-50", maxLines = 1)
            }
            OutlinedTextField(
                value = radiusInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(4)
                    radiusInput = filtered
                    filtered.toIntOrNull()?.let { value ->
                        if (value in TodoTaskHelper.MIN_RADIUS_METERS..TodoTaskHelper.MAX_RADIUS_METERS) {
                            onRadiusChange(value)
                        }
                    }
                },
                label = { Text("Radius (m)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_radius_input")
            )
            OutlinedButton(
                onClick = {
                    val next = TodoTaskHelper.clampRadius(radiusMeters + 50)
                    onRadiusChange(next)
                    radiusInput = next.toString()
                },
                modifier = Modifier.testTag("${tagPrefix}_radius_plus_btn")
            ) {
                Text("+50", maxLines = 1)
            }
        }
    }
}

@Composable
fun TodoTaskEditorDialog(
    initialTask: TodoTaskItem?,
    voiceDraft: VoiceTaskDraft? = null,
    sharedMapLocation: ParsedMapLocation? = null,
    savedPlaces: List<SavedPlace>,
    onStartVoice: () -> Unit,
    onSavePlace: (SavedPlace) -> Unit,
    onSave: (TodoTaskItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { SpacedRepetitionEngine.todayEpochDay() }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var title by remember(initialTask, voiceDraft, sharedMapLocation) {
        mutableStateOf(
            voiceDraft?.title
                ?: initialTask?.title
                ?: sharedMapLocation?.label?.takeIf { it.isNotBlank() }?.let { "At $it" }
                ?: ""
        )
    }
    var notes by remember(initialTask) { mutableStateOf(initialTask?.notes.orEmpty()) }
    var dueEpochDay by remember(initialTask) {
        mutableLongStateOf(initialTask?.dueEpochDay ?: today)
    }
    var reminderEnabled by remember(initialTask, voiceDraft) {
        mutableStateOf(
            if (voiceDraft?.reminderHour != null) true else initialTask?.reminderEnabled ?: false
        )
    }
    var reminderHour by remember(initialTask, voiceDraft) {
        mutableIntStateOf(voiceDraft?.reminderHour ?: initialTask?.reminderHour ?: 18)
    }
    var reminderMinute by remember(initialTask, voiceDraft) {
        mutableIntStateOf(voiceDraft?.reminderMinute ?: initialTask?.reminderMinute ?: 0)
    }
    var recurrence by remember(initialTask) {
        mutableStateOf(initialTask?.recurrence ?: TaskRecurrence.NONE)
    }
    var recurrenceIntervalDays by remember(initialTask) {
        mutableIntStateOf((initialTask?.recurrenceIntervalDays ?: 1).coerceIn(1, 365))
    }
    var recurrenceDaysOfWeek by remember(initialTask) {
        mutableStateOf(initialTask?.recurrenceDaysOfWeek.orEmpty())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var locationEnabled by remember(initialTask, voiceDraft, sharedMapLocation) {
        mutableStateOf(
            when {
                sharedMapLocation != null -> true
                voiceDraft?.matchedPlace != null -> true
                else -> initialTask?.locationAlertEnabled ?: false
            }
        )
    }
    var locationName by remember(initialTask, voiceDraft, sharedMapLocation) {
        mutableStateOf(
            sharedMapLocation?.label?.takeIf { it.isNotBlank() }
                ?: voiceDraft?.matchedPlace?.name
                ?: voiceDraft?.locationHint
                ?: initialTask?.locationName.orEmpty()
        )
    }
    var latitude by remember(initialTask, voiceDraft, sharedMapLocation) {
        mutableStateOf(
            sharedMapLocation?.latitude
                ?: voiceDraft?.matchedPlace?.latitude
                ?: initialTask?.latitude
        )
    }
    var longitude by remember(initialTask, voiceDraft, sharedMapLocation) {
        mutableStateOf(
            sharedMapLocation?.longitude
                ?: voiceDraft?.matchedPlace?.longitude
                ?: initialTask?.longitude
        )
    }
    var radiusMeters by remember(initialTask, voiceDraft) {
        val raw = voiceDraft?.matchedPlace?.defaultRadiusMeters ?: initialTask?.radiusMeters ?: 250
        mutableIntStateOf(TodoTaskHelper.clampRadius(raw))
    }
    var mapLinkInput by remember { mutableStateOf("") }
    var locationStatus by remember(sharedMapLocation) {
        mutableStateOf(
            sharedMapLocation?.let {
                "From Google Maps: %.4f, %.4f".format(it.latitude, it.longitude)
            }
        )
    }
    var isResolvingLink by remember { mutableStateOf(false) }

    val locPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it }
        if (granted) {
            locationStatus = "Fetching current GPS…"
            TodoLocationHelper.fetchCurrentLocation(
                context = context,
                onResult = { lat, lng ->
                    latitude = lat
                    longitude = lng
                    locationStatus = "Captured GPS: %.4f, %.4f".format(lat, lng)
                },
                onError = { err -> locationStatus = err }
            )
        } else {
            locationStatus = "Location permission denied"
        }
    }

    fun requestCurrentGps() {
        if (TodoLocationHelper.hasLocationPermission(context)) {
            locationStatus = "Fetching current GPS…"
            TodoLocationHelper.fetchCurrentLocation(
                context = context,
                onResult = { lat, lng ->
                    latitude = lat
                    longitude = lng
                    locationStatus = "Captured GPS: %.4f, %.4f".format(lat, lng)
                },
                onError = { err -> locationStatus = err }
            )
        } else {
            locPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun applyMapLink(raw: String) {
        if (raw.isBlank()) {
            locationStatus = "Paste a Google Maps link or coordinates first"
            return
        }
        isResolvingLink = true
        locationStatus = "Reading Google Maps location…"
        scope.launch {
            val parsed = GoogleMapsLinkParser.parseOrResolveShortLink(raw)
            isResolvingLink = false
            if (parsed != null) {
                latitude = parsed.latitude
                longitude = parsed.longitude
                if (locationName.isBlank() && parsed.label.isNotBlank()) {
                    locationName = parsed.label
                }
                mapLinkInput = ""
                locationStatus = "Pinned from Maps: %.4f, %.4f".format(parsed.latitude, parsed.longitude)
            } else {
                locationStatus = "No coordinates found. Share or copy a pin link from Google Maps."
            }
        }
    }

    fun fireTestLocationAlert() {
        val lat = latitude ?: return
        val lng = longitude ?: return
        val placeLabel = locationName.trim().ifBlank { "Selected Place" }
        val previewTask = TodoTaskItem(
            id = initialTask?.id ?: "preview_${UUID.randomUUID()}",
            title = title.trim().ifBlank { "Location Task Reminder" },
            notes = notes.trim(),
            dueEpochDay = dueEpochDay,
            locationName = placeLabel,
            latitude = lat,
            longitude = lng,
            radiusMeters = TodoTaskHelper.clampRadius(radiusMeters),
            locationAlertEnabled = true
        )
        StudyNotificationHelper.fireTodoNotification(
            context,
            previewTask,
            "Test location alert · Near $placeLabel (${TodoTaskHelper.formatRadius(radiusMeters)} radius)"
        )
        if (TodoLocationHelper.hasLocationPermission(context)) {
            TodoLocationHelper.fetchCurrentLocation(
                context = context,
                onResult = { curLat, curLng ->
                    val dist = TodoTaskHelper.locationDistanceMeters(curLat, curLng, lat, lng).toInt()
                    val statusWord = if (dist <= radiusMeters) "inside" else "outside"
                    locationStatus = "Test alert sent · Currently ${dist}m away ($statusWord ${TodoTaskHelper.formatRadius(radiusMeters)} radius)"
                },
                onError = {
                    locationStatus = "Test alert sent for $placeLabel (${TodoTaskHelper.formatRadius(radiusMeters)} radius)"
                }
            )
        } else {
            locationStatus = "Test alert sent for $placeLabel (${TodoTaskHelper.formatRadius(radiusMeters)} radius). Grant location access for live GPS alerts."
        }
    }

    val scheduleSummary = remember(
        dueEpochDay, today, reminderEnabled, reminderHour, reminderMinute,
        recurrence, recurrenceIntervalDays, recurrenceDaysOfWeek, is24Hour
    ) {
        TodoTaskHelper.scheduleSummaryLine(
            dueEpochDay = dueEpochDay,
            today = today,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            recurrence = recurrence,
            intervalDays = recurrenceIntervalDays,
            daysOfWeek = recurrenceDaysOfWeek,
            use24Hour = is24Hour
        )
    }

    ReviseUnifiedDialog(
        title = if (initialTask == null) "New Task" else "Edit Task",
        subtitle = "Schedule date, time, repeat rule, or place alert",
        confirmLabel = if (initialTask == null) "Add Task" else "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val trimmedTitle = title.trim()
            if (trimmedTitle.isNotEmpty()) {
                val item = TodoTaskItem(
                    id = initialTask?.id ?: UUID.randomUUID().toString(),
                    title = trimmedTitle,
                    notes = notes.trim(),
                    dueEpochDay = dueEpochDay,
                    isDone = initialTask?.isDone ?: false,
                    reminderHour = if (reminderEnabled) reminderHour else null,
                    reminderMinute = if (reminderEnabled) reminderMinute else null,
                    reminderEnabled = reminderEnabled,
                    locationName = locationName.trim(),
                    latitude = if (locationEnabled) latitude else null,
                    longitude = if (locationEnabled) longitude else null,
                    radiusMeters = TodoTaskHelper.clampRadius(radiusMeters),
                    locationAlertEnabled = locationEnabled && latitude != null && longitude != null,
                    recurrence = recurrence,
                    recurrenceIntervalDays = recurrenceIntervalDays.coerceIn(1, 365),
                    recurrenceDaysOfWeek = if (recurrence == TaskRecurrence.WEEKLY) recurrenceDaysOfWeek else emptyList(),
                    monthlyWeekendOnly = initialTask?.monthlyWeekendOnly ?: false,
                    checklistItems = initialTask?.checklistItems.orEmpty(),
                    createdAt = initialTask?.createdAt ?: System.currentTimeMillis(),
                    completedAt = initialTask?.completedAt
                )
                onSave(item)
                onDismiss()
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("todo_title_input")
                )
                IconButton(
                    onClick = onStartVoice,
                    modifier = Modifier.testTag("todo_dialog_voice_btn")
                ) {
                    Icon(
                        Icons.Default.Mic,
                        contentDescription = "Speak task title",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Live schedule summary strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = scheduleSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            TaskScheduleDateCard(
                dueEpochDay = dueEpochDay,
                today = today,
                onSelectEpochDay = { dueEpochDay = it },
                onOpenDatePicker = { showDatePicker = true }
            )

            TaskScheduleTimeCard(
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                onToggleEnabled = { reminderEnabled = it },
                onSelectTime = { h, m ->
                    reminderHour = h
                    reminderMinute = m
                },
                onOpenTimePicker = { showTimePicker = true }
            )

            TaskRecurrenceCard(
                dueEpochDay = dueEpochDay,
                today = today,
                recurrence = recurrence,
                intervalDays = recurrenceIntervalDays,
                daysOfWeek = recurrenceDaysOfWeek,
                onRecurrenceChange = { next ->
                    recurrence = next
                    if (next == TaskRecurrence.WEEKLY && recurrenceDaysOfWeek.isEmpty()) {
                        recurrenceDaysOfWeek = listOf(TodoTaskHelper.dayOfWeekOfEpochDay(dueEpochDay))
                    }
                },
                onIntervalDaysChange = { recurrenceIntervalDays = it },
                onToggleDayOfWeek = { day ->
                    recurrenceDaysOfWeek = if (day in recurrenceDaysOfWeek) {
                        recurrenceDaysOfWeek - day
                    } else {
                        (recurrenceDaysOfWeek + day).distinct()
                    }
                }
            )

            // Location Alert Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Place,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Location Alert",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = locationEnabled,
                            onCheckedChange = { locationEnabled = it },
                            modifier = Modifier.testTag("todo_location_switch")
                        )
                    }
                    if (locationEnabled) {
                        if (savedPlaces.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                savedPlaces.forEach { place ->
                                    FilterChip(
                                        selected = locationName.equals(place.name, ignoreCase = true),
                                        onClick = {
                                            locationName = place.name
                                            latitude = place.latitude
                                            longitude = place.longitude
                                            radiusMeters = TodoTaskHelper.clampRadius(place.defaultRadiusMeters)
                                            locationStatus = "Using saved place: ${place.name}"
                                        },
                                        label = { Text(place.name, maxLines = 1) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = locationName,
                            onValueChange = { locationName = it },
                            label = { Text("Place name (e.g. Market)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("todo_location_name_input")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val opened = GoogleMapsLinkParser.openGoogleMapsSearch(context, locationName)
                                    locationStatus = if (opened) {
                                        "In Google Maps: pick a place, tap Share → Copy link (or Share to StudyProgress)"
                                    } else {
                                        "Could not open Google Maps"
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("todo_open_maps_btn")
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Google Maps", maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = !isResolvingLink,
                                onClick = { applyMapLink(readClipboardText(context)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("todo_paste_maps_btn")
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paste Link", maxLines = 1)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = mapLinkInput,
                                onValueChange = { mapLinkInput = it },
                                label = { Text("Google Maps link or lat, lng") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("todo_maps_link_input")
                            )
                            OutlinedButton(
                                enabled = mapLinkInput.isNotBlank() && !isResolvingLink,
                                onClick = { applyMapLink(mapLinkInput) },
                                modifier = Modifier.testTag("todo_apply_maps_link_btn")
                            ) {
                                Text("Use", maxLines = 1)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { requestCurrentGps() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("todo_use_gps_btn")
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Use GPS", maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = locationName.isNotBlank() && latitude != null && longitude != null,
                                onClick = {
                                    val lat = latitude ?: return@OutlinedButton
                                    val lng = longitude ?: return@OutlinedButton
                                    onSavePlace(
                                        SavedPlace(
                                            id = UUID.randomUUID().toString(),
                                            name = locationName.trim(),
                                            latitude = lat,
                                            longitude = lng,
                                            defaultRadiusMeters = TodoTaskHelper.clampRadius(radiusMeters)
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save Place", maxLines = 1)
                            }
                        }

                        if (latitude != null && longitude != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        GoogleMapsLinkParser.openPinInGoogleMaps(
                                            context,
                                            latitude ?: return@OutlinedButton,
                                            longitude ?: return@OutlinedButton,
                                            locationName
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("View Pin", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { fireTestLocationAlert() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("todo_test_location_btn")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Alert", maxLines = 1)
                                }
                            }
                        }

                        EditableRadiusSelector(
                            radiusMeters = radiusMeters,
                            onRadiusChange = { radiusMeters = it },
                            tagPrefix = "todo"
                        )

                        val statusText = locationStatus ?: if (latitude != null && longitude != null) {
                            "Pinned: %.4f, %.4f · ${TodoTaskHelper.formatRadius(radiusMeters)} radius".format(latitude, longitude)
                        } else {
                            "Pick from Google Maps, paste a map link, or tap Use GPS"
                        }
                        Text(
                            statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        TaskMaterialDatePickerDialog(
            initialEpochDay = dueEpochDay,
            onConfirmEpochDay = { picked ->
                dueEpochDay = picked
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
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

@Composable
fun SavedPlacesDialog(
    places: List<SavedPlace>,
    onAddPlace: (SavedPlace) -> Unit,
    onDeletePlace: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var mapLink by remember { mutableStateOf("") }
    var radiusMeters by remember { mutableIntStateOf(250) }
    var status by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            status = "Fetching GPS…"
            TodoLocationHelper.fetchCurrentLocation(
                context,
                onResult = { lat, lng ->
                    val label = name.trim().ifBlank { "My Place" }
                    onAddPlace(SavedPlace(UUID.randomUUID().toString(), label, lat, lng, TodoTaskHelper.clampRadius(radiusMeters)))
                    name = ""
                    status = "Saved $label (${TodoTaskHelper.formatRadius(radiusMeters)})"
                },
                onError = { status = it }
            )
        } else {
            status = "Location permission denied"
        }
    }

    fun saveFromMapText(raw: String) {
        if (raw.isBlank()) {
            status = "Copy or paste a Google Maps link first"
            return
        }
        status = "Reading Google Maps location…"
        scope.launch {
            val parsed = GoogleMapsLinkParser.parseOrResolveShortLink(raw)
            if (parsed != null) {
                val label = name.trim().ifBlank { parsed.label }.ifBlank { "Saved Place" }
                onAddPlace(SavedPlace(UUID.randomUUID().toString(), label, parsed.latitude, parsed.longitude, TodoTaskHelper.clampRadius(radiusMeters)))
                name = ""
                mapLink = ""
                status = "Saved $label from Google Maps (${TodoTaskHelper.formatRadius(radiusMeters)})"
            } else {
                status = "No coordinates found in link"
            }
        }
    }

    ReviseUnifiedDialog(
        title = "Saved Places",
        subtitle = "Add from Google Maps or GPS with editable radius",
        confirmLabel = "Done",
        onDismiss = onDismiss,
        onConfirm = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Place name (e.g. Market)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        GoogleMapsLinkParser.openGoogleMapsSearch(context, name)
                        status = "Copy/share a pin link from Google Maps and tap Paste Link"
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Google Maps", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { saveFromMapText(readClipboardText(context)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Paste Link", maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = mapLink,
                    onValueChange = { mapLink = it },
                    label = { Text("Maps link or lat, lng") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    enabled = mapLink.isNotBlank(),
                    onClick = { saveFromMapText(mapLink) }
                ) {
                    Text("Add", maxLines = 1)
                }
            }
            EditableRadiusSelector(
                radiusMeters = radiusMeters,
                onRadiusChange = { radiusMeters = it },
                tagPrefix = "place"
            )
            OutlinedButton(
                onClick = {
                    if (TodoLocationHelper.hasLocationPermission(context)) {
                        status = "Fetching GPS…"
                        TodoLocationHelper.fetchCurrentLocation(
                            context,
                            onResult = { lat, lng ->
                                val label = name.trim().ifBlank { "My Place" }
                                onAddPlace(SavedPlace(UUID.randomUUID().toString(), label, lat, lng, TodoTaskHelper.clampRadius(radiusMeters)))
                                name = ""
                                status = "Saved $label (${TodoTaskHelper.formatRadius(radiusMeters)})"
                            },
                            onError = { status = it }
                        )
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Pin Current GPS", maxLines = 1)
            }
            status?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            if (places.isEmpty()) {
                Text("No saved places yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                places.forEach { place ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(place.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "%.4f, %.4f · ${TodoTaskHelper.formatRadius(place.defaultRadiusMeters)}".format(place.latitude, place.longitude),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    val testTask = TodoTaskItem(
                                        id = "place_test_${place.id}",
                                        title = "Reminder near ${place.name}",
                                        locationName = place.name,
                                        latitude = place.latitude,
                                        longitude = place.longitude,
                                        radiusMeters = TodoTaskHelper.clampRadius(place.defaultRadiusMeters),
                                        locationAlertEnabled = true
                                    )
                                    StudyNotificationHelper.fireTodoNotification(
                                        context,
                                        testTask,
                                        "Test place alert · Within ${TodoTaskHelper.formatRadius(place.defaultRadiusMeters)} of ${place.name}"
                                    )
                                    status = "Sent test alert for ${place.name}"
                                },
                                modifier = Modifier.testTag("place_test_${place.id}")
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = "Test place alert")
                            }
                            IconButton(onClick = {
                                GoogleMapsLinkParser.openPinInGoogleMaps(context, place.latitude, place.longitude, place.name)
                            }) {
                                Icon(Icons.Default.OpenInNew, contentDescription = "View in Google Maps")
                            }
                            IconButton(onClick = { onDeletePlace(place.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete place", tint = StatusWeak)
                            }
                        }
                    }
                }
            }
        }
    }
}
