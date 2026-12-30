package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MediaStoreRepository
import com.example.upscaler.EightKUpscaler
import com.example.upscaler.UpscaleOptions
import com.example.upscaler.UpscaleResult
import com.example.upscaler.UpscaleTarget
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpscalerUiState(
    val sourceUri: Uri? = null,
    val sourcePreview: Bitmap? = null,
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0,
    val afterPreview: Bitmap? = null,
    val resultBitmap: Bitmap? = null,
    val resultMeta: UpscaleResult? = null,
    val options: UpscaleOptions = UpscaleOptions(),
    val isProcessing: Boolean = false,
    val progress: Float = 0f,
    val stageLabel: String = "",
    val isSaving: Boolean = false,
    val savedUri: Uri? = null,
    val compareSplit: Float = 0.5f,
    val statusMessage: String? = null,
)

class UpscalerViewModel(application: Application) : AndroidViewModel(application) {
    private val mediaRepo = MediaStoreRepository(application)

    private val _uiState = MutableStateFlow(UpscalerUiState())
    val uiState: StateFlow<UpscalerUiState> = _uiState.asStateFlow()

    private var upscaleJob: Job? = null

    fun loadSource(uri: Uri) {
        if (_uiState.value.sourceUri == uri && _uiState.value.sourcePreview != null) return
        cancelUpscale()
        viewModelScope.launch {
            val dims = mediaRepo.queryImageDimensions(uri)
            val preview = mediaRepo.decodeBitmapOriented(uri, maxSide = 1280)
            if (preview == null) {
                _uiState.update { it.copy(statusMessage = "Unable to load selected photo") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    sourceUri = uri,
                    sourcePreview = preview,
                    sourceWidth = dims?.first ?: preview.width,
                    sourceHeight = dims?.second ?: preview.height,
                    afterPreview = null,
                    resultBitmap = null,
                    resultMeta = null,
                    savedUri = null,
                    progress = 0f,
                    stageLabel = "",
                )
            }
        }
    }

    fun setTarget(target: UpscaleTarget) {
        _uiState.update { it.copy(options = it.options.copy(target = target)) }
    }

    fun setDenoise(value: Float) {
        _uiState.update { it.copy(options = it.options.copy(denoiseStrength = value.coerceIn(0f, 1f))) }
    }

    fun setSharpen(value: Float) {
        _uiState.update { it.copy(options = it.options.copy(sharpenStrength = value.coerceIn(0f, 1f))) }
    }

    fun setPreserveFaces(enabled: Boolean) {
        _uiState.update { it.copy(options = it.options.copy(preserveFaceDetails = enabled)) }
    }

    fun setCompareSplit(split: Float) {
        _uiState.update { it.copy(compareSplit = split.coerceIn(0.05f, 0.95f)) }
    }

    fun startUpscale() {
        val uri = _uiState.value.sourceUri ?: return
        val opts = _uiState.value.options
        if (_uiState.value.isProcessing) return

        upscaleJob?.cancel()
        upscaleJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    progress = 0.02f,
                    stageLabel = "Decoding high-resolution source…",
                    savedUri = null,
                )
            }

            try {
                // Keep source decode safe so we preserve heap for the 8K output target
                val src = mediaRepo.decodeBitmapOriented(uri, maxSide = 2048)
                if (src == null) {
                    _uiState.update { it.copy(isProcessing = false, statusMessage = "Failed to decode photo") }
                    return@launch
                }
                val result = EightKUpscaler.upscale(src, opts) { p, label ->
                    _uiState.update { it.copy(progress = p, stageLabel = label) }
                }
                src.recycle()

                // Create lightweight comparison preview scaled to match source preview ratio
                val maxSide = 1440
                val ratio = minOf(1f, maxSide.toFloat() / maxOf(result.outputWidth, result.outputHeight))
                val cmpW = (result.outputWidth * ratio).toInt().coerceAtLeast(1)
                val cmpH = (result.outputHeight * ratio).toInt().coerceAtLeast(1)
                val afterPrev = Bitmap.createScaledBitmap(result.bitmap, cmpW, cmpH, true)

                val fallbackMsg = if (result.didFallbackForMemory) {
                    "Device memory limited: safely scaled to ${result.outputWidth}×${result.outputHeight}"
                } else null

                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        progress = 1f,
                        stageLabel = "Done in ${result.elapsedMs / 1000f}s",
                        resultBitmap = result.bitmap,
                        afterPreview = afterPrev,
                        resultMeta = result,
                        statusMessage = fallbackMsg,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                _uiState.update { it.copy(isProcessing = false, progress = 0f, stageLabel = "Cancelled") }
            } catch (e: OutOfMemoryError) {
                _uiState.update {
                    it.copy(isProcessing = false, statusMessage = "Insufficient RAM. Try 4K UHD mode.")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isProcessing = false, statusMessage = e.message ?: "Upscaling failed")
                }
            }
        }
    }

    fun cancelUpscale() {
        upscaleJob?.cancel()
        _uiState.update { it.copy(isProcessing = false, progress = 0f, stageLabel = "") }
    }

    fun saveEnhanced() {
        val bmp = _uiState.value.resultBitmap ?: return
        val prefix = _uiState.value.options.target.filePrefix
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val uri = mediaRepo.saveBitmap(bmp, prefix = prefix, jpegQuality = 95)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    savedUri = uri,
                    statusMessage = if (uri != null) "Enhanced photo saved separately" else "Failed to save enhanced photo",
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
