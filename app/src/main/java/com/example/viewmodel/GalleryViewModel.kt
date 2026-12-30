package com.example.viewmodel

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeletePhotoResult
import com.example.data.GalleryPhoto
import com.example.data.MediaStoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GalleryUiState(
    val photos: List<GalleryPhoto> = emptyList(),
    val isLoading: Boolean = true,
    val selectedPhoto: GalleryPhoto? = null,
    val pendingDeleteSender: IntentSender? = null,
    val statusMessage: String? = null,
)

class GalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val mediaRepo = MediaStoreRepository(application)

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    init {
        loadPhotos()
    }

    fun loadPhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val list = mediaRepo.queryAppPhotos()
            _uiState.update { st ->
                val updatedSelected = st.selectedPhoto?.let { sel -> list.find { it.id == sel.id } }
                st.copy(photos = list, isLoading = false, selectedPhoto = updatedSelected)
            }
        }
    }

    fun selectPhoto(photo: GalleryPhoto?) {
        _uiState.update { it.copy(selectedPhoto = photo) }
    }

    fun deletePhoto(uri: Uri) {
        viewModelScope.launch {
            when (val res = mediaRepo.deletePhoto(uri)) {
                DeletePhotoResult.Deleted -> {
                    _uiState.update { it.copy(selectedPhoto = null, statusMessage = "Photo deleted") }
                    loadPhotos()
                }
                is DeletePhotoResult.RequiresConfirmation -> {
                    _uiState.update { it.copy(pendingDeleteSender = res.intentSender) }
                }
                is DeletePhotoResult.Failed -> {
                    _uiState.update { it.copy(statusMessage = res.message) }
                }
            }
        }
    }

    fun onDeleteRequestCompleted(success: Boolean) {
        _uiState.update {
            it.copy(
                pendingDeleteSender = null,
                selectedPhoto = if (success) null else it.selectedPhoto,
                statusMessage = if (success) "Photo deleted" else "Delete cancelled",
            )
        }
        if (success) loadPhotos()
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
