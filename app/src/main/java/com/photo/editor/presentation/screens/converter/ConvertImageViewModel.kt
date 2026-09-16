package com.photo.editor.presentation.screens.converter

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.domain.usecase.ConvertImageUseCase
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
    private val convertImageUseCase: ConvertImageUseCase,
    private val context: Context
) : ViewModel() {

    var originalBitmap by mutableStateOf<android.graphics.Bitmap?>(null)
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
                } catch (e: Exception) { null }
            }
            originalBitmap = bitmap
        }
    }

    fun convertImage(onSuccess: (Uri) -> Unit, onError: (String) -> Unit) {
        val bitmap = originalBitmap ?: return
        isProcessing = true
        viewModelScope.launch {
            val resultUri = withContext(Dispatchers.IO) {
                convertImageUseCase(bitmap, selectedFormat)
            }
            isProcessing = false
            if (resultUri != null) onSuccess(resultUri) else onError("Failed to convert image")
        }
    }
}
