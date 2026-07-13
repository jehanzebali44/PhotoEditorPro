package com.photo.editor.core.navigation

sealed class Screen(val route: String) {
    object Permission : Screen("permission")
    object Home : Screen("home")
    object EditPhoto : Screen("edit_photo")
    object RemoveBackground : Screen("remove_background")
    object CompressImage : Screen("compress_image")
    object ResizeImage : Screen("resize_image")
    object ImageConverter : Screen("image_converter")
    object ImageScanner : Screen("image_scanner")
    object ConvertImage : Screen("convert_image")
    object MyCreations : Screen("my_creations")
    object Preview : Screen("preview")
}
