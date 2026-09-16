package com.photo.editor.domain.usecase

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import com.photo.editor.presentation.screens.converter.ImageFormat

class ConvertImageUseCase(
    private val saveImageUseCase: SaveImageUseCase
) {
    operator fun invoke(bitmap: Bitmap, format: ImageFormat): Uri? {
        return when (format) {
            ImageFormat.JPG -> saveImageUseCase.saveWithFormat(bitmap, Bitmap.CompressFormat.JPEG, format.mimeType, format.extension)
            ImageFormat.PNG -> saveImageUseCase.saveWithFormat(bitmap, Bitmap.CompressFormat.PNG, format.mimeType, format.extension)
            ImageFormat.WEBP -> {
                val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSLESS else { @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP }
                saveImageUseCase.saveWithFormat(bitmap, compressFormat, format.mimeType, format.extension)
            }
            ImageFormat.PDF -> saveImageUseCase.saveAsPdf(bitmap)
        }
    }
}
