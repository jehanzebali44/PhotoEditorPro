package com.photo.editor.domain.usecase

import android.graphics.Bitmap
import com.photo.editor.core.processor.BackgroundRemoverProcessor

class RemoveBackgroundUseCase {
    suspend operator fun invoke(bitmap: Bitmap): Bitmap? {
        return BackgroundRemoverProcessor.removeBackground(bitmap)
    }
}
