package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.StudyBlock
import com.example.data.model.StudyBlockType
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import java.util.UUID

@Composable
fun TimetableAndAlarmDialog(
    settings: AppSettings,
    studyBlocks: List<StudyBlock>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onUpsertBlock: (StudyBlock) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onTestAlarm: () -> Unit,
    onOpenWeeklyGrid: () -> Unit,
    onDismiss: () -> Unit
) {
    var editingBlock by remember { mutableStateOf<StudyBlock?>(null) }
    var showAddBlock by remember { mutableStateOf(false) }

    val sortedBlocks = remember(studyBlocks) {
        studyBlocks.sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }

    ReviseUnifiedDialog(
        title = "Timetable & Alarm Clock",
        subtitle = "Daily study slots, revision alarm window & snooze",
        icon = Icons.Default.Alarm,
        onDismiss = onDismiss,
        dismissLabel = "Done"
    ) {
        Button(
            onClick = {
                onDismiss()
                onOpenWeeklyGrid()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = com.example.ui.theme.CharcoalBg
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("open_colorful_weekly_grid_btn")
        ) {
            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Colorful Weekly Table")
        }
        Spacer(Modifier.height(10.dp))

        // Daily Revision Alarm Clock Controls
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Daily Revision Alarm", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = settings.enableRevisionAlarms,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(enableRevisionAlarms = enabled) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Alarm Time: %02d:%02d".format(settings.alarmHour, settings.alarmMinute),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row {
                        TextButton(onClick = {
                            onUpdateSettings { it.copy(alarmHour = (it.alarmHour + 23) % 24) }
                        }) { Text("-1h") }
                        TextButton(onClick = {
                            onUpdateSettings { it.copy(alarmHour = (it.alarmHour + 1) % 24) }
                        }) { Text("+1h") }
                        TextButton(onClick = {
                            onUpdateSettings { it.copy(alarmMinute = (it.alarmMinute + 15) % 60) }
                        }) { Text("+15m") }
                    }
                }

                Text("Snooze Interval", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 30, 60).forEach { mins ->
                        FilterChip(
                            selected = settings.snoozeMinutes == mins,
                            onClick = { onUpdateSettings { it.copy(snoozeMinutes = mins) } },
                            label = { Text("${mins}m") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Quiet Hours: %02d:00 – %02d:00".format(settings.quietStartHour, settings.quietEndHour),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        TextButton(onClick = { onUpdateSettings { it.copy(quietStartHour = (it.quietStartHour + 1) % 24) } }) { Text("Start+") }
                        TextButton(onClick = { onUpdateSettings { it.copy(quietEndHour = (it.quietEndHour + 1) % 24) } }) { Text("End+") }
                    }
                }

                OutlinedButton(
                    onClick = onTestAlarm,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("test_alarm_btn")
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test Alarm Notification")
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Study Timetable Blocks
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Daily Timetable (${sortedBlocks.size})", style = MaterialTheme.typography.titleSmall)
            }
            TextButton(
                onClick = { showAddBlock = true },
                modifier = Modifier.testTag("add_timetable_block_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Slot")
            }
        }

        if (sortedBlocks.isEmpty()) {
            Text(
                "No timetable slots yet. Tap Add Slot to schedule your daily reading & revision blocks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedBlocks.forEach { block ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (block.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingBlock = block }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.width(56.dp)) {
                                Text(
                                    text = "%02d:%02d".format(block.startHour, block.startMinute),
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    color = if (block.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(block.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    block.blockType.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusDueToday
                                )
                            }
                            Switch(
                                checked = block.isEnabled,
                                onCheckedChange = { enabled -> onUpsertBlock(block.copy(isEnabled = enabled)) }
                            )
                            IconButton(onClick = { editingBlock = block }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit time slot", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onDeleteBlock(block.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete time slot", tint = StatusWeak, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBlock) {
        EditStudyBlockDialog(
            initial = null,
            onSave = { onUpsertBlock(it) },
            onDismiss = { showAddBlock = false }
        )
    }

    editingBlock?.let { blk ->
        EditStudyBlockDialog(
            initial = blk,
            onSave = { onUpsertBlock(it) },
            onDismiss = { editingBlock = null }
        )
    }
}

@Composable
private fun EditStudyBlockDialog(
    initial: StudyBlock?,
    onSave: (StudyBlock) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(initial?.id) { mutableStateOf(initial?.label ?: "") }
    var hour by remember(initial?.id) { mutableIntStateOf(initial?.startHour ?: 7) }
    var minute by remember(initial?.id) { mutableIntStateOf(initial?.startMinute ?: 30) }
    var blockType by remember(initial?.id) { mutableStateOf(initial?.blockType ?: StudyBlockType.NEW_READING) }
    var enabled by remember(initial?.id) { mutableStateOf(initial?.isEnabled ?: true) }

    ReviseUnifiedDialog(
        title = if (initial == null) "Add Timetable Slot" else "Edit Timetable Slot",
        subtitle = "Set a recurring daily study block with an alarm",
        icon = Icons.Default.Schedule,
        onDismiss = onDismiss,
        confirmLabel = "Save Slot",
        confirmEnabled = label.isNotBlank(),
        onConfirm = {
            onSave(
                StudyBlock(
                    id = initial?.id ?: UUID.randomUUID().toString(),
                    label = label.trim(),
                    startHour = hour.coerceIn(0, 23),
                    startMinute = minute.coerceIn(0, 59),
                    blockType = blockType,
                    isEnabled = enabled
                )
            )
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Block Name (e.g., Morning History)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("timetable_label_input")
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Time: %02d:%02d".format(hour, minute),
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.primary
            )
            Row {
                TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("-1h") }
                TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("+1h") }
                TextButton(onClick = { minute = (minute + 15) % 60 }) { Text("+15m") }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Session Type", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudyBlockType.entries.forEach { t ->
                FilterChip(
                    selected = blockType == t,
                    onClick = { blockType = t },
                    label = { Text(t.label) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Enable Alarm for This Slot", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
    }
}
