package com.example.ui.components

import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class StickerCategory(val label: String) {
    ALL("All"),
    VECTOR("Vector"),
    FACES("Faces"),
    LOVE("Love"),
    VIBES("Vibes"),
    BADGES("Badges"),
}

enum class StickerRenderKind {
    VECTOR_STARBURST,
    VECTOR_HEART_GLOW,
    VECTOR_CROWN,
    VECTOR_LIGHTNING,
    VECTOR_SUNGLASSES,
    VECTOR_SPARKLES,
    VECTOR_CAT_EARS,
    VECTOR_BOW,
    VECTOR_RAINBOW,
    BADGE,
    EMOJI,
}

data class StickerPreset(
    val id: String,
    val label: String,
    val category: StickerCategory,
    val kind: StickerRenderKind,
    val text: String = "",
    val primaryColor: Int = AndroidColor.parseColor("#FFFC00"),
    val secondaryColor: Int = AndroidColor.parseColor("#FF4FA3"),
)

object StickerCatalog {
    val all: List<StickerPreset> = listOf(
        // Crisp custom vector graphics (always sharp at any resolution, no font dependencies)
        StickerPreset(
            id = "vec_crown",
            label = "Crown",
            category = StickerCategory.VECTOR,
            kind = StickerRenderKind.VECTOR_CROWN,
            primaryColor = AndroidColor.parseColor("#FFD166"),
            secondaryColor = AndroidColor.parseColor("#FF8C42"),
        ),
        StickerPreset(
            id = "vec_heart_glow",
            label = "Glow Heart",
            category = StickerCategory.LOVE,
            kind = StickerRenderKind.VECTOR_HEART_GLOW,
            primaryColor = AndroidColor.parseColor("#FF4FA3"),
            secondaryColor = AndroidColor.parseColor("#FF1744"),
        ),
        StickerPreset(
            id = "vec_sparkles",
            label = "Sparkles",
            category = StickerCategory.VECTOR,
            kind = StickerRenderKind.VECTOR_SPARKLES,
            primaryColor = AndroidColor.parseColor("#FFFC00"),
            secondaryColor = AndroidColor.parseColor("#FFFFFF"),
        ),
        StickerPreset(
            id = "vec_shades",
            label = "Shades",
            category = StickerCategory.FACES,
            kind = StickerRenderKind.VECTOR_SUNGLASSES,
            primaryColor = AndroidColor.parseColor("#111827"),
            secondaryColor = AndroidColor.parseColor("#2EE6FF"),
        ),
        StickerPreset(
            id = "vec_cat_ears",
            label = "Cat Ears",
            category = StickerCategory.FACES,
            kind = StickerRenderKind.VECTOR_CAT_EARS,
            primaryColor = AndroidColor.parseColor("#FF80B5"),
            secondaryColor = AndroidColor.parseColor("#FFF8FA"),
        ),
        StickerPreset(
            id = "vec_bow",
            label = "Neon Bow",
            category = StickerCategory.LOVE,
            kind = StickerRenderKind.VECTOR_BOW,
            primaryColor = AndroidColor.parseColor("#FF4FA3"),
            secondaryColor = AndroidColor.parseColor("#A855F7"),
        ),
        StickerPreset(
            id = "vec_bolt",
            label = "Bolt",
            category = StickerCategory.VIBES,
            kind = StickerRenderKind.VECTOR_LIGHTNING,
            primaryColor = AndroidColor.parseColor("#FFFC00"),
            secondaryColor = AndroidColor.parseColor("#FF7A45"),
        ),
        StickerPreset(
            id = "vec_starburst",
            label = "Starburst",
            category = StickerCategory.VECTOR,
            kind = StickerRenderKind.VECTOR_STARBURST,
            primaryColor = AndroidColor.parseColor("#2EE6FF"),
            secondaryColor = AndroidColor.parseColor("#8B5CF6"),
        ),
        StickerPreset(
            id = "vec_rainbow",
            label = "Rainbow",
            category = StickerCategory.VIBES,
            kind = StickerRenderKind.VECTOR_RAINBOW,
            primaryColor = AndroidColor.parseColor("#FF4FA3"),
            secondaryColor = AndroidColor.parseColor("#2EE6FF"),
        ),

        // Stylized stamp badges
        StickerPreset(
            id = "badge_snapfx",
            label = "SNAP FX",
            category = StickerCategory.BADGES,
            kind = StickerRenderKind.BADGE,
            text = "SNAP FX",
            primaryColor = AndroidColor.parseColor("#8B5CF6"),
            secondaryColor = AndroidColor.parseColor("#FF4FA3"),
        ),
        StickerPreset(
            id = "badge_vibes",
            label = "VIBES",
            category = StickerCategory.BADGES,
            kind = StickerRenderKind.BADGE,
            text = "VIBES",
            primaryColor = AndroidColor.parseColor("#2EE6FF"),
            secondaryColor = AndroidColor.parseColor("#2563EB"),
        ),
        StickerPreset(
            id = "badge_glow",
            label = "GLOW UP",
            category = StickerCategory.BADGES,
            kind = StickerRenderKind.BADGE,
            text = "GLOW UP",
            primaryColor = AndroidColor.parseColor("#FF7A45"),
            secondaryColor = AndroidColor.parseColor("#FF4FA3"),
        ),
        StickerPreset(
            id = "badge_100",
            label = "100%",
            category = StickerCategory.BADGES,
            kind = StickerRenderKind.BADGE,
            text = "100% REAL",
            primaryColor = AndroidColor.parseColor("#FFD166"),
            secondaryColor = AndroidColor.parseColor("#F97316"),
        ),
        StickerPreset(
            id = "badge_pro",
            label = "PRO SHOT",
            category = StickerCategory.BADGES,
            kind = StickerRenderKind.BADGE,
            text = "PRO SHOT",
            primaryColor = AndroidColor.parseColor("#111827"),
            secondaryColor = AndroidColor.parseColor("#FFFC00"),
        ),
        StickerPreset(
            id = "badge_fire",
            label = "ON FIRE",
            category = StickerCategory.BADGES,
            kind = StickerRenderKind.BADGE,
            text = "ON FIRE",
            primaryColor = AndroidColor.parseColor("#EF4444"),
            secondaryColor = AndroidColor.parseColor("#F59E0B"),
        ),

        // Expressive emoji stickers
        StickerPreset("em_laugh", "Laugh", StickerCategory.FACES, StickerRenderKind.EMOJI, "😂"),
        StickerPreset("em_heart_eyes", "Love Eyes", StickerCategory.FACES, StickerRenderKind.EMOJI, "😍"),
        StickerPreset("em_cool", "Cool", StickerCategory.FACES, StickerRenderKind.EMOJI, "😎"),
        StickerPreset("em_party", "Party", StickerCategory.VIBES, StickerRenderKind.EMOJI, "🥳"),
        StickerPreset("em_star_struck", "Starry", StickerCategory.FACES, StickerRenderKind.EMOJI, "🤩"),
        StickerPreset("em_cry", "Crying", StickerCategory.FACES, StickerRenderKind.EMOJI, "😭"),
        StickerPreset("em_angry", "Fierce", StickerCategory.FACES, StickerRenderKind.EMOJI, "😡"),
        StickerPreset("em_mindblown", "Whoa", StickerCategory.FACES, StickerRenderKind.EMOJI, "🤯"),
        StickerPreset("em_fire", "Fire", StickerCategory.VIBES, StickerRenderKind.EMOJI, "🔥"),
        StickerPreset("em_butterfly", "Butterfly", StickerCategory.VIBES, StickerRenderKind.EMOJI, "🦋"),
        StickerPreset("em_hearts", "Hearts", StickerCategory.LOVE, StickerRenderKind.EMOJI, "💖"),
        StickerPreset("em_rose", "Rose", StickerCategory.LOVE, StickerRenderKind.EMOJI, "🌹"),
        StickerPreset("em_kiss", "Kiss", StickerCategory.LOVE, StickerRenderKind.EMOJI, "💋"),
        StickerPreset("em_confetti", "Confetti", StickerCategory.VIBES, StickerRenderKind.EMOJI, "🎉"),
        StickerPreset("em_camera", "Camera", StickerCategory.VIBES, StickerRenderKind.EMOJI, "📸"),
        StickerPreset("em_music", "Music", StickerCategory.VIBES, StickerRenderKind.EMOJI, "🎧"),
    )

    fun forCategory(category: StickerCategory): List<StickerPreset> =
        if (category == StickerCategory.ALL) all else all.filter { it.category == category }

    fun findById(id: String): StickerPreset? = all.firstOrNull { it.id == id }
}

/**
 * Shared Android Canvas renderer used by both the live Compose overlay and full-resolution
 * JPEG export so placed stickers appear pixel-identically after saving.
 */
fun drawStickerOnAndroidCanvas(
    canvas: Canvas,
    preset: StickerPreset,
    centerX: Float,
    centerY: Float,
    baseSize: Float,
    scale: Float = 1f,
    rotationDeg: Float = 0f,
) {
    canvas.save()
    canvas.translate(centerX, centerY)
    canvas.rotate(rotationDeg)
    canvas.scale(scale, scale)

    val half = baseSize * 0.5f

    when (preset.kind) {
        StickerRenderKind.EMOJI -> {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = baseSize * 0.86f
                setShadowLayer(baseSize * 0.08f, 0f, baseSize * 0.03f, AndroidColor.argb(110, 0, 0, 0))
            }
            val baseline = -(paint.descent() + paint.ascent()) * 0.5f
            canvas.drawText(preset.text, 0f, baseline, paint)
        }

        StickerRenderKind.BADGE -> {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = baseSize * 0.28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
                color = AndroidColor.WHITE
            }
            val textW = paint.measureText(preset.text)
            val padX = baseSize * 0.2f
            val pillW = (textW + padX * 2f).coerceAtLeast(baseSize * 0.96f)
            val pillH = baseSize * 0.52f
            val rect = RectF(-pillW * 0.5f, -pillH * 0.5f, pillW * 0.5f, pillH * 0.5f)
            val radius = pillH * 0.45f

            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    preset.primaryColor, preset.secondaryColor, Shader.TileMode.CLAMP,
                )
                setShadowLayer(baseSize * 0.1f, 0f, baseSize * 0.04f, AndroidColor.argb(140, 0, 0, 0))
            }
            canvas.drawRoundRect(rect, radius, radius, bg)

            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.038f).coerceAtLeast(2f)
                color = if (preset.primaryColor == AndroidColor.parseColor("#111827")) preset.secondaryColor else AndroidColor.WHITE
            }
            canvas.drawRoundRect(rect, radius, radius, stroke)

            if (preset.primaryColor == AndroidColor.parseColor("#111827")) {
                paint.color = preset.secondaryColor
            }
            val baseline = -(paint.descent() + paint.ascent()) * 0.5f
            canvas.drawText(preset.text, 0f, baseline, paint)
        }

        StickerRenderKind.VECTOR_CROWN -> {
            val path = Path().apply {
                moveTo(-half * 0.82f, half * 0.48f)
                lineTo(-half * 0.94f, -half * 0.35f)
                lineTo(-half * 0.40f, half * 0.04f)
                lineTo(0f, -half * 0.62f)
                lineTo(half * 0.40f, half * 0.04f)
                lineTo(half * 0.94f, -half * 0.35f)
                lineTo(half * 0.82f, half * 0.48f)
                close()
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, -half * 0.6f, 0f, half * 0.5f, preset.primaryColor, preset.secondaryColor, Shader.TileMode.CLAMP)
                setShadowLayer(baseSize * 0.09f, 0f, baseSize * 0.04f, AndroidColor.argb(130, 0, 0, 0))
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.045f).coerceAtLeast(2f)
                color = AndroidColor.WHITE
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)

            val band = RectF(-half * 0.82f, half * 0.28f, half * 0.82f, half * 0.54f)
            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#B45309") }
            canvas.drawRoundRect(band, half * 0.1f, half * 0.1f, bandPaint)

            val gem = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#2EE6FF") }
            canvas.drawCircle(0f, half * 0.41f, half * 0.085f, gem)
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FFF8DC") }
            canvas.drawCircle(-half * 0.94f, -half * 0.36f, half * 0.1f, dot)
            canvas.drawCircle(0f, -half * 0.64f, half * 0.12f, dot)
            canvas.drawCircle(half * 0.94f, -half * 0.36f, half * 0.1f, dot)
        }

        StickerRenderKind.VECTOR_HEART_GLOW -> {
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(110, 255, 79, 163)
            }
            canvas.drawCircle(0f, 0f, half * 0.92f, glow)
            val path = Path().apply {
                moveTo(0f, half * 0.72f)
                cubicTo(-half * 1.15f, half * 0.05f, -half * 0.92f, -half * 0.85f, 0f, -half * 0.25f)
                cubicTo(half * 0.92f, -half * 0.85f, half * 1.15f, half * 0.05f, 0f, half * 0.72f)
                close()
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(-half * 0.5f, -half * 0.6f, half * 0.5f, half * 0.7f, preset.primaryColor, preset.secondaryColor, Shader.TileMode.CLAMP)
                setShadowLayer(baseSize * 0.1f, 0f, 0f, AndroidColor.argb(180, 255, 79, 163))
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.045f).coerceAtLeast(2f)
                color = AndroidColor.WHITE
            }
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
            val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(190, 255, 255, 255) }
            canvas.drawOval(RectF(-half * 0.5f, -half * 0.42f, -half * 0.18f, -half * 0.16f), shine)
        }

        StickerRenderKind.VECTOR_SPARKLES -> {
            drawFourPointStar(canvas, -half * 0.2f, -half * 0.08f, half * 0.65f, preset.primaryColor)
            drawFourPointStar(canvas, half * 0.45f, -half * 0.42f, half * 0.34f, preset.secondaryColor)
            drawFourPointStar(canvas, half * 0.38f, half * 0.44f, half * 0.28f, preset.primaryColor)
        }

        StickerRenderKind.VECTOR_LIGHTNING -> {
            val path = Path().apply {
                moveTo(half * 0.14f, -half * 0.88f)
                lineTo(-half * 0.56f, half * 0.08f)
                lineTo(-half * 0.04f, half * 0.08f)
                lineTo(-half * 0.22f, half * 0.88f)
                lineTo(half * 0.58f, -half * 0.14f)
                lineTo(half * 0.06f, -half * 0.14f)
                close()
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, -half, 0f, half, preset.primaryColor, preset.secondaryColor, Shader.TileMode.CLAMP)
                setShadowLayer(baseSize * 0.1f, 0f, baseSize * 0.03f, AndroidColor.argb(150, 0, 0, 0))
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.045f).coerceAtLeast(2f)
                color = AndroidColor.WHITE
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
        }

        StickerRenderKind.VECTOR_SUNGLASSES -> {
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = preset.primaryColor
                setShadowLayer(baseSize * 0.08f, 0f, baseSize * 0.04f, AndroidColor.argb(140, 0, 0, 0))
            }
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.04f).coerceAtLeast(2f)
                color = preset.secondaryColor
            }
            val leftLens = RectF(-half * 0.96f, -half * 0.30f, -half * 0.08f, half * 0.34f)
            val rightLens = RectF(half * 0.08f, -half * 0.30f, half * 0.96f, half * 0.34f)
            canvas.drawRoundRect(leftLens, half * 0.22f, half * 0.22f, framePaint)
            canvas.drawRoundRect(rightLens, half * 0.22f, half * 0.22f, framePaint)
            canvas.drawRoundRect(leftLens, half * 0.22f, half * 0.22f, rimPaint)
            canvas.drawRoundRect(rightLens, half * 0.22f, half * 0.22f, rimPaint)

            val bridge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = preset.secondaryColor
                strokeWidth = (baseSize * 0.07f).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(-half * 0.1f, -half * 0.08f, half * 0.1f, -half * 0.08f, bridge)

            val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(180, 255, 255, 255)
                strokeWidth = (baseSize * 0.06f).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(-half * 0.72f, -half * 0.16f, -half * 0.48f, half * 0.14f, shine)
            canvas.drawLine(half * 0.32f, -half * 0.16f, half * 0.56f, half * 0.14f, shine)
        }

        StickerRenderKind.VECTOR_CAT_EARS -> {
            drawSingleCatEar(canvas, -half * 0.5f, half * 0.05f, half * 0.48f, -12f, preset.secondaryColor, preset.primaryColor)
            drawSingleCatEar(canvas, half * 0.5f, half * 0.05f, half * 0.48f, 12f, preset.secondaryColor, preset.primaryColor)
        }

        StickerRenderKind.VECTOR_BOW -> {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(-half, 0f, half, 0f, preset.primaryColor, preset.secondaryColor, Shader.TileMode.CLAMP)
                setShadowLayer(baseSize * 0.09f, 0f, baseSize * 0.04f, AndroidColor.argb(130, 0, 0, 0))
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.04f).coerceAtLeast(2f)
                color = AndroidColor.WHITE
                strokeJoin = Paint.Join.ROUND
            }
            val leftWing = Path().apply {
                moveTo(0f, 0f)
                lineTo(-half * 0.90f, -half * 0.46f)
                quadTo(-half * 1.05f, 0f, -half * 0.88f, half * 0.46f)
                close()
            }
            val rightWing = Path().apply {
                moveTo(0f, 0f)
                lineTo(half * 0.90f, -half * 0.46f)
                quadTo(half * 1.05f, 0f, half * 0.88f, half * 0.46f)
                close()
            }
            canvas.drawPath(leftWing, fill)
            canvas.drawPath(rightWing, fill)
            canvas.drawPath(leftWing, stroke)
            canvas.drawPath(rightWing, stroke)
            val knot = RectF(-half * 0.22f, -half * 0.22f, half * 0.22f, half * 0.22f)
            canvas.drawRoundRect(knot, half * 0.1f, half * 0.1f, fill)
            canvas.drawRoundRect(knot, half * 0.1f, half * 0.1f, stroke)
        }

        StickerRenderKind.VECTOR_STARBURST -> {
            val points = 12
            val path = Path()
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) half * 0.92f else half * 0.46f
                val angle = (i * PI / points) - PI / 2
                val px = (cos(angle) * r).toFloat()
                val py = (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(-half, -half, half, half, preset.primaryColor, preset.secondaryColor, Shader.TileMode.CLAMP)
                setShadowLayer(baseSize * 0.08f, 0f, 0f, AndroidColor.argb(160, 46, 230, 255))
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseSize * 0.04f).coerceAtLeast(2f)
                color = AndroidColor.WHITE
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
        }

        StickerRenderKind.VECTOR_RAINBOW -> {
            val colors = listOf(
                AndroidColor.parseColor("#FF4FA3"),
                AndroidColor.parseColor("#FF8C42"),
                AndroidColor.parseColor("#FFFC00"),
                AndroidColor.parseColor("#22C55E"),
                AndroidColor.parseColor("#2EE6FF"),
                AndroidColor.parseColor("#8B5CF6"),
            )
            val strokeW = half * 0.14f
            colors.forEachIndexed { idx, col ->
                val radius = half * 0.88f - idx * (strokeW * 0.86f)
                if (radius > 4f) {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW
                        strokeCap = Paint.Cap.ROUND
                        color = col
                    }
                    canvas.drawArc(
                        RectF(-radius, -radius + half * 0.25f, radius, radius + half * 0.25f),
                        180f, 180f, false, p,
                    )
                }
            }
        }
    }

    canvas.restore()
}

private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
    val inner = r * 0.28f
    val path = Path().apply {
        moveTo(cx, cy - r)
        quadTo(cx + inner, cy - inner, cx + r, cy)
        quadTo(cx + inner, cy + inner, cx, cy + r)
        quadTo(cx - inner, cy + inner, cx - r, cy)
        quadTo(cx - inner, cy - inner, cx, cy - r)
        close()
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        setShadowLayer(r * 0.25f, 0f, 0f, color)
    }
    canvas.drawPath(path, fill)
}

private fun drawSingleCatEar(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    size: Float,
    angle: Float,
    outerColor: Int,
    innerColor: Int,
) {
    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(angle)
    val outer = Path().apply {
        moveTo(-size * 0.72f, size * 0.48f)
        lineTo(0f, -size * 0.92f)
        lineTo(size * 0.72f, size * 0.48f)
        close()
    }
    val inner = Path().apply {
        moveTo(-size * 0.42f, size * 0.34f)
        lineTo(0f, -size * 0.52f)
        lineTo(size * 0.42f, size * 0.34f)
        close()
    }
    canvas.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = outerColor
        setShadowLayer(size * 0.14f, 0f, size * 0.05f, AndroidColor.argb(120, 0, 0, 0))
    })
    canvas.drawPath(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerColor })
    canvas.restore()
}

@Composable
fun StickerPresetThumb(
    preset: StickerPreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CosmicCard)
            .border(1.dp, CosmicCardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .testTag("sticker_preset_${preset.id}"),
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    drawStickerOnAndroidCanvas(
                        canvas = canvas.nativeCanvas,
                        preset = preset,
                        centerX = size.width * 0.5f,
                        centerY = size.height * 0.5f,
                        baseSize = minOf(size.width, size.height) * 0.88f,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = PureWhite.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SelectedStickerOutline(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .border(1.5.dp, SnapYellow, RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
    )
}
