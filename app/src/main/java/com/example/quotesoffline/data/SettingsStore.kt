package com.example.quotesoffline.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class Interval(val label: String, val short: String, val minutes: Long) {
    M15("15 minutes", "15m", 15),
    M30("30 minutes", "30m", 30),
    H1("60 minutes", "1h", 60),
    H6("6 hours", "6h", 360),
    H24("24 hours", "24h", 1440),
}

data class ReminderSettings(
    val enabled: Boolean = false,
    val interval: Interval = Interval.H1,
)

class SettingsStore(private val context: Context) {
    private val enabledKey = booleanPreferencesKey("enabled")
    private val intervalKey = stringPreferencesKey("interval")

    val settings: Flow<ReminderSettings> = context.settingsDataStore.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[enabledKey] ?: false,
            interval = prefs[intervalKey]
                ?.let { runCatching { Interval.valueOf(it) }.getOrNull() }
                ?: Interval.H1,
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[enabledKey] = enabled }
    }

    suspend fun setInterval(interval: Interval) {
        context.settingsDataStore.edit { it[intervalKey] = interval.name }
    }
}
