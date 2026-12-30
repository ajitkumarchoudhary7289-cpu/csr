package com.example.filters

import androidx.compose.ui.graphics.Color

enum class FilterCategory(val displayName: String) {
    ALL("All"),
    FUNNY("Funny"),
    ANIMAL("Animal"),
    CREATIVE("Creative"),
    BEAUTY("Beauty"),
    MOOD("Mood"),
}

enum class WarpMode(val shaderId: Int) {
    NONE(0),
    BIG_EYES(1),
    TINY_MOUTH(2),
    BIG_MOUTH(3),
    FUNNY_FACE_WAVE(4),
    WIDE_FACE(5),
    SMALL_FACE(6),
    FUNNY_SMILE(7),
    ALIEN_FACE(8),
    BABY_FACE(9),
    FISHEYE(10),
    SWIRL(11),
    CARTOON_PUFF(12),
    CRYING_SAD(13),
    ANGRY_FIERCE(14),
    LIQUID_WARP(15),
}

enum class FxStyle(val shaderId: Int) {
    NONE(0),
    CARTOON_COMIC(1),
    NEON_GLOW(2),
    PIXELATE(3),
    RAINBOW(4),
    THERMAL(5),
    HOLOGRAM(6),
    MATRIX(7),
    SKETCH(8),
    CYBER_SPLIT(9),
    SOFT_GLOW(10),
    ROBOT_METAL(11),
    FANTASY_AURA(12),
    NOIR_GRAIN(13),
    GLITCH_RGB(14),
}

enum class ArOverlayType {
    NONE,
    BIG_EYES_SPARKLE,
    FUNNY_GLASSES,
    ALIEN_ANTENNA,
    BABY_BLUSH,
    CARTOON_POP,
    LION_MANE,
    TIGER_STRIPES,
    CAT_EARS,
    DOG_EARS_TONGUE,
    RABBIT_EARS,
    BEAR_EARS,
    PANDA_MASK,
    FOX_MASK,
    KOALA_EARS,
    DEVIL_HORNS,
    NEON_SHADES,
    CYBER_HUD,
    ROBOT_VISOR,
    FANTASY_CROWN,
    COMIC_BURST,
    RAINBOW_ARC,
    GLOW_HALO,
    HEART_CROWN,
    STAR_CROWN,
    GOLDEN_FLARE,
    GLITTER_SPARKLE,
    CRYING_TEARS,
    ANGRY_BROWS_STEAM,
}

data class ColorGrade(
    val brightness: Float = 0f,     // -0.4..0.4
    val contrast: Float = 1f,       // 0.5..2.0
    val saturation: Float = 1f,     // 0.0..2.5
    val warmth: Float = 0f,         // -1.0 (cool) .. 1.0 (warm)
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val fade: Float = 0f,           // 0..0.4 matte lift
    val vignette: Float = 0f,       // 0..0.85
    val sepia: Float = 0f,          // 0..1.0
)

data class SnapFilter(
    val id: String,
    val name: String,
    val shortBadge: String,
    val category: FilterCategory,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val warpMode: WarpMode = WarpMode.NONE,
    val warpStrength: Float = 0.65f,
    val fxStyle: FxStyle = FxStyle.NONE,
    val colorGrade: ColorGrade = ColorGrade(),
    val arOverlay: ArOverlayType = ArOverlayType.NONE,
    val requiresFaceHint: Boolean = false,
)
