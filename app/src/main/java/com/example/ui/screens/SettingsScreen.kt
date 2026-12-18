package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccentPreset
import com.example.data.model.FontOption
import com.example.data.model.IntervalPreset
import com.example.data.model.StreakThreshold
import com.example.data.model.TextSizeOption
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.ReviseUnifiedDialog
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

    var showPassphraseDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showHolidayDialog by remember { mutableStateOf(false) }
    var showCustomIntervalsDialog by remember { mutableStateOf(false) }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importLocalJsonBackup(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Settings, Sync & Modules", style = MaterialTheme.typography.titleLarge)
            }
        }

        // 1. Google Drive Automatic Backup & Multi-Device Sync
        item {
            SettingsCard("Google Drive Backup & Multi-Device Sync") {
                val syncedText = if (s.driveLastSyncedAt > 0L) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(s.driveLastSyncedAt))
                } else "Never synced"
                Text(
                    text = "Account: ${s.driveAccountEmail ?: "Not linked"} · Last synced: $syncedText",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { activity?.let { viewModel.syncWithGoogleDrive(it) } },
                        enabled = !state.isSyncingDrive,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.isSyncingDrive) "Syncing..." else "Sync Now")
                    }
                    OutlinedButton(onClick = { showPassphraseDialog = true }) {
                        Text(if (s.driveEncryptedPassphraseSet) "Encryption ✓" else "Set Passphrase")
                    }
                }
                SettingSwitchRow("Automatic Background Drive Backup", s.driveAutoBackupEnabled) { v ->
                    viewModel.updateSettings { it.copy(driveAutoBackupEnabled = v) }
                }
                SettingSwitchRow("Backup on Wi-Fi Only", s.driveWifiOnly) { v ->
                    viewModel.updateSettings { it.copy(driveWifiOnly = v) }
                }
                SettingSwitchRow("Backup While Charging Only", s.driveChargingOnly) { v ->
                    viewModel.updateSettings { it.copy(driveChargingOnly = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.exportLocalJsonBackupAndShare() }, modifier = Modifier.weight(1f)) {
                        Text("Export JSON")
                    }
                    OutlinedButton(onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                        Text("Restore JSON")
                    }
                }
            }
        }

        // 2. Display, Theme, Fonts & Accents
        item {
            SettingsCard("Design, Typography & Night Comfort") {
                SettingSwitchRow("AMOLED Pure Black Mode", s.amoledBlack) { v ->
                    viewModel.updateSettings { it.copy(amoledBlack = v) }
                }
                SettingSwitchRow("Warm Night Study Tint", s.warmNightTint) { v ->
                    viewModel.updateSettings { it.copy(warmNightTint = v) }
                }
                Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Text(preset.label.split(" ").last(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Text("Font Family", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontOption.entries.forEach { f ->
                        FilterChip(selected = s.fontOption == f, onClick = { viewModel.updateSettings { it.copy(fontOption = f) } }, label = { Text(f.label) })
                    }
                }
                Text("Text Size", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSizeOption.entries.forEach { sz ->
                        FilterChip(selected = s.textSizeOption == sz, onClick = { viewModel.updateSettings { it.copy(textSizeOption = sz) } }, label = { Text(sz.label) })
                    }
                }
            }
        }

        // 3. Spaced Repetition, Caps, Thresholds & Holidays
        item {
            SettingsCard("Spaced Repetition & Burnout Guard") {
                Text("Interval Template", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IntervalPreset.entries.forEach { p ->
                        FilterChip(
                            selected = s.intervalPreset == p,
                            onClick = {
                                if (p == IntervalPreset.CUSTOM) showCustomIntervalsDialog = true
                                viewModel.updateSettings { it.copy(intervalPreset = p) }
                            },
                            label = { Text(p.title) }
                        )
                    }
                }
                SettingSwitchRow("Recall First 30s Check Before Revision", s.requireRecallBeforeRevision) { v ->
                    viewModel.updateSettings { it.copy(requireRecallBeforeRevision = v) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Soft Daily Revision Cap: ${s.dailyRevisionCap}", style = MaterialTheme.typography.bodySmall.tabular())
                    Row {
                        OutlinedButton(onClick = { viewModel.updateSettings { it.copy(dailyRevisionCap = (it.dailyRevisionCap - 1).coerceAtLeast(2)) } }) { Text("-") }
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { viewModel.updateSettings { it.copy(dailyRevisionCap = (it.dailyRevisionCap + 1).coerceAtMost(20)) } }) { Text("+") }
                    }
                }
                Text("Streak Qualifying Threshold", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreakThreshold.entries.forEach { t ->
                        FilterChip(selected = s.streakThreshold == t, onClick = { viewModel.updateSettings { it.copy(streakThreshold = t) } }, label = { Text(t.label) })
                    }
                }
                OutlinedButton(onClick = { showHolidayDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add Holiday / Skip Range (${s.holidayRanges.size} active)")
                }
            }
        }

        // 4. Revision Alarms & Quiet Hours
        item {
            SettingsCard("Revision Alarms & Quiet Hours") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Alarm Window: %02d:%02d".format(s.alarmHour, s.alarmMinute), style = MaterialTheme.typography.bodyMedium.tabular())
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
            }
        }

        // 5. Privacy & App Lock
        item {
            SettingsCard("Privacy & App Lock") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("PIN / Biometric App Lock", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = s.appLockEnabled, onCheckedChange = { enabled ->
                        if (enabled && s.pinHash.isNullOrBlank()) {
                            showPinDialog = true
                        } else {
                            viewModel.updateSettings { it.copy(appLockEnabled = enabled) }
                        }
                    })
                }
                OutlinedButton(onClick = { showPinDialog = true }) {
                    Text(if (s.pinHash.isNullOrBlank()) "Configure 4-Digit PIN" else "Change 4-Digit PIN")
                }
            }
        }

        // 6. Optional Feature Toggles
        item {
            SettingsCard("Feature Modules (Minimal vs Full)") {
                SettingSwitchRow("Streaks & Freeze Tokens", s.enableStreaks) { v -> viewModel.updateSettings { it.copy(enableStreaks = v) } }
                SettingSwitchRow("90-Day Activity Heatmap", s.enableHeatmap) { v -> viewModel.updateSettings { it.copy(enableHeatmap = v) } }
                SettingSwitchRow("Exam Countdown Banner", s.enableExamCountdown) { v -> viewModel.updateSettings { it.copy(enableExamCountdown = v) } }
                SettingSwitchRow("Built-in Focus Timer", s.enableFocusTimer) { v -> viewModel.updateSettings { it.copy(enableFocusTimer = v) } }
                SettingSwitchRow("Voice Memos", s.enableVoiceMemos) { v -> viewModel.updateSettings { it.copy(enableVoiceMemos = v) } }
                SettingSwitchRow("Revision Alarms", s.enableRevisionAlarms) { v -> viewModel.updateSettings { it.copy(enableRevisionAlarms = v) } }
                SettingSwitchRow("Novels / Leisure Tab", s.enableNovelsSection) { v -> viewModel.updateSettings { it.copy(enableNovelsSection = v) } }
                SettingSwitchRow("Direct PDF Links", s.enablePdfLinks) { v -> viewModel.updateSettings { it.copy(enablePdfLinks = v) } }
                SettingSwitchRow("Study Techniques (SQ3R/Cornell/Blurting)", s.enableStudyTechniques) { v -> viewModel.updateSettings { it.copy(enableStudyTechniques = v) } }
                SettingSwitchRow("Mock Test & PYQ Tracker", s.enableMockTests) { v -> viewModel.updateSettings { it.copy(enableMockTests = v) } }
            }
        }

        // 7. About & Creator Credit
        item {
            SettingsCard("About StudyProgress") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "App built by",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "@ManishKRay",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "with",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "love",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CreatorSocialChip(
                        label = "GitHub",
                        iconRes = R.drawable.ic_brand_github,
                        accent = Color(0xFF374151),
                        tag = "creator_github_btn",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ManishKRay")))
                            }
                        }
                    )
                    CreatorSocialChip(
                        label = "Instagram",
                        iconRes = R.drawable.ic_brand_instagram,
                        accent = Color(0xFFE4405F),
                        tag = "creator_instagram_btn",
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
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://facebook.com/imanishkray")))
                            }
                        }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }

    if (showPassphraseDialog) {
        ReviseTextInputDialog(
            title = "Google Drive Encryption Passphrase",
            subtitle = "Used for AES-256-GCM encryption across your synced devices",
            label = "Passphrase",
            singleLine = true,
            confirmLabel = "Save Key",
            onConfirm = { viewModel.setDrivePassphrase(it) },
            onDismiss = { showPassphraseDialog = false }
        )
    }

    if (showPinDialog) {
        ReviseTextInputDialog(
            title = "Set 4-Digit App Lock PIN",
            subtitle = "Used alongside Biometric fingerprint/face unlock",
            label = "4-Digit PIN",
            singleLine = true,
            confirmLabel = "Enable Lock",
            onConfirm = { pin ->
                if (pin.trim().length >= 4) {
                    viewModel.updateSettings { it.copy(appLockEnabled = true, pinHash = pin.trim().hashCode().toString()) }
                    viewModel.showToast("App Lock enabled")
                }
            },
            onDismiss = { showPinDialog = false }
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
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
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
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = "$label logo",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
