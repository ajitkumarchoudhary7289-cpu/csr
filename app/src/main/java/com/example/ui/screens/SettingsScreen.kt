package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CameraCapabilities
import com.example.data.FlashPreference
import com.example.data.GridMode
import com.example.data.PhotoQuality
import com.example.ui.components.BrandLogoMark
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SnapYellow
import com.example.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    capabilities: CameraCapabilities,
    onBack: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Section 1: Capture & Quality
            SettingsSection(title = stringResource(R.string.settings_section_capture)) {
                Text(stringResource(R.string.settings_photo_quality), style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhotoQuality.entries.forEach { q ->
                        OptionChip(
                            label = q.label.substringBefore(" "),
                            selected = settings.photoQuality == q,
                            onClick = { viewModel.setPhotoQuality(q) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Dynamic hardware-supported resolutions
                if (capabilities.supportedResolutions.isNotEmpty()) {
                    SettingsDivider()
                    Text(stringResource(R.string.settings_resolution), style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            OptionChip(
                                label = "Auto Max",
                                selected = settings.selectedResolutionWidth == 0,
                                onClick = { viewModel.setResolution(0, 0) },
                            )
                        }
                        items(capabilities.supportedResolutions) { size ->
                            val mp = (size.width.toLong() * size.height.toLong()) / 1_000_000f
                            val selected = settings.selectedResolutionWidth == size.width &&
                                settings.selectedResolutionHeight == size.height
                            OptionChip(
                                label = "${size.width}×${size.height} (${mp.toInt()}MP)",
                                selected = selected,
                                onClick = { viewModel.setResolution(size.width, size.height) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_native_8k_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (capabilities.hasFlash) {
                    SettingsDivider()
                    Text(stringResource(R.string.settings_flash_pref), style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlashPreference.entries.forEach { f ->
                            OptionChip(
                                label = f.label,
                                selected = settings.flashPreference == f,
                                onClick = { viewModel.setFlashPreference(f) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_save_original),
                    subtitle = "Save an unfiltered copy alongside filtered shots",
                    checked = settings.saveOriginalPhoto,
                    onCheckedChange = { viewModel.setSaveOriginalPhoto(it) },
                    testTag = "switch_save_original",
                )
            }

            // Section 2: Composition & Effects
            SettingsSection(title = stringResource(R.string.settings_section_composition)) {
                Text(stringResource(R.string.settings_grid_lines), style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GridMode.entries) { grid ->
                        OptionChip(
                            label = grid.label,
                            selected = settings.gridMode == grid,
                            onClick = { viewModel.setGridMode(grid) },
                        )
                    }
                }

                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_mirror_front),
                    subtitle = "Flip front selfie preview and captured photos",
                    checked = settings.mirrorFrontCamera,
                    onCheckedChange = { viewModel.setMirrorFrontCamera(it) },
                    testTag = "switch_mirror_front",
                )

                SettingsDivider()
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_shutter_sound),
                    subtitle = "Plays when system ringer mode permits",
                    checked = settings.shutterSoundEnabled,
                    onCheckedChange = { viewModel.setShutterSoundEnabled(it) },
                    testTag = "switch_shutter_sound",
                )

                SettingsDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.settings_filter_intensity), style = MaterialTheme.typography.bodyLarge)
                    Text("${(settings.defaultFilterIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = settings.defaultFilterIntensity,
                    onValueChange = { viewModel.setDefaultFilterIntensity(it) },
                    colors = SliderDefaults.colors(
                        thumbColor = SnapYellow,
                        activeTrackColor = SnapYellow,
                    ),
                )
            }

            // Section 3: Appearance
            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_dark_mode),
                    subtitle = "Use signature obsidian black & yellow UI",
                    checked = settings.darkMode,
                    onCheckedChange = { viewModel.setDarkMode(it) },
                    testTag = "switch_dark_mode",
                )
            }

            // Section 4: Privacy & Brand Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoMark(size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(R.string.brand_subtitle),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SnapYellow.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SnapYellow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.privacy_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_privacy_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_version),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = SnapYellow,
            ),
        )
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SnapYellow else Color.Black.copy(alpha = 0.22f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) ObsidianBlack else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
