package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.data.CameraCapabilities
import com.example.data.FlashPreference
import com.example.data.WhiteBalanceMode
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Production CameraX + Camera2 Interop controller.
 * Dynamically queries supported resolutions, zoom bounds, exposure range, flash,
 * and white balance modes strictly from real hardware characteristics.
 */
class CameraEngine(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var preview: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null

    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val captureExecutor = Executors.newSingleThreadExecutor()

    private var activeSurfaceProvider: Preview.SurfaceProvider? = null

    fun setSurfaceProvider(provider: Preview.SurfaceProvider?) {
        activeSurfaceProvider = provider
        if (provider != null) {
            preview?.surfaceProvider = provider
        }
    }

    fun unbind() {
        activeSurfaceProvider = null
        val oldPreview = preview
        preview = null
        imageCapture = null
        imageAnalysis = null
        camera = null
        // Always unbind before clearing surfaceProvider so CameraX doesn't evaluate a 0-surface SessionConfig.
        runCatching { cameraProvider?.unbindAll() }
        oldPreview?.surfaceProvider = null
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        useFrontCamera: Boolean,
        flashPreference: FlashPreference,
        preferredResolution: Size?,
        jpegQuality: Int,
        analyzer: ImageAnalysis.Analyzer,
        onCapabilitiesReady: (CameraCapabilities) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (activeSurfaceProvider == null) return
        if (lifecycleOwner.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.DESTROYED) {
            return
        }

        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                if (lifecycleOwner.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.DESTROYED) {
                    return@addListener
                }
                val currentProvider = activeSurfaceProvider ?: return@addListener
                val provider = future.get()
                cameraProvider = provider

                val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                if (!hasBack && !hasFront) {
                    onError("No camera hardware detected")
                    return@addListener
                }

                val selector = when {
                    useFrontCamera && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    !useFrontCamera && hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    else -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                val previewResSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 960),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        )
                    )
                    .build()

                val newPreview = Preview.Builder()
                    .setResolutionSelector(previewResSelector)
                    .build()
                    .also { p ->
                        p.surfaceProvider = currentProvider
                    }

                val captureResBuilder = ResolutionSelector.Builder()
                if (preferredResolution != null && preferredResolution.width > 0 && preferredResolution.height > 0) {
                    captureResBuilder.setResolutionStrategy(
                        ResolutionStrategy(
                            preferredResolution,
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        )
                    )
                } else {
                    captureResBuilder.setResolutionStrategy(
                        ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY
                    )
                }

                val newCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setJpegQuality(jpegQuality.coerceIn(50, 100))
                    .setFlashMode(flashToCameraX(flashPreference))
                    .setResolutionSelector(captureResBuilder.build())
                    .build()

                val newAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                                )
                            )
                            .build()
                    )
                    .build()
                    .also { it.setAnalyzer(analysisExecutor, analyzer) }

                val oldPreview = preview
                provider.unbindAll()
                oldPreview?.surfaceProvider = null

                val boundCamera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    newPreview,
                    newCapture,
                    newAnalysis,
                )

                camera = boundCamera
                preview = newPreview
                imageCapture = newCapture
                imageAnalysis = newAnalysis

                val caps = readCapabilities(boundCamera, hasBack, hasFront)
                onCapabilitiesReady(caps)
            } catch (e: Exception) {
                onError(e.message ?: "Unable to start camera")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun readCapabilities(cam: Camera, hasBack: Boolean, hasFront: Boolean): CameraCapabilities {
        val zoom = cam.cameraInfo.zoomState.value
        val exp = cam.cameraInfo.exposureState
        val hasFlash = cam.cameraInfo.hasFlashUnit()

        val c2Info = runCatching { Camera2CameraInfo.from(cam.cameraInfo) }.getOrNull()
        val rawSizes: Array<Size> = runCatching {
            val map = c2Info?.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            map?.getOutputSizes(ImageFormat.JPEG) ?: emptyArray()
        }.getOrDefault(emptyArray())

        val sortedRes = rawSizes
            .filter { it.width >= 640 && it.height >= 480 }
            .sortedByDescending { it.width.toLong() * it.height.toLong() }
            .distinctBy { "${it.width}x${it.height}" }
            .take(8)

        val maxRes = sortedRes.firstOrNull()
        val maxMp = if (maxRes != null) (maxRes.width.toLong() * maxRes.height.toLong()) / 1_000_000f else 0f
        val native8k = sortedRes.any { maxOf(it.width, it.height) >= 7680 }

        val supportedAwbInts = runCatching {
            c2Info?.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES) ?: intArrayOf(1)
        }.getOrDefault(intArrayOf(1))

        val wbModes = WhiteBalanceMode.entries.filter { supportedAwbInts.contains(it.awbMode) }
            .ifEmpty { listOf(WhiteBalanceMode.AUTO) }

        return CameraCapabilities(
            hasBackCamera = hasBack,
            hasFrontCamera = hasFront,
            hasFlash = hasFlash,
            minZoom = zoom?.minZoomRatio ?: 1f,
            maxZoom = (zoom?.maxZoomRatio ?: 4f).coerceAtLeast(1f),
            minExposureIndex = exp.exposureCompensationRange.lower,
            maxExposureIndex = exp.exposureCompensationRange.upper,
            exposureStep = exp.exposureCompensationStep.toFloat(),
            supportedResolutions = sortedRes,
            supportedWhiteBalanceModes = wbModes,
            maxMegapixels = maxMp,
            supportsNative8K = native8k,
        )
    }

    fun setZoomRatio(ratio: Float) {
        val z = camera?.cameraInfo?.zoomState?.value ?: return
        val clamped = ratio.coerceIn(z.minZoomRatio, z.maxZoomRatio)
        camera?.cameraControl?.setZoomRatio(clamped)
    }

    fun setFlashMode(flash: FlashPreference) {
        imageCapture?.flashMode = flashToCameraX(flash)
    }

    fun setExposureIndex(index: Int) {
        val exp = camera?.cameraInfo?.exposureState ?: return
        if (!exp.isExposureCompensationSupported) return
        val clamped = index.coerceIn(exp.exposureCompensationRange.lower, exp.exposureCompensationRange.upper)
        camera?.cameraControl?.setExposureCompensationIndex(clamped)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun setWhiteBalance(mode: WhiteBalanceMode) {
        val cam = camera ?: return
        runCatching {
            val ctrl = Camera2CameraControl.from(cam.cameraControl)
            val opts = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, mode.awbMode)
                .build()
            ctrl.setCaptureRequestOptions(opts)
        }
    }

    fun triggerFocus(normalizedX: Float, normalizedY: Float) {
        val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
        val point = factory.createPoint(normalizedX.coerceIn(0f, 1f), normalizedY.coerceIn(0f, 1f))
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    data class CapturedFrame(
        val bitmap: Bitmap,
        val rawJpegBytes: ByteArray,
    )

    suspend fun capturePhoto(mirrorHorizontal: Boolean): CapturedFrame? =
        suspendCancellableCoroutine { cont ->
            val cap = imageCapture
            if (cap == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            cap.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        try {
                            val bytes = imageProxyToJpegBytes(image)
                            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            val rot = image.imageInfo.rotationDegrees
                            val transformed = if (rawBitmap != null) {
                                rotateAndMirror(rawBitmap, rot.toFloat(), mirrorHorizontal)
                            } else null
                            image.close()

                            if (transformed != null && cont.isActive) {
                                cont.resume(CapturedFrame(transformed, bytes))
                            } else if (cont.isActive) {
                                cont.resume(null)
                            }
                        } catch (_: Exception) {
                            image.close()
                            if (cont.isActive) cont.resume(null)
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (cont.isActive) cont.resume(null)
                    }
                },
            )
        }

    private fun imageProxyToJpegBytes(image: ImageProxy): ByteArray {
        val buffer: ByteBuffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return bytes
    }

    private fun rotateAndMirror(src: Bitmap, degrees: Float, mirrorX: Boolean): Bitmap {
        if (degrees == 0f && !mirrorX) return src
        val matrix = Matrix()
        if (degrees != 0f) matrix.postRotate(degrees)
        if (mirrorX) matrix.postScale(-1f, 1f)
        val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        if (out !== src) src.recycle()
        return out
    }

    private fun flashToCameraX(flash: FlashPreference): Int = when (flash) {
        FlashPreference.ON -> ImageCapture.FLASH_MODE_ON
        FlashPreference.OFF -> ImageCapture.FLASH_MODE_OFF
        FlashPreference.AUTO -> ImageCapture.FLASH_MODE_AUTO
    }

    fun release() {
        unbind()
        analysisExecutor.shutdown()
        captureExecutor.shutdown()
    }
}
