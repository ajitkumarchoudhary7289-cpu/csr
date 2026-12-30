package com.example.viewmodel

import android.app.Application
import android.media.AudioManager
import android.media.MediaActionSound
import android.net.Uri
import android.util.Size
import androidx.camera.core.Preview
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.camera.CameraEngine
import com.example.camera.FaceTracker
import com.example.data.AppSettings
import com.example.data.CameraCapabilities
import com.example.data.CaptureAspect
import com.example.data.FaceLandmarkState
import com.example.data.FlashPreference
import com.example.data.GridMode
import com.example.data.MediaStoreRepository
import com.example.data.SettingsRepository
import com.example.data.TimerMode
import com.example.data.WhiteBalanceMode
import com.example.filters.BitmapFilterEngine
import com.example.filters.FilterCatalog
import com.example.filters.FilterCategory
import com.example.filters.SnapFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraUiState(
    val isFrontCamera: Boolean = true,
    val flashMode: FlashPreference = FlashPreference.AUTO,
    val timerMode: TimerMode = TimerMode.OFF,
    val countdownSeconds: Int = 0,
    val nightBoostEnabled: Boolean = false,
    val captureAspect: CaptureAspect = CaptureAspect.FULL,
    val multiSnapMode: Boolean = false,
    val multiSnapUris: List<Uri> = emptyList(),
    val showRingLightFlash: Boolean = false,
    val zoomRatio: Float = 1f,
    val exposureIndex: Int = 0,
    val whiteBalanceMode: WhiteBalanceMode = WhiteBalanceMode.AUTO,
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val selectedCategory: FilterCategory = FilterCategory.ALL,
    val selectedFilter: SnapFilter = FilterCatalog.original,
    val filterIntensity: Float = 1f,
    val trackedFaces: List<FaceLandmarkState> = emptyList(),
    val isCapturing: Boolean = false,
    val showShutterFlash: Boolean = false,
    val lastCapturedUri: Uri? = null,
    val showPostCaptureBanner: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val settings: AppSettings = AppSettings(),
    val showFiltersPanel: Boolean = true,
    val showProControls: Boolean = false,
    val showMoreToolsRail: Boolean = false,
    val focusIndicatorNorm: Pair<Float, Float>? = null,
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val mediaRepo = MediaStoreRepository(application)
    private val cameraEngine = CameraEngine(application)
    private val audioManager = application.getSystemService(AudioManager::class.java)
    private val shutterSound = runCatching { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }.getOrNull()

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val faceTracker = FaceTracker(
        isFrontCamera = { _uiState.value.isFrontCamera },
        isMirrorFront = { _uiState.value.settings.mirrorFrontCamera },
        onFacesDetected = { faces, _ ->
            _uiState.update { it.copy(trackedFaces = faces) }
        },
    )

    private var currentLifecycleOwner: LifecycleOwner? = null
    private var lastLoadedIntensity = false
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { newSettings ->
                val prev = _uiState.value.settings
                _uiState.update { st ->
                    st.copy(
                        settings = newSettings,
                        flashMode = if (!lastLoadedIntensity) newSettings.flashPreference else st.flashMode,
                        filterIntensity = if (!lastLoadedIntensity) newSettings.defaultFilterIntensity else st.filterIntensity,
                    )
                }
                val wasInitialized = lastLoadedIntensity
                lastLoadedIntensity = true

                val resChanged = prev.selectedResolutionWidth != newSettings.selectedResolutionWidth ||
                    prev.selectedResolutionHeight != newSettings.selectedResolutionHeight ||
                    prev.photoQuality != newSettings.photoQuality
                if (wasInitialized && resChanged && currentLifecycleOwner != null) {
                    bindCamera(currentLifecycleOwner!!)
                }
            }
        }
        refreshLastThumbnail()
    }

    fun setSurfaceProvider(provider: Preview.SurfaceProvider?) {
        cameraEngine.setSurfaceProvider(provider)
    }

    fun unbindCamera() {
        cameraEngine.unbind()
    }

    fun bindCamera(lifecycleOwner: LifecycleOwner) {
        currentLifecycleOwner = lifecycleOwner
        val st = _uiState.value
        val prefRes = if (st.settings.selectedResolutionWidth > 0 && st.settings.selectedResolutionHeight > 0) {
            Size(st.settings.selectedResolutionWidth, st.settings.selectedResolutionHeight)
        } else null

        cameraEngine.bindCamera(
            lifecycleOwner = lifecycleOwner,
            useFrontCamera = st.isFrontCamera,
            flashPreference = st.flashMode,
            preferredResolution = prefRes,
            jpegQuality = st.settings.photoQuality.jpegQuality,
            analyzer = faceTracker,
            onCapabilitiesReady = { caps ->
                _uiState.update {
                    it.copy(
                        capabilities = caps,
                        zoomRatio = 1f.coerceIn(caps.minZoom, caps.maxZoom),
                        exposureIndex = if (it.nightBoostEnabled) (caps.maxExposureIndex / 2).coerceAtLeast(0) else 0,
                        errorMessage = null,
                    )
                }
                cameraEngine.setZoomRatio(1f)
                if (_uiState.value.nightBoostEnabled && caps.maxExposureIndex > 0) {
                    cameraEngine.setExposureIndex(caps.maxExposureIndex / 2)
                }
            },
            onError = { err ->
                _uiState.update { it.copy(errorMessage = err) }
            },
        )
    }

    fun switchCamera() {
        val caps = _uiState.value.capabilities
        if (!caps.hasFrontCamera && !caps.hasBackCamera) return
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera, trackedFaces = emptyList()) }
        currentLifecycleOwner?.let { bindCamera(it) }
    }

    fun cycleFlash() {
        val next = when (_uiState.value.flashMode) {
            FlashPreference.AUTO -> FlashPreference.ON
            FlashPreference.ON -> FlashPreference.OFF
            FlashPreference.OFF -> FlashPreference.AUTO
        }
        _uiState.update { it.copy(flashMode = next) }
        cameraEngine.setFlashMode(next)
    }

    fun cycleTimerMode() {
        val next = when (_uiState.value.timerMode) {
            TimerMode.OFF -> TimerMode.SEC_3
            TimerMode.SEC_3 -> TimerMode.SEC_10
            TimerMode.SEC_10 -> TimerMode.OFF
        }
        _uiState.update { it.copy(timerMode = next, statusMessage = "Timer: ${next.label}") }
    }

    fun cycleCaptureAspect() {
        val entries = CaptureAspect.entries
        val next = entries[(entries.indexOf(_uiState.value.captureAspect) + 1) % entries.size]
        _uiState.update { it.copy(captureAspect = next, statusMessage = "Aspect: ${next.label}") }
    }

    fun cycleGridMode() {
        val entries = GridMode.entries
        val next = entries[(entries.indexOf(_uiState.value.settings.gridMode) + 1) % entries.size]
        viewModelScope.launch { settingsRepo.setGridMode(next) }
        _uiState.update { it.copy(statusMessage = "Grid: ${next.label}") }
    }

    fun toggleNightBoost() {
        val next = !_uiState.value.nightBoostEnabled
        val caps = _uiState.value.capabilities
        val targetEv = if (next) (caps.maxExposureIndex / 2).coerceAtLeast(1) else 0
        _uiState.update {
            it.copy(
                nightBoostEnabled = next,
                exposureIndex = targetEv.coerceIn(caps.minExposureIndex, caps.maxExposureIndex),
                statusMessage = if (next) "Night Boost ON" else "Night Boost OFF",
            )
        }
        cameraEngine.setExposureIndex(targetEv)
    }

    fun toggleMultiSnapMode() {
        val next = !_uiState.value.multiSnapMode
        _uiState.update {
            it.copy(
                multiSnapMode = next,
                multiSnapUris = if (next) it.multiSnapUris else emptyList(),
                statusMessage = if (next) "Multi-Snap ON (up to 4)" else "Single Snap Mode",
            )
        }
    }

    fun clearMultiSnap() {
        _uiState.update { it.copy(multiSnapUris = emptyList()) }
    }

    fun toggleMoreToolsRail() {
        _uiState.update { it.copy(showMoreToolsRail = !it.showMoreToolsRail) }
    }

    fun setZoom(ratio: Float) {
        val caps = _uiState.value.capabilities
        val clamped = ratio.coerceIn(caps.minZoom, caps.maxZoom)
        _uiState.update { it.copy(zoomRatio = clamped) }
        cameraEngine.setZoomRatio(clamped)
    }

    fun setExposure(index: Int) {
        val caps = _uiState.value.capabilities
        val clamped = index.coerceIn(caps.minExposureIndex, caps.maxExposureIndex)
        _uiState.update { it.copy(exposureIndex = clamped) }
        cameraEngine.setExposureIndex(clamped)
    }

    fun setWhiteBalance(mode: WhiteBalanceMode) {
        _uiState.update { it.copy(whiteBalanceMode = mode) }
        cameraEngine.setWhiteBalance(mode)
    }

    fun triggerFocus(normX: Float, normY: Float) {
        cameraEngine.triggerFocus(normX, normY)
        _uiState.update { it.copy(focusIndicatorNorm = normX to normY) }
    }

    fun clearFocusIndicator() {
        _uiState.update { it.copy(focusIndicatorNorm = null) }
    }

    fun selectCategory(category: FilterCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectFilter(filter: SnapFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun applyFilterFromHome(filterId: String?, category: FilterCategory?) {
        _uiState.update { st ->
            st.copy(
                selectedCategory = category ?: st.selectedCategory,
                selectedFilter = if (filterId != null) FilterCatalog.findById(filterId) else st.selectedFilter,
                showFiltersPanel = true,
            )
        }
    }

    fun setFilterIntensity(intensity: Float) {
        _uiState.update { it.copy(filterIntensity = intensity.coerceIn(0f, 1f)) }
    }

    fun toggleFiltersPanel() {
        _uiState.update { it.copy(showFiltersPanel = !it.showFiltersPanel) }
    }

    fun toggleProControls() {
        _uiState.update { it.copy(showProControls = !it.showProControls) }
    }

    fun dismissPostCaptureBanner() {
        _uiState.update { it.copy(showPostCaptureBanner = false) }
    }

    fun captureWithTimerOrImmediate() {
        val st = _uiState.value
        if (st.isCapturing || st.countdownSeconds > 0) {
            timerJob?.cancel()
            _uiState.update { it.copy(countdownSeconds = 0) }
            return
        }
        if (st.timerMode == TimerMode.OFF) {
            executeCapture()
        } else {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                for (sec in st.timerMode.seconds downTo 1) {
                    _uiState.update { it.copy(countdownSeconds = sec) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownSeconds = 0) }
                executeCapture()
            }
        }
    }

    private fun executeCapture() {
        val st = _uiState.value
        if (st.isCapturing) return

        val useRingFlash = st.isFrontCamera && st.flashMode == FlashPreference.ON
        if (st.settings.shutterSoundEnabled && audioManager?.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            runCatching { shutterSound?.play(MediaActionSound.SHUTTER_CLICK) }
        }

        _uiState.update {
            it.copy(
                isCapturing = true,
                showRingLightFlash = useRingFlash,
                showShutterFlash = !useRingFlash,
            )
        }

        viewModelScope.launch(Dispatchers.Default) {
            try {
                if (useRingFlash) delay(280L) // Give front screen ring flash time to illuminate face

                val mirror = st.isFrontCamera && st.settings.mirrorFrontCamera
                val frame = cameraEngine.capturePhoto(mirrorHorizontal = mirror)
                if (frame == null) {
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            showShutterFlash = false,
                            showRingLightFlash = false,
                            statusMessage = "Could not capture photo",
                        )
                    }
                    return@launch
                }

                // Crop bitmap to chosen Snapchat aspect ratio if not FULL
                val aspectCropped = cropToAspect(frame.bitmap, st.captureAspect)
                if (aspectCropped !== frame.bitmap) frame.bitmap.recycle()

                // Optionally save clean original copy
                if (st.settings.saveOriginalPhoto && st.selectedFilter.id != FilterCatalog.original.id) {
                    mediaRepo.saveBitmap(
                        bitmap = aspectCropped,
                        prefix = "SNAPFX_ORIG",
                        jpegQuality = st.settings.photoQuality.jpegQuality,
                    )
                }

                val extraNightBright = if (st.nightBoostEnabled) 0.14f else 0f
                val finalUri = if (st.selectedFilter.id == FilterCatalog.original.id && !st.nightBoostEnabled) {
                    mediaRepo.saveBitmap(
                        bitmap = aspectCropped,
                        prefix = "SNAPFX",
                        jpegQuality = st.settings.photoQuality.jpegQuality,
                    )
                } else {
                    val detectedFaces = FaceTracker.detectInBitmap(aspectCropped, accurate = true)
                    val filtered = BitmapFilterEngine.applyFilterAndOverlays(
                        source = aspectCropped,
                        filter = st.selectedFilter,
                        intensity = if (st.selectedFilter.id == FilterCatalog.original.id) 0f else st.filterIntensity,
                        faces = detectedFaces,
                        extraBrightness = extraNightBright,
                    )
                    val saved = mediaRepo.saveBitmap(
                        bitmap = filtered,
                        prefix = "SNAPFX",
                        jpegQuality = st.settings.photoQuality.jpegQuality,
                    )
                    filtered.recycle()
                    saved
                }
                aspectCropped.recycle()

                val msg = when {
                    finalUri == null -> "Failed to save photo"
                    st.multiSnapMode -> "Snap added (${(st.multiSnapUris.size + 1).coerceAtMost(4)}/4)"
                    st.settings.saveOriginalPhoto && st.selectedFilter.id != FilterCatalog.original.id ->
                        "Saved filtered + original"
                    else -> "Saved to gallery"
                }

                _uiState.update { cur ->
                    val nextMulti = if (cur.multiSnapMode && finalUri != null) {
                        (cur.multiSnapUris + finalUri).takeLast(4)
                    } else cur.multiSnapUris
                    cur.copy(
                        isCapturing = false,
                        showShutterFlash = false,
                        showRingLightFlash = false,
                        lastCapturedUri = finalUri ?: cur.lastCapturedUri,
                        multiSnapUris = nextMulti,
                        showPostCaptureBanner = finalUri != null && !cur.multiSnapMode,
                        statusMessage = msg,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        showShutterFlash = false,
                        showRingLightFlash = false,
                        statusMessage = e.message ?: "Capture error",
                    )
                }
            }
        }
    }

    private fun cropToAspect(src: android.graphics.Bitmap, aspect: CaptureAspect): android.graphics.Bitmap {
        val target = aspect.ratio ?: return src
        val w = src.width
        val h = src.height
        val curr = w.toFloat() / h.toFloat()
        return if (curr > target) {
            val newW = (h * target).toInt().coerceIn(1, w)
            android.graphics.Bitmap.createBitmap(src, (w - newW) / 2, 0, newW, h)
        } else {
            val newH = (w / target).toInt().coerceIn(1, h)
            android.graphics.Bitmap.createBitmap(src, 0, (h - newH) / 2, w, newH)
        }
    }

    fun clearShutterFlash() {
        _uiState.update { it.copy(showShutterFlash = false) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun refreshLastThumbnail() {
        viewModelScope.launch {
            val latest = mediaRepo.queryAppPhotos().firstOrNull()
            _uiState.update { it.copy(lastCapturedUri = latest?.uri) }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        faceTracker.close()
        cameraEngine.release()
        runCatching { shutterSound?.release() }
        super.onCleared()
    }
}
