package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow
import com.example.ui.theme.SuccessEmerald
import com.example.upscaler.UpscaleTarget
import com.example.viewmodel.UpscalerViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpscalerScreen(
    initialUri: Uri?,
    viewModel: UpscalerViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.loadSource(uri)
    }

    LaunchedEffect(initialUri) {
        if (initialUri != null && uiState.sourceUri == null) {
            viewModel.loadSource(initialUri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("upscaler_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.upscaler_title),
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.8.sp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.upscaler_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("upscaler_pick_action"),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = stringResource(R.string.upscaler_select_photo))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Honest AI vs Native 8K notice banner
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = SnapYellow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.upscaler_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Preview / Interactive Before & After Split Comparison
            if (uiState.sourcePreview == null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .border(1.dp, SnapYellow.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("upscaler_empty_picker"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = SnapYellow,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.upscaler_select_photo),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.upscaler_pick_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                val srcBmp = uiState.sourcePreview!!
                val afterBmp = uiState.afterPreview
                var boxWidthPx by remember { mutableFloatStateOf(1f) }
                val aspect = (srcBmp.width.toFloat() / srcBmp.height.coerceAtLeast(1)).coerceIn(0.65f, 1.8f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianBlack)
                        .onSizeChanged { boxWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(afterBmp != null) {
                            if (afterBmp != null) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val split = (change.position.x / boxWidthPx).coerceIn(0.05f, 0.95f)
                                    viewModel.setCompareSplit(split)
                                }
                            }
                        },
                ) {
                    // Base BEFORE image
                    Image(
                        bitmap = srcBmp.asImageBitmap(),
                        contentDescription = "Original before upscaling",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Clipped AFTER image for interactive comparison
                    if (afterBmp != null) {
                        Image(
                            bitmap = afterBmp.asImageBitmap(),
                            contentDescription = "Upscaled after comparison",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    clipRect(left = size.width * uiState.compareSplit) {
                                        this@drawWithContent.drawContent()
                                    }
                                },
                        )

                        // Divider line + draggable handle
                        val lineX = (boxWidthPx * uiState.compareSplit).roundToInt()
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(lineX - 2, 0) }
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(SnapYellow),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset { IntOffset(lineX - 22, 0) }
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SnapYellow)
                                .border(2.dp, ObsidianBlack, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = "Drag to compare", tint = ObsidianBlack)
                        }

                        // Before / After pills
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.upscaler_before) + " ${uiState.sourceWidth}×${uiState.sourceHeight}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SnapYellow)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            val meta = uiState.resultMeta
                            Text(
                                text = stringResource(R.string.upscaler_after) +
                                    if (meta != null) " ${meta.outputWidth}×${meta.outputHeight}" else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianBlack,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "Source: ${uiState.sourceWidth} × ${uiState.sourceHeight} px",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }

            // Target Result Telemetry Badge
            uiState.resultMeta?.let { meta ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuccessEmerald.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "${meta.originalWidth}×${meta.originalHeight} → ${meta.outputWidth}×${meta.outputHeight}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SuccessEmerald,
                            )
                            Text(
                                text = "Faces preserved: ${meta.facesEnhanced} • Tiled on-device • ${meta.elapsedMs / 1000f}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (meta.didFallbackForMemory) {
                            Text("RAM SAFE", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                        }
                    }
                }
            }

            // Progress Bar while upscaling
            if (uiState.isProcessing) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GraphiteCard,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(uiState.stageLabel, style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Text("${(uiState.progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SnapYellow)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { uiState.progress },
                            color = SnapYellow,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { viewModel.cancelUpscale() },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(stringResource(R.string.upscaler_cancel), color = PureWhite)
                        }
                    }
                }
            }

            // Enhancement Options Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Target Resolution", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UpscaleTarget.entries.forEach { target ->
                            val selected = uiState.options.target == target
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) SnapYellow else Color.Black.copy(alpha = 0.25f))
                                    .clickable { viewModel.setTarget(target) }
                                    .padding(vertical = 12.dp)
                                    .testTag("upscale_target_${target.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = target.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ObsidianBlack else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Denoise Slider
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.upscaler_denoise), style = MaterialTheme.typography.bodyLarge)
                            Text("${(uiState.options.denoiseStrength * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SnapYellow)
                        }
                        Slider(
                            value = uiState.options.denoiseStrength,
                            onValueChange = { viewModel.setDenoise(it) },
                            colors = SliderDefaults.colors(thumbColor = SnapYellow, activeTrackColor = SnapYellow),
                        )
                    }

                    // Sharpen Slider
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.upscaler_sharpen), style = MaterialTheme.typography.bodyLarge)
                            Text("${(uiState.options.sharpenStrength * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SnapYellow)
                        }
                        Slider(
                            value = uiState.options.sharpenStrength,
                            onValueChange = { viewModel.setSharpen(it) },
                            colors = SliderDefaults.colors(thumbColor = SnapYellow, activeTrackColor = SnapYellow),
                        )
                    }

                    // Face detail preservation switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.upscaler_face_preserve), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Uses offline ML Kit face regions for natural skin & sharp eyes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.options.preserveFaceDetails,
                            onCheckedChange = { viewModel.setPreserveFaces(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = SnapYellow),
                        )
                    }
                }
            }

            // Primary Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { viewModel.startUpscale() },
                    enabled = uiState.sourceUri != null && !uiState.isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("upscaler_start_button"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.options.target == UpscaleTarget.UHD_8K) "Enhance to 8K" else "Enhance to 4K",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (uiState.resultBitmap != null) {
                    Button(
                        onClick = { viewModel.saveEnhanced() },
                        enabled = !uiState.isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessEmerald,
                            contentColor = ObsidianBlack,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("upscaler_save_button"),
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
