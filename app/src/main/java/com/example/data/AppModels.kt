package com.example.data

import android.net.Uri
import android.util.Size

enum class FlashPreference(val label: String) {
    OFF("Off"),
    ON("On"),
    AUTO("Auto"),
}

enum class GridMode(val label: String) {
    OFF("Off"),
    THIRDS("3×3 Thirds"),
    GOLDEN("Golden"),
    CROSSHAIR("Crosshair"),
}

enum class PhotoQuality(val label: String, val jpegQuality: Int) {
    STANDARD("Standard (85%)", 85),
    HIGH("High (92%)", 92),
    MAXIMUM("Maximum (98%)", 98),
}

enum class WhiteBalanceMode(val label: String, val awbMode: Int) {
    AUTO("Auto", 1),
    INCANDESCENT("Tungsten", 2),
    FLUORESCENT("Fluorescent", 3),
    DAYLIGHT("Daylight", 5),
    CLOUDY("Cloudy", 6),
    SHADE("Shade", 8),
}

enum class TimerMode(val label: String, val seconds: Int) {
    OFF("Off", 0),
    SEC_3("3s", 3),
    SEC_10("10s", 10),
}

enum class CaptureAspect(val label: String, val ratio: Float?) {
    FULL("Full", null),
    RATIO_4_3("3:4", 3f / 4f),
    RATIO_1_1("1:1", 1f),
    RATIO_16_9("9:16", 9f / 16f),
}

data class CameraCapabilities(
    val hasBackCamera: Boolean = true,
    val hasFrontCamera: Boolean = true,
    val hasFlash: Boolean = false,
    val minZoom: Float = 1f,
    val maxZoom: Float = 4f,
    val minExposureIndex: Int = 0,
    val maxExposureIndex: Int = 0,
    val exposureStep: Float = 0.5f,
    val supportedResolutions: List<Size> = emptyList(),
    val supportedWhiteBalanceModes: List<WhiteBalanceMode> = listOf(WhiteBalanceMode.AUTO),
    val maxMegapixels: Float = 0f,
    val supportsNative8K: Boolean = false,
)

data class AppSettings(
    val photoQuality: PhotoQuality = PhotoQuality.MAXIMUM,
    val selectedResolutionWidth: Int = 0, // 0 = Auto Maximum Supported
    val selectedResolutionHeight: Int = 0,
    val flashPreference: FlashPreference = FlashPreference.AUTO,
    val gridMode: GridMode = GridMode.OFF,
    val mirrorFrontCamera: Boolean = true,
    val shutterSoundEnabled: Boolean = true,
    val saveOriginalPhoto: Boolean = false,
    val defaultFilterIntensity: Float = 1.0f,
    val darkMode: Boolean = true,
    val favoriteFilterIds: Set<String> = setOf("vivid", "cinematic", "neon_face", "golden_hour"),
)

enum class PhotoBadgeType {
    NATIVE,
    EDITED,
    AI_UPSCALED_8K,
    AI_UPSCALED_4K,
}

data class GalleryPhoto(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val dateAddedSeconds: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val mimeType: String,
    val badgeType: PhotoBadgeType,
)

data class FaceLandmarkState(
    val id: Int,
    /** Normalized [0..1] in preview view space (already mirrored if front camera mirrored). */
    val boundsLeft: Float,
    val boundsTop: Float,
    val boundsRight: Float,
    val boundsBottom: Float,
    val leftEyeX: Float,
    val leftEyeY: Float,
    val rightEyeX: Float,
    val rightEyeY: Float,
    val noseX: Float,
    val noseY: Float,
    val mouthLeftX: Float,
    val mouthLeftY: Float,
    val mouthRightX: Float,
    val mouthRightY: Float,
    val mouthBottomX: Float,
    val mouthBottomY: Float,
    val leftCheekX: Float,
    val leftCheekY: Float,
    val rightCheekX: Float,
    val rightCheekY: Float,
    val headEulerAngleZ: Float,
    val headEulerAngleY: Float,
    val smilingProbability: Float,
    val leftEyeOpenProbability: Float,
    val rightEyeOpenProbability: Float,
) {
    val centerX: Float get() = (boundsLeft + boundsRight) * 0.5f
    val centerY: Float get() = (boundsTop + boundsBottom) * 0.5f
    val width: Float get() = (boundsRight - boundsLeft).coerceAtLeast(0.01f)
    val height: Float get() = (boundsBottom - boundsTop).coerceAtLeast(0.01f)
    val mouthCenterX: Float get() = (mouthLeftX + mouthRightX) * 0.5f
    val mouthCenterY: Float get() = (mouthLeftY + mouthRightY + mouthBottomY) / 3f
}
