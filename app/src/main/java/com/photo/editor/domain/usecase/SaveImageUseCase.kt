package com.photo.editor.domain.usecase

import android.graphics.Bitmap
import android.net.Uri
import com.photo.editor.domain.repository.CreationsRepository

class SaveImageUseCase(private val repository: CreationsRepository) {
    
    fun saveBitmap(bitmap: Bitmap, prefix: String = "IMG"): Uri? {
        val filename = "${prefix}_${System.currentTimeMillis()}.jpg"
        return repository.saveBitmap(bitmap, filename)
    }

    fun savePng(bitmap: Bitmap, prefix: String = "BG_REMOVED"): Uri? {
        val filename = "${prefix}_${System.currentTimeMillis()}.png"
        return repository.savePng(bitmap, filename)
    }

    fun saveAsPdf(bitmap: Bitmap): Uri? {
        val filename = "PDF_${System.currentTimeMillis()}.pdf"
        return repository.saveAsPdf(bitmap, filename)
    }

    fun saveAsBmp(bitmap: Bitmap): Uri? {
        val filename = "BMP_${System.currentTimeMillis()}.bmp"
        return repository.saveAsBmp(bitmap, filename)
    }
    
    fun saveToCache(bitmap: Bitmap): Uri {
        return repository.saveBitmapToCache(bitmap)
    }

    fun saveWithFormat(bitmap: Bitmap, format: Bitmap.CompressFormat, mimeType: String, extension: String, quality: Int = 100): Uri? {
        val filename = "CONVERTED_${System.currentTimeMillis()}.$extension"
        return repository.saveImage(bitmap, format, filename, mimeType, quality)
    }
}
