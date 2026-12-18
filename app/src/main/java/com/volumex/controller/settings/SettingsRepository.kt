package com.volumex.controller.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.volumeXDataStore: DataStore<Preferences> by preferencesDataStore(name = "volumex_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
        val FLOATING_SIZE = floatPreferencesKey("floating_size_dp")
        val FLOATING_OPACITY = floatPreferencesKey("floating_opacity")
        val FLOATING_POS_X = intPreferencesKey("floating_pos_x")
        val FLOATING_POS_Y = intPreferencesKey("floating_pos_y")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val PERSISTENT_NOTIFICATION = booleanPreferencesKey("persistent_notification_enabled")
        val NOTIFICATION_CONTROLS = booleanPreferencesKey("notification_controls_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.applicationContext.volumeXDataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            floatingEnabled = prefs[Keys.FLOATING_ENABLED] ?: false,
            floatingButtonSizeDp = (prefs[Keys.FLOATING_SIZE] ?: 56f).coerceIn(48f, 72f),
            floatingButtonOpacity = (prefs[Keys.FLOATING_OPACITY] ?: 0.92f).coerceIn(0.35f, 1.0f),
            floatingPosX = prefs[Keys.FLOATING_POS_X] ?: 24,
            floatingPosY = prefs[Keys.FLOATING_POS_Y] ?: 360,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            persistentNotificationEnabled = prefs[Keys.PERSISTENT_NOTIFICATION] ?: false,
            notificationControlsEnabled = prefs[Keys.NOTIFICATION_CONTROLS] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setFloatingEnabled(enabled: Boolean) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.FLOATING_ENABLED] = enabled }
    }

    suspend fun setFloatingSizeDp(sizeDp: Float) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.FLOATING_SIZE] = sizeDp.coerceIn(48f, 72f) }
    }

    suspend fun setFloatingOpacity(opacity: Float) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.FLOATING_OPACITY] = opacity.coerceIn(0.35f, 1.0f) }
    }

    suspend fun saveFloatingPosition(x: Int, y: Int) {
        context.applicationContext.volumeXDataStore.edit {
            it[Keys.FLOATING_POS_X] = x
            it[Keys.FLOATING_POS_Y] = y
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setPersistentNotificationEnabled(enabled: Boolean) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.PERSISTENT_NOTIFICATION] = enabled }
    }

    suspend fun setNotificationControlsEnabled(enabled: Boolean) {
        context.applicationContext.volumeXDataStore.edit { it[Keys.NOTIFICATION_CONTROLS] = enabled }
    }

    suspend fun resetSettings() {
        context.applicationContext.volumeXDataStore.edit { prefs ->
            prefs.remove(Keys.THEME_MODE)
            prefs.remove(Keys.FLOATING_ENABLED)
            prefs.remove(Keys.FLOATING_SIZE)
            prefs.remove(Keys.FLOATING_OPACITY)
            prefs.remove(Keys.FLOATING_POS_X)
            prefs.remove(Keys.FLOATING_POS_Y)
            prefs.remove(Keys.VIBRATION_ENABLED)
            prefs.remove(Keys.PERSISTENT_NOTIFICATION)
            prefs.remove(Keys.NOTIFICATION_CONTROLS)
        }
    }
}
