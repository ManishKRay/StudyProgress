package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.TaskRecurrence
import com.example.data.model.TodoTaskItem
import com.example.domain.SpacedRepetitionEngine
import com.example.system.StudyAlarmReceiver
import com.example.system.StudyNotificationHelper
import com.example.ui.components.TodoTaskHelper
import com.example.ui.components.UpcomingBucket
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaskSchedulingAndLocationTest {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val settingsAdapter = moshi.adapter(AppSettings::class.java)

    @Test
    fun recurrenceRules_computeAccurateNextOccurrences() {
        // Friday Dec 18, 2026
        val friday = TodoTaskHelper.localDateToEpochDay(2026, 11, 18)
        assertEquals(Calendar.FRIDAY, TodoTaskHelper.dayOfWeekOfEpochDay(friday))

        // Daily
        assertEquals(friday + 1, TodoTaskHelper.nextOccurrenceEpochDay(friday, TaskRecurrence.DAILY))

        // Weekdays skips Sat/Sun -> Monday Dec 21
        val monday = TodoTaskHelper.localDateToEpochDay(2026, 11, 21)
        assertEquals(monday, TodoTaskHelper.nextOccurrenceEpochDay(friday, TaskRecurrence.WEEKDAYS))

        // Weekly default (+7)
        assertEquals(friday + 7, TodoTaskHelper.nextOccurrenceEpochDay(friday, TaskRecurrence.WEEKLY))

        // Weekly specific days (Mon, Wed, Fri) -> from Friday should advance to Monday
        val nextCustomDay = TodoTaskHelper.nextOccurrenceEpochDay(
            friday,
            TaskRecurrence.WEEKLY,
            daysOfWeek = listOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY)
        )
        assertEquals(monday, nextCustomDay)
        assertEquals(
            "Mon, Wed, Fri",
            TodoTaskHelper.recurrenceLabel(
                TaskRecurrence.WEEKLY,
                daysOfWeek = listOf(Calendar.FRIDAY, Calendar.MONDAY, Calendar.WEDNESDAY)
            )
        )

        // Monthly clamps Jan 31 -> Feb 28 (2026 is non-leap year)
        val jan31 = TodoTaskHelper.localDateToEpochDay(2026, 0, 31)
        val feb28 = TodoTaskHelper.localDateToEpochDay(2026, 1, 28)
        assertEquals(feb28, TodoTaskHelper.nextOccurrenceEpochDay(jan31, TaskRecurrence.MONTHLY))

        // Custom interval
        assertEquals(friday + 4, TodoTaskHelper.nextOccurrenceEpochDay(friday, TaskRecurrence.CUSTOM, intervalDays = 4))
        assertEquals("Every 4d", TodoTaskHelper.recurrenceLabel(TaskRecurrence.CUSTOM, intervalDays = 4))

        // None
        assertNull(TodoTaskHelper.nextOccurrenceEpochDay(friday, TaskRecurrence.NONE))
    }

    @Test
    fun upcomingGroups_datePickerRoundTrip_andMoshiCompatibility() {
        val today = TodoTaskHelper.localDateToEpochDay(2026, 11, 18)
        val utcMillis = TodoTaskHelper.epochDayToUtcMidnightMillis(today + 12)
        assertEquals(today + 12, TodoTaskHelper.utcMidnightMillisToEpochDay(utcMillis))

        assertEquals("6:30 PM", TodoTaskHelper.formatTime(18, 30, use24Hour = false))
        assertEquals("18:30", TodoTaskHelper.formatTime(18, 30, use24Hour = true))
        assertEquals("12:05 AM", TodoTaskHelper.formatTime(0, 5, use24Hour = false))

        val tomorrowTask = TodoTaskItem(id = "t1", title = "Dentist", dueEpochDay = today + 1)
        val weekTask = TodoTaskItem(id = "t2", title = "Submit Lab", dueEpochDay = today + 4)
        val laterTask = TodoTaskItem(id = "t3", title = "Renew Pass", dueEpochDay = today + 15)
        val todayTask = TodoTaskItem(id = "t0", title = "Today item", dueEpochDay = today)

        val groups = TodoTaskHelper.groupUpcomingTasks(listOf(laterTask, todayTask, weekTask, tomorrowTask), today)
        assertEquals(
            listOf(UpcomingBucket.TOMORROW, UpcomingBucket.THIS_WEEK, UpcomingBucket.LATER),
            groups.map { it.first }
        )
        assertEquals(listOf("t1"), groups[0].second.map { it.id })
        assertEquals(listOf("t2"), groups[1].second.map { it.id })
        assertEquals(listOf("t3"), groups[2].second.map { it.id })

        // Legacy JSON missing recurrence fields defaults safely
        val legacy = """{"todoTasks":[{"id":"old","title":"Buy milk"}]}"""
        val decodedLegacy = settingsAdapter.fromJson(legacy)
        assertNotNull(decodedLegacy)
        assertEquals(TaskRecurrence.NONE, decodedLegacy!!.todoTasks.first().recurrence)
        assertEquals(1, decodedLegacy.todoTasks.first().recurrenceIntervalDays)
        assertTrue(decodedLegacy.todoTasks.first().recurrenceDaysOfWeek.isEmpty())

        // Round-trip recurring task
        val withRecurrence = AppSettings(
            todoTasks = listOf(
                TodoTaskItem(
                    id = "rec1",
                    title = "Evening Run",
                    dueEpochDay = today,
                    reminderEnabled = true,
                    reminderHour = 18,
                    reminderMinute = 30,
                    recurrence = TaskRecurrence.WEEKLY,
                    recurrenceDaysOfWeek = listOf(Calendar.MONDAY, Calendar.WEDNESDAY)
                )
            )
        )
        val roundTripped = settingsAdapter.fromJson(settingsAdapter.toJson(withRecurrence))!!.todoTasks.first()
        assertEquals(TaskRecurrence.WEEKLY, roundTripped.recurrence)
        assertEquals(listOf(Calendar.MONDAY, Calendar.WEDNESDAY), roundTripped.recurrenceDaysOfWeek)
    }

    @Test
    fun locationDistance_accuratelyEvaluatesEditableRadius() {
        val marketLat = 28.6139
        val marketLng = 77.2090
        val task = TodoTaskItem(
            id = "loc_dist",
            title = "Buy vegetables",
            locationName = "Central Market",
            latitude = marketLat,
            longitude = marketLng,
            radiusMeters = 250,
            locationAlertEnabled = true
        )

        // ~111m north (0.001 deg lat) -> inside 250m radius
        assertTrue(TodoTaskHelper.isWithinLocationRadius(marketLat + 0.001, marketLng, task))
        // ~556m north (0.005 deg lat) -> outside 250m radius
        assertFalse(TodoTaskHelper.isWithinLocationRadius(marketLat + 0.005, marketLng, task))
        // Expanding radius to 600m includes ~556m point
        assertTrue(TodoTaskHelper.isWithinLocationRadius(marketLat + 0.005, marketLng, task.copy(radiusMeters = 600)))
    }

    @Test
    fun locationReminder_registrationPermissionAndReceiverNotification() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = shadowOf(context)
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val shadowLm = shadowOf(lm)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)

        val today = SpacedRepetitionEngine.todayEpochDay()
        val task = TodoTaskItem(
            id = "loc_task_test",
            title = "Buy groceries",
            notes = "Milk and bread",
            dueEpochDay = today,
            locationName = "City Market",
            latitude = 28.6139,
            longitude = 77.2090,
            radiusMeters = 300,
            locationAlertEnabled = true
        )

        // Denied permission -> registration returns false cleanly
        shadowApp.denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        assertFalse(StudyNotificationHelper.registerTodoLocationAlert(context, task))

        // Granted permission -> registers proximity alert in LocationManager
        shadowApp.grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        assertTrue(StudyNotificationHelper.registerTodoLocationAlert(context, task))

        // Save task in DataStore so BroadcastReceiver finds it
        val store = SettingsDataStore(context)
        store.updateSettings { it.copy(todoTasks = listOf(task)) }

        val receiver = StudyAlarmReceiver()
        // Exit event (entering = false) must NOT fire a notification
        nm.cancelAll()
        receiver.onReceive(
            context,
            Intent(context, StudyAlarmReceiver::class.java).apply {
                action = StudyNotificationHelper.ACTION_TODO_LOCATION_ALERT
                putExtra(StudyNotificationHelper.EXTRA_TODO_ID, task.id)
                putExtra(LocationManager.KEY_PROXIMITY_ENTERING, false)
            }
        )
        delay(200)
        assertTrue("Exit event should not post a notification", shadowNm.allNotifications.isEmpty())

        // Enter event (entering = true) MUST fire notification with title, place, radius, and Done action
        receiver.onReceive(
            context,
            Intent(context, StudyAlarmReceiver::class.java).apply {
                action = StudyNotificationHelper.ACTION_TODO_LOCATION_ALERT
                putExtra(StudyNotificationHelper.EXTRA_TODO_ID, task.id)
                putExtra(LocationManager.KEY_PROXIMITY_ENTERING, true)
            }
        )
        var posted: Notification? = null
        repeat(20) {
            if (posted == null) {
                posted = shadowNm.allNotifications.firstOrNull()
                if (posted == null) delay(100)
            }
        }
        assertNotNull("Entering geofence must post a location reminder notification", posted)
        val title = posted!!.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = posted!!.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        assertEquals("Buy groceries", title)
        assertTrue("Expected place name in alert text: $text", text.contains("City Market"))
        assertTrue("Expected radius in alert text: $text", text.contains("300m"))
        assertTrue("Expected Done action button", posted!!.actions?.any { it.title == "Done" } == true)

        // Removing proximity alert succeeds without throwing
        StudyNotificationHelper.removeTodoLocationAlert(context, task.id)
        assertNotNull(shadowLm)
    }

    @Test
    fun recurringTaskCompletion_advancesDateInsteadOfFinishing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val today = SpacedRepetitionEngine.todayEpochDay()
        val recurring = TodoTaskItem(
            id = "rec_done_test",
            title = "Water plants",
            dueEpochDay = today,
            recurrence = TaskRecurrence.DAILY,
            reminderEnabled = true,
            reminderHour = 8,
            reminderMinute = 0
        )
        val store = SettingsDataStore(context)
        store.updateSettings { it.copy(todoTasks = listOf(recurring)) }

        StudyNotificationHelper.completeTodoTask(context, recurring.id)
        val updated = store.getSettingsOnce().todoTasks.first { it.id == recurring.id }
        assertFalse("Recurring task should stay active after completion", updated.isDone)
        assertEquals(today + 1, updated.dueEpochDay)
    }
}
