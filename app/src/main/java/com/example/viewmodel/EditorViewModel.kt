package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MediaStoreRepository
import com.example.filters.BitmapFilterEngine
import com.example.filters.FilterCatalog
import com.example.filters.SnapFilter
import com.example.ui.components.StickerCatalog
import com.example.ui.components.drawStickerOnAndroidCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    STANDARD_4_3("4:3", 4f / 3f),
    WIDE_16_9("16:9", 16f / 9f),
    STORY_9_16("9:16", 9f / 16f),
}

data class DrawStroke(
    val colorArgb: Int,
    val widthRatio: Float, // relative to image min dimension
    val points: List<Pair<Float, Float>>, // normalized [0..1]
)

data class PlacedSticker(
    val instanceId: String = UUID.randomUUID().toString(),
    val presetId: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.45f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
)

data class EditParams(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val sharpness: Float = 0f,
    val filterId: String = FilterCatalog.original.id,
    val filterIntensity: Float = 1f,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: CropAspect = CropAspect.FREE,
    val captionText: String = "",
    val captionYNorm: Float = 0.52f,
    val strokes: List<DrawStroke> = emptyList(),
    val stickers: List<PlacedSticker> = emptyList(),
)

data class EditorUiState(
    val sourceUri: Uri? = null,
    val originalBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val params: EditParams = EditParams(),
    val selectedStickerId: String? = null,
    val undoStack: List<EditParams> = emptyList(),
    val redoStack: List<EditParams> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val savedUri: Uri? = null,
    val statusMessage: String? = null,
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val activeFilter: SnapFilter get() = FilterCatalog.findById(params.filterId)
    val hasModifiedSliders: Boolean
        get() = params.brightness != 0f ||
            params.contrast != 1f ||
            params.saturation != 1f ||
            params.sharpness != 0f
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val mediaRepo = MediaStoreRepository(application)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null

    fun loadPhoto(uri: Uri) {
        if (_uiState.value.sourceUri == uri && _uiState.value.originalBitmap != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, sourceUri = uri, savedUri = null) }
            val bmp = mediaRepo.decodeBitmapOriented(uri, maxSide = 1440)
            if (bmp == null) {
                _uiState.update { it.copy(isLoading = false, statusMessage = "Failed to load image") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    originalBitmap = bmp,
                    previewBitmap = bmp,
                    params = EditParams(),
                    selectedStickerId = null,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                )
            }
        }
    }

    private fun pushHistory(previous: EditParams, next: EditParams) {
        if (previous == next) return
        _uiState.update {
            it.copy(
                params = next,
                undoStack = (it.undoStack + previous).takeLast(30),
                redoStack = emptyList(),
            )
        }
        renderPreview()
    }

    fun updateAdjustmentLive(transform: (EditParams) -> EditParams) {
        val next = transform(_uiState.value.params)
        _uiState.update { it.copy(params = next) }
        renderPreview()
    }

    fun commitAdjustmentSnapshot(snapshotBeforeDrag: EditParams) {
        val current = _uiState.value.params
        if (snapshotBeforeDrag != current) {
            _uiState.update {
                it.copy(
                    undoStack = (it.undoStack + snapshotBeforeDrag).takeLast(30),
                    redoStack = emptyList(),
                )
            }
        }
    }

    fun addStroke(stroke: DrawStroke) {
        if (stroke.points.size < 2) return
        val prev = _uiState.value.params
        pushHistory(prev, prev.copy(strokes = prev.strokes + stroke))
    }

    fun clearStrokes() {
        val prev = _uiState.value.params
        if (prev.strokes.isEmpty()) return
        pushHistory(prev, prev.copy(strokes = emptyList()))
    }

    fun updateCaptionText(text: String) {
        val prev = _uiState.value.params
        pushHistory(prev, prev.copy(captionText = text))
    }

    fun updateCaptionPosition(yNorm: Float) {
        _uiState.update { it.copy(params = it.params.copy(captionYNorm = yNorm.coerceIn(0.1f, 0.9f))) }
    }

    fun resetSliders() {
        val prev = _uiState.value.params
        if (prev.brightness == 0f && prev.contrast == 1f && prev.saturation == 1f && prev.sharpness == 0f) return
        pushHistory(prev, prev.copy(brightness = 0f, contrast = 1f, saturation = 1f, sharpness = 0f))
    }

    fun addSticker(presetId: String) {
        if (StickerCatalog.findById(presetId) == null) return
        val prev = _uiState.value.params
        // Slight stagger so consecutively added stickers never stack invisibly on top of each other
        val stagger = (prev.stickers.size % 5) * 0.045f - 0.09f
        val newSticker = PlacedSticker(
            presetId = presetId,
            xNorm = (0.5f + stagger).coerceIn(0.15f, 0.85f),
            yNorm = (0.42f + stagger * 0.8f).coerceIn(0.15f, 0.85f),
            scale = 1f,
            rotationDeg = 0f,
        )
        _uiState.update {
            it.copy(
                params = prev.copy(stickers = prev.stickers + newSticker),
                selectedStickerId = newSticker.instanceId,
                undoStack = (it.undoStack + prev).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun selectSticker(instanceId: String?) {
        _uiState.update { it.copy(selectedStickerId = instanceId) }
    }

    fun updateStickerLive(
        instanceId: String,
        xNorm: Float? = null,
        yNorm: Float? = null,
        scale: Float? = null,
        rotationDeg: Float? = null,
    ) {
        _uiState.update { st ->
            val updated = st.params.stickers.map { s ->
                if (s.instanceId == instanceId) {
                    s.copy(
                        xNorm = (xNorm ?: s.xNorm).coerceIn(0.05f, 0.95f),
                        yNorm = (yNorm ?: s.yNorm).coerceIn(0.05f, 0.95f),
                        scale = (scale ?: s.scale).coerceIn(0.35f, 3.2f),
                        rotationDeg = rotationDeg ?: s.rotationDeg,
                    )
                } else s
            }
            st.copy(params = st.params.copy(stickers = updated))
        }
    }

    fun commitStickerTransform(snapshotBeforeGesture: EditParams) {
        val current = _uiState.value.params
        if (snapshotBeforeGesture != current) {
            _uiState.update {
                it.copy(
                    undoStack = (it.undoStack + snapshotBeforeGesture).takeLast(30),
                    redoStack = emptyList(),
                )
            }
        }
    }

    fun scaleSelectedStickerBy(factor: Float) {
        val id = _uiState.value.selectedStickerId ?: return
        val prev = _uiState.value.params
        val updated = prev.stickers.map { s ->
            if (s.instanceId == id) s.copy(scale = (s.scale * factor).coerceIn(0.35f, 3.2f)) else s
        }
        _uiState.update {
            it.copy(
                params = prev.copy(stickers = updated),
                undoStack = (it.undoStack + prev).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun rotateSelectedStickerBy(deltaDeg: Float) {
        val id = _uiState.value.selectedStickerId ?: return
        val prev = _uiState.value.params
        val updated = prev.stickers.map { s ->
            if (s.instanceId == id) s.copy(rotationDeg = s.rotationDeg + deltaDeg) else s
        }
        _uiState.update {
            it.copy(
                params = prev.copy(stickers = updated),
                undoStack = (it.undoStack + prev).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun duplicateSelectedSticker() {
        val id = _uiState.value.selectedStickerId ?: return
        val prev = _uiState.value.params
        val original = prev.stickers.firstOrNull { it.instanceId == id } ?: return
        val copy = original.copy(
            instanceId = UUID.randomUUID().toString(),
            xNorm = (original.xNorm + 0.08f).coerceIn(0.1f, 0.9f),
            yNorm = (original.yNorm + 0.06f).coerceIn(0.1f, 0.9f),
        )
        _uiState.update {
            it.copy(
                params = prev.copy(stickers = prev.stickers + copy),
                selectedStickerId = copy.instanceId,
                undoStack = (it.undoStack + prev).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun removeSticker(instanceId: String) {
        val prev = _uiState.value.params
        val nextList = prev.stickers.filterNot { it.instanceId == instanceId }
        if (nextList.size == prev.stickers.size) return
        _uiState.update {
            it.copy(
                params = prev.copy(stickers = nextList),
                selectedStickerId = if (it.selectedStickerId == instanceId) null else it.selectedStickerId,
                undoStack = (it.undoStack + prev).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun clearStickers() {
        val prev = _uiState.value.params
        if (prev.stickers.isEmpty()) return
        _uiState.update {
            it.copy(
                params = prev.copy(stickers = emptyList()),
                selectedStickerId = null,
                undoStack = (it.undoStack + prev).takeLast(30),
                redoStack = emptyList(),
            )
        }
    }

    fun selectFilter(filter: SnapFilter) {
        val prev = _uiState.value.params
        pushHistory(prev, prev.copy(filterId = filter.id))
    }

    fun rotateBy(deltaDegrees: Int) {
        val prev = _uiState.value.params
        val nextRot = (prev.rotationDegrees + deltaDegrees + 360) % 360
        pushHistory(prev, prev.copy(rotationDegrees = nextRot))
    }

    fun toggleFlipHorizontal() {
        val prev = _uiState.value.params
        pushHistory(prev, prev.copy(flipHorizontal = !prev.flipHorizontal))
    }

    fun toggleFlipVertical() {
        val prev = _uiState.value.params
        pushHistory(prev, prev.copy(flipVertical = !prev.flipVertical))
    }

    fun selectCropAspect(aspect: CropAspect) {
        val prev = _uiState.value.params
        pushHistory(prev, prev.copy(cropAspect = aspect))
    }

    fun undo() {
        val st = _uiState.value
        val last = st.undoStack.lastOrNull() ?: return
        _uiState.update {
            it.copy(
                params = last,
                selectedStickerId = it.selectedStickerId?.takeIf { id -> last.stickers.any { s -> s.instanceId == id } },
                undoStack = it.undoStack.dropLast(1),
                redoStack = it.redoStack + it.params,
            )
        }
        renderPreview()
    }

    fun redo() {
        val st = _uiState.value
        val next = st.redoStack.lastOrNull() ?: return
        _uiState.update {
            it.copy(
                params = next,
                selectedStickerId = it.selectedStickerId?.takeIf { id -> next.stickers.any { s -> s.instanceId == id } },
                redoStack = it.redoStack.dropLast(1),
                undoStack = it.undoStack + it.params,
            )
        }
        renderPreview()
    }

    fun resetAll() {
        val prev = _uiState.value.params
        _uiState.update { it.copy(selectedStickerId = null) }
        pushHistory(prev, EditParams())
    }

    private fun renderPreview() {
        val src = _uiState.value.originalBitmap ?: return
        val params = _uiState.value.params
        previewJob?.cancel()
        previewJob = viewModelScope.launch(Dispatchers.Default) {
            // Render base filtered image without markup so live drag strokes remain buttery smooth
            val result = processBitmap(src, params, bakeMarkup = false)
            _uiState.update { it.copy(previewBitmap = result) }
        }
    }

    fun saveEditedCopy() {
        val uri = _uiState.value.sourceUri ?: return
        val params = _uiState.value.params
        if (_uiState.value.isSaving) return

        viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isSaving = true) }
            val fullRes = mediaRepo.decodeBitmapOriented(uri, maxSide = 3200)
            if (fullRes == null) {
                _uiState.update { it.copy(isSaving = false, statusMessage = "Failed to decode source") }
                return@launch
            }
            val edited = processBitmap(fullRes, params, bakeMarkup = true)
            fullRes.recycle()
            val saved = mediaRepo.saveBitmap(edited, prefix = "SNAPFX_EDIT", jpegQuality = 96)
            edited.recycle()
            _uiState.update {
                it.copy(
                    isSaving = false,
                    savedUri = saved,
                    statusMessage = if (saved != null) "Edited copy saved (original preserved)" else "Failed to save edited photo",
                )
            }
        }
    }

    private fun processBitmap(src: Bitmap, params: EditParams, bakeMarkup: Boolean): Bitmap {
        val m = Matrix()
        if (params.rotationDegrees != 0) m.postRotate(params.rotationDegrees.toFloat())
        if (params.flipHorizontal || params.flipVertical) {
            m.postScale(if (params.flipHorizontal) -1f else 1f, if (params.flipVertical) -1f else 1f)
        }
        val oriented = if (!m.isIdentity) {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        } else {
            src.copy(Bitmap.Config.ARGB_8888, false)
        }

        val cropped = applyCenterCrop(oriented, params.cropAspect)
        if (cropped !== oriented) oriented.recycle()

        val filter = FilterCatalog.findById(params.filterId)
        val out = BitmapFilterEngine.applyFilterAndOverlays(
            source = cropped,
            filter = filter,
            intensity = if (filter.id == FilterCatalog.original.id) 0f else params.filterIntensity,
            extraBrightness = params.brightness,
            extraContrast = params.contrast,
            extraSaturation = params.saturation,
            extraSharpness = params.sharpness,
        )
        cropped.recycle()

        if (bakeMarkup && (params.strokes.isNotEmpty() || params.stickers.isNotEmpty() || params.captionText.isNotBlank())) {
            val canvas = Canvas(out)
            val w = out.width.toFloat()
            val h = out.height.toFloat()
            val minSide = minOf(w, h)
            val baseStickerSize = minSide * 0.22f

            for (s in params.strokes) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = s.colorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = (s.widthRatio * minSide).coerceAtLeast(4f)
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val path = Path()
                s.points.forEachIndexed { idx, (nx, ny) ->
                    val px = nx * w
                    val py = ny * h
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                canvas.drawPath(path, p)
            }

            for (placed in params.stickers) {
                val preset = StickerCatalog.findById(placed.presetId) ?: continue
                drawStickerOnAndroidCanvas(
                    canvas = canvas,
                    preset = preset,
                    centerX = placed.xNorm * w,
                    centerY = placed.yNorm * h,
                    baseSize = baseStickerSize,
                    scale = placed.scale,
                    rotationDeg = placed.rotationDeg,
                )
            }

            if (params.captionText.isNotBlank()) {
                val barPaint = Paint().apply { color = AndroidColor.argb(165, 0, 0, 0) }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.WHITE
                    textSize = (w * 0.052f).coerceAtLeast(28f)
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val cy = params.captionYNorm * h
                val barH = textPaint.textSize * 1.9f
                canvas.drawRect(0f, cy - barH * 0.5f, w, cy + barH * 0.5f, barPaint)
                val baseline = cy - (textPaint.descent() + textPaint.ascent()) * 0.5f
                canvas.drawText(params.captionText, w * 0.5f, baseline, textPaint)
            }
        }
        return out
    }

    private fun applyCenterCrop(src: Bitmap, aspect: CropAspect): Bitmap {
        val targetRatio = aspect.ratio ?: return src
        val w = src.width
        val h = src.height
        val currentRatio = w.toFloat() / h.toFloat()
        return if (currentRatio > targetRatio) {
            val newW = (h * targetRatio).toInt().coerceIn(1, w)
            val x = (w - newW) / 2
            Bitmap.createBitmap(src, x, 0, newW, h)
        } else {
            val newH = (w / targetRatio).toInt().coerceIn(1, h)
            val y = (h - newH) / 2
            Bitmap.createBitmap(src, 0, y, w, newH)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
