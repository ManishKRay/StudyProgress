package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "revise147_settings")

class SettingsDataStore(private val context: Context) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(AppSettings::class.java)
    private val SETTINGS_JSON = stringPreferencesKey("app_settings_json")

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[SETTINGS_JSON]
        if (raw.isNullOrBlank()) {
            AppSettings()
        } else {
            runCatching { adapter.fromJson(raw) }.getOrNull() ?: AppSettings()
        }
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = prefs[SETTINGS_JSON]?.let {
                runCatching { adapter.fromJson(it) }.getOrNull()
            } ?: AppSettings()
            val updated = transform(current)
            prefs[SETTINGS_JSON] = adapter.toJson(updated)
        }
    }

    suspend fun overwriteSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[SETTINGS_JSON] = adapter.toJson(settings)
        }
    }
}
