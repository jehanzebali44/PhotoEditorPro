package com.photo.editor.domain.repository

import android.graphics.Bitmap
import android.net.Uri

interface CreationsRepository {
    fun saveImage(
        bitmap: Bitmap,
        format: Bitmap.CompressFormat,
        filename: String,
        mimeType: String,
        quality: Int = 100
    ): Uri?

    fun saveAsPdf(bitmap: Bitmap, filename: String): Uri?
    fun saveAsBmp(bitmap: Bitmap, filename: String): Uri?
    fun saveBitmap(bitmap: Bitmap, filename: String): Uri?
    fun savePng(bitmap: Bitmap, filename: String): Uri?
    fun saveBitmapToCache(bitmap: Bitmap): Uri
    fun getAllCreations(): List<Uri>
}
