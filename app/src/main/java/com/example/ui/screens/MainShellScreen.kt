package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.filters.FilterCategory
import com.example.ui.components.GlowBottomBar
import com.example.ui.components.HomeTab
import com.example.viewmodel.GalleryViewModel
import com.example.viewmodel.SettingsViewModel

/**
 * Main cosmic Home shell containing the 4 studio tabs (Home, Explore, Saved, Tools)
 * plus the floating center glowing Camera FAB.
 */
@Composable
fun MainShellScreen(
    settingsViewModel: SettingsViewModel,
    galleryViewModel: GalleryViewModel,
    selectedFilterId: String,
    onOpenCamera: (filterId: String?, category: FilterCategory?) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenCollage: () -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onOpenUpscaler: (Uri?) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val galleryState by galleryViewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(HomeTab.HOME) }
    var exploreInitialCategory by remember { mutableStateOf(FilterCategory.ALL) }

    LaunchedEffect(Unit) {
        galleryViewModel.loadPhotos()
    }

    if (currentTab != HomeTab.HOME) {
        BackHandler { currentTab = HomeTab.HOME }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (currentTab) {
            HomeTab.HOME -> {
                HomeScreen(
                    galleryPhotos = galleryState.photos,
                    favoriteFilterIds = settings.favoriteFilterIds,
                    selectedFilterId = selectedFilterId,
                    onOpenCamera = onOpenCamera,
                    onOpenExplore = { cat ->
                        exploreInitialCategory = cat
                        currentTab = HomeTab.EXPLORE
                    },
                    onOpenCollage = onOpenCollage,
                    onOpenGallery = onOpenGallery,
                    onOpenUpscaler = onOpenUpscaler,
                    onOpenSettings = onOpenSettings,
                    onToggleFavorite = { id -> settingsViewModel.toggleFavoriteFilter(id) },
                )
            }
            HomeTab.EXPLORE -> {
                ExploreFiltersScreen(
                    initialCategory = exploreInitialCategory,
                    favoriteFilterIds = settings.favoriteFilterIds,
                    onSelectFilter = { id, cat -> onOpenCamera(id, cat) },
                    onToggleFavorite = { id -> settingsViewModel.toggleFavoriteFilter(id) },
                )
            }
            HomeTab.SAVED -> {
                SavedScreen(
                    favoriteFilterIds = settings.favoriteFilterIds,
                    galleryPhotos = galleryState.photos,
                    onSelectFilter = { id, cat -> onOpenCamera(id, cat) },
                    onToggleFavorite = { id -> settingsViewModel.toggleFavoriteFilter(id) },
                    onOpenGallery = onOpenGallery,
                    onEditPhoto = onOpenEditor,
                )
            }
            HomeTab.TOOLS -> {
                ToolsHubScreen(
                    latestPhotoUri = galleryState.photos.firstOrNull()?.uri,
                    onOpenCamera = { onOpenCamera(null, null) },
                    onOpenCollage = onOpenCollage,
                    onOpenUpscaler = onOpenUpscaler,
                    onOpenEditor = onOpenEditor,
                    onOpenGallery = onOpenGallery,
                    onOpenSettings = onOpenSettings,
                )
            }
        }

        GlowBottomBar(
            selectedTab = currentTab,
            onSelectTab = { currentTab = it },
            onOpenCamera = { onOpenCamera(null, null) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
