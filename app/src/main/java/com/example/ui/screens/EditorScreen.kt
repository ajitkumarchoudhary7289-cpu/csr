package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Rotate90DegreesCcw
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.filters.FilterCatalog
import com.example.ui.components.FilterCarousel
import com.example.ui.components.SelectedStickerOutline
import com.example.ui.components.StickerCatalog
import com.example.ui.components.StickerCategory
import com.example.ui.components.StickerPresetThumb
import com.example.ui.components.drawStickerOnAndroidCanvas
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow
import com.example.viewmodel.CropAspect
import com.example.viewmodel.DrawStroke
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.PlacedSticker
import kotlin.math.roundToInt

private enum class EditorTool(val label: String, val icon: ImageVector) {
    ADJUST("Adjust", Icons.Outlined.Tune),
    STICKERS("Stickers", Icons.Outlined.EmojiEmotions),
    FILTERS("Filters", Icons.Outlined.AutoFixHigh),
    DRAW("Draw", Icons.Outlined.Brush),
    TEXT("Caption", Icons.Outlined.TextFields),
    CROP("Crop", Icons.Outlined.Crop),
    ROTATE("Rotate", Icons.Outlined.Rotate90DegreesCcw),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    photoUri: Uri,
    viewModel: EditorViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTool by remember { mutableStateOf(EditorTool.ADJUST) }
    var dragSnapshot by remember { mutableStateOf(uiState.params) }
    var comparingOriginal by remember { mutableStateOf(false) }
    var selectedStickerCategory by remember { mutableStateOf(StickerCategory.ALL) }

    // Draw state
    var brushColor by remember { mutableStateOf(SnapYellow) }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val brushSwatches = listOf(SnapYellow, PureWhite, NeonHotPink, CyanAccent, Color(0xFFEF4444), ObsidianBlack)

    // Caption input state
    var captionDraft by remember(uiState.params.captionText) { mutableStateOf(uiState.params.captionText) }

    // Zero-permission Photo Picker for opening/switching photos inside Editor
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { picked ->
        if (picked != null) {
            viewModel.loadPhoto(picked)
        }
    }

    LaunchedEffect(photoUri) {
        if (photoUri != Uri.EMPTY) {
            viewModel.loadPhoto(photoUri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val latestParams by rememberUpdatedState(uiState.params)

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack,
                    titleContentColor = PureWhite,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = PureWhite)
                    }
                },
                title = { Text(stringResource(R.string.editor_title), style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = { viewModel.undo() }, enabled = uiState.canUndo, modifier = Modifier.testTag("editor_undo_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.editor_undo), tint = if (uiState.canUndo) PureWhite else Color.Gray)
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = uiState.canRedo, modifier = Modifier.testTag("editor_redo_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = stringResource(R.string.editor_redo), tint = if (uiState.canRedo) PureWhite else Color.Gray)
                    }
                    IconButton(onClick = { viewModel.resetAll() }, enabled = uiState.originalBitmap != null, modifier = Modifier.testTag("editor_reset_button")) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = stringResource(R.string.editor_reset), tint = if (uiState.originalBitmap != null) PureWhite else Color.Gray)
                    }
                    Button(
                        onClick = { viewModel.saveEditedCopy() },
                        enabled = !uiState.isSaving && uiState.originalBitmap != null,
                        colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(40.dp)
                            .testTag("editor_save_button"),
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ObsidianBlack)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.editor_save), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Interactive Preview Stage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                val activeBitmap = if (comparingOriginal) uiState.originalBitmap else uiState.previewBitmap
                val maxW = maxWidth
                val maxH = maxHeight

                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(color = SnapYellow)
                    }

                    activeBitmap == null -> {
                        EditorEmptyState(
                            onPickPhoto = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        )
                    }

                    else -> {
                        val bmpRatio = (activeBitmap.width.toFloat() / activeBitmap.height.coerceAtLeast(1).toFloat())
                            .coerceIn(0.3f, 3.5f)
                        val containerRatio = if (maxH.value > 0f) maxW.value / maxH.value else 1f
                        val fittedWidth = if (bmpRatio > containerRatio) maxW else maxH * bmpRatio
                        val fittedHeight = if (bmpRatio > containerRatio) maxW / bmpRatio else maxH

                        val density = LocalDensity.current

                        Box(
                            modifier = Modifier
                                .size(width = fittedWidth, height = fittedHeight)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .onSizeChanged { canvasSize = it }
                                .pointerInput(activeTool) {
                                    detectTapGestures {
                                        if (activeTool != EditorTool.DRAW) {
                                            viewModel.selectSticker(null)
                                        }
                                    }
                                },
                        ) {
                            Image(
                                bitmap = activeBitmap.asImageBitmap(),
                                contentDescription = if (comparingOriginal) "Original photo" else "Edited photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Hide overlays while comparing original
                            if (!comparingOriginal) {
                                // 1. Freehand draw strokes layer
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(activeTool, brushColor, canvasSize) {
                                            if (activeTool == EditorTool.DRAW) {
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        activeStrokePoints.clear()
                                                        activeStrokePoints.add(
                                                            (start.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f) to
                                                                (start.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                        )
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        activeStrokePoints.add(
                                                            (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f) to
                                                                (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                                                        )
                                                    },
                                                    onDragEnd = {
                                                        if (activeStrokePoints.size >= 2) {
                                                            viewModel.addStroke(
                                                                DrawStroke(
                                                                    colorArgb = brushColor.toArgb(),
                                                                    widthRatio = 0.014f,
                                                                    points = activeStrokePoints.toList(),
                                                                ),
                                                            )
                                                        }
                                                        activeStrokePoints.clear()
                                                    },
                                                    onDragCancel = { activeStrokePoints.clear() },
                                                )
                                            }
                                        },
                                ) {
                                    val minSide = minOf(size.width, size.height)
                                    uiState.params.strokes.forEach { stroke ->
                                        val path = Path()
                                        stroke.points.forEachIndexed { i, (nx, ny) ->
                                            if (i == 0) path.moveTo(nx * size.width, ny * size.height)
                                            else path.lineTo(nx * size.width, ny * size.height)
                                        }
                                        drawPath(
                                            path = path,
                                            color = Color(stroke.colorArgb),
                                            style = Stroke(
                                                width = (stroke.widthRatio * minSide).coerceAtLeast(4f),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round,
                                            ),
                                        )
                                    }
                                    if (activeStrokePoints.size >= 2) {
                                        val livePath = Path()
                                        activeStrokePoints.forEachIndexed { i, (nx, ny) ->
                                            if (i == 0) livePath.moveTo(nx * size.width, ny * size.height)
                                            else livePath.lineTo(nx * size.width, ny * size.height)
                                        }
                                        drawPath(
                                            path = livePath,
                                            color = brushColor,
                                            style = Stroke(
                                                width = (0.014f * minSide).coerceAtLeast(4f),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round,
                                            ),
                                        )
                                    }
                                }

                                // 2. Sticker overlays layer (renders identically to full-res export)
                                val minSidePx = minOf(canvasSize.width, canvasSize.height).toFloat().coerceAtLeast(1f)
                                val baseStickerPx = minSidePx * 0.22f
                                val baseStickerDp = with(density) { baseStickerPx.toDp() }

                                uiState.params.stickers.forEach { placed ->
                                    val preset = StickerCatalog.findById(placed.presetId) ?: return@forEach
                                    val isSelected = uiState.selectedStickerId == placed.instanceId
                                    val displaySizeDp = (baseStickerDp * placed.scale).coerceAtLeast(48.dp)
                                    val displaySizePx = with(density) { displaySizeDp.toPx() }
                                    val offsetX = (placed.xNorm * canvasSize.width - displaySizePx * 0.5f).roundToInt()
                                    val offsetY = (placed.yNorm * canvasSize.height - displaySizePx * 0.5f).roundToInt()

                                    InteractiveStickerNode(
                                        placed = placed,
                                        isSelected = isSelected,
                                        enableGestures = activeTool != EditorTool.DRAW,
                                        canvasSize = canvasSize,
                                        baseStickerPx = baseStickerPx,
                                        modifier = Modifier
                                            .offset { IntOffset(offsetX, offsetY) }
                                            .size(displaySizeDp),
                                        onSelect = {
                                            viewModel.selectSticker(placed.instanceId)
                                            activeTool = EditorTool.STICKERS
                                        },
                                        onGestureStartSnapshot = { latestParams },
                                        onTransformLive = { nx, ny, sc, rot ->
                                            viewModel.updateStickerLive(placed.instanceId, nx, ny, sc, rot)
                                        },
                                        onTransformCommit = { snap ->
                                            viewModel.commitStickerTransform(snap)
                                        },
                                        onDelete = { viewModel.removeSticker(placed.instanceId) },
                                        presetRender = {
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer { rotationZ = placed.rotationDeg },
                                            ) {
                                                drawIntoCanvas { canvas ->
                                                    drawStickerOnAndroidCanvas(
                                                        canvas = canvas.nativeCanvas,
                                                        preset = preset,
                                                        centerX = size.width * 0.5f,
                                                        centerY = size.height * 0.5f,
                                                        baseSize = baseStickerPx,
                                                        scale = placed.scale,
                                                        rotationDeg = 0f,
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }

                                // 3. Draggable Snapchat-style translucent Caption Bar (1:1 aligned with image)
                                if (uiState.params.captionText.isNotBlank()) {
                                    val captionTopPx = (uiState.params.captionYNorm * canvasSize.height).roundToInt()
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(activeTool, canvasSize) {
                                                if (activeTool == EditorTool.TEXT) {
                                                    detectVerticalDragGestures { change, _ ->
                                                        change.consume()
                                                        viewModel.updateCaptionPosition(
                                                            change.position.y / canvasSize.height.coerceAtLeast(1),
                                                        )
                                                    }
                                                }
                                            },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .offset { IntOffset(0, (captionTopPx - 28).coerceAtLeast(0)) }
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.65f))
                                                .padding(vertical = 10.dp, horizontal = 16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = uiState.params.captionText,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = PureWhite,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }

                            // Original badge when press-holding compare
                            androidx.compose.animation.AnimatedVisibility(
                                visible = comparingOriginal,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "ORIGINAL",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                        color = SnapYellow,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            // Hold-to-Compare button
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = if (comparingOriginal) 0.85f else 0.55f))
                                    .border(1.dp, if (comparingOriginal) SnapYellow else Color.White.copy(alpha = 0.25f), CircleShape)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onPress = {
                                                comparingOriginal = true
                                                tryAwaitRelease()
                                                comparingOriginal = false
                                            },
                                        )
                                    }
                                    .testTag("editor_compare_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Compare,
                                    contentDescription = stringResource(R.string.editor_compare_original),
                                    tint = if (comparingOriginal) SnapYellow else PureWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Tool Controls Sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalSurface)
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 8.dp),
            ) {
                when (activeTool) {
                    EditorTool.ADJUST -> {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                            if (uiState.hasModifiedSliders) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    TextButton(
                                        onClick = { viewModel.resetSliders() },
                                        modifier = Modifier.testTag("editor_reset_sliders_button"),
                                    ) {
                                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = SnapYellow)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.editor_reset_sliders), color = SnapYellow, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            EditorSliderRow(
                                icon = Icons.Outlined.WbSunny,
                                label = stringResource(R.string.editor_brightness),
                                value = uiState.params.brightness,
                                range = -0.35f..0.35f,
                                display = formatSignedPercent(uiState.params.brightness / 0.35f),
                                isModified = uiState.params.brightness != 0f,
                                testTag = "editor_slider_brightness",
                                onResetOne = { viewModel.updateAdjustmentLive { it.copy(brightness = 0f) } },
                                onDragStart = { dragSnapshot = uiState.params },
                                onChange = { v -> viewModel.updateAdjustmentLive { it.copy(brightness = v) } },
                                onDone = { viewModel.commitAdjustmentSnapshot(dragSnapshot) },
                            )
                            EditorSliderRow(
                                icon = Icons.Outlined.Contrast,
                                label = stringResource(R.string.editor_contrast),
                                value = uiState.params.contrast,
                                range = 0.5f..1.8f,
                                display = formatSignedPercent((uiState.params.contrast - 1f) / 0.8f),
                                isModified = uiState.params.contrast != 1f,
                                testTag = "editor_slider_contrast",
                                onResetOne = { viewModel.updateAdjustmentLive { it.copy(contrast = 1f) } },
                                onDragStart = { dragSnapshot = uiState.params },
                                onChange = { v -> viewModel.updateAdjustmentLive { it.copy(contrast = v) } },
                                onDone = { viewModel.commitAdjustmentSnapshot(dragSnapshot) },
                            )
                            EditorSliderRow(
                                icon = Icons.Outlined.Palette,
                                label = stringResource(R.string.editor_saturation),
                                value = uiState.params.saturation,
                                range = 0f..2f,
                                display = "${(uiState.params.saturation * 100).roundToInt()}%",
                                isModified = uiState.params.saturation != 1f,
                                testTag = "editor_slider_saturation",
                                onResetOne = { viewModel.updateAdjustmentLive { it.copy(saturation = 1f) } },
                                onDragStart = { dragSnapshot = uiState.params },
                                onChange = { v -> viewModel.updateAdjustmentLive { it.copy(saturation = v) } },
                                onDone = { viewModel.commitAdjustmentSnapshot(dragSnapshot) },
                            )
                            EditorSliderRow(
                                icon = Icons.Outlined.AutoFixHigh,
                                label = stringResource(R.string.editor_sharpness),
                                value = uiState.params.sharpness,
                                range = 0f..1.2f,
                                display = "${(uiState.params.sharpness / 1.2f * 100).roundToInt()}%",
                                isModified = uiState.params.sharpness != 0f,
                                testTag = "editor_slider_sharpness",
                                onResetOne = { viewModel.updateAdjustmentLive { it.copy(sharpness = 0f) } },
                                onDragStart = { dragSnapshot = uiState.params },
                                onChange = { v -> viewModel.updateAdjustmentLive { it.copy(sharpness = v) } },
                                onDone = { viewModel.commitAdjustmentSnapshot(dragSnapshot) },
                            )
                        }
                    }

                    EditorTool.STICKERS -> {
                        val stickersForCat = remember(selectedStickerCategory) {
                            StickerCatalog.forCategory(selectedStickerCategory)
                        }
                        val hasSelectedSticker = uiState.selectedStickerId != null &&
                            uiState.params.stickers.any { it.instanceId == uiState.selectedStickerId }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Selected sticker quick transform controls (single-touch friendly)
                            AnimatedVisibility(visible = hasSelectedSticker) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { viewModel.scaleSelectedStickerBy(0.85f) },
                                        modifier = Modifier.testTag("sticker_scale_down"),
                                    ) {
                                        Icon(Icons.Outlined.ZoomOut, contentDescription = "Shrink sticker", tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = { viewModel.scaleSelectedStickerBy(1.18f) },
                                        modifier = Modifier.testTag("sticker_scale_up"),
                                    ) {
                                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Enlarge sticker", tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = { viewModel.rotateSelectedStickerBy(-15f) },
                                        modifier = Modifier.testTag("sticker_rotate_left"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate sticker left", tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = { viewModel.rotateSelectedStickerBy(15f) },
                                        modifier = Modifier.testTag("sticker_rotate_right"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate sticker right", tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = { viewModel.duplicateSelectedSticker() },
                                        modifier = Modifier.testTag("sticker_duplicate"),
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.editor_sticker_duplicate), tint = CyanAccent)
                                    }
                                    IconButton(
                                        onClick = { uiState.selectedStickerId?.let { viewModel.removeSticker(it) } },
                                        modifier = Modifier.testTag("sticker_delete_selected"),
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.editor_sticker_delete), tint = NeonHotPink)
                                    }
                                }
                            }

                            // Category pills + clear all
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(StickerCategory.entries) { cat ->
                                        val active = selectedStickerCategory == cat
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) SnapYellow else CosmicCard)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (active) SnapYellow else CosmicCardBorder,
                                                    shape = RoundedCornerShape(12.dp),
                                                )
                                                .clickable { selectedStickerCategory = cat }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                                .testTag("sticker_cat_${cat.name.lowercase()}"),
                                        ) {
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (active) ObsidianBlack else PureWhite.copy(alpha = 0.85f),
                                            )
                                        }
                                    }
                                }
                                if (uiState.params.stickers.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.clearStickers() },
                                        modifier = Modifier.testTag("editor_clear_stickers"),
                                    ) {
                                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear all stickers", tint = SnapYellow)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Visual sticker preset tray
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(stickersForCat, key = { it.id }) { preset ->
                                    StickerPresetThumb(
                                        preset = preset,
                                        onClick = { viewModel.addSticker(preset.id) },
                                    )
                                }
                            }

                            if (!hasSelectedSticker && uiState.params.stickers.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.editor_sticker_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    EditorTool.FILTERS -> {
                        Column {
                            FilterCarousel(
                                filters = FilterCatalog.allFilters,
                                selectedFilter = uiState.activeFilter,
                                onSelectFilter = { viewModel.selectFilter(it) },
                            )
                            if (uiState.activeFilter.id != FilterCatalog.original.id) {
                                EditorSliderRow(
                                    icon = Icons.Outlined.Tune,
                                    label = "Intensity",
                                    value = uiState.params.filterIntensity,
                                    range = 0f..1f,
                                    display = "${(uiState.params.filterIntensity * 100).roundToInt()}%",
                                    isModified = uiState.params.filterIntensity != 1f,
                                    testTag = "editor_slider_filter_intensity",
                                    onResetOne = { viewModel.updateAdjustmentLive { it.copy(filterIntensity = 1f) } },
                                    onDragStart = { dragSnapshot = uiState.params },
                                    onChange = { v -> viewModel.updateAdjustmentLive { it.copy(filterIntensity = v) } },
                                    onDone = { viewModel.commitAdjustmentSnapshot(dragSnapshot) },
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    EditorTool.DRAW -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                brushSwatches.forEach { c ->
                                    val sel = brushColor == c
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .clickable { brushColor = c },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(
                                                    width = if (sel) 3.dp else 1.dp,
                                                    color = if (sel) PureWhite else Color.White.copy(alpha = 0.35f),
                                                    shape = CircleShape,
                                                ),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { viewModel.clearStrokes() },
                                enabled = uiState.params.strokes.isNotEmpty(),
                                modifier = Modifier.testTag("editor_clear_draw"),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    contentDescription = "Clear drawing",
                                    tint = if (uiState.params.strokes.isNotEmpty()) SnapYellow else Color.Gray,
                                )
                            }
                        }
                    }

                    EditorTool.TEXT -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = captionDraft,
                                onValueChange = { captionDraft = it },
                                placeholder = { Text("Add a snap caption…") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_caption_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite,
                                    focusedBorderColor = SnapYellow,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                ),
                            )
                            Button(
                                onClick = { viewModel.updateCaptionText(captionDraft.trim()) },
                                colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = ObsidianBlack),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("editor_apply_caption"),
                            ) {
                                Text("Set", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    EditorTool.CROP -> {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            items(CropAspect.entries) { aspect ->
                                val selected = uiState.params.cropAspect == aspect
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) SnapYellow else Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, if (selected) SnapYellow else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                        .clickable { viewModel.selectCropAspect(aspect) }
                                        .padding(horizontal = 18.dp, vertical = 12.dp)
                                        .testTag("crop_aspect_${aspect.name.lowercase()}"),
                                ) {
                                    Text(
                                        aspect.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ObsidianBlack else PureWhite,
                                    )
                                }
                            }
                        }
                    }

                    EditorTool.ROTATE -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            RotateActionChip(Icons.AutoMirrored.Rounded.RotateLeft, "-90°", "editor_rotate_left") { viewModel.rotateBy(-90) }
                            RotateActionChip(Icons.AutoMirrored.Rounded.RotateRight, "+90°", "editor_rotate_right") { viewModel.rotateBy(90) }
                            RotateActionChip(Icons.Outlined.Flip, "Flip H", "editor_flip_h") { viewModel.toggleFlipHorizontal() }
                            RotateActionChip(Icons.Outlined.Flip, "Flip V", "editor_flip_v") { viewModel.toggleFlipVertical() }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom Tool Switcher Bar
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    items(EditorTool.entries) { tool ->
                        val active = tool == activeTool
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) SnapYellow.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { activeTool = tool }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("editor_tab_${tool.name.lowercase()}"),
                        ) {
                            Icon(
                                tool.icon,
                                contentDescription = tool.label,
                                tint = if (active) SnapYellow else PureWhite.copy(alpha = 0.72f),
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (active) SnapYellow else PureWhite.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveStickerNode(
    placed: PlacedSticker,
    isSelected: Boolean,
    enableGestures: Boolean,
    canvasSize: IntSize,
    baseStickerPx: Float,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onGestureStartSnapshot: () -> com.example.viewmodel.EditParams,
    onTransformLive: (xNorm: Float, yNorm: Float, scale: Float, rotationDeg: Float) -> Unit,
    onTransformCommit: (com.example.viewmodel.EditParams) -> Unit,
    onDelete: () -> Unit,
    presetRender: @Composable () -> Unit,
) {
    val currentPlaced by rememberUpdatedState(placed)
    val currentCanvasSize by rememberUpdatedState(canvasSize)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSnapshot by rememberUpdatedState(onGestureStartSnapshot)
    val currentTransformLive by rememberUpdatedState(onTransformLive)
    val currentTransformCommit by rememberUpdatedState(onTransformCommit)

    Box(
        modifier = modifier
            .pointerInput(placed.instanceId, enableGestures) {
                if (!enableGestures) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val startSnap = currentSnapshot()
                    var curX = currentPlaced.xNorm
                    var curY = currentPlaced.yNorm
                    var curScale = currentPlaced.scale
                    var curRot = currentPlaced.rotationDeg
                    var moved = false

                    do {
                        val event = awaitPointerEvent()
                        val pan = event.calculatePan()
                        val zoom = event.calculateZoom()
                        val rot = event.calculateRotation()
                        val hasTransform = (pan.x * pan.x + pan.y * pan.y) > 4f ||
                            kotlin.math.abs(zoom - 1f) > 0.01f ||
                            kotlin.math.abs(rot) > 0.5f

                        if (hasTransform) {
                            if (!moved) {
                                moved = true
                                currentOnSelect()
                            }
                            val w = currentCanvasSize.width.coerceAtLeast(1).toFloat()
                            val h = currentCanvasSize.height.coerceAtLeast(1).toFloat()
                            curX = (curX + pan.x / w).coerceIn(0.05f, 0.95f)
                            curY = (curY + pan.y / h).coerceIn(0.05f, 0.95f)
                            curScale = (curScale * zoom).coerceIn(0.35f, 3.2f)
                            curRot += rot
                            currentTransformLive(curX, curY, curScale, curRot)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })

                    if (moved) {
                        currentTransformCommit(startSnap)
                    } else {
                        currentOnSelect()
                    }
                }
            }
            .testTag("placed_sticker_${placed.presetId}"),
    ) {
        if (isSelected) {
            SelectedStickerOutline(modifier = Modifier.fillMaxSize())
        }
        presetRender()
        if (isSelected && baseStickerPx > 0f) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .minimumInteractiveComponentSize()
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(NeonHotPink)
                    .border(1.5.dp, PureWhite, CircleShape)
                    .clickable(onClick = onDelete)
                    .testTag("sticker_inline_delete"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.editor_sticker_delete),
                    tint = PureWhite,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorEmptyState(
    onPickPhoto: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CosmicCard)
            .border(1.dp, CosmicCardBorder, RoundedCornerShape(24.dp))
            .padding(28.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.AddPhotoAlternate,
            contentDescription = null,
            tint = SnapYellow,
            modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.editor_empty_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.editor_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = PureWhite.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onPickPhoto,
            colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = ObsidianBlack),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("editor_empty_pick_photo"),
        ) {
            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.editor_pick_photo), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EditorSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    isModified: Boolean,
    testTag: String,
    onResetOne: () -> Unit,
    onDragStart: () -> Unit,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var started by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .width(108.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onResetOne)
                .padding(vertical = 4.dp, horizontal = 2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isModified) SnapYellow else PureWhite.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isModified) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isModified) SnapYellow else PureWhite,
                maxLines = 1,
            )
        }
        Slider(
            value = value,
            onValueChange = {
                if (!started) {
                    started = true
                    onDragStart()
                }
                onChange(it)
            },
            onValueChangeFinished = {
                started = false
                onDone()
            },
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = SnapYellow,
                activeTrackColor = SnapYellow,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
            ),
        )
        Text(
            text = display,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (isModified) SnapYellow else PureWhite.copy(alpha = 0.72f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp),
        )
    }
}

private fun formatSignedPercent(normalized: Float): String {
    val pct = (normalized * 100f).roundToInt().coerceIn(-100, 100)
    return if (pct > 0) "+$pct" else "$pct"
}

@Composable
private fun RotateActionChip(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
    ) {
        Icon(icon, contentDescription = label, tint = PureWhite, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite)
    }
}
