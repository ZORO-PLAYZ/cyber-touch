package com.cybertouch.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.cyberDataStore: DataStore<Preferences> by preferencesDataStore(name = "cyber_touch_settings")

/**
 * Single source of truth for every user preference. The whole [AppSettings] document is
 * persisted as JSON so adding new config fields never breaks existing installs.
 */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }
    private val settingsKey = stringPreferencesKey("settings_json")

    private fun decode(raw: String?): AppSettings {
        if (raw.isNullOrBlank()) return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }
            .getOrElse { AppSettings() }
            .let { sanitize(it) }
    }

    private fun sanitize(s: AppSettings): AppSettings {
        val avatar = s.avatar.copy(
            sizeDp = s.avatar.sizeDp.coerceIn(40, 120),
            opacity = s.avatar.opacity.coerceIn(0.2f, 1f),
            borderWidth = s.avatar.borderWidth.coerceIn(0, 6),
            cornerRadius = s.avatar.cornerRadius.coerceIn(4, 40),
            floatSpeed = s.avatar.floatSpeed.coerceIn(0.2f, 2.5f),
            xRatio = s.avatar.xRatio.coerceIn(0f, 1f),
            yRatio = s.avatar.yRatio.coerceIn(0f, 1f)
        )
        val theme = s.theme.copy(
            glassAlpha = s.theme.glassAlpha.coerceIn(0.25f, 0.95f),
            cornerRadius = s.theme.cornerRadius.coerceIn(8, 40),
            menuColumns = s.theme.menuColumns.coerceIn(3, 5),
            glowIntensity = s.theme.glowIntensity.coerceIn(0f, 2f)
        )
        return s.copy(avatar = avatar, theme = theme)
    }

    val settings: Flow<AppSettings> = appContext.cyberDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> decode(prefs[settingsKey]) }
        .distinctUntilChanged()

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        appContext.cyberDataStore.edit { prefs ->
            val current = decode(prefs[settingsKey])
            val next = sanitize(transform(current))
            prefs[settingsKey] = json.encodeToString(next)
        }
    }
}
