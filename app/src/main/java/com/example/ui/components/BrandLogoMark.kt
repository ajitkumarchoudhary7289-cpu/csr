package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow

/** Original geometric SNAP FX PRO camera aperture mark drawn crisp at any size. */
@Composable
fun BrandLogoMark(
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.54f

        // Camera top viewfinder hump
        val hump = Path().apply {
            moveTo(w * 0.30f, h * 0.24f)
            lineTo(w * 0.38f, h * 0.13f)
            lineTo(w * 0.62f, h * 0.13f)
            lineTo(w * 0.70f, h * 0.24f)
            close()
        }
        drawPath(hump, color = SnapYellow)

        // Rounded camera body
        drawRoundRect(
            color = SnapYellow,
            topLeft = Offset(w * 0.08f, h * 0.22f),
            size = Size(w * 0.84f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
        )

        // Outer lens ring (Obsidian)
        drawCircle(color = ObsidianBlack, radius = w * 0.255f, center = Offset(cx, cy))
        // Crisp white precision ring
        drawCircle(
            color = PureWhite,
            radius = w * 0.205f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.036f),
        )
        // Inner aperture blades
        drawCircle(color = ObsidianBlack, radius = w * 0.165f, center = Offset(cx, cy))
        val bladeCount = 6
        for (i in 0 until bladeCount) {
            rotate(degrees = i * (360f / bladeCount), pivot = Offset(cx, cy)) {
                val blade = Path().apply {
                    moveTo(cx + w * 0.055f, cy - w * 0.055f)
                    lineTo(cx + w * 0.15f, cy - w * 0.02f)
                    lineTo(cx + w * 0.08f, cy + w * 0.12f)
                    close()
                }
                drawPath(blade, color = SnapYellow)
            }
        }
        drawCircle(color = ObsidianBlack, radius = w * 0.068f, center = Offset(cx, cy))

        // 4-point spark lens glint
        val sx = w * 0.77f
        val sy = h * 0.34f
        val sr = w * 0.075f
        val spark = Path().apply {
            moveTo(sx, sy - sr)
            quadraticTo(sx, sy, sx + sr, sy)
            quadraticTo(sx, sy, sx, sy + sr)
            quadraticTo(sx, sy, sx - sr, sy)
            quadraticTo(sx, sy, sx, sy - sr)
            close()
        }
        drawPath(spark, color = PureWhite)
    }
}
