package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MediaStoreRepository
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CollageLayout(val label: String, val slotCount: Int) {
    SPLIT_H("2 Side", 2),
    SPLIT_V("2 Stack", 2),
    GRID_2X2("4 Grid", 4),
    FEATURE_3("3 Hero", 3),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mediaRepo = remember { MediaStoreRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedLayout by remember { mutableStateOf(CollageLayout.GRID_2X2) }
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var bitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var gapDp by remember { mutableFloatStateOf(18f) }
    var cornerPx by remember { mutableFloatStateOf(24f) }
    var bgColor by remember { mutableStateOf(Color(0xFF0A081A)) }
    var isSaving by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pickedUris = uris.take(4)
            selectedLayout = when (pickedUris.size) {
                2 -> CollageLayout.SPLIT_H
                3 -> CollageLayout.FEATURE_3
                else -> CollageLayout.GRID_2X2
            }
        }
    }

    LaunchedEffect(pickedUris) {
        if (pickedUris.isNotEmpty()) {
            val loaded = pickedUris.mapNotNull { uri ->
                mediaRepo.decodeBitmapOriented(uri, maxSide = 1280)
            }
            bitmaps = loaded
        }
    }

    LaunchedEffect(bitmaps, selectedLayout, gapDp, cornerPx, bgColor) {
        if (bitmaps.isNotEmpty()) {
            previewBitmap = withContext(Dispatchers.Default) {
                renderCollage(
                    sources = bitmaps,
                    layout = selectedLayout,
                    canvasSize = 1080,
                    gap = gapDp,
                    cornerRadius = cornerPx,
                    backgroundArgb = bgColor.toArgb(),
                )
            }
        }
    }

    val bgSwatches = listOf(
        Color(0xFF0A081A),
        Color(0xFF000000),
        Color(0xFFFFFFFF),
        Color(0xFFFFE600),
        Color(0xFF7B3FF2),
        Color(0xFFFF2E97),
    )

    Scaffold(
        containerColor = MidnightBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MidnightBg,
                    titleContentColor = PureWhite,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("collage_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                },
                title = { Text("Photo Collage Maker", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    Button(
                        onClick = {
                            if (bitmaps.isEmpty() || isSaving) return@Button
                            scope.launch {
                                isSaving = true
                                val hiRes = withContext(Dispatchers.Default) {
                                    renderCollage(
                                        sources = bitmaps,
                                        layout = selectedLayout,
                                        canvasSize = 2160,
                                        gap = gapDp * 2f,
                                        cornerRadius = cornerPx * 2f,
                                        backgroundArgb = bgColor.toArgb(),
                                    )
                                }
                                val saved = mediaRepo.saveBitmap(hiRes, prefix = "SNAPFX_COLLAGE", jpegQuality = 95)
                                hiRes.recycle()
                                isSaving = false
                                snackbarHostState.showSnackbar(
                                    if (saved != null) "Collage saved to gallery!" else "Failed to save collage"
                                )
                            }
                        },
                        enabled = bitmaps.isNotEmpty() && !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp).height(38.dp).testTag("collage_save_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ObsidianBlack)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
        ) {
            // Collage Canvas Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = previewBitmap
                if (bmp == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(CosmicCard)
                            .border(1.5.dp, NeonHotPink.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                            .clickable {
                                multiPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("collage_pick_photos_box"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                tint = SnapYellow,
                                modifier = Modifier.size(54.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Select 2 to 4 Photos",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                            )
                            Text(
                                text = "Uses Android Photo Picker (no storage permission)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite.copy(alpha = 0.65f),
                            )
                        }
                    }
                } else {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Collage preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp)),
                    )
                }
            }

            // Bottom Collage Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CosmicCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Layout", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Text(
                        text = if (pickedUris.isEmpty()) "Pick Photos" else "Change Photos (${pickedUris.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SnapYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                multiPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CollageLayout.entries) { layout ->
                        val active = layout == selectedLayout
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) SnapYellow else Color.Black.copy(alpha = 0.35f))
                                .border(1.dp, if (active) SnapYellow else CosmicCardBorder, RoundedCornerShape(12.dp))
                                .clickable { selectedLayout = layout }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("collage_layout_${layout.name.lowercase()}"),
                        ) {
                            Text(
                                text = layout.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) ObsidianBlack else PureWhite,
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Gap", style = MaterialTheme.typography.labelLarge, color = PureWhite, modifier = Modifier.width(58.dp))
                    Slider(
                        value = gapDp,
                        onValueChange = { gapDp = it },
                        valueRange = 0f..48f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = SnapYellow, activeTrackColor = SnapYellow),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Round", style = MaterialTheme.typography.labelLarge, color = PureWhite, modifier = Modifier.width(58.dp))
                    Slider(
                        value = cornerPx,
                        onValueChange = { cornerPx = it },
                        valueRange = 0f..64f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = SnapYellow, activeTrackColor = SnapYellow),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Frame", style = MaterialTheme.typography.labelLarge, color = PureWhite, modifier = Modifier.width(52.dp))
                    bgSwatches.forEach { color ->
                        val selected = bgColor == color
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) SnapYellow else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape,
                                )
                                .clickable { bgColor = color },
                        )
                    }
                }
            }
        }
    }
}

private fun renderCollage(
    sources: List<Bitmap>,
    layout: CollageLayout,
    canvasSize: Int,
    gap: Float,
    cornerRadius: Float,
    backgroundArgb: Int,
): Bitmap {
    val out = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(backgroundArgb)

    val s = canvasSize.toFloat()
    val rects: List<RectF> = when (layout) {
        CollageLayout.SPLIT_H -> {
            val w = (s - gap * 3f) / 2f
            val h = s - gap * 2f
            listOf(
                RectF(gap, gap, gap + w, gap + h),
                RectF(gap * 2f + w, gap, gap * 2f + w * 2f, gap + h),
            )
        }
        CollageLayout.SPLIT_V -> {
            val w = s - gap * 2f
            val h = (s - gap * 3f) / 2f
            listOf(
                RectF(gap, gap, gap + w, gap + h),
                RectF(gap, gap * 2f + h, gap + w, gap * 2f + h * 2f),
            )
        }
        CollageLayout.FEATURE_3 -> {
            val wTop = s - gap * 2f
            val hTop = (s - gap * 3f) * 0.56f
            val wBot = (s - gap * 3f) / 2f
            val hBot = (s - gap * 3f) - hTop
            listOf(
                RectF(gap, gap, gap + wTop, gap + hTop),
                RectF(gap, gap * 2f + hTop, gap + wBot, gap * 2f + hTop + hBot),
                RectF(gap * 2f + wBot, gap * 2f + hTop, gap * 2f + wBot * 2f, gap * 2f + hTop + hBot),
            )
        }
        CollageLayout.GRID_2X2 -> {
            val cell = (s - gap * 3f) / 2f
            listOf(
                RectF(gap, gap, gap + cell, gap + cell),
                RectF(gap * 2f + cell, gap, gap * 2f + cell * 2f, gap + cell),
                RectF(gap, gap * 2f + cell, gap + cell, gap * 2f + cell * 2f),
                RectF(gap * 2f + cell, gap * 2f + cell, gap * 2f + cell * 2f, gap * 2f + cell * 2f),
            )
        }
    }

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    rects.forEachIndexed { idx, rect ->
        val bmp = sources[idx % sources.size]
        val path = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(path)

        // Center crop source bitmap into destination rect
        val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val dstRatio = rect.width() / rect.height()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bmp.height * dstRatio).toInt()
            val left = (bmp.width - cropW) / 2
            Rect(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmp.width / dstRatio).toInt()
            val top = (bmp.height - cropH) / 2
            Rect(0, top, bmp.width, top + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, rect, paint)
        canvas.restore()
    }
    return out
}
