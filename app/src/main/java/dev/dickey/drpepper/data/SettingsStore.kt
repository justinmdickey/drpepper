package dev.dickey.drpepper.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accent: String = "Gold"
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val SEEDED = booleanPreferencesKey("seeded")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
            accent = prefs[Keys.ACCENT] ?: "Gold"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setAccent(name: String) = context.dataStore.edit { it[Keys.ACCENT] = name }
    suspend fun setSeeded(v: Boolean) = context.dataStore.edit { it[Keys.SEEDED] = v }
    suspend fun seeded(): Boolean = context.dataStore.data.map { it[Keys.SEEDED] ?: false }.first()
}