package com.photo.editor.presentation.screens.converter

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.domain.usecase.CompressImageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompressImageViewModel(
    private val compressImageUseCase: CompressImageUseCase,
    private val context: Context
) : ViewModel() {

    var originalBitmap by mutableStateOf<android.graphics.Bitmap?>(null)
        private set

    var isProcessing by mutableStateOf(false)
        private set

    var compressionQuality by mutableFloatStateOf(0.8f)
    var originalSize by mutableLongStateOf(0L)

    fun setInitialImage(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (cursor.moveToFirst()) originalSize = cursor.getLong(sizeIndex)
                    }
                    BitmapFactory.decodeStream(inputStream)
                } catch (e: Exception) { null }
            }
            originalBitmap = bitmap
        }
    }

    fun compressImage(onSuccess: (Uri) -> Unit, onError: (String) -> Unit) {
        val bitmap = originalBitmap ?: return
        isProcessing = true
        viewModelScope.launch {
            val resultUri = withContext(Dispatchers.IO) {
                compressImageUseCase(bitmap, (compressionQuality * 100).toInt())
            }
            isProcessing = false
            if (resultUri != null) onSuccess(resultUri) else onError("Failed to compress image")
        }
    }
}
