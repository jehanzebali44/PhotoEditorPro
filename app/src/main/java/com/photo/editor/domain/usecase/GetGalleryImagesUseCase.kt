package com.photo.editor.domain.usecase

import android.net.Uri
import com.photo.editor.domain.repository.ImageRepository

class GetGalleryImagesUseCase(private val repository: ImageRepository) {
    operator fun invoke(albumId: String? = null): List<Uri> = repository.getGalleryImages(albumId)
}
