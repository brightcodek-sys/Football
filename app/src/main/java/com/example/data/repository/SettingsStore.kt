package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CameraAngle
import com.example.data.model.Difficulty
import com.example.data.model.GameSettings
import com.example.data.model.WeatherCondition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val CAMERA = stringPreferencesKey("default_camera")
        val DIFFICULTY = stringPreferencesKey("default_difficulty")
        val WEATHER = stringPreferencesKey("default_weather")
        val DURATION = intPreferencesKey("default_duration")
        val COMMENTARY = booleanPreferencesKey("commentary_enabled")
        val SFX = booleanPreferencesKey("sfx_enabled")
        val RADAR = booleanPreferencesKey("show_radar")
        val DYNAMIC_JOYSTICK = booleanPreferencesKey("dynamic_joystick")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_career")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            defaultCamera = prefs[Keys.CAMERA]?.let { runCatching { CameraAngle.valueOf(it) }.getOrNull() } ?: CameraAngle.TV,
            defaultDifficulty = prefs[Keys.DIFFICULTY]?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() } ?: Difficulty.PROFESSIONAL,
            defaultWeather = prefs[Keys.WEATHER]?.let { runCatching { WeatherCondition.valueOf(it) }.getOrNull() } ?: WeatherCondition.NIGHT,
            defaultDurationMinutes = prefs[Keys.DURATION] ?: 3,
            commentaryEnabled = prefs[Keys.COMMENTARY] ?: true,
            sfxEnabled = prefs[Keys.SFX] ?: true,
            showRadar = prefs[Keys.RADAR] ?: true,
            dynamicJoystick = prefs[Keys.DYNAMIC_JOYSTICK] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC] ?: true,
            autoSaveCareer = prefs[Keys.AUTO_SAVE] ?: true,
        )
    }

    suspend fun update(transform: (GameSettings) -> GameSettings, current: GameSettings) {
        val next = transform(current)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CAMERA] = next.defaultCamera.name
            prefs[Keys.DIFFICULTY] = next.defaultDifficulty.name
            prefs[Keys.WEATHER] = next.defaultWeather.name
            prefs[Keys.DURATION] = next.defaultDurationMinutes
            prefs[Keys.COMMENTARY] = next.commentaryEnabled
            prefs[Keys.SFX] = next.sfxEnabled
            prefs[Keys.RADAR] = next.showRadar
            prefs[Keys.DYNAMIC_JOYSTICK] = next.dynamicJoystick
            prefs[Keys.HAPTIC] = next.hapticFeedback
            prefs[Keys.AUTO_SAVE] = next.autoSaveCareer
        }
    }
}

object AssetImportManager {
    /**
     * Copies a PNG/JPEG picked via Android zero-permission Photo Picker (PickVisualMedia)
     * into app-private storage for persistent custom crests & kits without broad storage permissions.
     */
    fun copyUriToInternalAsset(context: Context, uri: Uri, prefix: String): String? {
        return runCatching {
            val dir = context.filesDir.resolve("custom_assets").apply { mkdirs() }
            val dest = dir.resolve("${prefix}_${System.currentTimeMillis()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
    }
}
