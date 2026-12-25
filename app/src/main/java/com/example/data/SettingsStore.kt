package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "yousef_settings")

enum class ThemeMode(val label: String) {
    LIGHT("روشن"),
    DARK("تاریک"),
    SYSTEM("خودکار"),
}

data class AppSettings(
    val fontScale: Float = 1.15f,
    val alarmRingtoneUri: String? = null,
    val alarmRingtoneName: String = "زنگ پیش‌فرض دستگاه",
    val vibrateEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val RINGTONE_URI = stringPreferencesKey("ringtone_uri")
        val RINGTONE_NAME = stringPreferencesKey("ringtone_name")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT)
        AppSettings(
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.15f).coerceIn(0.85f, 1.55f),
            alarmRingtoneUri = prefs[Keys.RINGTONE_URI]?.takeIf { it.isNotBlank() },
            alarmRingtoneName = prefs[Keys.RINGTONE_NAME] ?: "زنگ پیش‌فرض دستگاه",
            vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
            themeMode = theme,
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setFontScale(scale: Float) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.55f)
        }
    }

    suspend fun setRingtone(uri: String?, displayName: String) {
        context.settingsDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.RINGTONE_URI)
            } else {
                prefs[Keys.RINGTONE_URI] = uri
            }
            prefs[Keys.RINGTONE_NAME] = displayName
        }
    }

    suspend fun setVibrateEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.VIBRATE_ENABLED] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }
}
