package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.empirePrefsDataStore by preferencesDataStore(name = "global_empire_prefs")

class ThemePreferences(private val context: Context) {
    private val darkThemeKey = booleanPreferencesKey("dark_theme_enabled")
    private val persianLangKey = booleanPreferencesKey("persian_language_enabled")
    private val offlineModeKey = booleanPreferencesKey("offline_mode_enabled")

    val isDarkTheme: Flow<Boolean> = context.empirePrefsDataStore.data.map { prefs ->
        prefs[darkThemeKey] ?: true
    }

    val isPersian: Flow<Boolean> = context.empirePrefsDataStore.data.map { prefs ->
        prefs[persianLangKey] ?: true
    }

    val isOfflineMode: Flow<Boolean> = context.empirePrefsDataStore.data.map { prefs ->
        prefs[offlineModeKey] ?: false
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.empirePrefsDataStore.edit { prefs ->
            prefs[darkThemeKey] = enabled
        }
    }

    suspend fun setPersian(enabled: Boolean) {
        context.empirePrefsDataStore.edit { prefs ->
            prefs[persianLangKey] = enabled
        }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.empirePrefsDataStore.edit { prefs ->
            prefs[offlineModeKey] = enabled
        }
    }
}
