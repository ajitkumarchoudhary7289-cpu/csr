package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.FlashPreference
import com.example.data.GridMode
import com.example.data.PhotoQuality
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SettingsRepository(application)

    val settings: StateFlow<AppSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    fun setPhotoQuality(q: PhotoQuality) = viewModelScope.launch { repo.setPhotoQuality(q) }
    fun setResolution(w: Int, h: Int) = viewModelScope.launch { repo.setResolution(w, h) }
    fun setFlashPreference(f: FlashPreference) = viewModelScope.launch { repo.setFlashPreference(f) }
    fun setGridMode(g: GridMode) = viewModelScope.launch { repo.setGridMode(g) }
    fun setMirrorFrontCamera(v: Boolean) = viewModelScope.launch { repo.setMirrorFrontCamera(v) }
    fun setShutterSoundEnabled(v: Boolean) = viewModelScope.launch { repo.setShutterSoundEnabled(v) }
    fun setSaveOriginalPhoto(v: Boolean) = viewModelScope.launch { repo.setSaveOriginalPhoto(v) }
    fun setDefaultFilterIntensity(v: Float) = viewModelScope.launch { repo.setDefaultFilterIntensity(v) }
    fun setDarkMode(v: Boolean) = viewModelScope.launch { repo.setDarkMode(v) }
    fun toggleFavoriteFilter(filterId: String) = viewModelScope.launch { repo.toggleFavoriteFilter(filterId) }
}
