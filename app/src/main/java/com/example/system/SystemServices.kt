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
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudyDatabase
import com.example.data.model.AppSettings
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.repository.StudyRepository
import com.example.domain.SpacedRepetitionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object StudyNotificationHelper {
    const val CHANNEL_DAILY = "daily_revisions"
    const val CHANNEL_OVERDUE = "overdue_alerts"
    const val CHANNEL_ALARM = "revision_alarms"
    const val ACTION_SNOOZE_ALARM = "com.example.ACTION_SNOOZE_ALARM"
    const val ACTION_FIRE_ALARM = "com.example.ACTION_FIRE_ALARM"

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
                    description = "Dedicated scheduled study alarm window"
                    enableVibration(true)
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

                if (intent.action == StudyNotificationHelper.ACTION_BLOCK_ALARM) {
                    val label = intent.getStringExtra(StudyNotificationHelper.EXTRA_BLOCK_LABEL) ?: "Study Session"
                    val type = intent.getStringExtra(StudyNotificationHelper.EXTRA_BLOCK_TYPE) ?: "Timetable"
                    val hr = intent.getIntExtra(StudyNotificationHelper.EXTRA_BLOCK_HOUR, settings.alarmHour)
                    val mn = intent.getIntExtra(StudyNotificationHelper.EXTRA_BLOCK_MINUTE, settings.alarmMinute)
                    val id = intent.getStringExtra(StudyNotificationHelper.EXTRA_BLOCK_ID) ?: "blk"
                    val openIntent = PendingIntent.getActivity(
                        context, 3,
                        Intent(context, MainActivity::class.java).apply { action = "com.example.ACTION_OPEN_DUE" },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val notif = NotificationCompat.Builder(context, StudyNotificationHelper.CHANNEL_ALARM)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setContentTitle("$label · %02d:%02d".format(hr, mn))
                        .setContentText("Scheduled $type block — tap to start studying.")
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                        .setAutoCancel(true)
                        .setContentIntent(openIntent)
                        .build()
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(2000 + (id.hashCode() and 0x0FFF), notif)
                    // Reschedule for tomorrow
                    val block = StudyDatabase.getInstance(context).studyDao().getAllStudyBlocksOnce().firstOrNull { it.id == id }
                    if (block != null && block.isEnabled) {
                        StudyNotificationHelper.scheduleStudyBlockAlarm(context, block)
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
                    val db = StudyDatabase.getInstance(context)
                    val settingsStore = SettingsDataStore(context)
                    val repo = StudyRepository(context, db.studyDao(), settingsStore)
                    val today = SpacedRepetitionEngine.todayEpochDay()
                    val nextDue = db.studyDao().getAllChaptersOnce()
                        .firstOrNull { !it.isDeleted && it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay <= today }
                    if (nextDue != null) {
                        repo.logRevision(nextDue, ConfidenceLevel.STRONG, score1To10 = 8)
                    } else {
                        val nextUnread = db.studyDao().getAllChaptersOnce()
                            .firstOrNull { !it.isDeleted && (it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING) }
                        if (nextUnread != null) {
                            repo.markChapterRead(nextUnread)
                        }
                    }
                    refreshAllWidgets(context)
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
        }

        private suspend fun updateWidgetsNow(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val db = StudyDatabase.getInstance(context)
            val settings = SettingsDataStore(context).getSettingsOnce()
            val dao = db.studyDao()
            val today = SpacedRepetitionEngine.todayEpochDay()
            val chapters = dao.getAllChaptersOnce().filter { !it.isDeleted }
            val dueChapters = chapters.filter {
                it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay <= today
            }
            val unreadChapters = chapters.filter { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
            val streak = SpacedRepetitionEngine.computeStreaks(dao.getAllActivityDaysOnce(), settings, today)
            val topItem = dueChapters.firstOrNull() ?: unreadChapters.firstOrNull()

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_revise147)
                views.setTextViewText(R.id.widget_streak, "🔥 ${maxOf(streak.readingStreak, streak.revisionStreak)}d")
                views.setTextViewText(
                    R.id.widget_summary,
                    "${dueChapters.size} revisions due · ${unreadChapters.size} chapters left"
                )
                views.setTextViewText(
                    R.id.widget_next_chapter,
                    topItem?.title ?: "All caught up for today!"
                )
                views.setTextViewText(
                    R.id.widget_next_meta,
                    when {
                        dueChapters.isNotEmpty() -> "${dueChapters.first().status.defaultLabel} · 1-tap Strong"
                        unreadChapters.isNotEmpty() -> "p.${unreadChapters.first().startPage}-${unreadChapters.first().endPage} · Mark Read"
                        else -> "Great consistency"
                    }
                )

                val openPi = PendingIntent.getActivity(
                    context, 10,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_item_row, openPi)

                val tickPi = PendingIntent.getBroadcast(
                    context, 11,
                    Intent(context, StudyWidgetProvider::class.java).apply { action = ACTION_WIDGET_TICK_NEXT },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_tick_btn, tickPi)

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
