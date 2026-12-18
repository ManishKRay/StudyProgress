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
import com.example.data.local.StudyDatabase
import com.example.data.model.AppSettings
import com.example.data.repository.StudyRepository
import java.util.concurrent.TimeUnit

class DriveBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = StudyDatabase.getInstance(applicationContext)
        val settingsStore = SettingsDataStore(applicationContext)
        val repo = StudyRepository(applicationContext, db.studyDao(), settingsStore)

        // Always perform silent rolling local auto-save snapshot
        repo.saveRollingAutoBackup()

        val settings = settingsStore.getSettingsOnce()
        if (!settings.driveAutoBackupEnabled) return Result.success()

        val syncManager = GoogleDriveSyncManager(applicationContext, repo)
        val token = syncManager.getCachedToken() ?: return Result.success()
        val syncRes = syncManager.syncWithDrive(token)
        return if (syncRes.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "revise147_auto_backup_work"

        fun schedulePeriodicBackup(context: Context, settings: AppSettings) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (settings.driveWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresCharging(settings.driveChargingOnly)
                .build()

            val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(12, TimeUnit.HOURS)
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
