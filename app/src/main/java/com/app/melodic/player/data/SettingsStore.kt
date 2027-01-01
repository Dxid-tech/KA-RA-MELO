package com.app.melodic.player.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.app.melodic.player.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.melodicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "melodic_settings"
)

class SettingsStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val settingsFlow: Flow<AppSettings> = context.melodicDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw ex
        }
        .map { prefs ->
            val raw = prefs[KEY_SETTINGS_JSON]
            if (raw.isNullOrBlank()) {
                AppSettings()
            } else {
                runCatching { json.decodeFromString<AppSettings>(raw) }
                    .getOrDefault(AppSettings())
            }
        }

    val lastTrackIdFlow: Flow<String?> = context.melodicDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw ex
        }
        .map { it[KEY_LAST_TRACK_ID] }

    suspend fun saveSettings(settings: AppSettings) {
        context.melodicDataStore.edit { prefs ->
            prefs[KEY_SETTINGS_JSON] = json.encodeToString(settings)
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.melodicDataStore.edit { prefs ->
            val current = prefs[KEY_SETTINGS_JSON]
                ?.let { runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull() }
                ?: AppSettings()
            prefs[KEY_SETTINGS_JSON] = json.encodeToString(transform(current))
        }
    }

    suspend fun saveLastTrackId(trackId: String?) {
        context.melodicDataStore.edit { prefs ->
            if (trackId == null) prefs.remove(KEY_LAST_TRACK_ID)
            else prefs[KEY_LAST_TRACK_ID] = trackId
        }
    }

    suspend fun clearAll() {
        context.melodicDataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_SETTINGS_JSON = stringPreferencesKey("settings_json")
        private val KEY_LAST_TRACK_ID = stringPreferencesKey("last_track_id")
    }
}
