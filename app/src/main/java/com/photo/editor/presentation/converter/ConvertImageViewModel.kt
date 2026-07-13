package com.photo.editor.presentation.converter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.core.repository.CreationsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ImageFormat(val extension: String, val mimeType: String) {
    JPG("jpg", "image/jpeg"),
    PNG("png", "image/png"),
    WEBP("webp", "image/webp"),
    PDF("pdf", "application/pdf")
}

class ConvertImageViewModel(
    private val repository: CreationsRepository,
    private val context: Context
) : ViewModel() {

    var originalBitmap by mutableStateOf<Bitmap?>(null)
        private set

    var isProcessing by mutableStateOf(false)
        private set

    var selectedFormat by mutableStateOf(ImageFormat.JPG)

    fun setInitialImage(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    BitmapFactory.decodeStream(inputStream)
                } catch (e: Exception) {
                    null
                }
            }
            originalBitmap = bitmap
        }
    }

    fun convertImage(onSuccess: (Uri) -> Unit, onError: (String) -> Unit) {
        val bitmap = originalBitmap ?: return
        isProcessing = true
        
        viewModelScope.launch {
            val resultUri = withContext(Dispatchers.IO) {
                try {
                    val filename = "CONVERTED_${System.currentTimeMillis()}.${selectedFormat.extension}"
                    
                    when (selectedFormat) {
                        ImageFormat.JPG -> repository.saveImage(bitmap, Bitmap.CompressFormat.JPEG, filename, selectedFormat.mimeType)
                        ImageFormat.PNG -> repository.saveImage(bitmap, Bitmap.CompressFormat.PNG, filename, selectedFormat.mimeType)
                        ImageFormat.WEBP -> {
                            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Bitmap.CompressFormat.WEBP_LOSSLESS
                            } else {
                                @Suppress("DEPRECATION")
                                Bitmap.CompressFormat.WEBP
                            }
                            repository.saveImage(bitmap, format, filename, selectedFormat.mimeType)
                        }
                        ImageFormat.PDF -> repository.saveAsPdf(bitmap, filename)
                    }
                } catch (e: Exception) {
                    null
                }
            }
            
            isProcessing = false
            if (resultUri != null) {
                onSuccess(resultUri)
            } else {
                onError("Failed to convert image")
            }
        }
    }
}
