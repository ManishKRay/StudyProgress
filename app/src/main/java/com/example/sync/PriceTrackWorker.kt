package com.example.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.PriceEntry
import com.example.data.model.TrackedPriceItem
import com.example.system.StudyNotificationHelper
import com.example.ui.components.PriceDropAlert
import com.example.ui.components.PriceTrackerHelper
import com.example.ui.components.WebsitePriceTracker
import java.util.concurrent.TimeUnit

class PriceTrackWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsStore = SettingsDataStore(applicationContext)
        val settings = settingsStore.getSettingsOnce()
        if (!settings.autoPriceCheckEnabled) return Result.success()

        val activeItems = settings.trackedPriceItems.filter { it.autoCheckEnabled }
        if (activeItems.isEmpty()) return Result.success()

        val updatedMap = mutableMapOf<String, TrackedPriceItem>()
        val discoveredEntries = mutableListOf<PriceEntry>()
        val alerts = mutableListOf<PriceDropAlert>()
        val now = System.currentTimeMillis()

        for (item in activeItems) {
            val result = WebsitePriceTracker.checkTrackedItemAcrossAllWebsites(
                item = item,
                existingEntries = settings.priceEntries + discoveredEntries,
                nowMillis = now
            )
            updatedMap[item.id] = result.updatedItem
            discoveredEntries.addAll(result.newPriceEntries)
            alerts.addAll(result.alerts)
        }

        settingsStore.updateSettings { current ->
            current.copy(
                trackedPriceItems = current.trackedPriceItems.map { updatedMap[it.id] ?: it },
                priceEntries = if (discoveredEntries.isNotEmpty()) {
                    (discoveredEntries + current.priceEntries).take(5000)
                } else {
                    current.priceEntries
                }
            )
        }

        if (alerts.isNotEmpty()) {
            val first = alerts.first()
            val title = if (alerts.size == 1) {
                if (first.hitTarget) "Target hit: ${first.itemName}" else "Price drop: ${first.itemName}"
            } else {
                "${alerts.size} price drops found"
            }
            val body = alerts.take(4).joinToString(" · ") { a ->
                val targetMark = if (a.hitTarget) " (≤ target)" else ""
                "${a.itemName}: ${PriceTrackerHelper.formatRupee(a.newPrice)} @ ${a.siteName}$targetMark"
            }
            StudyNotificationHelper.firePriceDropNotification(
                context = applicationContext,
                title = title,
                body = body,
                notificationId = 8400
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "studyprogress_price_auto_track_work"

        fun schedulePeriodicCheck(context: Context, settings: AppSettings) {
            val hasActive = settings.autoPriceCheckEnabled && settings.trackedPriceItems.any { it.autoCheckEnabled }
            if (!hasActive) {
                runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
                return
            }
            val hours = settings.autoPriceCheckIntervalHours.coerceIn(6, 24).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<PriceTrackWorker>(hours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            }
        }
    }
}
