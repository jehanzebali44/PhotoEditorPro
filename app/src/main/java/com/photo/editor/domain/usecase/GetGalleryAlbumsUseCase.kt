package com.photo.editor.domain.usecase

import com.photo.editor.domain.repository.Album
import com.photo.editor.domain.repository.ImageRepository

class GetGalleryAlbumsUseCase(private val repository: ImageRepository) {
    operator fun invoke(): List<Album> = repository.getGalleryAlbums()
}
