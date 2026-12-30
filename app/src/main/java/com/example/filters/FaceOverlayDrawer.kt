package com.example.filters

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.FaceLandmarkState
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared high-craft AR Face Overlay vector drawer.
 * Used identically for both the real-time live Compose preview Overlay AND
 * the high-resolution captured Bitmap export so saved photos match the preview.
 */
object FaceOverlayDrawer {

    fun drawOverlays(
        canvas: Canvas,
        width: Float,
        height: Float,
        faces: List<FaceLandmarkState>,
        filter: SnapFilter,
        intensity: Float,
    ) {
        if (filter.arOverlay == ArOverlayType.NONE || intensity <= 0.05f) return

        val alpha = (intensity.coerceIn(0f, 1f) * 255).toInt()

        // Ambient full-frame overlays that work even before a face enters view
        when (filter.arOverlay) {
            ArOverlayType.RAINBOW_ARC -> drawRainbowArc(canvas, width, height, alpha)
            ArOverlayType.GOLDEN_FLARE -> drawGoldenFlare(canvas, width, height, alpha)
            ArOverlayType.CYBER_HUD -> drawCyberFrameHud(canvas, width, height, alpha)
            ArOverlayType.GLITTER_SPARKLE -> drawGlitterField(canvas, width, height, alpha)
            else -> Unit
        }

        for (face in faces) {
            val cx = face.centerX * width
            val cy = face.centerY * height
            val fw = face.width * width
            val fh = face.height * height
            val lx = face.leftEyeX * width
            val ly = face.leftEyeY * height
            val rx = face.rightEyeX * width
            val ry = face.rightEyeY * height
            val nx = face.noseX * width
            val ny = face.noseY * height
            val mx = face.mouthCenterX * width
            val my = face.mouthCenterY * height

            canvas.save()
            canvas.rotate(face.headEulerAngleZ, cx, cy)

            when (filter.arOverlay) {
                ArOverlayType.CAT_EARS -> drawCatMask(canvas, cx, cy, fw, fh, lx, ly, rx, ry, nx, ny, alpha)
                ArOverlayType.DOG_EARS_TONGUE -> drawDogMask(canvas, cx, cy, fw, fh, nx, ny, mx, my, alpha)
                ArOverlayType.RABBIT_EARS -> drawRabbitMask(canvas, cx, cy, fw, fh, nx, ny, alpha)
                ArOverlayType.BEAR_EARS -> drawBearMask(canvas, cx, cy, fw, fh, nx, ny, alpha)
                ArOverlayType.PANDA_MASK -> drawPandaMask(canvas, cx, cy, fw, fh, lx, ly, rx, ry, nx, ny, alpha)
                ArOverlayType.FOX_MASK -> drawFoxMask(canvas, cx, cy, fw, fh, nx, ny, alpha)
                ArOverlayType.KOALA_EARS -> drawKoalaMask(canvas, cx, cy, fw, fh, nx, ny, alpha)
                ArOverlayType.LION_MANE -> drawLionMane(canvas, cx, cy, fw, fh, nx, ny, alpha)
                ArOverlayType.TIGER_STRIPES -> drawTigerStripes(canvas, cx, cy, fw, fh, nx, ny, alpha)
                ArOverlayType.DEVIL_HORNS -> drawDevilHorns(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.ALIEN_ANTENNA -> drawAlienAntenna(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.BABY_BLUSH -> drawBabyBlush(canvas, cx, cy, fw, fh, face, width, height, alpha)
                ArOverlayType.BIG_EYES_SPARKLE -> drawEyeSparkles(canvas, lx, ly, rx, ry, fw, alpha)
                ArOverlayType.FUNNY_GLASSES -> drawFunnyGlasses(canvas, lx, ly, rx, ry, fw, alpha)
                ArOverlayType.NEON_SHADES -> drawNeonShades(canvas, lx, ly, rx, ry, fw, alpha)
                ArOverlayType.ROBOT_VISOR -> drawRobotVisor(canvas, lx, ly, rx, ry, fw, alpha)
                ArOverlayType.CYBER_HUD -> drawCyberFaceReticle(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.FANTASY_CROWN -> drawFantasyCrown(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.COMIC_BURST -> drawComicBurst(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.GLOW_HALO -> drawGlowHalo(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.HEART_CROWN -> drawHeartCrown(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.STAR_CROWN -> drawStarCrown(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.CARTOON_POP -> drawCartoonPop(canvas, cx, cy, fw, fh, alpha)
                ArOverlayType.CRYING_TEARS -> drawCryingTears(canvas, lx, ly, rx, ry, fw, fh, mx, my, alpha)
                ArOverlayType.ANGRY_BROWS_STEAM -> drawAngryBrowsAndSteam(canvas, cx, cy, lx, ly, rx, ry, fw, fh, alpha)
                else -> Unit
            }

            canvas.restore()
        }
    }

    private fun drawCatMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float,
        lx: Float, ly: Float, rx: Float, ry: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val earPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 25, 25, 30) }
        val innerEar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 160, 200) }
        val topY = cy - fh * 0.56f
        for (dir in listOf(-1f, 1f)) {
            val baseX = cx + dir * fw * 0.28f
            val path = Path().apply {
                moveTo(baseX - dir * fw * 0.16f, topY + fh * 0.12f)
                lineTo(baseX + dir * fw * 0.18f, topY - fh * 0.24f)
                lineTo(baseX + dir * fw * 0.2f, topY + fh * 0.16f)
                close()
            }
            c.drawPath(path, earPaint)
            val inPath = Path().apply {
                moveTo(baseX - dir * fw * 0.08f, topY + fh * 0.11f)
                lineTo(baseX + dir * fw * 0.13f, topY - fh * 0.14f)
                lineTo(baseX + dir * fw * 0.14f, topY + fh * 0.13f)
                close()
            }
            c.drawPath(inPath, innerEar)
        }
        // Cute nose
        val nose = Path().apply {
            moveTo(nx - fw * 0.06f, ny - fw * 0.02f)
            lineTo(nx + fw * 0.06f, ny - fw * 0.02f)
            lineTo(nx, ny + fw * 0.055f)
            close()
        }
        c.drawPath(nose, innerEar)
        // Whiskers
        val wPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.9f).toInt(), 255, 255, 255)
            strokeWidth = (fw * 0.014f).coerceAtLeast(2.5f)
            strokeCap = Paint.Cap.ROUND
        }
        for (dir in listOf(-1f, 1f)) {
            for (i in -1..1) {
                c.drawLine(
                    nx + dir * fw * 0.1f,
                    ny + i * fw * 0.03f,
                    nx + dir * fw * 0.42f,
                    ny + i * fw * 0.09f,
                    wPaint,
                )
            }
        }
    }

    private fun drawDogMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float,
        nx: Float, ny: Float, mx: Float, my: Float, alpha: Int
    ) {
        val furPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 150, 96, 52) }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 110, 66, 34) }
        for (dir in listOf(-1f, 1f)) {
            val rect = RectF(
                cx + dir * fw * 0.46f - fw * 0.18f,
                cy - fh * 0.56f,
                cx + dir * fw * 0.46f + fw * 0.18f,
                cy - fh * 0.02f,
            )
            c.save()
            c.rotate(dir * 18f, rect.centerX(), rect.top)
            c.drawOval(rect, furPaint)
            rect.inset(fw * 0.045f, fw * 0.06f)
            c.drawOval(rect, innerPaint)
            c.restore()
        }
        val nosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 30, 22, 20) }
        c.drawOval(RectF(nx - fw * 0.11f, ny - fw * 0.06f, nx + fw * 0.11f, ny + fw * 0.07f), nosePaint)
        // Tongue
        val tonguePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 105, 130) }
        c.drawRoundRect(
            RectF(mx - fw * 0.085f, my + fw * 0.01f, mx + fw * 0.085f, my + fw * 0.22f),
            fw * 0.08f, fw * 0.08f, tonguePaint
        )
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.7f).toInt(), 210, 60, 90)
            strokeWidth = (fw * 0.012f).coerceAtLeast(2f)
        }
        c.drawLine(mx, my + fw * 0.02f, mx, my + fw * 0.15f, linePaint)
    }

    private fun drawRabbitMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 252, 250, 255) }
        val pink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 178, 210) }
        for (dir in listOf(-1f, 1f)) {
            val ex = cx + dir * fw * 0.22f
            val top = cy - fh * 1.15f
            val bottom = cy - fh * 0.42f
            c.save()
            c.rotate(dir * 9f, ex, bottom)
            c.drawOval(RectF(ex - fw * 0.13f, top, ex + fw * 0.13f, bottom), white)
            c.drawOval(RectF(ex - fw * 0.07f, top + fh * 0.08f, ex + fw * 0.07f, bottom - fh * 0.06f), pink)
            c.restore()
        }
        c.drawOval(RectF(nx - fw * 0.065f, ny - fw * 0.03f, nx + fw * 0.065f, ny + fw * 0.045f), pink)
    }

    private fun drawBearMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val brown = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 122, 74, 42) }
        val tan = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 206, 158, 114) }
        for (dir in listOf(-1f, 1f)) {
            val ex = cx + dir * fw * 0.34f
            val ey = cy - fh * 0.54f
            c.drawCircle(ex, ey, fw * 0.16f, brown)
            c.drawCircle(ex, ey, fw * 0.095f, tan)
        }
        c.drawOval(RectF(nx - fw * 0.14f, ny - fw * 0.06f, nx + fw * 0.14f, ny + fw * 0.1f), tan)
        val nose = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 38, 24, 18) }
        c.drawOval(RectF(nx - fw * 0.07f, ny - fw * 0.035f, nx + fw * 0.07f, ny + fw * 0.045f), nose)
    }

    private fun drawPandaMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float,
        lx: Float, ly: Float, rx: Float, ry: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 20, 20, 24) }
        val eyePatch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.58f).toInt(), 18, 18, 22) }
        for (dir in listOf(-1f, 1f)) {
            c.drawCircle(cx + dir * fw * 0.35f, cy - fh * 0.54f, fw * 0.165f, black)
        }
        c.drawOval(RectF(lx - fw * 0.14f, ly - fw * 0.11f, lx + fw * 0.14f, ly + fw * 0.12f), eyePatch)
        c.drawOval(RectF(rx - fw * 0.14f, ry - fw * 0.11f, rx + fw * 0.14f, ry + fw * 0.12f), eyePatch)
        c.drawOval(RectF(nx - fw * 0.08f, ny - fw * 0.04f, nx + fw * 0.08f, ny + fw * 0.05f), black)
    }

    private fun drawFoxMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val orange = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 249, 115, 22) }
        val cream = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 254, 243, 199) }
        val tip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 30, 20, 18) }
        for (dir in listOf(-1f, 1f)) {
            val bx = cx + dir * fw * 0.3f
            val by = cy - fh * 0.42f
            val path = Path().apply {
                moveTo(bx - dir * fw * 0.16f, by)
                lineTo(bx + dir * fw * 0.22f, by - fh * 0.42f)
                lineTo(bx + dir * fw * 0.18f, by + fh * 0.08f)
                close()
            }
            c.drawPath(path, orange)
            val inner = Path().apply {
                moveTo(bx - dir * fw * 0.07f, by - fh * 0.02f)
                lineTo(bx + dir * fw * 0.15f, by - fh * 0.28f)
                lineTo(bx + dir * fw * 0.12f, by + fh * 0.02f)
                close()
            }
            c.drawPath(inner, cream)
        }
        c.drawOval(RectF(nx - fw * 0.065f, ny - fw * 0.03f, nx + fw * 0.065f, ny + fw * 0.045f), tip)
    }

    private fun drawKoalaMask(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val grey = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 148, 163, 184) }
        val fluffy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 241, 245, 249) }
        val nose = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 51, 65, 85) }
        for (dir in listOf(-1f, 1f)) {
            val ex = cx + dir * fw * 0.44f
            val ey = cy - fh * 0.38f
            c.drawCircle(ex, ey, fw * 0.21f, grey)
            c.drawCircle(ex, ey, fw * 0.13f, fluffy)
        }
        c.drawOval(RectF(nx - fw * 0.095f, ny - fw * 0.07f, nx + fw * 0.095f, ny + fw * 0.085f), nose)
    }

    private fun drawLionMane(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val maneOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.88f).toInt(), 180, 95, 20) }
        val maneGold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.8f).toInt(), 245, 166, 35) }
        val spikes = 16
        val outerR = fw * 0.78f
        val innerR = fw * 0.56f
        val path = Path()
        for (i in 0 until spikes * 2) {
            val angle = Math.PI * i / spikes
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (cos(angle) * r).toFloat()
            val py = cy + (sin(angle) * r * 1.12f).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        // Hollow out center face so real face shines through
        val hole = Path().apply {
            addOval(RectF(cx - fw * 0.48f, cy - fh * 0.46f, cx + fw * 0.48f, cy + fh * 0.48f), Path.Direction.CCW)
        }
        path.fillType = Path.FillType.EVEN_ODD
        path.addPath(hole)
        c.drawPath(path, maneOuter)
        val innerRing = Path().apply {
            addCircle(cx, cy, fw * 0.62f, Path.Direction.CW)
            addOval(RectF(cx - fw * 0.48f, cy - fh * 0.46f, cx + fw * 0.48f, cy + fh * 0.48f), Path.Direction.CCW)
            fillType = Path.FillType.EVEN_ODD
        }
        c.drawPath(innerRing, maneGold)
        val nose = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 56, 34, 22) }
        c.drawOval(RectF(nx - fw * 0.08f, ny - fw * 0.04f, nx + fw * 0.08f, ny + fw * 0.055f), nose)
    }

    private fun drawTigerStripes(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, nx: Float, ny: Float, alpha: Int
    ) {
        val orange = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 234, 88, 12) }
        val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.9f).toInt(), 20, 16, 14)
            strokeWidth = (fw * 0.032f).coerceAtLeast(4f)
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        for (dir in listOf(-1f, 1f)) {
            c.drawCircle(cx + dir * fw * 0.34f, cy - fh * 0.52f, fw * 0.14f, orange)
            // Cheek stripes
            for (i in 0..2) {
                val yOff = ny + (i - 1) * fw * 0.08f
                c.drawLine(cx + dir * fw * 0.25f, yOff, cx + dir * fw * 0.44f, yOff - fw * 0.02f, stripe)
            }
        }
        // Forehead marks
        for (i in -1..1) {
            c.drawLine(cx + i * fw * 0.09f, cy - fh * 0.42f, cx + i * fw * 0.06f, cy - fh * 0.28f, stripe)
        }
    }

    private fun drawDevilHorns(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val hornPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - fh * 0.85f, cx, cy - fh * 0.35f,
                Color.argb(alpha, 255, 65, 54),
                Color.argb(alpha, 90, 0, 18),
                Shader.TileMode.CLAMP,
            )
        }
        for (dir in listOf(-1f, 1f)) {
            val path = Path().apply {
                moveTo(cx + dir * fw * 0.18f, cy - fh * 0.42f)
                quadTo(cx + dir * fw * 0.42f, cy - fh * 0.62f, cx + dir * fw * 0.36f, cy - fh * 0.88f)
                quadTo(cx + dir * fw * 0.28f, cy - fh * 0.58f, cx + dir * fw * 0.34f, cy - fh * 0.40f)
                close()
            }
            c.drawPath(path, hornPaint)
        }
    }

    private fun drawAlienAntenna(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 74, 222, 128)
            strokeWidth = (fw * 0.025f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.5f).toInt(), 34, 211, 238) }
        val tip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 163, 255, 198) }
        for (dir in listOf(-1f, 1f)) {
            val sx = cx + dir * fw * 0.22f
            val sy = cy - fh * 0.48f
            val ex = cx + dir * fw * 0.36f
            val ey = cy - fh * 0.92f
            c.drawLine(sx, sy, ex, ey, stem)
            c.drawCircle(ex, ey, fw * 0.09f, glow)
            c.drawCircle(ex, ey, fw * 0.048f, tip)
        }
    }

    private fun drawBabyBlush(
        c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float,
        face: FaceLandmarkState, w: Float, h: Float, alpha: Int
    ) {
        val blush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0f, 0f, fw * 0.16f,
                Color.argb((alpha * 0.55f).toInt(), 255, 120, 165),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        for (pt in listOf(face.leftCheekX * w to face.leftCheekY * h, face.rightCheekX * w to face.rightCheekY * h)) {
            c.save()
            c.translate(pt.first, pt.second)
            c.drawCircle(0f, 0f, fw * 0.16f, blush)
            c.restore()
        }
        // Small cute pacifier halo ring near bottom
        drawHeartCrown(c, cx, cy, fw, fh, (alpha * 0.85f).toInt())
    }

    private fun drawEyeSparkles(c: Canvas, lx: Float, ly: Float, rx: Float, ry: Float, fw: Float, alpha: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 255, 255) }
        val y = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 230, 0) }
        drawStar4(c, lx - fw * 0.08f, ly - fw * 0.07f, fw * 0.06f, p)
        drawStar4(c, rx + fw * 0.08f, ry - fw * 0.07f, fw * 0.06f, p)
        drawStar4(c, lx + fw * 0.06f, ly - fw * 0.11f, fw * 0.032f, y)
        drawStar4(c, rx - fw * 0.06f, ry - fw * 0.11f, fw * 0.032f, y)
    }

    private fun drawFunnyGlasses(c: Canvas, lx: Float, ly: Float, rx: Float, ry: Float, fw: Float, alpha: Int) {
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 230, 0)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.038f).coerceAtLeast(5f)
        }
        val lens = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.35f).toInt(), 0, 229, 255)
        }
        val r = fw * 0.165f
        c.drawCircle(lx, ly, r, lens)
        c.drawCircle(lx, ly, r, frame)
        c.drawCircle(rx, ry, r, lens)
        c.drawCircle(rx, ry, r, frame)
        c.drawLine(lx + r, ly, rx - r, ry, frame)
    }

    private fun drawNeonShades(c: Canvas, lx: Float, ly: Float, rx: Float, ry: Float, fw: Float, alpha: Int) {
        val midY = (ly + ry) * 0.5f
        val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                lx - fw * 0.2f, midY, rx + fw * 0.2f, midY,
                Color.argb((alpha * 0.78f).toInt(), 0, 245, 255),
                Color.argb((alpha * 0.78f).toInt(), 255, 0, 200),
                Shader.TileMode.CLAMP,
            )
        }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.02f).coerceAtLeast(3f)
        }
        val leftR = RectF(lx - fw * 0.2f, midY - fw * 0.1f, lx + fw * 0.16f, midY + fw * 0.1f)
        val rightR = RectF(rx - fw * 0.16f, midY - fw * 0.1f, rx + fw * 0.2f, midY + fw * 0.1f)
        c.drawRoundRect(leftR, fw * 0.05f, fw * 0.05f, glass)
        c.drawRoundRect(leftR, fw * 0.05f, fw * 0.05f, rim)
        c.drawRoundRect(rightR, fw * 0.05f, fw * 0.05f, glass)
        c.drawRoundRect(rightR, fw * 0.05f, fw * 0.05f, rim)
        c.drawLine(leftR.right, midY - fw * 0.02f, rightR.left, midY - fw * 0.02f, rim)
    }

    private fun drawRobotVisor(c: Canvas, lx: Float, ly: Float, rx: Float, ry: Float, fw: Float, alpha: Int) {
        val midY = (ly + ry) * 0.5f
        val left = min(lx, rx) - fw * 0.22f
        val right = maxOf(lx, rx) + fw * 0.22f
        val visorRect = RectF(left, midY - fw * 0.11f, right, midY + fw * 0.11f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.85f).toInt(), 15, 23, 42) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 56, 189, 248)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.024f).coerceAtLeast(3.5f)
        }
        c.drawRoundRect(visorRect, fw * 0.06f, fw * 0.06f, fill)
        c.drawRoundRect(visorRect, fw * 0.06f, fw * 0.06f, border)
        val scanner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 45, 85) }
        c.drawRoundRect(
            RectF(left + fw * 0.06f, midY - fw * 0.025f, right - fw * 0.06f, midY + fw * 0.025f),
            fw * 0.02f, fw * 0.02f, scanner,
        )
    }

    private fun drawCyberFaceReticle(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 0, 229, 255)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.014f).coerceAtLeast(2.5f)
        }
        val b = RectF(cx - fw * 0.56f, cy - fh * 0.56f, cx + fw * 0.56f, cy + fh * 0.56f)
        val len = fw * 0.16f
        // 4 corner brackets
        c.drawLine(b.left, b.top, b.left + len, b.top, cyan)
        c.drawLine(b.left, b.top, b.left, b.top + len, cyan)
        c.drawLine(b.right, b.top, b.right - len, b.top, cyan)
        c.drawLine(b.right, b.top, b.right, b.top + len, cyan)
        c.drawLine(b.left, b.bottom, b.left + len, b.bottom, cyan)
        c.drawLine(b.left, b.bottom, b.left, b.bottom - len, cyan)
        c.drawLine(b.right, b.bottom, b.right - len, b.bottom, cyan)
        c.drawLine(b.right, b.bottom, b.right, b.bottom - len, cyan)
    }

    private fun drawCyberFrameHud(c: Canvas, w: Float, h: Float, alpha: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.7f).toInt(), 0, 229, 255)
            textSize = (w * 0.028f).coerceAtLeast(22f)
            typeface = Typeface.MONOSPACE
        }
        c.drawText("SYS//SNAP-FX-OPTICS", w * 0.05f, h * 0.16f, p)
        c.drawText("TRACK: LOCKED", w * 0.05f, h * 0.19f, p)
    }

    private fun drawFantasyCrown(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - fw * 0.35f, cy - fh * 0.78f, cx + fw * 0.35f, cy - fh * 0.45f,
                Color.argb(alpha, 255, 230, 0),
                Color.argb(alpha, 232, 121, 249),
                Shader.TileMode.CLAMP,
            )
        }
        val baseY = cy - fh * 0.48f
        val path = Path().apply {
            moveTo(cx - fw * 0.34f, baseY)
            lineTo(cx - fw * 0.40f, baseY - fh * 0.25f)
            lineTo(cx - fw * 0.18f, baseY - fh * 0.11f)
            lineTo(cx, baseY - fh * 0.34f)
            lineTo(cx + fw * 0.18f, baseY - fh * 0.11f)
            lineTo(cx + fw * 0.40f, baseY - fh * 0.25f)
            lineTo(cx + fw * 0.34f, baseY)
            close()
        }
        c.drawPath(path, gold)
        val gem = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 56, 189, 248) }
        c.drawCircle(cx, baseY - fh * 0.08f, fw * 0.045f, gem)
    }

    private fun drawComicBurst(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val bx = cx + fw * 0.46f
        val by = cy - fh * 0.48f
        val burst = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 230, 0) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 10, 10, 10)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.015f).coerceAtLeast(3f)
        }
        val path = Path()
        val spikes = 10
        for (i in 0 until spikes * 2) {
            val a = Math.PI * i / spikes
            val r = if (i % 2 == 0) fw * 0.24f else fw * 0.14f
            val px = bx + (cos(a) * r).toFloat()
            val py = by + (sin(a) * r * 0.8f).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, burst)
        c.drawPath(path, stroke)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 239, 68, 68)
            textSize = fw * 0.13f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        }
        c.drawText("POW!", bx, by + fw * 0.045f, text)
    }

    private fun drawGlowHalo(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.45f).toInt(), 255, 230, 0)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.09f).coerceAtLeast(10f)
        }
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 248, 175)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.032f).coerceAtLeast(4f)
        }
        val rect = RectF(cx - fw * 0.42f, cy - fh * 0.78f, cx + fw * 0.42f, cy - fh * 0.54f)
        c.drawOval(rect, glow)
        c.drawOval(rect, core)
    }

    private fun drawHeartCrown(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val heart = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 77, 136) }
        for (i in -2..2) {
            val angle = i * 0.36f
            val hx = cx + sin(angle) * fw * 0.52f
            val hy = cy - fh * 0.58f + (1f - cos(angle)) * fh * 0.14f
            drawHeart(c, hx, hy, fw * (if (i == 0) 0.07f else 0.055f), heart)
        }
    }

    private fun drawStarCrown(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 230, 0) }
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 255, 255) }
        for (i in -2..2) {
            val angle = i * 0.38f
            val sx = cx + sin(angle) * fw * 0.52f
            val sy = cy - fh * 0.58f + (1f - cos(angle)) * fh * 0.14f
            drawStar4(c, sx, sy, fw * (if (i == 0) 0.09f else 0.06f), if (i % 2 == 0) p1 else p2)
        }
    }

    private fun drawCartoonPop(c: Canvas, cx: Float, cy: Float, fw: Float, fh: Float, alpha: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 255, 230, 0) }
        drawStar4(c, cx - fw * 0.48f, cy - fh * 0.46f, fw * 0.08f, p)
        drawStar4(c, cx + fw * 0.48f, cy - fh * 0.4f, fw * 0.06f, p)
    }

    private fun drawRainbowArc(c: Canvas, w: Float, h: Float, alpha: Int) {
        val colors = intArrayOf(
            Color.argb((alpha * 0.25f).toInt(), 255, 59, 48),
            Color.argb((alpha * 0.25f).toInt(), 255, 149, 0),
            Color.argb((alpha * 0.25f).toInt(), 255, 230, 0),
            Color.argb((alpha * 0.25f).toInt(), 52, 199, 89),
            Color.argb((alpha * 0.25f).toInt(), 0, 122, 255),
            Color.argb((alpha * 0.25f).toInt(), 175, 82, 222),
        )
        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.04f
        }
        val rBase = w * 0.52f
        for (i in colors.indices) {
            band.color = colors[i]
            val r = rBase - i * w * 0.036f
            c.drawArc(
                RectF(w * 0.5f - r, h * 0.28f - r, w * 0.5f + r, h * 0.28f + r),
                180f, 180f, false, band,
            )
        }
    }

    private fun drawGoldenFlare(c: Canvas, w: Float, h: Float, alpha: Int) {
        val flare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.85f, h * 0.14f, w * 0.65f,
                Color.argb((alpha * 0.48f).toInt(), 255, 214, 70),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawCircle(w * 0.85f, h * 0.14f, w * 0.65f, flare)
    }

    private fun drawGlitterField(c: Canvas, w: Float, h: Float, alpha: Int) {
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.9f).toInt(), 255, 232, 120) }
        val pink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.85f).toInt(), 255, 130, 220) }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alpha * 0.95f).toInt(), 255, 255, 255) }
        val pts = listOf(
            Triple(0.14f, 0.20f, 0.036f), Triple(0.82f, 0.18f, 0.045f), Triple(0.26f, 0.36f, 0.024f),
            Triple(0.74f, 0.32f, 0.030f), Triple(0.18f, 0.56f, 0.028f), Triple(0.86f, 0.50f, 0.034f),
            Triple(0.32f, 0.68f, 0.022f), Triple(0.70f, 0.66f, 0.028f), Triple(0.48f, 0.16f, 0.030f),
            Triple(0.60f, 0.24f, 0.020f), Triple(0.10f, 0.42f, 0.026f), Triple(0.90f, 0.38f, 0.024f),
        )
        pts.forEachIndexed { idx, (px, py, r) ->
            val p = when (idx % 3) {
                0 -> white
                1 -> gold
                else -> pink
            }
            drawStar4(c, w * px, h * py, w * r, p)
        }
    }

    private fun drawCryingTears(
        c: Canvas, lx: Float, ly: Float, rx: Float, ry: Float,
        fw: Float, fh: Float, mx: Float, my: Float, alpha: Int
    ) {
        val streamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, ly, 0f, ly + fh * 0.52f,
                Color.argb((alpha * 0.9f).toInt(), 96, 210, 255),
                Color.argb((alpha * 0.45f).toInt(), 30, 120, 255),
                Shader.TileMode.CLAMP,
            )
        }
        val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.85f).toInt(), 220, 248, 255)
        }
        val tearW = fw * 0.08f
        val tearLen = fh * 0.48f
        for ((ex, ey) in listOf(lx to ly, rx to ry)) {
            val rect = RectF(ex - tearW * 0.5f, ey + fw * 0.04f, ex + tearW * 0.5f, ey + tearLen)
            c.drawRoundRect(rect, tearW * 0.5f, tearW * 0.5f, streamPaint)
            c.drawCircle(ex, ey + fw * 0.06f, fw * 0.048f, highlight)
            c.drawOval(
                RectF(ex - tearW * 0.25f, ey + tearLen * 0.65f, ex + tearW * 0.1f, ey + tearLen * 0.92f),
                highlight,
            )
        }
        // Subtle sad downturned curve highlight
        val sadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.65f).toInt(), 30, 64, 175)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.02f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        c.drawArc(RectF(mx - fw * 0.18f, my - fw * 0.02f, mx + fw * 0.18f, my + fw * 0.16f), 195f, 150f, false, sadPaint)
    }

    private fun drawAngryBrowsAndSteam(
        c: Canvas, cx: Float, cy: Float,
        lx: Float, ly: Float, rx: Float, ry: Float,
        fw: Float, fh: Float, alpha: Int
    ) {
        val browPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 32, 10, 12)
            strokeWidth = (fw * 0.06f).coerceAtLeast(6f)
            strokeCap = Paint.Cap.ROUND
        }
        val glowRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.55f).toInt(), 255, 45, 45)
        }
        val steamWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.85f).toInt(), 255, 240, 240)
        }
        // Fiery furrowed eyebrows
        c.drawLine(lx - fw * 0.16f, ly - fw * 0.17f, lx + fw * 0.12f, ly - fw * 0.06f, browPaint)
        c.drawLine(rx + fw * 0.16f, ry - fw * 0.17f, rx - fw * 0.12f, ry - fw * 0.06f, browPaint)

        // Glowing red eyes tint
        c.drawCircle(lx, ly, fw * 0.065f, glowRed)
        c.drawCircle(rx, ry, fw * 0.065f, glowRed)

        // Cartoon anger cross vein mark on forehead
        val vx = cx + fw * 0.28f
        val vy = cy - fh * 0.34f
        val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 239, 68, 68)
            strokeWidth = (fw * 0.025f).coerceAtLeast(3.5f)
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val vr = fw * 0.075f
        c.drawArc(RectF(vx - vr * 1.4f, vy - vr * 1.4f, vx - vr * 0.1f, vy - vr * 0.1f), 0f, 90f, false, veinPaint)
        c.drawArc(RectF(vx + vr * 0.1f, vy - vr * 1.4f, vx + vr * 1.4f, vy - vr * 0.1f), 90f, 90f, false, veinPaint)
        c.drawArc(RectF(vx - vr * 1.4f, vy + vr * 0.1f, vx - vr * 0.1f, vy + vr * 1.4f), 270f, 90f, false, veinPaint)
        c.drawArc(RectF(vx + vr * 0.1f, vy + vr * 0.1f, vx + vr * 1.4f, vy + vr * 1.4f), 180f, 90f, false, veinPaint)

        // Steam puffs from both ears/sides
        for (dir in listOf(-1f, 1f)) {
            val sx = cx + dir * fw * 0.56f
            val sy = cy - fh * 0.06f
            c.drawCircle(sx, sy, fw * 0.09f, steamWhite)
            c.drawCircle(sx + dir * fw * 0.08f, sy - fw * 0.07f, fw * 0.11f, steamWhite)
            c.drawCircle(sx + dir * fw * 0.16f, sy - fw * 0.16f, fw * 0.075f, steamWhite)
        }
    }

    private fun drawStar4(c: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        c.drawPath(p, paint)
    }

    private fun drawHeart(c: Canvas, cx: Float, cy: Float, s: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy + s * 0.85f)
            cubicTo(cx - s * 1.4f, cy + s * 0.1f, cx - s * 1.2f, cy - s * 1.1f, cx, cy - s * 0.35f)
            cubicTo(cx + s * 1.2f, cy - s * 1.1f, cx + s * 1.4f, cy + s * 0.1f, cx, cy + s * 0.85f)
            close()
        }
        c.drawPath(p, paint)
    }
}
