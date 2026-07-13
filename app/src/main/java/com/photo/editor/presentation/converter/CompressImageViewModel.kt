package com.photo.editor.presentation.converter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.core.repository.CreationsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompressImageViewModel(
    private val repository: CreationsRepository,
    private val context: Context
) : ViewModel() {

    var originalBitmap by mutableStateOf<Bitmap?>(null)
        private set

    var isProcessing by mutableStateOf(false)
        private set

    var compressionQuality by mutableStateOf(0.7f)
    
    var originalSize by mutableStateOf(0L)
        private set

    fun setInitialImage(uri: Uri) {
        viewModelScope.launch {
            val (bitmap, size) = withContext(Dispatchers.IO) {
                try {
                    val bitmap = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                    
                    var size = 0L
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (cursor.moveToFirst()) {
                            size = cursor.getLong(sizeIndex)
                        }
                    }
                    bitmap to size
                } catch (e: Exception) {
                    null to 0L
                }
            }
            originalBitmap = bitmap
            originalSize = size
        }
    }

    fun compressImage(onSuccess: (Uri) -> Unit, onError: (String) -> Unit) {
        val bitmap = originalBitmap ?: return
        isProcessing = true
        
        viewModelScope.launch {
            val resultUri = withContext(Dispatchers.IO) {
                try {
                    val quality = (compressionQuality * 100).toInt()
                    val filename = "COMPRESSED_${System.currentTimeMillis()}.jpg"
                    repository.saveImage(bitmap, Bitmap.CompressFormat.JPEG, filename, "image/jpeg", quality)
                } catch (e: Exception) {
                    null
                }
            }
            
            isProcessing = false
            if (resultUri != null) {
                onSuccess(resultUri)
            } else {
                onError("Failed to compress image")
            }
        }
    }
}
