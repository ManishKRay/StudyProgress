package com.example

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudyDatabase
import com.example.data.repository.StudyRepository
import com.example.sync.DriveBackupWorker
import com.example.sync.PriceTrackWorker
import com.example.system.StudyNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReviseApp : Application(), Configuration.Provider {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { StudyDatabase.getInstance(this) }
    val settingsStore by lazy { SettingsDataStore(this) }
    val repository by lazy { StudyRepository(this, database.studyDao(), settingsStore) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        runCatching { StudyNotificationHelper.createChannels(this) }
        appScope.launch {
            runCatching {
                repository.ensureDefaultsInitialized()
                repository.applyAutoFreezeIfNeeded()
                val settings = settingsStore.getSettingsOnce()
                StudyNotificationHelper.scheduleDailyAlarmWindow(this@ReviseApp, settings)
                DriveBackupWorker.schedulePeriodicBackup(this@ReviseApp, settings)
                PriceTrackWorker.schedulePeriodicCheck(this@ReviseApp, settings)
            }.onFailure { err ->
                Log.w("ReviseApp", "Background startup initialization skipped: ${err.message}")
            }
        }
    }
}
