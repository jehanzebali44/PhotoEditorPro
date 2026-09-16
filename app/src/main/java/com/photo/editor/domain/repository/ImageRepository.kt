package com.photo.editor.domain.repository

import android.net.Uri

data class Album(val id: String, val name: String, val count: Int)

interface ImageRepository {
    fun getGalleryImages(albumId: String? = null): List<Uri>
    fun getGalleryAlbums(): List<Album>
}
