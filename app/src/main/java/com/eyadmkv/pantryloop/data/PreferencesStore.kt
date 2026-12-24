package com.eyadmkv.pantryloop.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage { SYSTEM, ENGLISH, ARABIC }

enum class AppTheme { SYSTEM, LIGHT, DARK }

data class UserPrefs(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val theme: AppTheme = AppTheme.SYSTEM,
    val windowDays: Int = 3,
    val remindersEnabled: Boolean = false,
    /**
     * Off means the app makes no version request at all: the check is skipped
     * before it starts, so neither the gate nor the notice can appear.
     */
    val checkForUpdates: Boolean = true,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pantry_loop_prefs")

class PreferencesStore(private val context: Context) {

    val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            language = p[KEY_LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.SYSTEM,
            theme = p[KEY_THEME]?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() } ?: AppTheme.SYSTEM,
            windowDays = p[KEY_WINDOW] ?: 3,
            remindersEnabled = p[KEY_REMINDERS] ?: false,
            checkForUpdates = p[KEY_UPDATES] ?: true,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { it[KEY_THEME] = theme.name }
    }

    suspend fun setWindowDays(days: Int) {
        context.dataStore.edit { it[KEY_WINDOW] = days }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMINDERS] = enabled }
    }

    suspend fun setCheckForUpdates(enabled: Boolean) {
        context.dataStore.edit { it[KEY_UPDATES] = enabled }
    }

    private companion object {
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_WINDOW = intPreferencesKey("expiry_window_days")
        val KEY_REMINDERS = booleanPreferencesKey("expiry_reminders")
        val KEY_UPDATES = booleanPreferencesKey("check_for_updates")
    }
}
