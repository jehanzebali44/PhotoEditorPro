package com.photo.editor.presentation.navigation

import android.net.Uri
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import android.graphics.BitmapFactory
import org.koin.compose.koinInject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.photo.editor.presentation.screens.common.PlaceholderScreen
import com.photo.editor.presentation.screens.editor.EditorScreen
import com.photo.editor.presentation.screens.gallery.GalleryScreen
import com.photo.editor.presentation.screens.home.HomeScreen
import com.photo.editor.presentation.screens.permission.PermissionScreen
import com.photo.editor.presentation.screens.preview.PreviewScreen
import com.photo.editor.presentation.screens.creations.MyCreationsScreen
import com.photo.editor.presentation.screens.bgremove.BackgroundRemoverScreen
import com.photo.editor.presentation.screens.converter.ImageConverterScreen
import com.photo.editor.presentation.screens.converter.ConvertImageScreen
import com.photo.editor.presentation.screens.converter.CompressImageScreen
import com.photo.editor.presentation.screens.converter.ResizeImageScreen
import com.photo.editor.presentation.screens.converter.ImageFormat
import com.photo.editor.presentation.screens.splash.SplashScreen
import com.photo.editor.presentation.screens.language.LanguageScreen
import com.photo.editor.presentation.screens.onboarding.OnboardingScreen
import com.photo.editor.core.navigation.Routes
import com.photo.editor.R

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.net.toUri

@Composable
fun NavGraph(
    activity: ComponentActivity,
    navController: NavHostController,
    startDestination: Routes = Routes.Splash,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable<Routes.Splash> {
            SplashScreen(
                activity = activity,
                onNavigateNext = { state ->
                    when (state) {
                        is com.photo.editor.presentation.screens.splash.NavigationState.NavigateToLanguage -> {
                            navController.navigate(Routes.Language) {
                                popUpTo(Routes.Splash) { inclusive = true }
                            }
                        }
                        is com.photo.editor.presentation.screens.splash.NavigationState.NavigateToOnboarding -> {
                            navController.navigate(Routes.Onboarding) {
                                popUpTo(Routes.Splash) { inclusive = true }
                            }
                        }
                        is com.photo.editor.presentation.screens.splash.NavigationState.NavigateToHome -> {
                            navController.navigate(Routes.Home) {
                                popUpTo(Routes.Splash) { inclusive = true }
                            }
                        }
                        is com.photo.editor.presentation.screens.splash.NavigationState.NavigateToMain -> {
                            navController.navigate(Routes.Home) {
                                popUpTo(Routes.Splash) { inclusive = true }
                            }
                        }
                        com.photo.editor.presentation.screens.splash.NavigationState.Idle -> {
                            // Do nothing
                        }
                        else -> {
                            // Handle other states like ADFailed if needed
                        }
                    }
                }
            )
        }
        composable<Routes.Language> {
            LanguageScreen(
                onProceed = {
                    navController.navigate(Routes.Onboarding) {
                        popUpTo(Routes.Language) { inclusive = true }
                    }
                }
            )
        }
        composable<Routes.Onboarding> {
            OnboardingScreen(
                onFinish = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Onboarding) { inclusive = true }
                    }
                }
            )
        }
        composable<Routes.Permission> {
            PermissionScreen {
                navController.navigate(Routes.Home) {
                    popUpTo(Routes.Permission) { inclusive = true }
                }
            }
        }
        composable<Routes.Home> {
            val context = LocalContext.current
            val saveImageUseCase = koinInject<com.photo.editor.domain.usecase.SaveImageUseCase>()
            val scannerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                    scanResult?.pages?.firstOrNull()?.imageUri?.let { uri ->
                        CoroutineScope(Dispatchers.IO).launch {
                            val inputStream = context.contentResolver.openInputStream(uri)
                            val bitmap = BitmapFactory.decodeStream(inputStream)
                            if (bitmap != null) {
                                val savedUri = saveImageUseCase.saveBitmap(bitmap, "SCAN")
                                if (savedUri != null) {
                                    launch(Dispatchers.Main) {
                                        navController.navigate(Routes.Preview(savedUri.toString())) {
                                            popUpTo(Routes.Home)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HomeScreen(
                onToolClick = { route ->
                    navController.navigate(route)
                },
            )
        }
        composable<Routes.Gallery> {
            GalleryScreen(
                onImageSelected = { uri ->
                    navController.navigate(Routes.Editor(uri.toString()))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.GalleryBgRemove> {
            GalleryScreen(
                onImageSelected = { uri ->
                    navController.navigate(Routes.BackgroundRemover(uri.toString()))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.GalleryConvert> {
            GalleryScreen(
                onImageSelected = { uri ->
                    navController.navigate(Routes.ConvertImage(uri.toString()))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.GalleryCompress> {
            GalleryScreen(
                onImageSelected = { uri ->
                    navController.navigate(Routes.CompressImage(uri.toString()))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.GalleryResize> {
            GalleryScreen(
                onImageSelected = { uri ->
                    navController.navigate(Routes.ResizeImage(uri.toString()))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.BackgroundRemover> { backStackEntry ->
            val route: Routes.BackgroundRemover = backStackEntry.toRoute()
            val uri = route.imageUri.toUri()
            BackgroundRemoverScreen(
                imageUri = uri,
                onNavigateToHome = {
                    navController.popBackStack(Routes.Home, false)
                },
                onSave = { savedUri ->
                    navController.navigate(Routes.Preview(savedUri.toString())) {
                        popUpTo(Routes.Home)
                    }
                }
            )
        }
        composable<Routes.Editor> { backStackEntry ->
            val route: Routes.Editor = backStackEntry.toRoute()
            val uri = route.imageUri.toUri()
            EditorScreen(
                imageUri = uri,
                onBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                },
                onSave = { savedUri ->
                    navController.navigate(Routes.Preview(savedUri.toString())) {
                        popUpTo(Routes.Editor(route.imageUri)) { inclusive = true }
                    }
                }
            )
        }
        composable<Routes.Preview> { backStackEntry ->
            val route: Routes.Preview = backStackEntry.toRoute()
            val uri = route.imageUri.toUri()
            PreviewScreen(
                imageUri = uri,
                onBack = { 
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                }
            )
        }
        composable<Routes.ImageConverter> { 
            ImageConverterScreen(
                onToolClick = { route ->
                    navController.navigate(route)
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.ResizeImage> { backStackEntry ->
            val route: Routes.ResizeImage = backStackEntry.toRoute()
            if (route.imageUri == null) {
                PlaceholderScreen(stringResource(R.string.screen_title_resize)) { navController.popBackStack() }
            } else {
                val context = LocalContext.current
                val uri = route.imageUri.toUri()
                ResizeImageScreen(
                    imageUri = uri,
                    onBack = { navController.popBackStack() },
                    onSuccess = { savedUri ->
                        Toast.makeText(context, R.string.toast_resized_success, Toast.LENGTH_SHORT).show()
                        navController.navigate(Routes.Preview(savedUri.toString())) {
                            popUpTo(Routes.Home)
                        }
                    }
                )
            }
        }
        composable<Routes.CompressImage> { backStackEntry ->
            val route: Routes.CompressImage = backStackEntry.toRoute()
            if (route.imageUri == null) {
                PlaceholderScreen(stringResource(R.string.screen_title_compress)) { navController.popBackStack() }
            } else {
                val context = LocalContext.current
                val uri = route.imageUri.toUri()
                CompressImageScreen(
                    imageUri = uri,
                    onBack = { navController.popBackStack() },
                    onSuccess = { savedUri ->
                        Toast.makeText(context, R.string.toast_compressed_success, Toast.LENGTH_SHORT).show()
                        navController.navigate(Routes.Preview(savedUri.toString())) {
                            popUpTo(Routes.Home)
                        }
                    }
                )
            }
        }
        composable<Routes.ConvertImage> { backStackEntry ->
            val route: Routes.ConvertImage = backStackEntry.toRoute()
            if (route.imageUri == null) {
                PlaceholderScreen(stringResource(R.string.screen_title_convert)) { navController.popBackStack() }
            } else {
                val context = LocalContext.current
                val uri = route.imageUri.toUri()
                ConvertImageScreen(
                    imageUri = uri,
                    onBack = { navController.popBackStack() },
                    onSuccess = { savedUri, format ->
                        Toast.makeText(context, R.string.toast_converted_success, Toast.LENGTH_SHORT).show()
                        if (format == ImageFormat.PDF) {
                            navController.navigate(Routes.Home) {
                                popUpTo(Routes.Home) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Routes.Preview(savedUri.toString())) {
                                popUpTo(Routes.Home)
                            }
                        }
                    }
                )
            }
        }
        composable<Routes.MyCreations> { 
            MyCreationsScreen(
                onBack = { navController.popBackStack() },
                onImageClick = { uri ->
                    navController.navigate(Routes.Preview(uri.toString()))
                }
            )
        }
    }
}
