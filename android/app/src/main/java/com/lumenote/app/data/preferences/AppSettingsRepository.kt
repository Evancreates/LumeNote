package com.lumenote.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.lumeNoteDataStore by preferencesDataStore(name = "lumenote_settings")

interface AppSettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setSound(sound: ReminderSound)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setSnoozeMinutes(minutes: Int)
    suspend fun setNormalNagRule(count: Int, intervalMinutes: Int)
    suspend fun setImportantNagRule(count: Int, intervalMinutes: Int)
    suspend fun reset()
}

class DataStoreAppSettingsRepository(
    context: Context,
) : AppSettingsRepository {
    private val dataStore = context.applicationContext.lumeNoteDataStore

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map(::settingsFrom)

    override suspend fun setNotificationsEnabled(enabled: Boolean) =
        update(Keys.notificationsEnabled, enabled)

    override suspend fun setThemeMode(mode: ThemeMode) =
        update(Keys.themeMode, mode.wireValue)

    override suspend fun setLanguage(language: AppLanguage) =
        update(Keys.language, language.languageTag ?: "system")

    override suspend fun setSound(sound: ReminderSound) =
        update(Keys.sound, sound.wireValue)

    override suspend fun setVibrationEnabled(enabled: Boolean) =
        update(Keys.vibrationEnabled, enabled)

    override suspend fun setSnoozeMinutes(minutes: Int) =
        update(Keys.snoozeMinutes, minutes.coerceIn(1, 60))

    override suspend fun setNormalNagRule(count: Int, intervalMinutes: Int) {
        dataStore.edit { values ->
            values[Keys.normalNagCount] = count.coerceIn(1, 5)
            values[Keys.normalNagInterval] = intervalMinutes.coerceIn(1, 60)
        }
    }

    override suspend fun setImportantNagRule(count: Int, intervalMinutes: Int) {
        dataStore.edit { values ->
            values[Keys.importantNagCount] = count.coerceIn(1, 5)
            values[Keys.importantNagInterval] = intervalMinutes.coerceIn(1, 60)
        }
    }

    override suspend fun reset() {
        dataStore.edit { it.clear() }
    }

    private suspend fun <T> update(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    private fun settingsFrom(values: Preferences): AppSettings = AppSettings(
        notificationsEnabled = values[Keys.notificationsEnabled] ?: true,
        themeMode = ThemeMode.fromWireValue(values[Keys.themeMode]),
        language = AppLanguage.fromLanguageTag(values[Keys.language]),
        sound = ReminderSound.fromWireValue(values[Keys.sound]),
        vibrationEnabled = values[Keys.vibrationEnabled] ?: true,
        snoozeMinutes = values[Keys.snoozeMinutes] ?: 10,
        normalNagCount = values[Keys.normalNagCount] ?: 1,
        normalNagIntervalMinutes = values[Keys.normalNagInterval] ?: 5,
        importantNagCount = values[Keys.importantNagCount] ?: 5,
        importantNagIntervalMinutes = values[Keys.importantNagInterval] ?: 5,
    ).normalized()

    private object Keys {
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val themeMode = stringPreferencesKey("theme_mode")
        val language = stringPreferencesKey("language")
        val sound = stringPreferencesKey("sound")
        val vibrationEnabled = booleanPreferencesKey("vibration_enabled")
        val snoozeMinutes = intPreferencesKey("snooze_minutes")
        val normalNagCount = intPreferencesKey("normal_nag_count")
        val normalNagInterval = intPreferencesKey("normal_nag_interval_minutes")
        val importantNagCount = intPreferencesKey("important_nag_count")
        val importantNagInterval = intPreferencesKey("important_nag_interval_minutes")
    }
}
