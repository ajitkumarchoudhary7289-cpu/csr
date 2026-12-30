package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.FaceLandmarkState
import com.example.filters.FaceOverlayDrawer
import com.example.filters.SnapFilter

@Composable
fun FaceOverlayView(
    faces: List<FaceLandmarkState>,
    filter: SnapFilter,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        FaceOverlayDrawer.drawOverlays(
            canvas = drawContext.canvas.nativeCanvas,
            width = size.width,
            height = size.height,
            faces = faces,
            filter = filter,
            intensity = intensity,
        )
    }
}
