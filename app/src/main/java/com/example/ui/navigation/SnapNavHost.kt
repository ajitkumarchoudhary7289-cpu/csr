package com.example.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.CollageScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.MainShellScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UpscalerScreen
import com.example.viewmodel.CameraViewModel
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.GalleryViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UpscalerViewModel

object SnapRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val CAMERA = "camera"
    const val GALLERY = "gallery"
    const val COLLAGE = "collage"
    const val SETTINGS = "settings"
    const val EDITOR = "editor?uri={uri}"
    const val UPSCALER = "upscaler?uri={uri}"

    fun editor(uri: Uri): String = "editor?uri=${Uri.encode(uri.toString())}"
    fun upscaler(uri: Uri?): String =
        if (uri != null) "upscaler?uri=${Uri.encode(uri.toString())}" else "upscaler?uri="
}

@Composable
fun SnapNavHost(
    settingsViewModel: SettingsViewModel,
) {
    val navController = rememberNavController()
    val cameraViewModel: CameraViewModel = viewModel()
    val galleryViewModel: GalleryViewModel = viewModel()
    val cameraState by cameraViewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = SnapRoutes.SPLASH,
    ) {
        composable(SnapRoutes.SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(SnapRoutes.HOME) {
                        popUpTo(SnapRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(SnapRoutes.HOME) {
            MainShellScreen(
                settingsViewModel = settingsViewModel,
                galleryViewModel = galleryViewModel,
                selectedFilterId = cameraState.selectedFilter.id,
                onOpenCamera = { filterId, category ->
                    if (filterId != null || category != null) {
                        cameraViewModel.applyFilterFromHome(filterId, category)
                    }
                    navController.navigate(SnapRoutes.CAMERA)
                },
                onOpenGallery = { navController.navigate(SnapRoutes.GALLERY) },
                onOpenCollage = { navController.navigate(SnapRoutes.COLLAGE) },
                onOpenEditor = { uri -> navController.navigate(SnapRoutes.editor(uri)) },
                onOpenUpscaler = { uri -> navController.navigate(SnapRoutes.upscaler(uri)) },
                onOpenSettings = { navController.navigate(SnapRoutes.SETTINGS) },
            )
        }

        composable(SnapRoutes.CAMERA) {
            CameraScreen(
                viewModel = cameraViewModel,
                onBackHome = { navController.popBackStack() },
                onOpenGallery = { navController.navigate(SnapRoutes.GALLERY) },
                onOpenSettings = { navController.navigate(SnapRoutes.SETTINGS) },
                onOpenUpscaler = { uri -> navController.navigate(SnapRoutes.upscaler(uri)) },
                onOpenEditor = { uri -> navController.navigate(SnapRoutes.editor(uri)) },
                onOpenCollage = { navController.navigate(SnapRoutes.COLLAGE) },
            )
        }

        composable(SnapRoutes.GALLERY) {
            GalleryScreen(
                viewModel = galleryViewModel,
                onBackToCamera = { navController.popBackStack() },
                onEditPhoto = { uri -> navController.navigate(SnapRoutes.editor(uri)) },
                onUpscalePhoto = { uri -> navController.navigate(SnapRoutes.upscaler(uri)) },
            )
        }

        composable(SnapRoutes.COLLAGE) {
            CollageScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(SnapRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = settingsViewModel,
                capabilities = cameraState.capabilities,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = SnapRoutes.EDITOR,
            arguments = listOf(navArgument("uri") { type = NavType.StringType; defaultValue = "" }),
        ) { backStack ->
            val raw = backStack.arguments?.getString("uri").orEmpty()
            val uri = if (raw.isNotBlank()) Uri.parse(Uri.decode(raw)) else Uri.EMPTY
            val editorVm: EditorViewModel = viewModel()
            EditorScreen(
                photoUri = uri,
                viewModel = editorVm,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = SnapRoutes.UPSCALER,
            arguments = listOf(navArgument("uri") { type = NavType.StringType; defaultValue = "" }),
        ) { backStack ->
            val raw = backStack.arguments?.getString("uri").orEmpty()
            val uri = if (raw.isNotBlank()) Uri.parse(Uri.decode(raw)) else null
            val upscalerVm: UpscalerViewModel = viewModel()
            UpscalerScreen(
                initialUri = uri,
                viewModel = upscalerVm,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
