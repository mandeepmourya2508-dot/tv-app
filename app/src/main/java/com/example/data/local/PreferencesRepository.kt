package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.IrBrandProfile
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.remoteDataStore: DataStore<Preferences> by preferencesDataStore(name = "tv_remote_prefs")

data class RemotePreferences(
    val activeDeviceId: Long = -1L,
    val hapticsEnabled: Boolean = true,
    val hardwareVolumeKeysEnabled: Boolean = true,
    val touchpadSensitivity: Float = 1.0f,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val irBrandProfile: IrBrandProfile = IrBrandProfile.SAMSUNG
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_DEVICE_ID = longPreferencesKey("active_device_id")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HARDWARE_VOLUME_KEYS = booleanPreferencesKey("hardware_volume_keys")
        val TOUCHPAD_SENSITIVITY = floatPreferencesKey("touchpad_sensitivity")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val IR_BRAND_PROFILE = stringPreferencesKey("ir_brand_profile")
    }

    val preferences: Flow<RemotePreferences> = context.remoteDataStore.data.map { prefs ->
        RemotePreferences(
            activeDeviceId = prefs[Keys.ACTIVE_DEVICE_ID] ?: -1L,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hardwareVolumeKeysEnabled = prefs[Keys.HARDWARE_VOLUME_KEYS] ?: true,
            touchpadSensitivity = prefs[Keys.TOUCHPAD_SENSITIVITY] ?: 1.0f,
            themePreference = prefs[Keys.THEME_PREFERENCE]?.let {
                runCatching { ThemePreference.valueOf(it) }.getOrNull()
            } ?: ThemePreference.DARK,
            irBrandProfile = prefs[Keys.IR_BRAND_PROFILE]?.let {
                runCatching { IrBrandProfile.valueOf(it) }.getOrNull()
            } ?: IrBrandProfile.SAMSUNG
        )
    }

    suspend fun setActiveDeviceId(id: Long) {
        context.remoteDataStore.edit { it[Keys.ACTIVE_DEVICE_ID] = id }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.remoteDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHardwareVolumeKeysEnabled(enabled: Boolean) {
        context.remoteDataStore.edit { it[Keys.HARDWARE_VOLUME_KEYS] = enabled }
    }

    suspend fun setTouchpadSensitivity(value: Float) {
        context.remoteDataStore.edit { it[Keys.TOUCHPAD_SENSITIVITY] = value.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.remoteDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setIrBrandProfile(profile: IrBrandProfile) {
        context.remoteDataStore.edit { it[Keys.IR_BRAND_PROFILE] = profile.name }
    }
}
