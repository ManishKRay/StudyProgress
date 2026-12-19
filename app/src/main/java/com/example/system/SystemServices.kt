package com.example.system

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.location.LocationManager
import android.service.quicksettings.TileService
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudyDao
import com.example.data.local.StudyDatabase
import com.example.data.model.AppSettings
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.TodoTaskItem
import com.example.data.model.WidgetThemeStyle
import com.example.data.repository.StudyRepository
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.components.TodoTaskHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object StudyNotificationHelper {
    const val CHANNEL_DAILY = "daily_revisions"
    const val CHANNEL_OVERDUE = "overdue_alerts"
    const val CHANNEL_ALARM = "revision_alarms"
    const val CHANNEL_LOCKSCREEN = "lockscreen_today_tasks"
    const val LOCKSCREEN_NOTIFICATION_ID = 1485
    const val ACTION_SNOOZE_ALARM = "com.example.ACTION_SNOOZE_ALARM"
    const val ACTION_FIRE_ALARM = "com.example.ACTION_FIRE_ALARM"
    const val ACTION_LOCKSCREEN_DONE_CHAPTER = "com.example.ACTION_LOCKSCREEN_DONE_CHAPTER"
    const val EXTRA_CHAPTER_ID = "extra_chapter_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_DAILY, "Daily Revisions", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "1-4-7 spaced repetition daily reminders & pace nudges"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_OVERDUE, "Overdue Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Urgent overdue chapters and exam deadline alerts"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ALARM, "Revision Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Dedicated scheduled study & subject timetable alarm with sound"
                    enableVibration(true)
                    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    setSound(
                        alarmSound,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_LOCKSCREEN, "Lock Screen Today Tasks", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shows today's timetable and tasks on the lock screen with a Done button"
                    setShowBadge(false)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
            )
        }
    }

    fun scheduleDailyAlarmWindow(context: Context, settings: AppSettings) {
        if (!settings.enableRevisionAlarms) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            1470,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.alarmHour)
            set(Calendar.MINUTE, settings.alarmMinute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        }
    }

    fun scheduleSnoozeAlarm(context: Context, minutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            1471,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
    }

    fun scheduleStudyBlockAlarm(context: Context, block: com.example.data.model.StudyBlock) {
        val reqCode = 2000 + (block.id.hashCode() and 0x0FFF)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_BLOCK_ALARM
            putExtra(EXTRA_BLOCK_LABEL, block.label)
            putExtra(EXTRA_BLOCK_TYPE, block.blockType.label)
            putExtra(EXTRA_BLOCK_HOUR, block.startHour)
            putExtra(EXTRA_BLOCK_MINUTE, block.startMinute)
            putExtra(EXTRA_BLOCK_ID, block.id)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!block.isEnabled) {
            runCatching { am.cancel(pi) }
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, block.startHour.coerceIn(0, 23))
            set(Calendar.MINUTE, block.startMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        }
    }

    fun cancelStudyBlockAlarm(context: Context, blockId: String) {
        val reqCode = 2000 + (blockId.hashCode() and 0x0FFF)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply { action = ACTION_BLOCK_ALARM }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { am.cancel(pi) }
    }

    fun fireTestAlarmNotification(context: Context, title: String = "StudyProgress Alarm Test") {
        runCatching {
            createChannels(context)
            val openIntent = PendingIntent.getActivity(
                context, 991,
                Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_DUE" },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_ALARM)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText("Your timetable & revision alarm clock is working properly.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(1480, notif)
        }
    }

    const val ACTION_BLOCK_ALARM = "com.example.ACTION_BLOCK_ALARM"
    const val EXTRA_BLOCK_LABEL = "extra_block_label"
    const val EXTRA_BLOCK_TYPE = "extra_block_type"
    const val EXTRA_BLOCK_HOUR = "extra_block_hour"
    const val EXTRA_BLOCK_MINUTE = "extra_block_minute"
    const val EXTRA_BLOCK_ID = "extra_block_id"

    data class TimetableSlotDisplay(
        val timeLabel: String,
        val subjectLabel: String
    )

    suspend fun resolveTodayTimetableSlots(
        settings: AppSettings,
        dao: StudyDao,
        maxItems: Int = 3
    ): List<TimetableSlotDisplay> {
        val calDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val dayIdx = if (calDow == Calendar.SUNDAY) 6 else (calDow - Calendar.MONDAY).coerceIn(0, 6)
        val weeklySlots = settings.weeklyTimetable
            .sortedBy { it.startTime }
            .mapNotNull { row ->
                val cell = row.cells.getOrNull(dayIdx)
                val subject = cell?.title?.trim().orEmpty()
                if (subject.isBlank()) {
                    null
                } else {
                    TimetableSlotDisplay(
                        timeLabel = "${row.startTime}–${row.endTime}",
                        subjectLabel = subject
                    )
                }
            }
            .take(maxItems)
        if (weeklySlots.isNotEmpty()) return weeklySlots

        return dao.getAllStudyBlocksOnce()
            .filter { it.isEnabled }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
            .take(maxItems)
            .map { block ->
                TimetableSlotDisplay(
                    timeLabel = "%02d:%02d".format(block.startHour, block.startMinute),
                    subjectLabel = block.label.ifBlank { block.blockType.label }
                )
            }
    }

    suspend fun resolveTodayTasks(dao: StudyDao, today: Long): Pair<List<Chapter>, List<Chapter>> {
        val chapters = dao.getAllChaptersOnce().filter { !it.isDeleted }
        val dueChapters = chapters
            .filter {
                it.status != ChapterStatus.MASTERED &&
                    it.nextRevisionAtEpochDay != null &&
                    it.nextRevisionAtEpochDay <= today
            }
            .sortedBy { it.nextRevisionAtEpochDay ?: Long.MAX_VALUE }
        val unreadChapters = chapters
            .filter { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
            .sortedBy { it.orderIndex }
        return dueChapters to unreadChapters
    }

    fun taskMetaLabel(chapter: Chapter, today: Long): String {
        val isDue = chapter.status != ChapterStatus.MASTERED &&
            chapter.nextRevisionAtEpochDay != null &&
            chapter.nextRevisionAtEpochDay <= today
        return if (isDue) {
            val overdueDays = (today - (chapter.nextRevisionAtEpochDay ?: today)).coerceAtLeast(0L)
            if (overdueDays > 0) "${chapter.status.defaultLabel} · ${overdueDays}d late · Strong"
            else "${chapter.status.defaultLabel} · Due today · Strong"
        } else {
            val pages = chapter.pageRangeLabel.ifBlank { chapter.status.defaultLabel }
            "$pages · Mark Read"
        }
    }

    suspend fun completeTaskChapter(context: Context, chapterId: String?) {
        val db = StudyDatabase.getInstance(context)
        val settingsStore = SettingsDataStore(context)
        val repo = StudyRepository(context, db.studyDao(), settingsStore)
        val today = SpacedRepetitionEngine.todayEpochDay()
        val chapters = db.studyDao().getAllChaptersOnce().filter { !it.isDeleted }
        val target = if (!chapterId.isNullOrBlank()) {
            chapters.firstOrNull { it.id == chapterId }
        } else {
            null
        } ?: chapters.firstOrNull {
            it.status != ChapterStatus.MASTERED &&
                it.nextRevisionAtEpochDay != null &&
                it.nextRevisionAtEpochDay <= today
        } ?: chapters.firstOrNull {
            it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING
        }

        if (target != null) {
            val isRevisionStage = target.status == ChapterStatus.READ ||
                target.status == ChapterStatus.REV_1 ||
                target.status == ChapterStatus.REV_2 ||
                target.status == ChapterStatus.REV_3 ||
                (target.nextRevisionAtEpochDay != null && target.nextRevisionAtEpochDay <= today)
            if (isRevisionStage && target.status != ChapterStatus.MASTERED) {
                repo.logRevision(target, ConfidenceLevel.STRONG, score1To10 = 8)
            } else if (target.status == ChapterStatus.UNREAD || target.status == ChapterStatus.READING) {
                repo.markChapterRead(target)
            }
        }
        StudyWidgetProvider.refreshAllWidgets(context)
    }

    fun updateLockScreenTaskNotification(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                createChannels(context)
                val settings = SettingsDataStore(context).getSettingsOnce()
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (!settings.enableLockScreenTaskCard) {
                    nm.cancel(LOCKSCREEN_NOTIFICATION_ID)
                    return@launch
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) return@launch
                }

                val dao = StudyDatabase.getInstance(context).studyDao()
                val today = SpacedRepetitionEngine.todayEpochDay()
                val (dueChapters, unreadChapters) = resolveTodayTasks(dao, today)
                val todayTasks = (dueChapters + unreadChapters).distinctBy { it.id }.take(3)
                val todaySlots = resolveTodayTimetableSlots(settings, dao, maxItems = 3)
                val topTask = todayTasks.firstOrNull()

                val title = buildString {
                    append("Today")
                    if (dueChapters.isNotEmpty()) append(" · ${dueChapters.size} due")
                    else if (unreadChapters.isNotEmpty()) append(" · ${unreadChapters.size} to read")
                    else append(" · All caught up")
                    todaySlots.firstOrNull()?.let { slot ->
                        append(" · ${slot.timeLabel.substringBefore("–")} ${slot.subjectLabel}")
                    }
                }

                val lines = mutableListOf<String>()
                todayTasks.forEach { ch ->
                    val tag = if (ch.nextRevisionAtEpochDay != null && ch.nextRevisionAtEpochDay <= today) "Due" else "Read"
                    lines.add("• [$tag] ${ch.title}")
                }
                if (todayTasks.isEmpty()) {
                    lines.add("All Today tasks completed — great consistency!")
                }
                if (todaySlots.isNotEmpty()) {
                    val scheduleLine = todaySlots.joinToString(" · ") { "${it.timeLabel.substringBefore("–")} ${it.subjectLabel}" }
                    lines.add("Timetable: $scheduleLine")
                }
                val bigText = lines.joinToString("\n")
                val shortText = lines.firstOrNull() ?: "Tap to open Today queue"

                val openPi = PendingIntent.getActivity(
                    context,
                    30,
                    Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_DUE" },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val builder = NotificationCompat.Builder(context, CHANNEL_LOCKSCREEN)
                    .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
                    .setContentTitle(title)
                    .setContentText(shortText)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setSilent(true)
                    .setContentIntent(openPi)

                if (topTask != null) {
                    val donePi = PendingIntent.getBroadcast(
                        context,
                        31,
                        Intent(context, StudyAlarmReceiver::class.java).apply {
                            action = ACTION_LOCKSCREEN_DONE_CHAPTER
                            putExtra(EXTRA_CHAPTER_ID, topTask.id)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(
                        android.R.drawable.checkbox_on_background,
                        "Done: ${topTask.title.take(16)}",
                        donePi
                    )
                }

                nm.notify(LOCKSCREEN_NOTIFICATION_ID, builder.build())
            }
        }
    }

    const val ACTION_TODO_ALARM = "com.example.ACTION_TODO_ALARM"
    const val ACTION_TODO_LOCATION_ALERT = "com.example.ACTION_TODO_LOCATION_ALERT"
    const val ACTION_TODO_DONE = "com.example.ACTION_TODO_DONE"
    const val EXTRA_TODO_ID = "extra_todo_id"

    data class WidgetPalette(
        val rootBgRes: Int,
        val cardBgRes: Int,
        val accentColor: Int,
        val secondaryTextColor: Int,
        val sectionLabelColor: Int,
        val buttonBgColor: Int,
        val buttonTextColor: Int
    )

    fun resolveWidgetPalette(settings: AppSettings): WidgetPalette {
        val effective = when (settings.widgetThemeStyle) {
            WidgetThemeStyle.AUTO -> if (settings.amoledBlack) WidgetThemeStyle.AMOLED else WidgetThemeStyle.DARK
            else -> settings.widgetThemeStyle
        }
        return when (effective) {
            WidgetThemeStyle.AMOLED -> WidgetPalette(
                rootBgRes = R.drawable.widget_amoled_bg,
                cardBgRes = R.drawable.widget_amoled_card_bg,
                accentColor = Color.parseColor("#2DD4BF"),
                secondaryTextColor = Color.parseColor("#9CA3AF"),
                sectionLabelColor = Color.parseColor("#6B7280"),
                buttonBgColor = Color.parseColor("#2DD4BF"),
                buttonTextColor = Color.parseColor("#000000")
            )
            WidgetThemeStyle.COLORFUL -> WidgetPalette(
                rootBgRes = R.drawable.widget_colorful_bg,
                cardBgRes = R.drawable.widget_colorful_card_bg,
                accentColor = Color.parseColor("#FDE68A"),
                secondaryTextColor = Color.parseColor("#E2E8F0"),
                sectionLabelColor = Color.parseColor("#CBD5E1"),
                buttonBgColor = Color.parseColor("#FACC15"),
                buttonTextColor = Color.parseColor("#0F172A")
            )
            else -> WidgetPalette(
                rootBgRes = R.drawable.widget_bg,
                cardBgRes = R.drawable.widget_card_bg,
                accentColor = Color.parseColor("#2DD4BF"),
                secondaryTextColor = Color.parseColor("#9CA3AF"),
                sectionLabelColor = Color.parseColor("#6B7280"),
                buttonBgColor = Color.parseColor("#2DD4BF"),
                buttonTextColor = Color.parseColor("#0F1115")
            )
        }
    }

    fun scheduleTodoTaskAlarm(context: Context, task: TodoTaskItem) {
        val reqCode = 4000 + (task.id.hashCode() and 0x0FFF)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_TODO_ALARM
            putExtra(EXTRA_TODO_ID, task.id)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (task.isDone || !task.reminderEnabled || task.reminderHour == null || task.reminderMinute == null) {
            runCatching { am.cancel(pi) }
            return
        }
        val cal = Calendar.getInstance().apply {
            if (task.dueEpochDay != null) {
                val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                    timeInMillis = task.dueEpochDay * SpacedRepetitionEngine.MILLIS_PER_DAY
                }
                set(
                    utcCal.get(Calendar.YEAR),
                    utcCal.get(Calendar.MONTH),
                    utcCal.get(Calendar.DAY_OF_MONTH),
                    task.reminderHour.coerceIn(0, 23),
                    task.reminderMinute.coerceIn(0, 59),
                    0
                )
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    // Scheduled time already passed for this exact date; cancel instead of firing tomorrow unexpectedly
                    runCatching { am.cancel(pi) }
                    return
                }
            } else {
                set(Calendar.HOUR_OF_DAY, task.reminderHour.coerceIn(0, 23))
                set(Calendar.MINUTE, task.reminderMinute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }
        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        }
    }

    fun cancelTodoTaskAlarm(context: Context, taskId: String) {
        val reqCode = 4000 + (taskId.hashCode() and 0x0FFF)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply { action = ACTION_TODO_ALARM }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { am.cancel(pi) }
    }

    fun registerTodoLocationAlert(context: Context, task: TodoTaskItem): Boolean {
        val reqCode = 5000 + (task.id.hashCode() and 0x0FFF)
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_TODO_LOCATION_ALERT
            putExtra(EXTRA_TODO_ID, task.id)
        }
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pi = PendingIntent.getBroadcast(context, reqCode, intent, piFlags)
        if (task.isDone || !task.locationAlertEnabled || task.latitude == null || task.longitude == null) {
            runCatching { lm.removeProximityAlert(pi) }
            return false
        }
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return false

        return runCatching {
            lm.addProximityAlert(
                task.latitude,
                task.longitude,
                task.radiusMeters.coerceIn(25, 5000).toFloat(),
                -1L,
                pi
            )
            true
        }.getOrDefault(false)
    }

    fun removeTodoLocationAlert(context: Context, taskId: String) {
        val reqCode = 5000 + (taskId.hashCode() and 0x0FFF)
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply { action = ACTION_TODO_LOCATION_ALERT }
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pi = PendingIntent.getBroadcast(context, reqCode, intent, piFlags)
        runCatching { lm.removeProximityAlert(pi) }
    }

    fun fireTodoNotification(context: Context, task: TodoTaskItem, reason: String) {
        runCatching {
            createChannels(context)
            val openPi = PendingIntent.getActivity(
                context,
                6000 + (task.id.hashCode() and 0x0FFF),
                Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_TASKS" },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val donePi = PendingIntent.getBroadcast(
                context,
                7000 + (task.id.hashCode() and 0x0FFF),
                Intent(context, StudyAlarmReceiver::class.java).apply {
                    action = ACTION_TODO_DONE
                    putExtra(EXTRA_TODO_ID, task.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val body = buildString {
                append(reason)
                if (task.notes.isNotBlank()) append(" — ${task.notes}")
            }
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val notif = NotificationCompat.Builder(context, CHANNEL_ALARM)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(task.title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSound(alarmSound)
                .setVibrate(longArrayOf(0, 350, 200, 350))
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(android.R.drawable.checkbox_on_background, "Done", donePi)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(6000 + (task.id.hashCode() and 0x0FFF), notif)
        }
    }

    fun firePriceDropNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int
    ) {
        runCatching {
            createChannels(context)
            val openPi = PendingIntent.getActivity(
                context,
                notificationId,
                Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_TASKS" },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_DAILY)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notificationId, notif)
        }
    }

    suspend fun completeTodoTask(context: Context, todoId: String?) {
        if (todoId.isNullOrBlank()) return
        val store = SettingsDataStore(context)
        val today = SpacedRepetitionEngine.todayEpochDay()
        val now = System.currentTimeMillis()
        var resultingTask: TodoTaskItem? = null
        var rolledOver = false
        store.updateSettings { s ->
            s.copy(
                todoTasks = s.todoTasks.map { t ->
                    if (t.id == todoId) {
                        val (next, didRollOver) = TodoTaskHelper.applyTaskCompletion(t, today, now)
                        resultingTask = next
                        rolledOver = didRollOver
                        next
                    } else {
                        t
                    }
                }
            )
        }
        val task = resultingTask
        if (rolledOver && task != null) {
            if (task.reminderEnabled) scheduleTodoTaskAlarm(context, task)
            if (task.locationAlertEnabled) registerTodoLocationAlert(context, task)
        } else {
            cancelTodoTaskAlarm(context, todoId)
            removeTodoLocationAlert(context, todoId)
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(6000 + (todoId.hashCode() and 0x0FFF))
        StudyWidgetProvider.refreshAllWidgets(context)
    }

    fun rescheduleAllTodoAlerts(context: Context, settings: AppSettings) {
        settings.todoTasks.forEach { task ->
            if (!task.isDone) {
                if (task.reminderEnabled) scheduleTodoTaskAlarm(context, task)
                if (task.locationAlertEnabled) registerTodoLocationAlert(context, task)
            }
        }
    }

    fun isInsideQuietHours(hour: Int, start: Int, end: Int): Boolean {
        return if (start <= end) hour in start until end else (hour >= start || hour < end)
    }
}

class StudyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                StudyNotificationHelper.createChannels(context)
                val settings = SettingsDataStore(context).getSettingsOnce()
                if (intent.action == StudyNotificationHelper.ACTION_SNOOZE_ALARM) {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(1479)
                    StudyNotificationHelper.scheduleSnoozeAlarm(context, settings.snoozeMinutes)
                    return@launch
                }

                if (intent.action == StudyNotificationHelper.ACTION_LOCKSCREEN_DONE_CHAPTER) {
                    StudyNotificationHelper.completeTaskChapter(
                        context,
                        intent.getStringExtra(StudyNotificationHelper.EXTRA_CHAPTER_ID)
                    )
                    return@launch
                }

                if (intent.action == StudyNotificationHelper.ACTION_TODO_DONE) {
                    StudyNotificationHelper.completeTodoTask(
                        context,
                        intent.getStringExtra(StudyNotificationHelper.EXTRA_TODO_ID)
                    )
                    return@launch
                }

                if (intent.action == StudyNotificationHelper.ACTION_TODO_ALARM) {
                    val todoId = intent.getStringExtra(StudyNotificationHelper.EXTRA_TODO_ID)
                    val task = settings.todoTasks.firstOrNull { it.id == todoId && !it.isDone }
                    if (task != null) {
                        val timeStr = if (task.reminderHour != null && task.reminderMinute != null) {
                            "%02d:%02d".format(task.reminderHour, task.reminderMinute)
                        } else "now"
                        StudyNotificationHelper.fireTodoNotification(
                            context,
                            task,
                            "Scheduled Task Reminder ($timeStr)"
                        )
                    }
                    return@launch
                }

                if (intent.action == StudyNotificationHelper.ACTION_TODO_LOCATION_ALERT) {
                    val entering = intent.getBooleanExtra(LocationManager.KEY_PROXIMITY_ENTERING, true)
                    if (!entering) return@launch
                    val todoId = intent.getStringExtra(StudyNotificationHelper.EXTRA_TODO_ID)
                    val task = settings.todoTasks.firstOrNull { it.id == todoId && !it.isDone && it.locationAlertEnabled }
                    if (task != null) {
                        val place = task.locationName.ifBlank { "Saved location" }
                        val radiusLabel = TodoTaskHelper.formatRadius(task.radiusMeters)
                        val placeItems = com.example.ui.components.GroceryCatalogHelper.itemsForPlaceAlert(place, settings.todoTasks)
                        val buyList = if (placeItems.isNotEmpty()) placeItems else task.checklistItems.filter { !it.isChecked && (it.preferredPlace.isBlank() || it.preferredPlace.equals(place, ignoreCase = true)) }
                        val itemsNote = if (buyList.isNotEmpty()) {
                            val preview = buyList.take(3).joinToString(", ") { it.name.substringBefore(" (") }
                            val more = if (buyList.size > 3) " +${buyList.size - 3} more" else ""
                            " · Buy: $preview$more"
                        } else ""
                        StudyNotificationHelper.fireTodoNotification(
                            context,
                            task,
                            "You arrived near $place ($radiusLabel radius)$itemsNote"
                        )
                    }
                    return@launch
                }

                if (intent.action == StudyNotificationHelper.ACTION_BLOCK_ALARM) {
                    val rawLabel = intent.getStringExtra(StudyNotificationHelper.EXTRA_BLOCK_LABEL) ?: "Study Session"
                    val type = intent.getStringExtra(StudyNotificationHelper.EXTRA_BLOCK_TYPE) ?: "Timetable"
                    val hr = intent.getIntExtra(StudyNotificationHelper.EXTRA_BLOCK_HOUR, settings.alarmHour)
                    val mn = intent.getIntExtra(StudyNotificationHelper.EXTRA_BLOCK_MINUTE, settings.alarmMinute)
                    val id = intent.getStringExtra(StudyNotificationHelper.EXTRA_BLOCK_ID) ?: "blk"
                    val db = StudyDatabase.getInstance(context)
                    val today = SpacedRepetitionEngine.todayEpochDay()

                    // Resolve today's exact subject cell when this alarm belongs to the weekly timetable
                    val wtRow = if (id.startsWith("wt_")) {
                        val rowId = id.removePrefix("wt_")
                        settings.weeklyTimetable.firstOrNull { it.id == rowId }
                    } else null
                    val calDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon..7=Sat
                    val dayIdx = if (calDow == Calendar.SUNDAY) 6 else (calDow - Calendar.MONDAY).coerceIn(0, 6)
                    val todayCell = wtRow?.cells?.getOrNull(dayIdx)
                    val effectiveSubject = todayCell?.title?.takeIf { it.isNotBlank() } ?: rawLabel
                    val cellHint = todayCell?.subtitle?.takeIf { it.isNotBlank() }.orEmpty()

                    // Synchronize timetable subject with matching Book & pick the exact next action!
                    val activeBooks = db.studyDao().getAllBooksOnce().filter { !it.isDeleted }
                    val activeChapters = db.studyDao().getAllChaptersOnce().filter { !it.isDeleted }
                    val matchedBooks = activeBooks.filter { b ->
                        val s = b.subject.trim()
                        s.isNotBlank() && (
                            s.equals(effectiveSubject.trim(), ignoreCase = true) ||
                                effectiveSubject.contains(s, ignoreCase = true) ||
                                s.contains(effectiveSubject.trim(), ignoreCase = true)
                            )
                    }
                    val matchedBookIds = matchedBooks.map { it.id }.toSet()
                    val candidateChapters = if (matchedBookIds.isNotEmpty()) {
                        activeChapters.filter { it.bookId in matchedBookIds }
                    } else {
                        activeChapters
                    }
                    val nextDue = candidateChapters
                        .filter { it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay <= today }
                        .minByOrNull { it.nextRevisionAtEpochDay ?: Long.MAX_VALUE }
                    val nextUnread = candidateChapters
                        .firstOrNull { it.status == ChapterStatus.READING || it.status == ChapterStatus.UNREAD }
                    val nextChapter = nextDue ?: nextUnread
                    val nextBookTitle = nextChapter?.let { ch -> activeBooks.firstOrNull { it.id == ch.bookId }?.title }

                    val notifBody = when {
                        nextDue != null -> "Next (Due Revision): ${nextDue.title}" +
                            (nextBookTitle?.let { " · $it" } ?: "") +
                            (if (cellHint.isNotBlank()) "\n$cellHint" else "")
                        nextUnread != null -> "Next to Read: ${nextUnread.title}" +
                            (nextBookTitle?.let { " · $it" } ?: "") +
                            (if (cellHint.isNotBlank()) "\n$cellHint" else "")
                        cellHint.isNotBlank() -> "$cellHint — tap to start your $type session."
                        else -> "Scheduled $type block — tap to start studying."
                    }

                    val openIntent = PendingIntent.getActivity(
                        context, 3,
                        Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_DUE" },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    val notif = NotificationCompat.Builder(context, StudyNotificationHelper.CHANNEL_ALARM)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("$effectiveSubject · %02d:%02d".format(hr, mn))
                        .setContentText(notifBody)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(notifBody))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setSound(alarmSound)
                        .setVibrate(longArrayOf(0, 400, 200, 400))
                        .setAutoCancel(true)
                        .setContentIntent(openIntent)
                        .build()
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(2000 + (id.hashCode() and 0x0FFF), notif)

                    // Reschedule for tomorrow (both weekly timetable rows & study blocks)
                    if (wtRow != null && wtRow.alarmEnabled) {
                        StudyNotificationHelper.scheduleStudyBlockAlarm(
                            context,
                            com.example.data.model.StudyBlock(
                                id = id,
                                label = effectiveSubject,
                                startHour = hr,
                                startMinute = mn,
                                blockType = com.example.data.model.StudyBlockType.NEW_READING,
                                isEnabled = true
                            )
                        )
                    } else {
                        val block = db.studyDao().getAllStudyBlocksOnce().firstOrNull { it.id == id }
                        if (block != null && block.isEnabled) {
                            StudyNotificationHelper.scheduleStudyBlockAlarm(context, block)
                        }
                    }
                    return@launch
                }

                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                if (StudyNotificationHelper.isInsideQuietHours(currentHour, settings.quietStartHour, settings.quietEndHour)) {
                    StudyNotificationHelper.scheduleDailyAlarmWindow(context, settings)
                    return@launch
                }

                val db = StudyDatabase.getInstance(context)
                val today = SpacedRepetitionEngine.todayEpochDay()
                val dueCount = db.studyDao().getAllChaptersOnce().count {
                    !it.isDeleted && it.status != ChapterStatus.MASTERED &&
                        it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay <= today
                }

                if (dueCount > 0) {
                    val openIntent = PendingIntent.getActivity(
                        context, 1,
                        Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_DUE" },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val snoozeIntent = PendingIntent.getBroadcast(
                        context, 2,
                        Intent(context, StudyAlarmReceiver::class.java).apply { action = StudyNotificationHelper.ACTION_SNOOZE_ALARM },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val toneUri = settings.customAlarmToneUri?.let { Uri.parse(it) }
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                    val notif = NotificationCompat.Builder(context, StudyNotificationHelper.CHANNEL_ALARM)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("Revision Alarm · $dueCount due today")
                        .setContentText("Tap to review your 1–4–7 spaced repetition queue now.")
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setSound(toneUri)
                        .setAutoCancel(true)
                        .setContentIntent(openIntent)
                        .addAction(android.R.drawable.ic_popup_reminder, "Snooze ${settings.snoozeMinutes}m", snoozeIntent)
                        .build()

                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(1479, notif)
                }

                StudyNotificationHelper.scheduleDailyAlarmWindow(context, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = SettingsDataStore(context).getSettingsOnce()
                    StudyNotificationHelper.scheduleDailyAlarmWindow(context, settings)
                    StudyNotificationHelper.rescheduleAllTodoAlerts(context, settings)
                    StudyWidgetProvider.refreshAllWidgets(context)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

class StudyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_TICK_NEXT) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    StudyNotificationHelper.completeTaskChapter(
                        context,
                        intent.getStringExtra(StudyNotificationHelper.EXTRA_CHAPTER_ID)
                    )
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TICK_NEXT = "com.example.WIDGET_TICK_NEXT"

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StudyWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    updateWidgetsNow(context, manager, ids)
                }
            }
            TimetableWidgetProvider.refreshAllWidgets(context)
            StudyNotificationHelper.updateLockScreenTaskNotification(context)
        }

        private suspend fun updateWidgetsNow(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val db = StudyDatabase.getInstance(context)
            val settings = SettingsDataStore(context).getSettingsOnce()
            val dao = db.studyDao()
            val today = SpacedRepetitionEngine.todayEpochDay()
            val (dueChapters, unreadChapters) = StudyNotificationHelper.resolveTodayTasks(dao, today)
            val todayTasks = (dueChapters + unreadChapters).distinctBy { it.id }
            val streak = SpacedRepetitionEngine.computeStreaks(dao.getAllActivityDaysOnce(), settings, today)
            val task1 = todayTasks.getOrNull(0)
            val task2 = todayTasks.getOrNull(1)
            val palette = StudyNotificationHelper.resolveWidgetPalette(settings)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_revise147)
                views.setInt(R.id.widget_root, "setBackgroundResource", palette.rootBgRes)
                views.setInt(R.id.widget_item_row, "setBackgroundResource", palette.cardBgRes)
                views.setInt(R.id.widget_item_row_2, "setBackgroundResource", palette.cardBgRes)
                views.setTextColor(R.id.widget_title, palette.accentColor)
                views.setTextColor(R.id.widget_summary, palette.secondaryTextColor)
                views.setTextColor(R.id.widget_next_meta, palette.secondaryTextColor)
                views.setTextColor(R.id.widget_next_meta_2, palette.secondaryTextColor)
                views.setTextColor(R.id.widget_tick_btn, palette.buttonTextColor)
                views.setTextColor(R.id.widget_tick_btn_2, palette.buttonTextColor)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setColorStateList(R.id.widget_tick_btn, "setBackgroundTintList", ColorStateList.valueOf(palette.buttonBgColor))
                    views.setColorStateList(R.id.widget_tick_btn_2, "setBackgroundTintList", ColorStateList.valueOf(palette.buttonBgColor))
                }
                views.setTextViewText(R.id.widget_streak, "🔥 ${maxOf(streak.readingStreak, streak.revisionStreak)}d")
                views.setTextViewText(
                    R.id.widget_summary,
                    "${dueChapters.size} revisions due · ${unreadChapters.size} chapters left"
                )

                val openPi = PendingIntent.getActivity(
                    context,
                    10,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, openPi)
                views.setOnClickPendingIntent(R.id.widget_item_row, openPi)
                views.setOnClickPendingIntent(R.id.widget_item_row_2, openPi)

                if (task1 != null) {
                    views.setTextViewText(R.id.widget_next_chapter, task1.title)
                    views.setTextViewText(R.id.widget_next_meta, StudyNotificationHelper.taskMetaLabel(task1, today))
                    views.setViewVisibility(R.id.widget_tick_btn, View.VISIBLE)
                    val tickPi1 = PendingIntent.getBroadcast(
                        context,
                        11,
                        Intent(context, StudyWidgetProvider::class.java).apply {
                            action = ACTION_WIDGET_TICK_NEXT
                            putExtra(StudyNotificationHelper.EXTRA_CHAPTER_ID, task1.id)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_tick_btn, tickPi1)
                } else {
                    views.setTextViewText(R.id.widget_next_chapter, "All caught up for today!")
                    views.setTextViewText(R.id.widget_next_meta, "Great consistency")
                    views.setViewVisibility(R.id.widget_tick_btn, View.GONE)
                }

                if (task2 != null) {
                    views.setViewVisibility(R.id.widget_item_row_2, View.VISIBLE)
                    views.setTextViewText(R.id.widget_next_chapter_2, task2.title)
                    views.setTextViewText(R.id.widget_next_meta_2, StudyNotificationHelper.taskMetaLabel(task2, today))
                    val tickPi2 = PendingIntent.getBroadcast(
                        context,
                        12,
                        Intent(context, StudyWidgetProvider::class.java).apply {
                            action = ACTION_WIDGET_TICK_NEXT
                            putExtra(StudyNotificationHelper.EXTRA_CHAPTER_ID, task2.id)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_tick_btn_2, tickPi2)
                } else {
                    views.setViewVisibility(R.id.widget_item_row_2, View.GONE)
                }

                manager.updateAppWidget(id, views)
            }
        }
    }
}

class TimetableWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TIMETABLE_MARK_DONE) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    StudyNotificationHelper.completeTaskChapter(
                        context,
                        intent.getStringExtra(StudyNotificationHelper.EXTRA_CHAPTER_ID)
                    )
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TIMETABLE_MARK_DONE = "com.example.TIMETABLE_WIDGET_MARK_DONE"

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TimetableWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    updateWidgetsNow(context, manager, ids)
                }
            }
        }

        private suspend fun updateWidgetsNow(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val db = StudyDatabase.getInstance(context)
            val settings = SettingsDataStore(context).getSettingsOnce()
            val dao = db.studyDao()
            val today = SpacedRepetitionEngine.todayEpochDay()
            val slots = StudyNotificationHelper.resolveTodayTimetableSlots(settings, dao, maxItems = 3)
            val (dueChapters, unreadChapters) = StudyNotificationHelper.resolveTodayTasks(dao, today)
            val todayTasks = (dueChapters + unreadChapters).distinctBy { it.id }.take(3)
            val streak = SpacedRepetitionEngine.computeStreaks(dao.getAllActivityDaysOnce(), settings, today)
            val dayShort = SimpleDateFormat("EEE", Locale.getDefault()).format(Date())

            val slotRowIds = intArrayOf(R.id.widget_tt_slot_1, R.id.widget_tt_slot_2, R.id.widget_tt_slot_3)
            val slotTimeIds = intArrayOf(R.id.widget_tt_slot_time_1, R.id.widget_tt_slot_time_2, R.id.widget_tt_slot_time_3)
            val slotSubjectIds = intArrayOf(R.id.widget_tt_slot_subject_1, R.id.widget_tt_slot_subject_2, R.id.widget_tt_slot_subject_3)

            val taskRowIds = intArrayOf(R.id.widget_tt_task_1, R.id.widget_tt_task_2, R.id.widget_tt_task_3)
            val taskTitleIds = intArrayOf(R.id.widget_tt_task_title_1, R.id.widget_tt_task_title_2, R.id.widget_tt_task_3)
            val taskMetaIds = intArrayOf(R.id.widget_tt_task_meta_1, R.id.widget_tt_task_meta_2, R.id.widget_tt_task_meta_3)
            val taskDoneIds = intArrayOf(R.id.widget_tt_done_1, R.id.widget_tt_done_2, R.id.widget_tt_done_3)

            val palette = StudyNotificationHelper.resolveWidgetPalette(settings)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_timetable_amoled)
                views.setInt(R.id.widget_tt_root, "setBackgroundResource", palette.rootBgRes)
                views.setInt(R.id.widget_tt_schedule_empty, "setBackgroundResource", palette.cardBgRes)
                views.setInt(R.id.widget_tt_tasks_empty, "setBackgroundResource", palette.cardBgRes)
                views.setTextColor(R.id.widget_tt_title, palette.accentColor)
                views.setTextColor(R.id.widget_tt_due, palette.secondaryTextColor)
                views.setTextColor(R.id.widget_tt_schedule_label, palette.sectionLabelColor)
                views.setTextColor(R.id.widget_tt_tasks_label, palette.sectionLabelColor)
                views.setTextColor(R.id.widget_tt_schedule_empty, palette.secondaryTextColor)
                views.setTextColor(R.id.widget_tt_tasks_empty, palette.accentColor)
                for (i in 0..2) {
                    views.setInt(slotRowIds[i], "setBackgroundResource", palette.cardBgRes)
                    views.setTextColor(slotTimeIds[i], palette.accentColor)
                    views.setInt(taskRowIds[i], "setBackgroundResource", palette.cardBgRes)
                    views.setTextColor(taskMetaIds[i], palette.secondaryTextColor)
                    views.setTextColor(taskDoneIds[i], palette.buttonTextColor)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        views.setColorStateList(taskDoneIds[i], "setBackgroundTintList", ColorStateList.valueOf(palette.buttonBgColor))
                    }
                }
                views.setTextViewText(R.id.widget_tt_title, "$dayShort · Timetable")
                views.setTextViewText(R.id.widget_tt_streak, "🔥 ${maxOf(streak.readingStreak, streak.revisionStreak)}d")
                views.setTextViewText(R.id.widget_tt_due, "${dueChapters.size} due")

                val openPi = PendingIntent.getActivity(
                    context,
                    20,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_tt_root, openPi)
                views.setOnClickPendingIntent(R.id.widget_tt_header, openPi)
                views.setOnClickPendingIntent(R.id.widget_tt_schedule_empty, openPi)
                views.setOnClickPendingIntent(R.id.widget_tt_tasks_empty, openPi)

                if (slots.isEmpty()) {
                    views.setViewVisibility(R.id.widget_tt_schedule_empty, View.VISIBLE)
                    for (i in 0..2) {
                        views.setViewVisibility(slotRowIds[i], View.GONE)
                    }
                } else {
                    views.setViewVisibility(R.id.widget_tt_schedule_empty, View.GONE)
                    for (i in 0..2) {
                        val slot = slots.getOrNull(i)
                        if (slot != null) {
                            views.setViewVisibility(slotRowIds[i], View.VISIBLE)
                            views.setTextViewText(slotTimeIds[i], slot.timeLabel)
                            views.setTextViewText(slotSubjectIds[i], slot.subjectLabel)
                            views.setOnClickPendingIntent(slotRowIds[i], openPi)
                        } else {
                            views.setViewVisibility(slotRowIds[i], View.GONE)
                        }
                    }
                }

                if (todayTasks.isEmpty()) {
                    views.setViewVisibility(R.id.widget_tt_tasks_empty, View.VISIBLE)
                    for (i in 0..2) {
                        views.setViewVisibility(taskRowIds[i], View.GONE)
                    }
                } else {
                    views.setViewVisibility(R.id.widget_tt_tasks_empty, View.GONE)
                    for (i in 0..2) {
                        val task = todayTasks.getOrNull(i)
                        if (task != null) {
                            views.setViewVisibility(taskRowIds[i], View.VISIBLE)
                            views.setTextViewText(taskTitleIds[i], task.title)
                            views.setTextViewText(taskMetaIds[i], StudyNotificationHelper.taskMetaLabel(task, today))
                            views.setOnClickPendingIntent(taskRowIds[i], openPi)
                            val donePi = PendingIntent.getBroadcast(
                                context,
                                21 + i,
                                Intent(context, TimetableWidgetProvider::class.java).apply {
                                    action = ACTION_TIMETABLE_MARK_DONE
                                    putExtra(StudyNotificationHelper.EXTRA_CHAPTER_ID, task.id)
                                },
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(taskDoneIds[i], donePi)
                        } else {
                            views.setViewVisibility(taskRowIds[i], View.GONE)
                        }
                    }
                }

                manager.updateAppWidget(id, views)
            }
        }
    }
}

class FocusQuickTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = "com.example.ACTION_START_FOCUS"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(this, 99, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
