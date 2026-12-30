package com.example.camera

import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.FaceLandmarkState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Offline ML Kit Face Detection helper.
 * Used both as a real-time CameraX ImageAnalysis.Analyzer and on static captured Bitmaps
 * (for pixel-accurate filter baking and 8K AI Upscaler face detail preservation).
 */
class FaceTracker(
    private val isFrontCamera: () -> Boolean,
    private val isMirrorFront: () -> Boolean,
    private val onFacesDetected: (faces: List<FaceLandmarkState>, frameAspect: Float) -> Unit,
) : ImageAnalysis.Analyzer {

    private val detectorOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .enableTracking()
        .build()

    private val detector = FaceDetection.getClient(detectorOptions)
    @Volatile
    private var isProcessing = false

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || isProcessing) {
            imageProxy.close()
            return
        }

        isProcessing = true
        val rotation = imageProxy.imageInfo.rotationDegrees
        val uprightW = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
        val uprightH = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
        val aspect = uprightW.toFloat() / uprightH.coerceAtLeast(1).toFloat()
        val mirror = isFrontCamera() && isMirrorFront()

        val input = InputImage.fromMediaImage(mediaImage, rotation)
        detector.process(input)
            .addOnSuccessListener { faces ->
                val mapped = faces.map { mapFace(it, uprightW.toFloat(), uprightH.toFloat(), mirror) }
                onFacesDetected(mapped, aspect)
            }
            .addOnFailureListener {
                onFacesDetected(emptyList(), aspect)
            }
            .addOnCompleteListener {
                isProcessing = false
                imageProxy.close()
            }
    }

    fun close() {
        runCatching { detector.close() }
    }

    companion object {
        suspend fun detectInBitmap(bitmap: Bitmap, accurate: Boolean = true): List<FaceLandmarkState> =
            suspendCancellableCoroutine { cont ->
                val opts = FaceDetectorOptions.Builder()
                    .setPerformanceMode(
                        if (accurate) FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE
                        else FaceDetectorOptions.PERFORMANCE_MODE_FAST
                    )
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                    .build()
                val det = FaceDetection.getClient(opts)
                val input = InputImage.fromBitmap(bitmap, 0)
                det.process(input)
                    .addOnSuccessListener { faces ->
                        val mapped = faces.map {
                            mapFace(it, bitmap.width.toFloat(), bitmap.height.toFloat(), mirrorX = false)
                        }
                        det.close()
                        if (cont.isActive) cont.resume(mapped)
                    }
                    .addOnFailureListener {
                        det.close()
                        if (cont.isActive) cont.resume(emptyList())
                    }
            }

        private fun mapFace(
            face: Face,
            imgW: Float,
            imgH: Float,
            mirrorX: Boolean,
        ): FaceLandmarkState {
            val w = imgW.coerceAtLeast(1f)
            val h = imgH.coerceAtLeast(1f)
            val b = face.boundingBox

            fun nx(px: Float): Float {
                val n = (px / w).coerceIn(0f, 1f)
                return if (mirrorX) 1f - n else n
            }
            fun ny(py: Float): Float = (py / h).coerceIn(0f, 1f)

            val rawL = b.left / w
            val rawR = b.right / w
            val left = if (mirrorX) 1f - rawR else rawL
            val right = if (mirrorX) 1f - rawL else rawR

            val cx = (b.left + b.right) * 0.5f
            val cy = (b.top + b.bottom) * 0.5f
            val bw = b.width().toFloat()
            val bh = b.height().toFloat()

            val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
            val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
            val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
            val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
            val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
            val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position
            val leftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
            val rightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position

            return FaceLandmarkState(
                id = face.trackingId ?: face.hashCode(),
                boundsLeft = left.coerceIn(0f, 1f),
                boundsTop = ny(b.top.toFloat()),
                boundsRight = right.coerceIn(0f, 1f),
                boundsBottom = ny(b.bottom.toFloat()),
                leftEyeX = nx(leftEye?.x ?: (cx - bw * 0.18f)),
                leftEyeY = ny(leftEye?.y ?: (cy - bh * 0.12f)),
                rightEyeX = nx(rightEye?.x ?: (cx + bw * 0.18f)),
                rightEyeY = ny(rightEye?.y ?: (cy - bh * 0.12f)),
                noseX = nx(nose?.x ?: cx),
                noseY = ny(nose?.y ?: (cy + bh * 0.06f)),
                mouthLeftX = nx(mouthLeft?.x ?: (cx - bw * 0.16f)),
                mouthLeftY = ny(mouthLeft?.y ?: (cy + bh * 0.24f)),
                mouthRightX = nx(mouthRight?.x ?: (cx + bw * 0.16f)),
                mouthRightY = ny(mouthRight?.y ?: (cy + bh * 0.24f)),
                mouthBottomX = nx(mouthBottom?.x ?: cx),
                mouthBottomY = ny(mouthBottom?.y ?: (cy + bh * 0.30f)),
                leftCheekX = nx(leftCheek?.x ?: (cx - bw * 0.26f)),
                leftCheekY = ny(leftCheek?.y ?: (cy + bh * 0.10f)),
                rightCheekX = nx(rightCheek?.x ?: (cx + bw * 0.26f)),
                rightCheekY = ny(rightCheek?.y ?: (cy + bh * 0.10f)),
                headEulerAngleZ = if (mirrorX) face.headEulerAngleZ else -face.headEulerAngleZ,
                headEulerAngleY = if (mirrorX) -face.headEulerAngleY else face.headEulerAngleY,
                smilingProbability = face.smilingProbability ?: 0f,
                leftEyeOpenProbability = face.leftEyeOpenProbability ?: 1f,
                rightEyeOpenProbability = face.rightEyeOpenProbability ?: 1f,
            )
        }
    }
}
