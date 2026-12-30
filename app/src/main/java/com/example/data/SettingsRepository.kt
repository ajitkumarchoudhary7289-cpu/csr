package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.snapSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "snap_fx_pro_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PHOTO_QUALITY = stringPreferencesKey("photo_quality")
        val RES_WIDTH = intPreferencesKey("res_width")
        val RES_HEIGHT = intPreferencesKey("res_height")
        val FLASH_PREF = stringPreferencesKey("flash_pref")
        val GRID_MODE = stringPreferencesKey("grid_mode")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val SAVE_ORIGINAL = booleanPreferencesKey("save_original")
        val FILTER_INTENSITY = floatPreferencesKey("filter_intensity")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val FAVORITE_FILTERS = stringSetPreferencesKey("favorite_filters")
    }

    val settingsFlow: Flow<AppSettings> = context.snapSettingsDataStore.data.map { prefs ->
        AppSettings(
            photoQuality = runCatching {
                PhotoQuality.valueOf(prefs[Keys.PHOTO_QUALITY] ?: PhotoQuality.MAXIMUM.name)
            }.getOrDefault(PhotoQuality.MAXIMUM),
            selectedResolutionWidth = prefs[Keys.RES_WIDTH] ?: 0,
            selectedResolutionHeight = prefs[Keys.RES_HEIGHT] ?: 0,
            flashPreference = runCatching {
                FlashPreference.valueOf(prefs[Keys.FLASH_PREF] ?: FlashPreference.AUTO.name)
            }.getOrDefault(FlashPreference.AUTO),
            gridMode = runCatching {
                GridMode.valueOf(prefs[Keys.GRID_MODE] ?: GridMode.OFF.name)
            }.getOrDefault(GridMode.OFF),
            mirrorFrontCamera = prefs[Keys.MIRROR_FRONT] ?: true,
            shutterSoundEnabled = prefs[Keys.SHUTTER_SOUND] ?: true,
            saveOriginalPhoto = prefs[Keys.SAVE_ORIGINAL] ?: false,
            defaultFilterIntensity = (prefs[Keys.FILTER_INTENSITY] ?: 1.0f).coerceIn(0f, 1f),
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            favoriteFilterIds = prefs[Keys.FAVORITE_FILTERS]
                ?: setOf("vivid", "cinematic", "neon_face", "golden_hour"),
        )
    }

    suspend fun setPhotoQuality(quality: PhotoQuality) {
        context.snapSettingsDataStore.edit { it[Keys.PHOTO_QUALITY] = quality.name }
    }

    suspend fun setResolution(width: Int, height: Int) {
        context.snapSettingsDataStore.edit {
            it[Keys.RES_WIDTH] = width
            it[Keys.RES_HEIGHT] = height
        }
    }

    suspend fun setFlashPreference(flash: FlashPreference) {
        context.snapSettingsDataStore.edit { it[Keys.FLASH_PREF] = flash.name }
    }

    suspend fun setGridMode(grid: GridMode) {
        context.snapSettingsDataStore.edit { it[Keys.GRID_MODE] = grid.name }
    }

    suspend fun setMirrorFrontCamera(mirror: Boolean) {
        context.snapSettingsDataStore.edit { it[Keys.MIRROR_FRONT] = mirror }
    }

    suspend fun setShutterSoundEnabled(enabled: Boolean) {
        context.snapSettingsDataStore.edit { it[Keys.SHUTTER_SOUND] = enabled }
    }

    suspend fun setSaveOriginalPhoto(save: Boolean) {
        context.snapSettingsDataStore.edit { it[Keys.SAVE_ORIGINAL] = save }
    }

    suspend fun setDefaultFilterIntensity(intensity: Float) {
        context.snapSettingsDataStore.edit {
            it[Keys.FILTER_INTENSITY] = intensity.coerceIn(0f, 1f)
        }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.snapSettingsDataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun toggleFavoriteFilter(filterId: String) {
        context.snapSettingsDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_FILTERS]
                ?: setOf("vivid", "cinematic", "neon_face", "golden_hour")
            prefs[Keys.FAVORITE_FILTERS] = if (current.contains(filterId)) {
                current - filterId
            } else {
                current + filterId
            }
        }
    }
}
