package com.photo.editor.presentation.converter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.core.repository.CreationsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResizeImageViewModel(
    private val repository: CreationsRepository,
    private val context: Context
) : ViewModel() {

    var originalBitmap by mutableStateOf<Bitmap?>(null)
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
                } catch (e: Exception) {
                    null
                }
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
        if (keepAspectRatio && newWidth.isNotEmpty()) {
            val w = newWidth.toIntOrNull() ?: return
            val h = (w * originalHeight) / originalWidth
            height = h.toString()
        }
    }

    fun onHeightChange(newHeight: String) {
        height = newHeight
        if (keepAspectRatio && newHeight.isNotEmpty()) {
            val h = newHeight.toIntOrNull() ?: return
            val w = (h * originalWidth) / originalHeight
            width = w.toString()
        }
    }

    fun applyPercentage(percentage: Float) {
        val w = (originalWidth * percentage).toInt()
        val h = (originalHeight * percentage).toInt()
        width = w.toString()
        height = h.toString()
    }

    fun resizeImage(onSuccess: (Uri) -> Unit, onError: (String) -> Unit) {
        val bitmap = originalBitmap ?: return
        val targetWidth = width.toIntOrNull() ?: return
        val targetHeight = height.toIntOrNull() ?: return

        isProcessing = true
        viewModelScope.launch {
            val resultUri = withContext(Dispatchers.IO) {
                try {
                    val resizedBitmap = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
                    val filename = "RESIZED_${System.currentTimeMillis()}.jpg"
                    repository.saveImage(resizedBitmap, Bitmap.CompressFormat.JPEG, filename, "image/jpeg")
                } catch (e: Exception) {
                    null
                }
            }

            isProcessing = false
            if (resultUri != null) {
                onSuccess(resultUri)
            } else {
                onError("Failed to resize image")
            }
        }
    }
}
