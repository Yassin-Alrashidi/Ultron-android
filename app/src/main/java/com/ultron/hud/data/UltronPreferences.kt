package com.ultron.hud.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ultronDataStore: DataStore<Preferences> by preferencesDataStore(name = "ultron_hud_prefs")

class UltronPreferences(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val API_KEY = stringPreferencesKey("api_key")
        val CITY = stringPreferencesKey("city")
        val MODE = stringPreferencesKey("mode")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val POWER_SAVE = booleanPreferencesKey("power_save")
    }

    val settingsFlow: Flow<UltronSettings> = context.ultronDataStore.data.map { prefs ->
        UltronSettings(
            baseUrl = prefs[Keys.BASE_URL]?.takeIf { it.isNotBlank() } ?: UltronSettings.DEFAULT_BASE_URL,
            apiKey = prefs[Keys.API_KEY] ?: "",
            city = prefs[Keys.CITY]?.takeIf { it.isNotBlank() } ?: "Suez",
            mode = UltronMode.fromId(prefs[Keys.MODE]),
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            powerSaveMode = prefs[Keys.POWER_SAVE] ?: false
        )
    }

    suspend fun saveSettings(settings: UltronSettings) {
        context.ultronDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = settings.baseUrl.trim().trimEnd('/')
            prefs[Keys.API_KEY] = settings.apiKey.trim()
            prefs[Keys.CITY] = settings.city.trim().ifBlank { "Suez" }
            prefs[Keys.MODE] = settings.mode.id
            prefs[Keys.TTS_ENABLED] = settings.ttsEnabled
            prefs[Keys.VOICE_SPEED] = settings.voiceSpeed.coerceIn(0.6f, 1.6f)
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.POWER_SAVE] = settings.powerSaveMode
        }
    }

    suspend fun updateMode(mode: UltronMode) {
        context.ultronDataStore.edit { it[Keys.MODE] = mode.id }
    }

    suspend fun updateCity(city: String) {
        context.ultronDataStore.edit { it[Keys.CITY] = city.trim() }
    }
}
