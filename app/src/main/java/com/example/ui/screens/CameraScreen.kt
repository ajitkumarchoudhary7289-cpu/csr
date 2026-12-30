package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CaptureAspect
import com.example.data.FlashPreference
import com.example.data.GridMode
import com.example.data.TimerMode
import com.example.filters.FilterCatalog
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.CameraGlView
import com.example.ui.components.FaceFiltersGridSheet
import com.example.ui.components.FaceOverlayView
import com.example.ui.components.FilterCarousel
import com.example.ui.components.FilterCategoryTabs
import com.example.ui.components.GridOverlay
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow
import com.example.viewmodel.CameraViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onBackHome: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpscaler: (Uri?) -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onOpenCollage: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
        if (granted) viewModel.bindCamera(lifecycleOwner)
    }

    var glViewRef by remember { mutableStateOf<CameraGlView?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glViewRef?.onResume()
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    hasCameraPermission = granted
                    if (granted) {
                        viewModel.bindCamera(lifecycleOwner)
                        viewModel.refreshLastThumbnail()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glViewRef?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.unbindCamera()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(uiState.showShutterFlash) {
        if (uiState.showShutterFlash) {
            delay(130)
            viewModel.clearShutterFlash()
        }
    }

    LaunchedEffect(uiState.focusIndicatorNorm) {
        if (uiState.focusIndicatorNorm != null) {
            delay(900)
            viewModel.clearFocusIndicator()
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2000)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(uiState.showPostCaptureBanner) {
        if (uiState.showPostCaptureBanner) {
            delay(5000)
            viewModel.dismissPostCaptureBanner()
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionScreen(
            permanentlyDenied = permissionRequestedOnce,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenAppSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                )
            },
            onBackHome = onBackHome,
            onOpenGallery = onOpenGallery,
            onOpenUpscaler = { onOpenUpscaler(null) },
        )
        return
    }

    var previewSize by remember { mutableStateOf(IntSize(1, 1)) }
    var showFiltersGridSheet by remember { mutableStateOf(false) }
    val filters = remember(uiState.selectedCategory) {
        FilterCatalog.filtersFor(uiState.selectedCategory)
    }

    val shutterScale by animateFloatAsState(
        targetValue = if (uiState.isCapturing) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "shutter_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .onSizeChanged { previewSize = it }
            .pointerInput(uiState.capabilities.minZoom, uiState.capabilities.maxZoom) {
                detectTransformGestures { _, _, zoomChange, _ ->
                    if (zoomChange != 1f) {
                        viewModel.setZoom(uiState.zoomRatio * zoomChange)
                    }
                }
            }
            .pointerInput(previewSize) {
                detectTapGestures(
                    onDoubleTap = {
                        // Classic Snapchat double-tap anywhere to flip front/rear camera!
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.switchCamera()
                    },
                    onTap = { offset ->
                        val nx = (offset.x / previewSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (offset.y / previewSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        viewModel.triggerFocus(nx, ny)
                    },
                )
            },
    ) {
        // 1. Live OpenGL ES 2.0 Camera Shader Preview
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                CameraGlView(ctx) { surfaceProvider ->
                    viewModel.setSurfaceProvider(surfaceProvider)
                    viewModel.bindCamera(lifecycleOwner)
                }.also { glViewRef = it }
            },
            update = { glView ->
                glViewRef = glView
                glView.updateFilter(uiState.selectedFilter, uiState.filterIntensity)
                glView.updateMirrorFront(uiState.isFrontCamera && uiState.settings.mirrorFrontCamera)
                glView.updateFaces(uiState.trackedFaces)
            },
            onRelease = { glView ->
                glView.onPause()
                if (glViewRef === glView) glViewRef = null
            },
        )

        // 2. Real-time AR Face Overlay Canvas
        FaceOverlayView(
            faces = uiState.trackedFaces,
            filter = uiState.selectedFilter,
            intensity = uiState.filterIntensity,
        )

        // 3. Aspect Ratio Mask Guides (Snapchat Full / 3:4 / 1:1 / 9:16)
        AspectFrameGuide(aspect = uiState.captureAspect)

        // 4. Composition Grid Overlay
        GridOverlay(gridMode = uiState.settings.gridMode)

        // 5. Night Boost subtle warm clarity tint feedback
        if (uiState.nightBoostEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.05f)),
            )
        }

        // 6. Top & Bottom gradient scrims
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)))),
        )

        // 7. Tap-to-focus yellow reticle
        uiState.focusIndicatorNorm?.let { (nx, ny) ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(nx * size.width, ny * size.height)
                drawCircle(color = SnapYellow, radius = 30.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = SnapYellow, radius = 3.dp.toPx(), center = center)
            }
        }

        // 8. Snapchat Self-Timer Big Animated Countdown
        AnimatedVisibility(
            visible = uiState.countdownSeconds > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(3.dp, SnapYellow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${uiState.countdownSeconds}",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp, fontWeight = FontWeight.Bold),
                    color = SnapYellow,
                )
            }
        }

        // 9. Snapchat Selfie Ring Light Screen Flash (for dark front selfies!)
        AnimatedVisibility(
            visible = uiState.showRingLightFlash,
            enter = fadeIn(tween(40)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(width = 48.dp, color = Color(0xFFFFF8E8))
                    .background(Color(0x55FFF8E8)),
            )
        }

        // 10. Normal Shutter Flash
        AnimatedVisibility(
            visible = uiState.showShutterFlash,
            enter = fadeIn(tween(40)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.85f)))
        }

        // 11. Top Bar (Home Back + Brand Chip + Settings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    onClick = onBackHome,
                    contentDescription = "Back to Home",
                    testTag = "camera_home_back_button",
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Home", modifier = Modifier.size(21.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(SnapYellow))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SNAP FX",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        color = PureWhite,
                    )
                    if (uiState.nightBoostEnabled) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("NIGHT", style = MaterialTheme.typography.labelSmall, color = SnapYellow)
                    } else if (uiState.capabilities.maxMegapixels > 0f) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${uiState.capabilities.maxMegapixels.toInt()}MP", style = MaterialTheme.typography.labelSmall, color = SnapYellow)
                    }
                }
            }

            // Right top: Settings shortcut
            GlassIconButton(
                onClick = onOpenSettings,
                contentDescription = stringResource(R.string.cd_camera_settings),
                testTag = "settings_button",
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_camera_settings), modifier = Modifier.size(21.dp))
            }
        }

        // 12. SNAPCHAT-STYLE VERTICAL RIGHT-SIDE CAPSULE TOOLBAR
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 66.dp, end = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.46f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RailIconButton(
                icon = Icons.Rounded.Cameraswitch,
                label = "Flip",
                active = false,
                testTag = "rail_flip_camera",
                onClick = { viewModel.switchCamera() },
            )
            RailIconButton(
                icon = when (uiState.flashMode) {
                    FlashPreference.ON -> Icons.Rounded.FlashOn
                    FlashPreference.OFF -> Icons.Rounded.FlashOff
                    FlashPreference.AUTO -> Icons.Rounded.FlashAuto
                },
                label = if (uiState.isFrontCamera && uiState.flashMode == FlashPreference.ON) "Ring" else uiState.flashMode.label,
                active = uiState.flashMode == FlashPreference.ON,
                testTag = "rail_flash_button",
                onClick = { viewModel.cycleFlash() },
            )
            RailIconButton(
                icon = Icons.Rounded.Timer,
                label = uiState.timerMode.label,
                active = uiState.timerMode != TimerMode.OFF,
                testTag = "rail_timer_button",
                onClick = { viewModel.cycleTimerMode() },
            )
            RailIconButton(
                icon = Icons.Rounded.DarkMode,
                label = "Night",
                active = uiState.nightBoostEnabled,
                testTag = "rail_night_boost",
                onClick = { viewModel.toggleNightBoost() },
            )

            AnimatedVisibility(visible = uiState.showMoreToolsRail) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RailIconButton(
                        icon = Icons.Rounded.AspectRatio,
                        label = uiState.captureAspect.label,
                        active = uiState.captureAspect != CaptureAspect.FULL,
                        testTag = "rail_aspect_ratio",
                        onClick = { viewModel.cycleCaptureAspect() },
                    )
                    RailIconButton(
                        icon = Icons.Outlined.GridOn,
                        label = "Grid",
                        active = uiState.settings.gridMode != GridMode.OFF,
                        testTag = "rail_grid_button",
                        onClick = { viewModel.cycleGridMode() },
                    )
                    RailIconButton(
                        icon = Icons.Rounded.FilterNone,
                        label = if (uiState.multiSnapMode) "${uiState.multiSnapUris.size}/4" else "Multi",
                        active = uiState.multiSnapMode,
                        testTag = "rail_multi_snap",
                        onClick = { viewModel.toggleMultiSnapMode() },
                    )
                    RailIconButton(
                        icon = Icons.Outlined.Tune,
                        label = "Pro",
                        active = uiState.showProControls,
                        testTag = "rail_pro_controls",
                        onClick = { viewModel.toggleProControls() },
                    )
                    RailIconButton(
                        icon = Icons.Outlined.AutoAwesome,
                        label = "8K AI",
                        active = true,
                        testTag = "rail_8k_upscaler",
                        onClick = { onOpenUpscaler(uiState.lastCapturedUri) },
                    )
                }
            }

            IconButton(
                onClick = { viewModel.toggleMoreToolsRail() },
                modifier = Modifier.testTag("rail_expand_toggle"),
            ) {
                Icon(
                    imageVector = if (uiState.showMoreToolsRail) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle camera tools",
                    tint = PureWhite,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Pro EV & White Balance Drawer
        AnimatedVisibility(
            visible = uiState.showProControls,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 66.dp, start = 12.dp, end = 78.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (uiState.capabilities.maxExposureIndex > uiState.capabilities.minExposureIndex) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Exposure (EV)", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Text(
                                text = String.format(Locale.US, "%+.1f", uiState.exposureIndex * uiState.capabilities.exposureStep),
                                style = MaterialTheme.typography.labelMedium,
                                color = SnapYellow,
                            )
                        }
                        Slider(
                            value = uiState.exposureIndex.toFloat(),
                            onValueChange = { viewModel.setExposure(it.toInt()) },
                            valueRange = uiState.capabilities.minExposureIndex.toFloat()..uiState.capabilities.maxExposureIndex.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = SnapYellow, activeTrackColor = SnapYellow),
                        )
                    }
                    if (uiState.capabilities.supportedWhiteBalanceModes.size > 1) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(uiState.capabilities.supportedWhiteBalanceModes) { wb ->
                                val selected = wb == uiState.whiteBalanceMode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) SnapYellow else Color.White.copy(alpha = 0.12f))
                                        .clickable { viewModel.setWhiteBalance(wb) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(wb.label, style = MaterialTheme.typography.labelSmall, color = if (selected) ObsidianBlack else PureWhite)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Status Toast / Face Tracking hint
        AnimatedVisibility(
            visible = uiState.statusMessage != null || uiState.errorMessage != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, SnapYellow.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = uiState.errorMessage ?: uiState.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                )
            }
        }

        // 13. Post-Capture Quick Snap Bar (Snapchat style: Edit / Draw / 8K AI / Share!)
        AnimatedVisibility(
            visible = uiState.showPostCaptureBanner && uiState.lastCapturedUri != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            val uri = uiState.lastCapturedUri!!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.85f))
                    .border(1.dp, SnapYellow.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Captured snap",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                IconButton(onClick = { viewModel.dismissPostCaptureBanner(); onOpenEditor(uri) }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit or Draw", tint = PureWhite)
                }
                IconButton(onClick = { viewModel.dismissPostCaptureBanner(); onOpenUpscaler(uri) }) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = "8K AI", tint = SnapYellow)
                }
                IconButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Snap"))
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = PureWhite)
                }
                IconButton(onClick = { viewModel.dismissPostCaptureBanner() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = PureWhite.copy(alpha = 0.7f))
                }
            }
        }

        // 14. Bottom Dock (Multi-Snap Strip + Zoom + Filter Intensity + Categories + Carousel + Shutter Row)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Multi-Snap Thumbnail Strip
            AnimatedVisibility(visible = uiState.multiSnapMode && uiState.multiSnapUris.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    uiState.multiSnapUris.forEach { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Multi-snap shot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, SnapYellow, RoundedCornerShape(8.dp))
                                .clickable { onOpenEditor(uri) },
                        )
                    }
                    IconButton(onClick = onOpenCollage) {
                        Icon(Icons.Rounded.GridView, contentDescription = "Make Collage", tint = SnapYellow)
                    }
                    IconButton(onClick = { viewModel.clearMultiSnap() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = PureWhite)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Zoom Quick Pills
            if (uiState.capabilities.maxZoom > 1.2f) {
                val presets = remember(uiState.capabilities.minZoom, uiState.capabilities.maxZoom) {
                    buildList {
                        if (uiState.capabilities.minZoom < 0.8f) add(uiState.capabilities.minZoom)
                        add(1f)
                        if (uiState.capabilities.maxZoom >= 2f) add(2f)
                        if (uiState.capabilities.maxZoom >= 4f) add(4f)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    presets.forEach { z ->
                        val active = kotlin.math.abs(uiState.zoomRatio - z) < 0.25f
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) SnapYellow else Color.Transparent)
                                .clickable { viewModel.setZoom(z) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, if (z % 1f == 0f) "%.0f×" else "%.1f×", z),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) ObsidianBlack else PureWhite,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Filter Intensity Slider
            AnimatedVisibility(visible = uiState.showFiltersPanel && uiState.selectedFilter.id != FilterCatalog.original.id) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Text(uiState.selectedFilter.name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SnapYellow)
                    Slider(
                        value = uiState.filterIntensity,
                        onValueChange = { viewModel.setFilterIntensity(it) },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp).height(28.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = SnapYellow,
                            activeTrackColor = SnapYellow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                        ),
                    )
                    Text("${(uiState.filterIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
            }

            // Filter Categories + Real Image Thumbnail Carousel
            AnimatedVisibility(visible = uiState.showFiltersPanel && !showFiltersGridSheet) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilterCategoryTabs(
                        selectedCategory = uiState.selectedCategory,
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onOpenGridDrawer = { showFiltersGridSheet = true },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FilterCarousel(
                        filters = filters,
                        selectedFilter = uiState.selectedFilter,
                        onSelectFilter = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectFilter(it)
                        },
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Bottom Shutter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Gallery preview button
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(2.dp, PureWhite.copy(alpha = 0.78f), RoundedCornerShape(14.dp))
                        .clickable { onOpenGallery() }
                        .testTag("gallery_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (uiState.lastCapturedUri != null) {
                        AsyncImage(
                            model = uiState.lastCapturedUri,
                            contentDescription = stringResource(R.string.cd_gallery_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(Icons.Outlined.Collections, contentDescription = stringResource(R.string.cd_gallery_preview), tint = PureWhite, modifier = Modifier.size(24.dp))
                    }
                }

                // Collage shortcut
                GlassIconButton(
                    onClick = onOpenCollage,
                    contentDescription = "Collage Maker",
                    testTag = "camera_collage_button",
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Collage", modifier = Modifier.size(22.dp))
                }

                // Oversized Circular Shutter Button (supports timer countdown cancel!)
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(shutterScale)
                        .clip(CircleShape)
                        .border(
                            width = 5.dp,
                            color = if (uiState.selectedFilter.id != FilterCatalog.original.id || uiState.timerMode != TimerMode.OFF) SnapYellow else PureWhite,
                            shape = CircleShape,
                        )
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(if (uiState.isCapturing || uiState.countdownSeconds > 0) SnapYellow else PureWhite)
                        .clickable(enabled = !uiState.isCapturing) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.captureWithTimerOrImmediate()
                        }
                        .testTag("shutter_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        uiState.isCapturing -> CircularProgressIndicator(color = ObsidianBlack, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                        uiState.countdownSeconds > 0 -> Icon(Icons.Rounded.Close, contentDescription = "Cancel timer", tint = ObsidianBlack, modifier = Modifier.size(30.dp))
                    }
                }

                // Toggle Filters
                GlassIconButton(
                    onClick = { viewModel.toggleFiltersPanel() },
                    contentDescription = stringResource(R.string.cd_toggle_filters),
                    testTag = "toggle_filters_button",
                    tint = if (uiState.showFiltersPanel) SnapYellow else PureWhite,
                ) {
                    Icon(Icons.Rounded.FaceRetouchingNatural, contentDescription = stringResource(R.string.cd_toggle_filters), modifier = Modifier.size(24.dp))
                }

                // Switch Front/Rear Camera
                GlassIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.switchCamera()
                    },
                    contentDescription = stringResource(R.string.cd_switch_camera),
                    testTag = "switch_camera_button",
                ) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = stringResource(R.string.cd_switch_camera), modifier = Modifier.size(24.dp))
                }
            }
        }

        // 15. Expandable 3-Column Visual Face Filters Grid Overlay
        AnimatedVisibility(
            visible = showFiltersGridSheet,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FaceFiltersGridSheet(
                selectedCategory = uiState.selectedCategory,
                selectedFilter = uiState.selectedFilter,
                filters = filters,
                onSelectCategory = { viewModel.selectCategory(it) },
                onSelectFilter = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectFilter(it)
                },
                onClose = { showFiltersGridSheet = false },
            )
        }
    }
}

@Composable
private fun AspectFrameGuide(aspect: CaptureAspect) {
    val target = aspect.ratio ?: return
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val curr = w / h
        val dim = Color.Black.copy(alpha = 0.56f)
        if (curr < target) {
            val cropH = w / target
            val bar = (h - cropH) / 2f
            drawRect(dim, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(w, bar))
            drawRect(dim, topLeft = Offset(0f, h - bar), size = androidx.compose.ui.geometry.Size(w, bar))
        } else if (curr > target) {
            val cropW = h * target
            val bar = (w - cropW) / 2f
            drawRect(dim, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(bar, h))
            drawRect(dim, topLeft = Offset(w - bar, 0f), size = androidx.compose.ui.geometry.Size(bar, h))
        }
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) SnapYellow else PureWhite,
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (active) SnapYellow else PureWhite.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}

@Composable
private fun GlassIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    tint: Color = PureWhite,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.44f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint,
        ) {
            content()
        }
    }
}

@Composable
private fun CameraPermissionScreen(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onBackHome: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenUpscaler: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 420.dp)) {
            BrandLogoMark(size = 84.dp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(stringResource(R.string.camera_permission_title), style = MaterialTheme.typography.headlineMedium, color = PureWhite, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (permanentlyDenied) stringResource(R.string.camera_permission_denied_permanently) else stringResource(R.string.camera_permission_body),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(SnapYellow.copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SnapYellow, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.privacy_badge), style = MaterialTheme.typography.labelMedium, color = SnapYellow)
            }
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = if (permanentlyDenied) onOpenAppSettings else onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = SnapYellow, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("grant_camera_permission_button"),
            ) {
                Icon(if (permanentlyDenied) Icons.Rounded.Lock else Icons.Rounded.PhotoCamera, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(if (permanentlyDenied) R.string.camera_permission_settings else R.string.camera_permission_grant),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBackHome, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Home", color = PureWhite)
                }
                OutlinedButton(onClick = onOpenGallery, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Gallery", color = PureWhite)
                }
                OutlinedButton(onClick = onOpenUpscaler, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("8K AI", color = SnapYellow)
                }
            }
        }
    }
}
