package com.example.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.TaskRecurrence
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskMaterialDatePickerDialog(
    initialEpochDay: Long,
    onConfirmEpochDay: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val initialUtcMillis = remember(initialEpochDay) {
        TodoTaskHelper.epochDayToUtcMidnightMillis(initialEpochDay)
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val millis = datePickerState.selectedDateMillis ?: initialUtcMillis
                    onConfirmEpochDay(TodoTaskHelper.utcMidnightMillisToEpochDay(millis))
                },
                modifier = Modifier.testTag("task_m3_date_confirm_btn")
            ) {
                Text("Set Date")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("task_m3_date_cancel_btn")
            ) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            showModeToggle = true
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskMaterialTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirmTime: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = is24Hour
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    ReviseUnifiedDialog(
        title = "Pick Reminder Time",
        subtitle = if (useKeyboardInput) "Enter exact hour and minute" else "Drag clock dial or tap keyboard icon",
        icon = Icons.Default.AccessTime,
        confirmLabel = "Set Time",
        onDismiss = onDismiss,
        onConfirm = {
            onConfirmTime(timePickerState.hour, timePickerState.minute)
            onDismiss()
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (useKeyboardInput) {
                TimeInput(
                    state = timePickerState,
                    modifier = Modifier.testTag("task_m3_time_input")
                )
            } else {
                TimePicker(
                    state = timePickerState,
                    modifier = Modifier.testTag("task_m3_time_dial")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                TextButton(
                    onClick = { useKeyboardInput = !useKeyboardInput },
                    modifier = Modifier.testTag("task_m3_time_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (useKeyboardInput) Icons.Default.Schedule else Icons.Default.Keyboard,
                        contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Switch to keyboard input",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (useKeyboardInput) "Use Clock Dial" else "Type Time")
                }
            }
        }
    }
}

@Composable
fun TaskScheduleDateCard(
    dueEpochDay: Long,
    today: Long,
    onSelectEpochDay: (Long) -> Unit,
    onOpenDatePicker: () -> Unit
) {
    val isCustomDate = dueEpochDay != today && dueEpochDay != today + 1L && dueEpochDay != today + 7L
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Date",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    TodoTaskHelper.formatFullDate(dueEpochDay, today),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = dueEpochDay == today,
                    onClick = { onSelectEpochDay(today) },
                    label = { Text("Today", maxLines = 1) },
                    modifier = Modifier.testTag("todo_date_today")
                )
                FilterChip(
                    selected = dueEpochDay == today + 1L,
                    onClick = { onSelectEpochDay(today + 1L) },
                    label = { Text("Tomorrow", maxLines = 1) },
                    modifier = Modifier.testTag("todo_date_tomorrow")
                )
                FilterChip(
                    selected = dueEpochDay == today + 7L,
                    onClick = { onSelectEpochDay(today + 7L) },
                    label = { Text("Next Week", maxLines = 1) },
                    modifier = Modifier.testTag("todo_date_next_week")
                )
                FilterChip(
                    selected = isCustomDate,
                    onClick = onOpenDatePicker,
                    leadingIcon = {
                        Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(if (isCustomDate) TodoTaskHelper.dateBadgeLabel(dueEpochDay, today) else "Pick Date", maxLines = 1) },
                    modifier = Modifier.testTag("todo_date_picker_btn")
                )
            }
        }
    }
}

@Composable
fun TaskScheduleTimeCard(
    reminderEnabled: Boolean,
    reminderHour: Int,
    reminderMinute: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectTime: (Int, Int) -> Unit,
    onOpenTimePicker: () -> Unit
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val presets = remember {
        listOf(
            9 to 0,
            12 to 0,
            15 to 0,
            18 to 0,
            21 to 0
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Alarm,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Time Alarm",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("todo_alarm_switch")
                )
            }
            AnimatedVisibility(visible = reminderEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenTimePicker)
                            .testTag("todo_open_time_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = TodoTaskHelper.formatTime(reminderHour, reminderMinute, is24Hour),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "Change",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (h, m) ->
                            FilterChip(
                                selected = reminderHour == h && reminderMinute == m,
                                onClick = { onSelectTime(h, m) },
                                label = { Text(TodoTaskHelper.formatTime(h, m, is24Hour), maxLines = 1) },
                                modifier = Modifier.testTag("todo_time_preset_${h}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskRecurrenceCard(
    dueEpochDay: Long,
    today: Long,
    recurrence: TaskRecurrence,
    intervalDays: Int,
    daysOfWeek: List<Int>,
    onRecurrenceChange: (TaskRecurrence) -> Unit,
    onIntervalDaysChange: (Int) -> Unit,
    onToggleDayOfWeek: (Int) -> Unit
) {
    var intervalInput by remember(intervalDays) { mutableStateOf(intervalDays.toString()) }
    val nextDay = remember(dueEpochDay, recurrence, intervalDays, daysOfWeek) {
        TodoTaskHelper.nextOccurrenceEpochDay(dueEpochDay, recurrence, intervalDays, daysOfWeek)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Repeat,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Repeat",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                val badge = TodoTaskHelper.recurrenceLabel(recurrence, intervalDays, daysOfWeek)
                Text(
                    badge.ifBlank { "Once" },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (recurrence == TaskRecurrence.NONE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    fontWeight = if (recurrence == TaskRecurrence.NONE) FontWeight.Normal else FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskRecurrence.entries.forEach { option ->
                    FilterChip(
                        selected = recurrence == option,
                        onClick = { onRecurrenceChange(option) },
                        label = { Text(option.shortLabel, maxLines = 1) },
                        modifier = Modifier.testTag("todo_recurrence_${option.name.lowercase()}")
                    )
                }
            }

            AnimatedVisibility(visible = recurrence == TaskRecurrence.WEEKLY) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Repeat on specific days (optional)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TodoTaskHelper.WEEKDAY_CHIPS.forEach { (calendarDay, shortLabel) ->
                            val selected = calendarDay in daysOfWeek
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleDayOfWeek(calendarDay) }
                                    .testTag("todo_weekday_$calendarDay")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = recurrence == TaskRecurrence.CUSTOM) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = (intervalDays - 1).coerceIn(1, 365)
                            onIntervalDaysChange(next)
                            intervalInput = next.toString()
                        },
                        modifier = Modifier.testTag("todo_interval_minus_btn")
                    ) {
                        Text("-1")
                    }
                    OutlinedTextField(
                        value = intervalInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(3)
                            intervalInput = filtered
                            filtered.toIntOrNull()?.let { n ->
                                if (n in 1..365) onIntervalDaysChange(n)
                            }
                        },
                        label = { Text("Every N days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("todo_interval_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val next = (intervalDays + 1).coerceIn(1, 365)
                            onIntervalDaysChange(next)
                            intervalInput = next.toString()
                        },
                        modifier = Modifier.testTag("todo_interval_plus_btn")
                    ) {
                        Text("+1")
                    }
                }
            }

            if (nextDay != null) {
                Text(
                    "Next occurrence after done: ${TodoTaskHelper.formatFullDate(nextDay, today)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
