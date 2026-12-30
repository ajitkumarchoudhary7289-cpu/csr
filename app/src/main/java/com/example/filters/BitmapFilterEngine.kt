package com.example.filters

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.data.FaceLandmarkState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * High-resolution CPU bitmap filter engine mirroring the OpenGL ES live preview shaders.
 * Used for:
 *  - Baking live filters + face warps + AR overlays into captured JPEG photos
 *  - Photo Editor real-time previews and full-resolution edited photo export
 */
object BitmapFilterEngine {

    fun buildColorMatrix(
        grade: ColorGrade,
        intensity: Float = 1f,
        extraBrightness: Float = 0f,
        extraContrast: Float = 1f,
        extraSaturation: Float = 1f,
    ): ColorMatrix {
        val t = intensity.coerceIn(0f, 1f)
        val brightness = (grade.brightness * t + extraBrightness) * 255f
        val contrast = 1f + (grade.contrast - 1f) * t + (extraContrast - 1f)
        val saturation = (1f + (grade.saturation - 1f) * t) * extraSaturation
        val warmth = grade.warmth * t
        val tintR = 1f + (grade.tintR - 1f) * t
        val tintG = 1f + (grade.tintG - 1f) * t
        val tintB = 1f + (grade.tintB - 1f) * t
        val sepia = grade.sepia * t
        val fade = grade.fade * t

        val result = ColorMatrix()

        // Saturation
        val satMatrix = ColorMatrix().apply { setSaturation(saturation.coerceAtLeast(0f)) }
        result.postConcat(satMatrix)

        // Sepia blend
        if (sepia > 0.001f) {
            val s = sepia
            val inv = 1f - s
            val sepiaM = ColorMatrix(
                floatArrayOf(
                    inv + s * 0.393f, s * 0.769f, s * 0.189f, 0f, 0f,
                    s * 0.349f, inv + s * 0.686f, s * 0.168f, 0f, 0f,
                    s * 0.272f, s * 0.534f, inv + s * 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(sepiaM)
        }

        // Contrast, Tint, Warmth, Brightness, Fade
        val fadeScale = 1f - fade * 0.24f
        val fadeOffset = fade * 32f
        val cTranslate = (-0.5f * contrast + 0.5f) * 255f
        val rScale = contrast * tintR * fadeScale
        val gScale = contrast * tintG * fadeScale
        val bScale = contrast * tintB * fadeScale

        val adjustM = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, cTranslate + brightness + warmth * 28f + fadeOffset,
                0f, gScale, 0f, 0f, cTranslate + brightness + fadeOffset,
                0f, 0f, bScale, 0f, cTranslate + brightness - warmth * 28f + fadeOffset,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        result.postConcat(adjustM)
        return result
    }

    fun applyFilterAndOverlays(
        source: Bitmap,
        filter: SnapFilter,
        intensity: Float,
        faces: List<FaceLandmarkState> = emptyList(),
        extraBrightness: Float = 0f,
        extraContrast: Float = 1f,
        extraSaturation: Float = 1f,
        extraSharpness: Float = 0f,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val t = intensity.coerceIn(0f, 1f)

        var working = if (filter.warpMode != WarpMode.NONE && t > 0.02f) {
            applyFaceWarp(source, filter.warpMode, filter.warpStrength * t, faces.firstOrNull())
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        if (filter.fxStyle != FxStyle.NONE && t > 0.02f) {
            val styled = applyFxStyle(working, filter.fxStyle, t)
            if (styled !== working) {
                working.recycle()
                working = styled
            }
        }

        // Apply ColorMatrix grade + editor adjustments
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(
                buildColorMatrix(
                    grade = filter.colorGrade,
                    intensity = t,
                    extraBrightness = extraBrightness,
                    extraContrast = extraContrast,
                    extraSaturation = extraSaturation,
                )
            )
        }
        canvas.drawBitmap(working, 0f, 0f, paint)
        working.recycle()

        // Vignette
        val vig = filter.colorGrade.vignette * t
        if (vig > 0.02f) {
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f, h * 0.5f, max(w, h) * 0.68f,
                    intArrayOf(Color.TRANSPARENT, Color.argb((vig * 210).toInt().coerceIn(0, 220), 0, 0, 0)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vigPaint)
        }

        // Optional sharpness pass for Photo Editor
        val finalBitmap = if (extraSharpness > 0.02f) {
            val sharp = applyUnsharpMask(out, extraSharpness)
            out.recycle()
            sharp
        } else out

        // AR face overlays
        if (filter.arOverlay != ArOverlayType.NONE && t > 0.05f) {
            val overlayCanvas = Canvas(finalBitmap)
            FaceOverlayDrawer.drawOverlays(
                canvas = overlayCanvas,
                width = finalBitmap.width.toFloat(),
                height = finalBitmap.height.toFloat(),
                faces = faces,
                filter = filter,
                intensity = t,
            )
        }

        return finalBitmap
    }

    private fun applyFaceWarp(
        src: Bitmap,
        mode: WarpMode,
        strength: Float,
        face: FaceLandmarkState?,
    ): Bitmap {
        val w = src.width
        val h = src.height
        val aspect = w.toFloat() / h.toFloat()

        // Use mesh warp for ultra-fast smooth deformation even on 12MP photos!
        val meshW = 48
        val meshH = 64
        val count = (meshW + 1) * (meshH + 1)
        val verts = FloatArray(count * 2)

        val cx = face?.centerX ?: 0.5f
        val cy = face?.centerY ?: 0.45f
        val radius = max(face?.width ?: 0.28f, 0.16f)
        val lx = face?.leftEyeX ?: (cx - 0.08f)
        val ly = face?.leftEyeY ?: (cy - 0.05f)
        val rx = face?.rightEyeX ?: (cx + 0.08f)
        val ry = face?.rightEyeY ?: (cy - 0.05f)
        val mx = face?.mouthCenterX ?: cx
        val my = face?.mouthCenterY ?: (cy + 0.11f)

        var idx = 0
        for (y in 0..meshH) {
            val v = y.toFloat() / meshH
            for (x in 0..meshW) {
                val u = x.toFloat() / meshW
                var du = u
                var dv = v
                when (mode) {
                    WarpMode.BIG_EYES -> {
                        val p1 = inverseBulge(du, dv, lx, ly, radius * 0.48f, aspect, 0.45f * strength)
                        val p2 = inverseBulge(p1.first, p1.second, rx, ry, radius * 0.48f, aspect, 0.45f * strength)
                        du = p2.first; dv = p2.second
                    }
                    WarpMode.TINY_MOUTH -> {
                        val p = inverseBulge(du, dv, mx, my, radius * 0.46f, aspect, -0.45f * strength)
                        du = p.first; dv = p.second
                    }
                    WarpMode.BIG_MOUTH -> {
                        val p = inverseBulge(du, dv, mx, my, radius * 0.52f, aspect, 0.5f * strength)
                        du = p.first; dv = p.second
                    }
                    WarpMode.FUNNY_FACE_WAVE -> {
                        du += sin(v * 18f) * 0.022f * strength
                        dv += cos(u * 16f) * 0.016f * strength
                    }
                    WarpMode.WIDE_FACE -> {
                        val dx = du - cx
                        val dist = hypot(dx * aspect, dv - cy)
                        if (dist < radius * 1.45f) {
                            val t = 1f - dist / (radius * 1.45f)
                            du = cx + dx * (1f + 0.35f * strength * t * t)
                        }
                    }
                    WarpMode.SMALL_FACE -> {
                        val dx = du - cx
                        val dy = dv - cy
                        val dist = hypot(dx * aspect, dy)
                        if (dist < radius * 1.45f) {
                            val t = 1f - dist / (radius * 1.45f)
                            du = cx + dx * (1f - 0.35f * strength * t * t)
                            dv = cy + dy * (1f - 0.18f * strength * t * t)
                        }
                    }
                    WarpMode.FUNNY_SMILE -> {
                        val p = inverseBulge(du, dv, mx, my, radius * 0.5f, aspect, 0.35f * strength)
                        du = p.first; dv = p.second
                    }
                    WarpMode.ALIEN_FACE -> {
                        val p1 = inverseBulge(du, dv, lx, ly, radius * 0.52f, aspect, 0.5f * strength)
                        val p2 = inverseBulge(p1.first, p1.second, rx, ry, radius * 0.52f, aspect, 0.5f * strength)
                        du = p2.first; dv = p2.second
                    }
                    WarpMode.BABY_FACE -> {
                        val p1 = inverseBulge(du, dv, lx, ly, radius * 0.4f, aspect, 0.3f * strength)
                        val p2 = inverseBulge(p1.first, p1.second, rx, ry, radius * 0.4f, aspect, 0.3f * strength)
                        val p3 = inverseBulge(p2.first, p2.second, cx, cy + radius * 0.15f, radius * 0.8f, aspect, 0.2f * strength)
                        du = p3.first; dv = p3.second
                    }
                    WarpMode.FISHEYE -> {
                        val p = inverseBulge(du, dv, 0.5f, 0.5f, 0.65f, aspect, 0.38f * strength)
                        du = p.first; dv = p.second
                    }
                    WarpMode.SWIRL -> {
                        val dx = (du - cx) * aspect
                        val dy = dv - cy
                        val r = hypot(dx, dy)
                        val maxR = radius * 1.5f
                        if (r < maxR) {
                            val pct = (maxR - r) / maxR
                            val theta = pct * pct * 1.8f * strength
                            val cs = cos(theta); val sn = sin(theta)
                            du = cx + (dx * cs - dy * sn) / aspect
                            dv = cy + (dx * sn + dy * cs)
                        }
                    }
                    WarpMode.CARTOON_PUFF -> {
                        val p1 = inverseBulge(du, dv, lx, ly, radius * 0.38f, aspect, 0.24f * strength)
                        val p2 = inverseBulge(p1.first, p1.second, rx, ry, radius * 0.38f, aspect, 0.24f * strength)
                        du = p2.first; dv = p2.second
                    }
                    WarpMode.CRYING_SAD -> {
                        val p1 = inverseBulge(du, dv, lx, ly, radius * 0.44f, aspect, 0.28f * strength)
                        val p2 = inverseBulge(p1.first, p1.second, rx, ry, radius * 0.44f, aspect, 0.28f * strength)
                        du = p2.first; dv = p2.second
                        val mdx = du - mx; val mdy = dv - my
                        if (abs(mdx) < radius * 0.65f && abs(mdy) < radius * 0.36f) {
                            dv -= (mdx * mdx) * 2.4f * strength * (1f - abs(mdy) / (radius * 0.36f))
                        }
                    }
                    WarpMode.ANGRY_FIERCE -> {
                        val p1 = inverseBulge(du, dv, cx, cy + radius * 0.08f, radius * 0.72f, aspect, 0.22f * strength)
                        du = p1.first; dv = p1.second
                        val p2 = inverseBulge(du, dv, (lx + rx) * 0.5f, (ly + ry) * 0.5f, radius * 0.36f, aspect, -0.35f * strength)
                        du = p2.first; dv = p2.second
                    }
                    WarpMode.LIQUID_WARP -> {
                        du += sin(v * 14f) * 0.052f * strength
                        dv += cos(u * 12f) * 0.04f * strength
                        val p = inverseBulge(du, dv, cx, cy, radius * 0.9f, aspect, 0.28f * strength)
                        du = p.first; dv = p.second
                    }
                    WarpMode.NONE -> Unit
                }
                verts[idx++] = du.coerceIn(0f, 1f) * w
                verts[idx++] = dv.coerceIn(0f, 1f) * h
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmapMesh(src, meshW, meshH, verts, 0, null, 0, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun inverseBulge(
        u: Float, v: Float, cx: Float, cy: Float, radius: Float, aspect: Float, amount: Float
    ): Pair<Float, Float> {
        val dx = u - cx
        val dy = v - cy
        val dist = hypot(dx * aspect, dy)
        if (dist in 0.0001f..radius) {
            val pct = dist / radius
            val factor = 1f + amount * (1f - pct * pct)
            return (cx + dx * factor) to (cy + dy * factor)
        }
        return u to v
    }

    private fun applyFxStyle(src: Bitmap, fx: FxStyle, intensity: Float): Bitmap {
        return when (fx) {
            FxStyle.PIXELATE -> {
                val factor = (10 + (intensity * 20).toInt()).coerceIn(6, 36)
                val sw = (src.width / factor).coerceAtLeast(16)
                val sh = (src.height / factor).coerceAtLeast(16)
                val small = Bitmap.createScaledBitmap(src, sw, sh, true)
                val big = Bitmap.createScaledBitmap(small, src.width, src.height, false)
                small.recycle()
                big
            }
            FxStyle.THERMAL, FxStyle.CARTOON_COMIC, FxStyle.SKETCH, FxStyle.NEON_GLOW,
            FxStyle.MATRIX, FxStyle.HOLOGRAM, FxStyle.GLITCH_RGB -> {
                applyPerPixelFx(src, fx, intensity)
            }
            FxStyle.RAINBOW -> {
                val out = src.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(out)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f, 0f, out.width.toFloat(), out.height.toFloat(),
                        intArrayOf(
                            Color.argb((intensity * 78).toInt(), 255, 59, 48),
                            Color.argb((intensity * 78).toInt(), 255, 230, 0),
                            Color.argb((intensity * 78).toInt(), 52, 199, 89),
                            Color.argb((intensity * 78).toInt(), 0, 229, 255),
                            Color.argb((intensity * 78).toInt(), 175, 82, 222),
                        ),
                        null, Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), p)
                out
            }
            FxStyle.SOFT_GLOW -> {
                val blurW = (src.width / 8).coerceAtLeast(16)
                val blurH = (src.height / 8).coerceAtLeast(16)
                val tiny = Bitmap.createScaledBitmap(src, blurW, blurH, true)
                val bloom = Bitmap.createScaledBitmap(tiny, src.width, src.height, true)
                tiny.recycle()
                val out = src.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(out)
                canvas.drawBitmap(bloom, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (intensity * 72).toInt()
                })
                bloom.recycle()
                out
            }
            else -> src
        }
    }

    private fun applyPerPixelFx(src: Bitmap, fx: FxStyle, intensity: Float): Bitmap {
        // Work at max 1280px edge for stylization speed then scale back to preserve crispness
        val scaleDown = max(src.width, src.height) > 1280
        val work = if (scaleDown) {
            val s = 1280f / max(src.width, src.height)
            Bitmap.createScaledBitmap(src, (src.width * s).toInt(), (src.height * s).toInt(), true)
        } else src

        val w = work.width
        val h = work.height
        val pixels = IntArray(w * h)
        work.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val c = pixels[rowOff + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

                var nr = r
                var ng = g
                var nb = b

                when (fx) {
                    FxStyle.THERMAL -> {
                        when {
                            luma < 0.33f -> {
                                val k = luma * 3f
                                nr = (20 + (215 - 20) * k).toInt()
                                ng = (5 + 10 * k).toInt()
                                nb = (140 + (115 - 140) * k).toInt()
                            }
                            luma < 0.66f -> {
                                val k = (luma - 0.33f) * 3f
                                nr = (215 + 40 * k).toInt()
                                ng = (15 + 130 * k).toInt()
                                nb = (115 * (1f - k)).toInt()
                            }
                            else -> {
                                val k = (luma - 0.66f) * 3f
                                nr = 255
                                ng = (145 + 110 * k).toInt()
                                nb = (140 * k).toInt()
                            }
                        }
                    }
                    FxStyle.CARTOON_COMIC -> {
                        val qr = ((r / 51) * 51).coerceIn(0, 255)
                        val qg = ((g / 51) * 51).coerceIn(0, 255)
                        val qb = ((b / 51) * 51).coerceIn(0, 255)
                        val isEdge = if (x < w - 2 && y < h - 2) {
                            val rC = pixels[rowOff + x + 2]
                            val dC = pixels[(y + 2) * w + x]
                            val dr = abs(luma - ((0.299f * ((rC shr 16) and 0xFF) + 0.587f * ((rC shr 8) and 0xFF) + 0.114f * (rC and 0xFF)) / 255f))
                            val dd = abs(luma - ((0.299f * ((dC shr 16) and 0xFF) + 0.587f * ((dC shr 8) and 0xFF) + 0.114f * (dC and 0xFF)) / 255f))
                            (dr + dd) > 0.16f
                        } else false
                        if (isEdge) { nr = 12; ng = 12; nb = 16 } else { nr = qr; ng = qg; nb = qb }
                    }
                    FxStyle.SKETCH -> {
                        val edge = if (x < w - 1 && y < h - 1) {
                            val rC = pixels[rowOff + x + 1]
                            val dC = pixels[(y + 1) * w + x]
                            val lR = (0.299f * ((rC shr 16) and 0xFF) + 0.587f * ((rC shr 8) and 0xFF) + 0.114f * (rC and 0xFF)) / 255f
                            val lD = (0.299f * ((dC shr 16) and 0xFF) + 0.587f * ((dC shr 8) and 0xFF) + 0.114f * (dC and 0xFF)) / 255f
                            ((abs(luma - lR) + abs(luma - lD)) * 6.5f).coerceIn(0f, 1f)
                        } else 0f
                        val ink = ((1f - edge) * (0.85f + 0.15f * luma) * 255f).toInt().coerceIn(0, 255)
                        nr = ink; ng = ink; nb = ink
                    }
                    FxStyle.NEON_GLOW -> {
                        val edge = if (x < w - 2 && y < h - 2) {
                            val rC = pixels[rowOff + x + 2]
                            val dC = pixels[(y + 2) * w + x]
                            ((abs(r - ((rC shr 16) and 0xFF)) + abs(g - ((dC shr 8) and 0xFF))) / 255f * 3.6f).coerceIn(0f, 1.3f)
                        } else 0f
                        val mixY = y.toFloat() / h
                        val nR = (255 * mixY).toInt()
                        val nG = (240 * (1f - mixY)).toInt()
                        val nB = 255
                        nr = (r * 0.5f + nR * edge).toInt().coerceIn(0, 255)
                        ng = (g * 0.5f + nG * edge).toInt().coerceIn(0, 255)
                        nb = (b * 0.5f + nB * edge).toInt().coerceIn(0, 255)
                    }
                    FxStyle.MATRIX -> {
                        val scan = if (y % 6 == 0) 0.65f else 1f
                        nr = (luma * 40f * scan).toInt().coerceIn(0, 255)
                        ng = (luma * 255f * scan).toInt().coerceIn(0, 255)
                        nb = (luma * 75f * scan).toInt().coerceIn(0, 255)
                    }
                    FxStyle.HOLOGRAM -> {
                        val scan = if (y % 4 == 0) 0.78f else 1f
                        val ox = (x + 4).coerceAtMost(w - 1)
                        val rSh = (pixels[rowOff + ox] shr 16) and 0xFF
                        nr = (rSh * 0.45f * scan).toInt().coerceIn(0, 255)
                        ng = (g * 1.1f * scan).toInt().coerceIn(0, 255)
                        nb = (b * 1.35f * scan).toInt().coerceIn(0, 255)
                    }
                    FxStyle.GLITCH_RGB -> {
                        val off = (w * 0.008f * intensity).toInt()
                        val rx = (x + off).coerceIn(0, w - 1)
                        val bx = (x - off).coerceIn(0, w - 1)
                        nr = (pixels[rowOff + rx] shr 16) and 0xFF
                        ng = g
                        nb = pixels[rowOff + bx] and 0xFF
                    }
                    else -> Unit
                }

                val fr = (r + (nr - r) * intensity).roundToInt().coerceIn(0, 255)
                val fg = (g + (ng - g) * intensity).roundToInt().coerceIn(0, 255)
                val fb = (b + (nb - b) * intensity).roundToInt().coerceIn(0, 255)
                out[rowOff + x] = (0xFF shl 24) or (fr shl 16) or (fg shl 8) or fb
            }
        }

        val result = Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
        return if (scaleDown) {
            work.recycle()
            val up = Bitmap.createScaledBitmap(result, src.width, src.height, true)
            result.recycle()
            up
        } else result
    }

    /** Fast unsharp mask for editor sharpness slider & subtle detail pop. */
    fun applyUnsharpMask(src: Bitmap, amount: Float): Bitmap {
        val k = amount.coerceIn(0f, 1.5f)
        if (k < 0.01f) return src.copy(Bitmap.Config.ARGB_8888, false)
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = pixels.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val c = pixels[row + x]
                val up = pixels[row - w + x]
                val dn = pixels[row + w + x]
                val lt = pixels[row + x - 1]
                val rt = pixels[row + x + 1]
                val r = sharpenChannel((c shr 16) and 0xFF, (up shr 16) and 0xFF, (dn shr 16) and 0xFF, (lt shr 16) and 0xFF, (rt shr 16) and 0xFF, k)
                val g = sharpenChannel((c shr 8) and 0xFF, (up shr 8) and 0xFF, (dn shr 8) and 0xFF, (lt shr 8) and 0xFF, (rt shr 8) and 0xFF, k)
                val b = sharpenChannel(c and 0xFF, up and 0xFF, dn and 0xFF, lt and 0xFF, rt and 0xFF, k)
                out[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun sharpenChannel(c: Int, u: Int, d: Int, l: Int, r: Int, k: Float): Int {
        val avg = (u + d + l + r) * 0.25f
        return (c + (c - avg) * k).roundToInt().coerceIn(0, 255)
    }
}
