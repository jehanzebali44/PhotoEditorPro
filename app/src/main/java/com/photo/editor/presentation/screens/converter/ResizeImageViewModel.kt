package com.photo.editor.presentation.screens.converter

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.domain.usecase.ResizeImageUseCase
import com.photo.editor.domain.usecase.SaveImageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResizeImageViewModel(
    private val resizeImageUseCase: ResizeImageUseCase,
    private val saveImageUseCase: SaveImageUseCase,
    private val context: Context
) : ViewModel() {

    var originalBitmap by mutableStateOf<android.graphics.Bitmap?>(null)
        private set

    var isProcessing by mutableStateOf(false)
        private set

    var width by mutableStateOf("")
    var height by mutableStateOf("")
    var keepAspectRatio by mutableStateOf(true)

    private var originalWidth = 0
    private var originalHeight = 0

    fun setInitialImage(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    BitmapFactory.decodeStream(inputStream)
                } catch (e: Exception) { null }
            }
            originalBitmap = bitmap
            bitmap?.let {
                originalWidth = it.width
                originalHeight = it.height
                width = it.width.toString()
                height = it.height.toString()
            }
        }
    }

    fun onWidthChange(newWidth: String) {
        width = newWidth
        if (keepAspectRatio && originalWidth > 0) {
            val w = newWidth.toIntOrNull() ?: 0
            val h = (w * (originalHeight.toFloat() / originalWidth)).toInt()
            height = if (h > 0) h.toString() else ""
        }
    }

    fun onHeightChange(newHeight: String) {
        height = newHeight
        if (keepAspectRatio && originalHeight > 0) {
            val h = newHeight.toIntOrNull() ?: 0
            val w = (h * (originalWidth.toFloat() / originalHeight)).toInt()
            width = if (w > 0) w.toString() else ""
        }
    }

    fun applyPercentage(percentage: Float) {
        if (originalWidth > 0 && originalHeight > 0) {
            width = (originalWidth * percentage).toInt().toString()
            height = (originalHeight * percentage).toInt().toString()
        }
    }

    fun resizeImage(onSuccess: (Uri) -> Unit, onError: (String) -> Unit) {
        val bitmap = originalBitmap ?: return
        val w = width.toIntOrNull() ?: return
        val h = height.toIntOrNull() ?: return
        isProcessing = true
        viewModelScope.launch {
            val resultUri = withContext(Dispatchers.IO) {
                try {
                    val resized = resizeImageUseCase(bitmap, w, h)
                    saveImageUseCase.saveBitmap(resized, "RESIZED")
                } catch (e: Exception) { null }
            }
            isProcessing = false
            if (resultUri != null) onSuccess(resultUri) else onError("Failed to resize image")
        }
    }
}
