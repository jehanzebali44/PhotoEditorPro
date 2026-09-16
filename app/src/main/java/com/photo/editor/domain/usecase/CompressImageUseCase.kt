package com.photo.editor.domain.usecase

import android.graphics.Bitmap
import android.net.Uri

class CompressImageUseCase(
    private val saveImageUseCase: SaveImageUseCase
) {
    operator fun invoke(bitmap: Bitmap, quality: Int): Uri? {
        return saveImageUseCase.saveWithFormat(bitmap, Bitmap.CompressFormat.JPEG, "image/jpeg", "jpg", quality)
    }
}
