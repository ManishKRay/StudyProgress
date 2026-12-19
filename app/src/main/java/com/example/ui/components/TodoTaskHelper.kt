package com.example.ui.components

import com.example.data.model.TaskRecurrence
import com.example.data.model.TodoTaskItem
import com.example.domain.SpacedRepetitionEngine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class TodoFilterMode(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    TIMED("Timed"),
    PLACES("Places"),
    PRICES("Prices"),
    DONE("Done"),
    ALL("All")
}

enum class UpcomingBucket(val label: String) {
    TOMORROW("Tomorrow"),
    THIS_WEEK("This Week"),
    LATER("Later")
}

object TodoTaskHelper {
    const val MIN_RADIUS_METERS = 25
    const val MAX_RADIUS_METERS = 5000
    val RADIUS_PRESETS = listOf(100, 200, 300, 400, 500)

    /** Monday..Sunday order matching UI chips, mapped to java.util.Calendar day constants. */
    val WEEKDAY_CHIPS: List<Pair<Int, String>> = listOf(
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
        Calendar.SUNDAY to "S"
    )

    private val shortWeekdayNames: Map<Int, String> = mapOf(
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat",
        Calendar.SUNDAY to "Sun"
    )

    fun clampRadius(meters: Int): Int = meters.coerceIn(MIN_RADIUS_METERS, MAX_RADIUS_METERS)

    fun parseRadiusInput(raw: String, fallback: Int = 250): Int {
        val digits = raw.filter { it.isDigit() }
        val parsed = digits.toIntOrNull() ?: return clampRadius(fallback)
        return clampRadius(parsed)
    }

    fun formatRadius(meters: Int): String {
        val r = clampRadius(meters)
        return if (r >= 1000 && r % 1000 == 0) "${r / 1000} km" else "${r}m"
    }

    fun localDateToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
        }
        return Math.floorDiv(utc.timeInMillis, SpacedRepetitionEngine.MILLIS_PER_DAY)
    }

    fun epochDayToUtcMidnightMillis(epochDay: Long): Long =
        epochDay * SpacedRepetitionEngine.MILLIS_PER_DAY

    fun utcMidnightMillisToEpochDay(utcMillis: Long): Long =
        Math.floorDiv(utcMillis, SpacedRepetitionEngine.MILLIS_PER_DAY)

    fun epochDayToTriple(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * SpacedRepetitionEngine.MILLIS_PER_DAY
        }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dayOfWeekOfEpochDay(epochDay: Long): Int {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * SpacedRepetitionEngine.MILLIS_PER_DAY
        }
        return utc.get(Calendar.DAY_OF_WEEK)
    }

    fun formatTime(hour: Int, minute: Int, use24Hour: Boolean = false): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        return if (use24Hour) {
            "%02d:%02d".format(Locale.getDefault(), h, m)
        } else {
            val suffix = if (h < 12) "AM" else "PM"
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            "%d:%02d %s".format(Locale.getDefault(), h12, m, suffix)
        }
    }

    fun formatFullDate(epochDay: Long, today: Long): String {
        val fmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val formatted = fmt.format(Date(epochDay * SpacedRepetitionEngine.MILLIS_PER_DAY))
        return when {
            epochDay == today -> "Today · $formatted"
            epochDay == today + 1 -> "Tomorrow · $formatted"
            epochDay == today - 1 -> "Yesterday · $formatted"
            epochDay < today -> "Overdue · $formatted"
            else -> formatted
        }
    }

    fun isWeekend(epochDay: Long): Boolean {
        val dow = dayOfWeekOfEpochDay(epochDay)
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
    }

    /**
     * Moves to the same date next month (clamped for shorter months) and,
     * if it falls on a weekday (Mon–Fri), snaps to Saturday (or Sunday if preferred).
     */
    fun nextMonthWeekendEpochDay(
        currentEpochDay: Long,
        preferredDayOfWeek: Int = Calendar.SATURDAY
    ): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = currentEpochDay * SpacedRepetitionEngine.MILLIS_PER_DAY
        }
        val originalDay = utc.get(Calendar.DAY_OF_MONTH)
        utc.set(Calendar.DAY_OF_MONTH, 1)
        utc.add(Calendar.MONTH, 1)
        val maxDay = utc.getActualMaximum(Calendar.DAY_OF_MONTH)
        utc.set(Calendar.DAY_OF_MONTH, originalDay.coerceAtMost(maxDay))
        var candidate = utcMidnightMillisToEpochDay(utc.timeInMillis)
        if (!isWeekend(candidate)) {
            val targetDow = if (preferredDayOfWeek == Calendar.SUNDAY) Calendar.SUNDAY else Calendar.SATURDAY
            while (dayOfWeekOfEpochDay(candidate) != targetDow) {
                candidate += 1L
            }
        }
        return candidate
    }

    fun nextOccurrenceEpochDay(
        currentEpochDay: Long,
        recurrence: TaskRecurrence,
        intervalDays: Int = 1,
        daysOfWeek: List<Int> = emptyList(),
        monthlyWeekendOnly: Boolean = false
    ): Long? {
        return when (recurrence) {
            TaskRecurrence.NONE -> null
            TaskRecurrence.DAILY -> currentEpochDay + 1L
            TaskRecurrence.WEEKDAYS -> {
                var candidate = currentEpochDay + 1L
                while (true) {
                    val dow = dayOfWeekOfEpochDay(candidate)
                    if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) {
                        return candidate
                    }
                    candidate += 1L
                }
                @Suppress("UNREACHABLE_CODE")
                candidate
            }
            TaskRecurrence.WEEKLY -> {
                val validDays = daysOfWeek.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }.toSet()
                if (validDays.isEmpty()) {
                    currentEpochDay + 7L
                } else {
                    for (offset in 1L..7L) {
                        val candidate = currentEpochDay + offset
                        if (dayOfWeekOfEpochDay(candidate) in validDays) {
                            return candidate
                        }
                    }
                    currentEpochDay + 7L
                }
            }
            TaskRecurrence.MONTHLY -> {
                if (monthlyWeekendOnly) {
                    nextMonthWeekendEpochDay(currentEpochDay)
                } else {
                    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = currentEpochDay * SpacedRepetitionEngine.MILLIS_PER_DAY
                    }
                    val originalDay = utc.get(Calendar.DAY_OF_MONTH)
                    utc.set(Calendar.DAY_OF_MONTH, 1)
                    utc.add(Calendar.MONTH, 1)
                    val maxDay = utc.getActualMaximum(Calendar.DAY_OF_MONTH)
                    utc.set(Calendar.DAY_OF_MONTH, originalDay.coerceAtMost(maxDay))
                    utcMidnightMillisToEpochDay(utc.timeInMillis)
                }
            }
            TaskRecurrence.CUSTOM -> currentEpochDay + intervalDays.coerceIn(1, 365).toLong()
        }
    }

    fun recurrenceLabel(
        recurrence: TaskRecurrence,
        intervalDays: Int = 1,
        daysOfWeek: List<Int> = emptyList()
    ): String {
        return when (recurrence) {
            TaskRecurrence.NONE -> ""
            TaskRecurrence.DAILY -> "Daily"
            TaskRecurrence.WEEKDAYS -> "Weekdays"
            TaskRecurrence.WEEKLY -> {
                val ordered = WEEKDAY_CHIPS.map { it.first }.filter { it in daysOfWeek }
                if (ordered.isEmpty() || ordered.size == 7) {
                    if (ordered.size == 7) "Daily" else "Weekly"
                } else {
                    ordered.mapNotNull { shortWeekdayNames[it] }.joinToString(", ")
                }
            }
            TaskRecurrence.MONTHLY -> "Monthly"
            TaskRecurrence.CUSTOM -> {
                val n = intervalDays.coerceIn(1, 365)
                if (n == 1) "Daily" else "Every ${n}d"
            }
        }
    }

    fun recurrenceLabel(task: TodoTaskItem): String {
        val base = recurrenceLabel(task.recurrence, task.recurrenceIntervalDays, task.recurrenceDaysOfWeek)
        return if (task.recurrence == TaskRecurrence.MONTHLY && task.monthlyWeekendOnly) {
            "Monthly (Sat/Sun)"
        } else {
            base
        }
    }

    fun isTodayOrOverdue(task: TodoTaskItem, today: Long): Boolean {
        if (task.isDone) return false
        val due = task.dueEpochDay ?: return true
        return due <= today
    }

    fun isOverdue(task: TodoTaskItem, today: Long): Boolean {
        if (task.isDone) return false
        val due = task.dueEpochDay ?: return false
        return due < today
    }

    fun isUpcoming(task: TodoTaskItem, today: Long): Boolean {
        if (task.isDone) return false
        val due = task.dueEpochDay ?: return false
        return due > today
    }

    fun upcomingBucketOf(dueEpochDay: Long?, today: Long): UpcomingBucket {
        val due = dueEpochDay ?: return UpcomingBucket.LATER
        return when {
            due <= today + 1L -> UpcomingBucket.TOMORROW
            due <= today + 7L -> UpcomingBucket.THIS_WEEK
            else -> UpcomingBucket.LATER
        }
    }

    fun groupUpcomingTasks(
        tasks: List<TodoTaskItem>,
        today: Long
    ): List<Pair<UpcomingBucket, List<TodoTaskItem>>> {
        val sorted = filterTasks(tasks, TodoFilterMode.UPCOMING, today)
        val grouped = sorted.groupBy { upcomingBucketOf(it.dueEpochDay, today) }
        return UpcomingBucket.entries.mapNotNull { bucket ->
            val items = grouped[bucket].orEmpty()
            if (items.isEmpty()) null else bucket to items
        }
    }

    fun dateBadgeLabel(dueEpochDay: Long?, today: Long): String {
        val due = dueEpochDay ?: return "Today"
        return when {
            due < today -> "Overdue · ${SpacedRepetitionEngine.formatEpochDayShort(due)}"
            due == today -> "Today"
            due == today + 1 -> "Tomorrow"
            else -> SpacedRepetitionEngine.formatEpochDayShort(due)
        }
    }

    fun scheduleSummaryLine(
        dueEpochDay: Long,
        today: Long,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        recurrence: TaskRecurrence,
        intervalDays: Int,
        daysOfWeek: List<Int>,
        use24Hour: Boolean = false
    ): String {
        val parts = mutableListOf(formatFullDate(dueEpochDay, today))
        if (reminderEnabled) {
            parts.add(formatTime(reminderHour, reminderMinute, use24Hour))
        }
        val recLabel = recurrenceLabel(recurrence, intervalDays, daysOfWeek)
        if (recLabel.isNotBlank()) {
            parts.add("Repeats $recLabel")
        }
        return parts.joinToString(" · ")
    }

    fun filterTasks(
        tasks: List<TodoTaskItem>,
        mode: TodoFilterMode,
        today: Long
    ): List<TodoTaskItem> {
        return when (mode) {
            TodoFilterMode.TODAY -> tasks
                .filter { isTodayOrOverdue(it, today) }
                .sortedWith(
                    compareBy(
                        { it.dueEpochDay ?: today },
                        { !it.reminderEnabled },
                        { it.reminderHour ?: 99 },
                        { it.reminderMinute ?: 99 }
                    )
                )
            TodoFilterMode.UPCOMING -> tasks
                .filter { isUpcoming(it, today) }
                .sortedWith(
                    compareBy(
                        { it.dueEpochDay ?: Long.MAX_VALUE },
                        { !it.reminderEnabled },
                        { it.reminderHour ?: 99 },
                        { it.reminderMinute ?: 99 }
                    )
                )
            TodoFilterMode.TIMED -> tasks
                .filter { !it.isDone && it.reminderEnabled }
                .sortedWith(
                    compareBy(
                        { it.dueEpochDay ?: today },
                        { it.reminderHour ?: 99 },
                        { it.reminderMinute ?: 99 }
                    )
                )
            TodoFilterMode.PLACES -> tasks
                .filter { !it.isDone && it.locationAlertEnabled }
                .sortedBy { it.dueEpochDay ?: today }
            TodoFilterMode.PRICES -> emptyList()
            TodoFilterMode.DONE -> tasks
                .filter { it.isDone }
                .sortedByDescending { it.completedAt ?: it.createdAt }
            TodoFilterMode.ALL -> tasks
                .sortedWith(compareBy({ it.isDone }, { it.dueEpochDay ?: today }))
        }
    }

    /**
     * Pure-Kotlin Haversine distance in meters (reliable in both Android runtime and JVM tests).
     */
    fun locationDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Float {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadius * c).toFloat()
    }

    fun isWithinLocationRadius(
        currentLat: Double,
        currentLng: Double,
        task: TodoTaskItem
    ): Boolean {
        val targetLat = task.latitude ?: return false
        val targetLng = task.longitude ?: return false
        val distance = locationDistanceMeters(currentLat, currentLng, targetLat, targetLng)
        return distance <= clampRadius(task.radiusMeters).toFloat()
    }

    /**
     * Advances a recurring task to its next occurrence when marked done,
     * or marks a non-recurring task as completed.
     */
    fun applyTaskCompletion(
        task: TodoTaskItem,
        today: Long,
        nowMillis: Long
    ): Pair<TodoTaskItem, Boolean> {
        if (!task.isDone && task.recurrence != TaskRecurrence.NONE) {
            val baseDay = maxOf(task.dueEpochDay ?: today, today)
            val nextDay = nextOccurrenceEpochDay(
                currentEpochDay = baseDay,
                recurrence = task.recurrence,
                intervalDays = task.recurrenceIntervalDays,
                daysOfWeek = task.recurrenceDaysOfWeek,
                monthlyWeekendOnly = task.monthlyWeekendOnly
            )
            if (nextDay != null) {
                return task.copy(
                    dueEpochDay = nextDay,
                    isDone = false,
                    checklistItems = task.checklistItems.map { it.copy(isChecked = false) },
                    completedAt = nowMillis
                ) to true
            }
        }
        val nextDone = !task.isDone
        return task.copy(
            isDone = nextDone,
            completedAt = if (nextDone) nowMillis else null
        ) to false
    }
}
