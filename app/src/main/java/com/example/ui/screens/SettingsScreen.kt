package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccentPreset
import com.example.data.model.FontOption
import com.example.data.model.IntervalPreset
import com.example.data.model.StreakThreshold
import com.example.data.model.TextSizeOption
import com.example.data.model.WidgetThemeStyle
import com.example.domain.SpacedRepetitionEngine
import com.example.system.StudyNotificationHelper
import com.example.system.StudyWidgetProvider
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseConfirmDialog
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.accentPrimaryColor
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val activity = context as? Activity
    val s = state.settings

    var showHolidayDialog by remember { mutableStateOf(false) }
    var showCustomIntervalsDialog by remember { mutableStateOf(false) }
    var showEmptyBinConfirm by remember { mutableStateOf(false) }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importLocalJsonBackup(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateSettings { it.copy(enableLockScreenTaskCard = true) }
            StudyNotificationHelper.updateLockScreenTaskNotification(context)
            viewModel.showToast("Lock screen tasks & timetable enabled")
        } else {
            viewModel.updateSettings { it.copy(enableLockScreenTaskCard = false) }
            viewModel.showToast("Allow notifications to show Today tasks on the lock screen")
        }
    }

    val minimizedSet = remember(s.minimizedSettingsSections) { s.minimizedSettingsSections.toSet() }
    fun isMinimized(key: String): Boolean = key in minimizedSet
    fun toggleMinimized(key: String) {
        viewModel.updateSettings { current ->
            val updated = if (key in current.minimizedSettingsSections) {
                current.minimizedSettingsSections - key
            } else {
                current.minimizedSettingsSections + key
            }
            current.copy(minimizedSettingsSections = updated)
        }
    }

    val totalBinItems = state.recycleBinBooks.size + state.recycleBinChapters.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Settings", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(
                    onClick = {
                        val allKeys = listOf("sync", "bin", "ocr", "sr", "alarms", "appearance", "features")
                        val collapseAll = minimizedSet.size < allKeys.size / 2
                        viewModel.updateSettings {
                            it.copy(minimizedSettingsSections = if (collapseAll) allKeys else emptyList())
                        }
                    }
                ) {
                    Text(if (minimizedSet.size < 4) "Minimize All" else "Expand All", maxLines = 1)
                }
            }
        }

        // ── GROUP 1: Data & Safety (first) ───────────────────────────────────
        item { SettingsGroupHeader("Data & Safety") }

        item {
            CollapsibleSettingsCard(
                sectionKey = "sync",
                title = "Backup & Google Drive Sync",
                icon = Icons.Default.CloudSync,
                minimized = isMinimized("sync"),
                onToggleMinimize = { toggleMinimized("sync") }
            ) {
                val syncedText = if (s.driveLastSyncedAt > 0L) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(s.driveLastSyncedAt))
                } else "Never synced"
                Text(
                    text = "Account: ${s.driveAccountEmail ?: "Not linked"} · Last synced: $syncedText",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { activity?.let { viewModel.syncWithGoogleDrive(it) } },
                    enabled = !state.isSyncingDrive,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudSync, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isSyncingDrive) "Syncing..." else "Sync Now with Google Drive", maxLines = 1)
                }
                SettingSwitchRow("Automatic Background Backup", s.driveAutoBackupEnabled) { v ->
                    viewModel.updateSettings { it.copy(driveAutoBackupEnabled = v) }
                }
                SettingSwitchRow("Backup on Wi-Fi Only", s.driveWifiOnly) { v ->
                    viewModel.updateSettings { it.copy(driveWifiOnly = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.exportLocalJsonBackupAndShare() }, modifier = Modifier.weight(1f)) {
                        Text("Export JSON", maxLines = 1)
                    }
                    OutlinedButton(onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                        Text("Restore JSON", maxLines = 1)
                    }
                }
            }
        }

        item {
            CollapsibleSettingsCard(
                sectionKey = "bin",
                title = "Recycle Bin ($totalBinItems)",
                icon = Icons.Default.DeleteSweep,
                minimized = isMinimized("bin"),
                onToggleMinimize = { toggleMinimized("bin") }
            ) {
                if (totalBinItems == 0) {
                    Text(
                        "Recycle Bin is empty. Deleted books and chapters stay here for 30 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.restoreAllFromRecycleBin() },
                            modifier = Modifier.weight(1f).testTag("bin_restore_all_btn")
                        ) {
                            Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restore All", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showEmptyBinConfirm = true },
                            modifier = Modifier.weight(1f).testTag("bin_empty_btn")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = StatusWeak, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Empty Bin", color = StatusWeak, maxLines = 1)
                        }
                    }

                    state.recycleBinBooks.forEach { b ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Book · ${b.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.restoreBookFromBin(b) }) {
                                    Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore book", tint = StatusMastered)
                                }
                                IconButton(onClick = { viewModel.permanentlyDeleteBook(b) }) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete book permanently", tint = StatusWeak)
                                }
                            }
                        }
                    }

                    state.recycleBinChapters.forEach { ch ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ch.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Chapter", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.restoreChapterFromBin(ch) }) {
                                    Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore chapter", tint = StatusMastered)
                                }
                                IconButton(onClick = { viewModel.permanentlyDeleteChapter(ch) }) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete chapter permanently", tint = StatusWeak)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (s.ocrTrainingProfiles.isNotEmpty() || s.ocrNoiseTokens.isNotEmpty()) {
            item {
                CollapsibleSettingsCard(
                    sectionKey = "ocr",
                    title = "Trained Scan Patterns (${s.ocrTrainingProfiles.size})",
                    icon = Icons.Default.Scanner,
                    minimized = isMinimized("ocr"),
                    onToggleMinimize = { toggleMinimized("ocr") }
                ) {
                    s.ocrTrainingProfiles.forEach { prof ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prof.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("${prof.bookType} · ${prof.samplesCount} scans · ${prof.ignorePatterns.size} ignored", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deleteOcrTrainingProfile(prof.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete pattern", tint = StatusWeak)
                            }
                        }
                    }
                    if (s.ocrNoiseTokens.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { viewModel.updateSettings { it.copy(ocrNoiseTokens = emptyList()) } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reset Learned Ignored Lines (${s.ocrNoiseTokens.size})")
                        }
                    }
                }
            }
        }

        // ── GROUP 2: Study & Focus ───────────────────────────────────────────
        item { SettingsGroupHeader("Study & Focus") }

        item {
            CollapsibleSettingsCard(
                sectionKey = "sr",
                title = "Spaced Repetition & Pomodoro",
                icon = Icons.Default.Timer,
                minimized = isMinimized("sr"),
                onToggleMinimize = { toggleMinimized("sr") }
            ) {
                Text("Interval Template", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IntervalPreset.entries.forEach { p ->
                        FilterChip(
                            selected = s.intervalPreset == p,
                            onClick = {
                                if (p == IntervalPreset.CUSTOM) showCustomIntervalsDialog = true
                                viewModel.updateSettings { it.copy(intervalPreset = p) }
                            },
                            label = { Text(p.title, maxLines = 1) }
                        )
                    }
                }
                SettingSwitchRow("Auto-Cycle Pomodoro Breaks (4-Session Loop)", s.pomodoroAutoAdvance) { v ->
                    viewModel.updateSettings { it.copy(pomodoroAutoAdvance = v) }
                }
                SettingSwitchRow("Recall Check Before Revision", s.requireRecallBeforeRevision) { v ->
                    viewModel.updateSettings { it.copy(requireRecallBeforeRevision = v) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Daily Revision Cap: ${s.dailyRevisionCap}", style = MaterialTheme.typography.bodySmall.tabular())
                    Row {
                        OutlinedButton(onClick = { viewModel.updateSettings { it.copy(dailyRevisionCap = (it.dailyRevisionCap - 1).coerceAtLeast(2)) } }) { Text("-") }
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { viewModel.updateSettings { it.copy(dailyRevisionCap = (it.dailyRevisionCap + 1).coerceAtMost(20)) } }) { Text("+") }
                    }
                }
                Text("Streak Qualifying Goal", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreakThreshold.entries.forEach { t ->
                        FilterChip(selected = s.streakThreshold == t, onClick = { viewModel.updateSettings { it.copy(streakThreshold = t) } }, label = { Text(t.label, maxLines = 1) })
                    }
                }
                OutlinedButton(onClick = { showHolidayDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add Holiday / Skip Range (${s.holidayRanges.size} active)", maxLines = 1)
                }
            }
        }

        item {
            CollapsibleSettingsCard(
                sectionKey = "alarms",
                title = "Alarms & Quiet Hours",
                icon = Icons.Default.NotificationsActive,
                minimized = isMinimized("alarms"),
                onToggleMinimize = { toggleMinimized("alarms") }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Alarm: %02d:%02d".format(s.alarmHour, s.alarmMinute), style = MaterialTheme.typography.bodyMedium.tabular())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { viewModel.updateSettings { it.copy(alarmHour = (it.alarmHour + 1) % 24) } }) { Text("+1h") }
                        OutlinedButton(onClick = { viewModel.updateSettings { it.copy(alarmMinute = (it.alarmMinute + 15) % 60) } }) { Text("+15m") }
                    }
                }
                Text("Snooze Duration", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 30, 60).forEach { mins ->
                        FilterChip(selected = s.snoozeMinutes == mins, onClick = { viewModel.updateSettings { it.copy(snoozeMinutes = mins) } }, label = { Text("${mins}m") })
                    }
                }
                Text("Quiet Hours: ${s.quietStartHour}:00 to ${s.quietEndHour}:00", style = MaterialTheme.typography.bodySmall.tabular())
                SettingSwitchRow("Lock Screen Today Tasks & Timetable", s.enableLockScreenTaskCard) { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            viewModel.updateSettings { it.copy(enableLockScreenTaskCard = true) }
                            StudyNotificationHelper.updateLockScreenTaskNotification(context)
                        } else {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        viewModel.updateSettings { it.copy(enableLockScreenTaskCard = enabled) }
                        StudyNotificationHelper.updateLockScreenTaskNotification(context)
                    }
                }
                Text(
                    "Note: Some phones' lock screen widget pickers only allow built-in system widgets (Weather, Battery, Steps, Alarm). Turn on the switch above to show today's timetable & tasks directly on your lock screen with a 1-tap Done button.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ── GROUP 3: Look & Comfort ──────────────────────────────────────────
        item { SettingsGroupHeader("Look & Comfort") }

        item {
            CollapsibleSettingsCard(
                sectionKey = "appearance",
                title = "Appearance & Night Comfort",
                icon = Icons.Default.Palette,
                minimized = isMinimized("appearance"),
                onToggleMinimize = { toggleMinimized("appearance") }
            ) {
                SettingSwitchRow("AMOLED Pure Black Mode", s.amoledBlack) { v ->
                    viewModel.updateSettings { it.copy(amoledBlack = v) }
                    StudyWidgetProvider.refreshAllWidgets(context)
                }
                SettingSwitchRow("Warm Night Study Tint", s.warmNightTint) { v ->
                    viewModel.updateSettings { it.copy(warmNightTint = v) }
                }
                Text("Home Screen Widget Style", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetThemeStyle.entries.forEach { styleOption ->
                        FilterChip(
                            selected = s.widgetThemeStyle == styleOption,
                            onClick = {
                                viewModel.updateSettings { it.copy(widgetThemeStyle = styleOption) }
                                StudyWidgetProvider.refreshAllWidgets(context)
                            },
                            label = { Text(styleOption.label, maxLines = 1) },
                            modifier = Modifier.testTag("widget_style_${styleOption.name.lowercase()}")
                        )
                    }
                }
                Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val color = accentPrimaryColor(preset)
                        val selected = s.accentPreset == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) color else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { viewModel.updateSettings { it.copy(accentPreset = preset) } }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
                                Spacer(Modifier.width(6.dp))
                                Text(preset.label.split(" ").last(), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
                Text("Font Family", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontOption.entries.forEach { f ->
                        FilterChip(selected = s.fontOption == f, onClick = { viewModel.updateSettings { it.copy(fontOption = f) } }, label = { Text(f.label, maxLines = 1) })
                    }
                }
                Text("Text Size", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSizeOption.entries.forEach { sz ->
                        FilterChip(selected = s.textSizeOption == sz, onClick = { viewModel.updateSettings { it.copy(textSizeOption = sz) } }, label = { Text(sz.label, maxLines = 1) })
                    }
                }
            }
        }

        // ── GROUP 4: Features of App (above App Info) ────────────────────────
        item { SettingsGroupHeader("Features of App") }

        item {
            CollapsibleSettingsCard(
                sectionKey = "features",
                title = "Feature Modules & Tabs",
                icon = Icons.Default.Tune,
                minimized = isMinimized("features"),
                onToggleMinimize = { toggleMinimized("features") }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(
                                    enableStreaks = true,
                                    enableHeatmap = false,
                                    enableExamCountdown = true,
                                    enableFocusTimer = true,
                                    enableVoiceMemos = false,
                                    enableRevisionAlarms = true,
                                    enableTasksTab = false,
                                    enableNovelsSection = true,
                                    enablePdfLinks = true,
                                    enableStudyTechniques = false,
                                    enableMockTests = false
                                )
                            }
                            viewModel.showToast("Switched to Minimal mode (Tasks tab hidden)")
                        },
                        modifier = Modifier.weight(1f).testTag("preset_minimal_btn")
                    ) {
                        Text("Minimal", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(
                                    enableStreaks = true,
                                    enableHeatmap = true,
                                    enableExamCountdown = true,
                                    enableFocusTimer = true,
                                    enableVoiceMemos = true,
                                    enableRevisionAlarms = true,
                                    enableTasksTab = true,
                                    enableNovelsSection = true,
                                    enablePdfLinks = true,
                                    enableStudyTechniques = true,
                                    enableMockTests = true
                                )
                            }
                            viewModel.showToast("All modules enabled")
                        },
                        modifier = Modifier.weight(1f).testTag("preset_full_btn")
                    ) {
                        Text("Full Features", maxLines = 1)
                    }
                }
                SettingSwitchRow("Remember Last Open Tab", s.rememberLastTab) { v ->
                    viewModel.updateSettings { it.copy(rememberLastTab = v) }
                }
                SettingSwitchRow("Tasks & Grocery Tab (Show/Hide)", s.enableTasksTab) { v ->
                    viewModel.updateSettings {
                        it.copy(
                            enableTasksTab = v,
                            lastActiveTab = if (!v && it.lastActiveTab == "TASKS") "TODAY" else it.lastActiveTab
                        )
                    }
                    if (!v && state.activeTab == com.example.ui.MainTab.TASKS) {
                        viewModel.selectTab(com.example.ui.MainTab.TODAY)
                    }
                    viewModel.showToast(if (v) "Tasks tab enabled" else "Tasks tab hidden (study-only mode)")
                }
                SettingSwitchRow("Streaks & Freeze Tokens", s.enableStreaks) { v -> viewModel.updateSettings { it.copy(enableStreaks = v) } }
                SettingSwitchRow("90-Day Activity Heatmap", s.enableHeatmap) { v -> viewModel.updateSettings { it.copy(enableHeatmap = v) } }
                SettingSwitchRow("Exam Countdown Banner", s.enableExamCountdown) { v -> viewModel.updateSettings { it.copy(enableExamCountdown = v) } }
                SettingSwitchRow("Built-in Focus Timer", s.enableFocusTimer) { v -> viewModel.updateSettings { it.copy(enableFocusTimer = v) } }
                SettingSwitchRow("Novels / Leisure Tab", s.enableNovelsSection) { v -> viewModel.updateSettings { it.copy(enableNovelsSection = v) } }
                SettingSwitchRow("Direct PDF Links", s.enablePdfLinks) { v -> viewModel.updateSettings { it.copy(enablePdfLinks = v) } }
                SettingSwitchRow("Revision Alarms", s.enableRevisionAlarms) { v -> viewModel.updateSettings { it.copy(enableRevisionAlarms = v) } }
                SettingSwitchRow("Mini AI Voice Assistant (Mira)", s.voiceAssistantEnabled) { v -> viewModel.updateSettings { it.copy(voiceAssistantEnabled = v) } }
                SettingSwitchRow("Auto-Speak Female Voice Reply", s.voiceAutoSpeakReply) { v -> viewModel.updateSettings { it.copy(voiceAutoSpeakReply = v) } }
                SettingSwitchRow("Voice Memos", s.enableVoiceMemos) { v -> viewModel.updateSettings { it.copy(enableVoiceMemos = v) } }
                SettingSwitchRow("Study Techniques (SQ3R/Cornell)", s.enableStudyTechniques) { v -> viewModel.updateSettings { it.copy(enableStudyTechniques = v) } }
                SettingSwitchRow("Mock Test & PYQ Tracker", s.enableMockTests) { v -> viewModel.updateSettings { it.copy(enableMockTests = v) } }
            }
        }

        // ── GROUP 5: App Info (always visible, not minimizable) ──────────────
        item { SettingsGroupHeader("App Info") }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_about")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "About StudyProgress",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Built by",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "@ManishKRay",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Text(
                            text = "with",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "love",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CreatorSocialChip(
                            label = "GitHub",
                            iconRes = R.drawable.ic_brand_github,
                            accent = Color(0xFF374151),
                            tag = "creator_github_btn",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ManishKRay")))
                                }
                            }
                        )
                        CreatorSocialChip(
                            label = "Insta",
                            iconRes = R.drawable.ic_brand_instagram,
                            accent = Color(0xFFE4405F),
                            tag = "creator_instagram_btn",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/imanishkray")))
                                }
                            }
                        )
                        CreatorSocialChip(
                            label = "Facebook",
                            iconRes = R.drawable.ic_brand_facebook,
                            accent = Color(0xFF1877F2),
                            tag = "creator_facebook_btn",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://facebook.com/imanishkray")))
                                }
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }

    if (showEmptyBinConfirm) {
        ReviseConfirmDialog(
            title = "Empty Recycle Bin?",
            message = "This will permanently delete all $totalBinItems items in the Recycle Bin. This cannot be undone.",
            confirmLabel = "Empty Bin",
            destructive = true,
            onConfirm = { viewModel.emptyRecycleBin() },
            onDismiss = { showEmptyBinConfirm = false }
        )
    }

    if (showCustomIntervalsDialog) {
        ReviseTextInputDialog(
            title = "Custom Revision Intervals",
            subtitle = "Comma-separated days (e.g. 1, 3, 7, 14, 30)",
            initialValue = s.customIntervals.joinToString(", "),
            label = "Days",
            singleLine = true,
            onConfirm = { raw ->
                val list = raw.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }
                if (list.isNotEmpty()) {
                    viewModel.updateSettings { it.copy(intervalPreset = IntervalPreset.CUSTOM, customIntervals = list) }
                }
            },
            onDismiss = { showCustomIntervalsDialog = false }
        )
    }

    if (showHolidayDialog) {
        var label by remember { mutableStateOf("Travel / Break") }
        var days by remember { mutableStateOf("3") }
        ReviseUnifiedDialog(
            title = "Schedule Holiday / Skip Days",
            subtitle = "Automatically shifts forward all 1–4–7 revisions & deadlines",
            onDismiss = { showHolidayDialog = false },
            confirmLabel = "Apply Shift",
            onConfirm = {
                val today = SpacedRepetitionEngine.todayEpochDay()
                val count = (days.toLongOrNull() ?: 3L).coerceAtLeast(1L)
                viewModel.addHolidayRange(label.ifBlank { "Holiday" }, today, today + count - 1)
                showHolidayDialog = false
            }
        ) {
            OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Holiday Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Number of Days Starting Today") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun CollapsibleSettingsCard(
    sectionKey: String,
    title: String,
    minimized: Boolean,
    onToggleMinimize: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_section_$sectionKey")
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleMinimize),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleMinimize,
                    modifier = Modifier.testTag("settings_toggle_$sectionKey")
                ) {
                    Icon(
                        imageVector = if (minimized) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = if (minimized) "Expand $title" else "Minimize $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedVisibility(visible = !minimized) {
                Column(
                    modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CreatorSocialChip(
    label: String,
    iconRes: Int,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = "$label logo",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
