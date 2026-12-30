package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.BrandLogoMark
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCoralOrange
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow
import com.example.ui.theme.SoftLavender

@Composable
fun ToolsHubScreen(
    latestPhotoUri: Uri?,
    onOpenCamera: () -> Unit,
    onOpenCollage: () -> Unit,
    onOpenUpscaler: (Uri?) -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val editPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onOpenEditor(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF130E2E), MidnightBg, MidnightDeep)))
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "SNAP FX Studio",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
        )
        Text(
            text = "Creative offline tools • Powered by AJIT TECHNOLOGIES",
            style = MaterialTheme.typography.bodyMedium,
            color = SoftLavender,
        )
        Spacer(modifier = Modifier.height(6.dp))

        StudioToolCard(
            title = "Live AR Camera",
            subtitle = "60 real-time face filters, timer, night boost & selfie ring flash",
            icon = Icons.Outlined.PhotoCamera,
            accentColors = listOf(NeonElectricBlue, NeonViolet),
            testTag = "tool_camera",
            onClick = onOpenCamera,
        )
        StudioToolCard(
            title = "8K AI Upscaler",
            subtitle = "On-device tiled super-resolution, denoise & face detail recovery",
            icon = Icons.Outlined.AutoAwesome,
            accentColors = listOf(NeonGold, NeonCoralOrange),
            testTag = "tool_upscaler",
            onClick = { onOpenUpscaler(latestPhotoUri) },
        )
        StudioToolCard(
            title = "Photo Collage Maker",
            subtitle = "Arrange 2 to 4 photos into stylish grids with custom borders",
            icon = Icons.Outlined.GridView,
            accentColors = listOf(CyanAccent, NeonElectricBlue),
            testTag = "tool_collage",
            onClick = onOpenCollage,
        )
        StudioToolCard(
            title = "Photo Editor & Stickers",
            subtitle = "Brightness, contrast, saturation, stickers, filters, draw & crop",
            icon = Icons.Outlined.Edit,
            accentColors = listOf(NeonHotPink, NeonViolet),
            testTag = "tool_editor",
            onClick = {
                if (latestPhotoUri != null) {
                    onOpenEditor(latestPhotoUri)
                } else {
                    editPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            },
        )
        StudioToolCard(
            title = "SNAP FX Gallery",
            subtitle = "View, zoom, share & manage your offline captures",
            icon = Icons.Outlined.Collections,
            accentColors = listOf(NeonViolet, CyanAccent),
            testTag = "tool_gallery",
            onClick = onOpenGallery,
        )
        StudioToolCard(
            title = "Camera Settings",
            subtitle = "Resolution, photo quality, grid lines, flash & appearance",
            icon = Icons.Outlined.Settings,
            accentColors = listOf(Color(0xFF64748B), Color(0xFF334155)),
            testTag = "tool_settings",
            onClick = onOpenSettings,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CosmicCard)
                .border(1.dp, CosmicCardBorder, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandLogoMark(size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SnapYellow, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("100% Offline • Camera Only", style = MaterialTheme.typography.labelLarge, color = SnapYellow)
                }
                Text(
                    "No login, no cloud uploads, no tracking. Your photos stay private on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                )
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColors: List<Color>,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CosmicCard)
            .border(1.dp, CosmicCardBorder, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(accentColors)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SoftLavender)
    }
}
