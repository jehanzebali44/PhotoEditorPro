package com.photo.editor.core.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface Routes {
    @Serializable
    data object Splash : Routes
    
    @Serializable
    data object Language : Routes
    
    @Serializable
    data object Onboarding : Routes
    
    @Serializable
    data object Permission : Routes
    
    @Serializable
    data object Home : Routes
    
    @Serializable
    data object Gallery : Routes
    
    @Serializable
    data object GalleryBgRemove : Routes
    
    @Serializable
    data object GalleryConvert : Routes
    
    @Serializable
    data object GalleryCompress : Routes
    
    @Serializable
    data object GalleryResize : Routes
    
    @Serializable
    data class Editor(val imageUri: String) : Routes
    
    @Serializable
    data class BackgroundRemover(val imageUri: String) : Routes
    
    @Serializable
    data class Preview(val imageUri: String) : Routes
    
    @Serializable
    data object ImageConverter : Routes
    
    @Serializable
    data class CompressImage(val imageUri: String? = null) : Routes
    
    @Serializable
    data class ResizeImage(val imageUri: String? = null) : Routes
    
    @Serializable
    data class ConvertImage(val imageUri: String? = null) : Routes
    
    @Serializable
    data object MyCreations : Routes
    
    @Serializable
    data object ImageScanner : Routes
}
