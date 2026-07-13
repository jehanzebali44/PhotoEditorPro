package com.photo.editor.presentation.navigation

import android.net.Uri
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.photo.editor.core.navigation.Screen
import android.graphics.BitmapFactory
import com.photo.editor.core.repository.CreationsRepository
import org.koin.compose.koinInject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.photo.editor.presentation.common.PlaceholderScreen
import com.photo.editor.presentation.editor.EditorScreen
import com.photo.editor.presentation.gallery.GalleryScreen
import com.photo.editor.presentation.home.HomeScreen
import com.photo.editor.presentation.permission.PermissionScreen
import com.photo.editor.presentation.preview.PreviewScreen
import com.photo.editor.presentation.creations.MyCreationsScreen
import com.photo.editor.presentation.bgremove.BackgroundRemoverScreen
import com.photo.editor.presentation.converter.ImageConverterScreen
import com.photo.editor.presentation.converter.ConvertImageScreen
import com.photo.editor.presentation.converter.CompressImageScreen
import com.photo.editor.presentation.converter.ResizeImageScreen

import android.widget.Toast

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Permission.route,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Permission.route) {
            PermissionScreen {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Permission.route) { inclusive = true }
                }
            }
        }
        composable(Screen.Home.route) {
            val context = LocalContext.current
            val creationsRepository = koinInject<CreationsRepository>()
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
                                val savedUri = creationsRepository.saveBitmap(bitmap)
                                if (savedUri != null) {
                                    val encodedSavedUri = Uri.encode(savedUri.toString())
                                    launch(Dispatchers.Main) {
                                        navController.navigate("preview/$encodedSavedUri") {
                                            popUpTo(Screen.Home.route)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HomeScreen(
                onToolClick = { screen ->
                    when (screen) {
                        Screen.EditPhoto -> navController.navigate("gallery")
                        Screen.RemoveBackground -> navController.navigate("gallery_bg_remove")
                        Screen.ImageScanner -> {
                            val options = GmsDocumentScannerOptions.Builder()
                                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                                .setGalleryImportAllowed(true)
                                .build()

                            GmsDocumentScanning.getClient(options)
                                .getStartScanIntent(context as Activity)
                                .addOnSuccessListener { intentSender ->
                                    scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                                }
                        }
                        else -> navController.navigate(screen.route)
                    }
                },
            )
        }
        composable("gallery") {
            GalleryScreen(
                onImageSelected = { uri ->
                    val encodedUri = Uri.encode(uri.toString())
                    navController.navigate("editor/$encodedUri")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("gallery_bg_remove") {
            GalleryScreen(
                onImageSelected = { uri ->
                    val encodedUri = Uri.encode(uri.toString())
                    navController.navigate("bg_remove/$encodedUri")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("gallery_convert") {
            GalleryScreen(
                onImageSelected = { uri ->
                    val encodedUri = Uri.encode(uri.toString())
                    navController.navigate("convert/$encodedUri")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("gallery_compress") {
            GalleryScreen(
                onImageSelected = { uri ->
                    val encodedUri = Uri.encode(uri.toString())
                    navController.navigate("compress/$encodedUri")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("gallery_resize") {
            GalleryScreen(
                onImageSelected = { uri ->
                    val encodedUri = Uri.encode(uri.toString())
                    navController.navigate("resize/$encodedUri")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "bg_remove/{imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val uriString = backStackEntry.arguments?.getString("imageUri")
            val uri = Uri.parse(Uri.decode(uriString))
            BackgroundRemoverScreen(
                imageUri = uri,
                onNavigateToHome = {
                    navController.popBackStack(Screen.Home.route, false)
                },
                onSave = { savedUri ->
                    val encodedSavedUri = Uri.encode(savedUri.toString())
                    navController.navigate("preview/$encodedSavedUri") {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }
        composable(
            route = "editor/{imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val uriString = backStackEntry.arguments?.getString("imageUri")
            val uri = Uri.parse(Uri.decode(uriString))
            EditorScreen(
                imageUri = uri,
                onBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onSave = { savedUri ->
                    val encodedSavedUri = Uri.encode(savedUri.toString())
                    navController.navigate("preview/$encodedSavedUri") {
                        popUpTo("editor/$uriString") { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "preview/{imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val uriString = backStackEntry.arguments?.getString("imageUri")
            val uri = Uri.parse(Uri.decode(uriString))
            PreviewScreen(
                imageUri = uri,
                onBack = { 
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.CompressImage.route) { PlaceholderScreen("Compress Image") { navController.popBackStack() } }
        composable(Screen.ResizeImage.route) { PlaceholderScreen("Resize Image") { navController.popBackStack() } }
        composable(Screen.ImageConverter.route) { 
            ImageConverterScreen(
                onToolClick = { screen ->
                    when (screen) {
                        Screen.ConvertImage -> navController.navigate("gallery_convert")
                        Screen.CompressImage -> navController.navigate("gallery_compress")
                        Screen.ResizeImage -> navController.navigate("gallery_resize")
                        else -> navController.navigate(screen.route)
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "resize/{imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val context = LocalContext.current
            val uriString = backStackEntry.arguments?.getString("imageUri")
            val uri = Uri.parse(Uri.decode(uriString))
            ResizeImageScreen(
                imageUri = uri,
                onBack = { navController.popBackStack() },
                onSuccess = { savedUri ->
                    val encodedSavedUri = Uri.encode(savedUri.toString())
                    Toast.makeText(context, "Image resized successfully!", Toast.LENGTH_SHORT).show()
                    navController.navigate("preview/$encodedSavedUri") {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }
        composable(
            route = "compress/{imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val context = LocalContext.current
            val uriString = backStackEntry.arguments?.getString("imageUri")
            val uri = Uri.parse(Uri.decode(uriString))
            CompressImageScreen(
                imageUri = uri,
                onBack = { navController.popBackStack() },
                onSuccess = { savedUri ->
                    val encodedSavedUri = Uri.encode(savedUri.toString())
                    Toast.makeText(context, "Image compressed successfully!", Toast.LENGTH_SHORT).show()
                    navController.navigate("preview/$encodedSavedUri") {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }
        composable(
            route = "convert/{imageUri}",
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val context = LocalContext.current
            val uriString = backStackEntry.arguments?.getString("imageUri")
            val uri = Uri.parse(Uri.decode(uriString))
            ConvertImageScreen(
                imageUri = uri,
                onBack = { navController.popBackStack() },
                onSuccess = { savedUri, format ->
                    Toast.makeText(context, "Image converted successfully!", Toast.LENGTH_SHORT).show()
                    if (format == com.photo.editor.presentation.converter.ImageFormat.PDF) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    } else {
                        val encodedSavedUri = Uri.encode(savedUri.toString())
                        navController.navigate("preview/$encodedSavedUri") {
                            popUpTo(Screen.Home.route)
                        }
                    }
                }
            )
        }
        composable(Screen.ConvertImage.route) { PlaceholderScreen("Convert Image") { navController.popBackStack() } }
        composable(Screen.MyCreations.route) { 
            MyCreationsScreen(
                onBack = { navController.popBackStack() },
                onImageClick = { uri ->
                    val encodedUri = Uri.encode(uri.toString())
                    navController.navigate("preview/$encodedUri")
                }
            )
        }
    }
}
