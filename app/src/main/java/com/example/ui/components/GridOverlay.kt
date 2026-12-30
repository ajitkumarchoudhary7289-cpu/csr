package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.GridMode

@Composable
fun GridOverlay(
    gridMode: GridMode,
    modifier: Modifier = Modifier,
) {
    if (gridMode == GridMode.OFF) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = Color.White.copy(alpha = 0.36f)
        val stroke = 1.dp.toPx()

        when (gridMode) {
            GridMode.THIRDS -> {
                drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
                drawLine(lineColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), stroke)
                drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
                drawLine(lineColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), stroke)
            }
            GridMode.GOLDEN -> {
                val r1 = 0.382f
                val r2 = 0.618f
                drawLine(lineColor, Offset(w * r1, 0f), Offset(w * r1, h), stroke)
                drawLine(lineColor, Offset(w * r2, 0f), Offset(w * r2, h), stroke)
                drawLine(lineColor, Offset(0f, h * r1), Offset(w, h * r1), stroke)
                drawLine(lineColor, Offset(0f, h * r2), Offset(w, h * r2), stroke)
            }
            GridMode.CROSSHAIR -> {
                val cx = w / 2f
                val cy = h / 2f
                val len = 24.dp.toPx()
                drawLine(lineColor, Offset(cx - len, cy), Offset(cx + len, cy), stroke * 1.5f)
                drawLine(lineColor, Offset(cx, cy - len), Offset(cx, cy + len), stroke * 1.5f)
                drawCircle(lineColor, radius = 14.dp.toPx(), center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            }
            GridMode.OFF -> Unit
        }
    }
}
