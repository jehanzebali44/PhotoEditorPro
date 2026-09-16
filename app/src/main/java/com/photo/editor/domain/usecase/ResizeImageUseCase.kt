package com.photo.editor.domain.usecase

import android.graphics.Bitmap

class ResizeImageUseCase {
    operator fun invoke(bitmap: Bitmap, width: Int, height: Int): Bitmap {
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
