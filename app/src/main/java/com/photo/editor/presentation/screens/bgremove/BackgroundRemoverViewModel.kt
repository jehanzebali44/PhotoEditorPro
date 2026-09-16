package com.photo.editor.presentation.screens.bgremove

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.photo.editor.domain.model.*
import com.photo.editor.domain.usecase.ComposeBackgroundRemovedImageUseCase
import com.photo.editor.domain.usecase.RemoveBackgroundUseCase
import com.photo.editor.domain.usecase.SaveImageUseCase
import com.photo.editor.presentation.mapper.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BackgroundType { None, Color, Image }

data class BackgroundRemoverState(
    val processedBitmap: Bitmap? = null,
    val strokes: List<DrawingStroke> = emptyList(),
    val bgType: BackgroundType = BackgroundType.None,
    val bgColor: Color? = null,
    val bgImageUrl: String? = null,
    val bgBitmap: Bitmap? = null,
    val cutoutOffset: Offset = Offset.Zero,
    val cutoutScale: Float = 1f
)

class BackgroundRemoverViewModel(
    private val removeBackgroundUseCase: RemoveBackgroundUseCase,
    private val saveImageUseCase: SaveImageUseCase,
    private val composeBackgroundRemovedImageUseCase: ComposeBackgroundRemovedImageUseCase
) : ViewModel() {
    
    var originalBitmap by mutableStateOf<Bitmap?>(null)
    var isProcessing by mutableStateOf(false)
    var isBgLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private val history = mutableStateListOf<BackgroundRemoverState>()
    private var currentStateIndex by mutableIntStateOf(-1)

    var currentState by mutableStateOf(BackgroundRemoverState())
        private set

    val processedBitmap get() = currentState.processedBitmap
    val strokes get() = currentState.strokes
    val bgType get() = currentState.bgType
    val bgColor get() = currentState.bgColor
    val bgImageUrl get() = currentState.bgImageUrl
    val bgBitmap get() = currentState.bgBitmap
    val cutoutOffset get() = currentState.cutoutOffset
    val cutoutScale get() = currentState.cutoutScale

    val currentStrokePoints = mutableStateListOf<Offset>()
    val tempStrokes = mutableStateListOf<DrawingStroke>()
    val redoTempStrokes = mutableStateListOf<DrawingStroke>()
    
    var brushSize by mutableStateOf(0.05f)
    var isBrushEnabled by mutableStateOf(false)
    var isRestoreMode by mutableStateOf(false)

    fun startStroke(offset: Offset) {
        currentStrokePoints.clear()
        currentStrokePoints.add(offset)
    }

    fun updateStroke(offset: Offset) {
        currentStrokePoints.add(offset)
    }

    fun endStroke() {
        if (currentStrokePoints.isNotEmpty()) {
            tempStrokes.add(
                DrawingStroke(
                    points = currentStrokePoints.map { it.toPoint() },
                    brushType = if (isRestoreMode) BrushType.Restore else BrushType.Eraser,
                    color = ColorModel.Transparent,
                    size = brushSize,
                    opacity = 1f
                )
            )
            currentStrokePoints.clear()
            redoTempStrokes.clear()
        }
    }

    fun undoRefine() { if (tempStrokes.isNotEmpty()) redoTempStrokes.add(tempStrokes.removeAt(tempStrokes.size - 1)) }
    fun redoRefine() { if (redoTempStrokes.isNotEmpty()) tempStrokes.add(redoTempStrokes.removeAt(redoTempStrokes.size - 1)) }

    fun enterRefineMode() {
        tempStrokes.clear()
        tempStrokes.addAll(strokes)
        redoTempStrokes.clear()
        isBrushEnabled = true
    }

    fun commitRefinements() {
        if (tempStrokes.toList() == strokes) return
        val newState = currentState.copy(strokes = tempStrokes.toList())
        addToHistory(newState)
        currentState = newState
    }

    fun setBackgroundColor(color: Color) { currentState = currentState.copy(bgType = BackgroundType.Color, bgColor = color, bgImageUrl = null, bgBitmap = null) }

    fun setBackgroundImage(context: Context, url: String) {
        viewModelScope.launch {
            isBgLoading = true
            val bitmap = downloadBitmap(context, url)
            if (bitmap != null) {
                currentState = currentState.copy(
                    bgType = BackgroundType.Image,
                    bgImageUrl = url,
                    bgBitmap = bitmap,
                    bgColor = null
                )
            }
            isBgLoading = false
        }
    }
    
    fun setNoBackground() { currentState = currentState.copy(bgType = BackgroundType.None, bgColor = null, bgImageUrl = null, bgBitmap = null) }

    fun commitBackground() { if (currentStateIndex >= 0 && currentState == history[currentStateIndex]) return; addToHistory(currentState) }

    fun updateCutoutTransform(offset: Offset, scale: Float) { currentState = currentState.copy(cutoutOffset = offset, cutoutScale = scale) }

    fun commitTransform() { if (currentStateIndex >= 0 && currentState == history[currentStateIndex]) return; addToHistory(currentState) }

    private suspend fun downloadBitmap(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context).data(url).allowHardware(false).build()
            val result = loader.execute(request)
            if (result is SuccessResult) (result.drawable as android.graphics.drawable.BitmapDrawable).bitmap else null
        } catch (e: Exception) { null }
    }

    private fun addToHistory(state: BackgroundRemoverState) {
        while (history.size > currentStateIndex + 1) history.removeAt(history.size - 1)
        history.add(state)
        currentStateIndex = history.size - 1
    }

    fun canUndo() = currentStateIndex > 0
    fun canRedo() = currentStateIndex < history.size - 1

    fun undo() { if (canUndo()) { currentStateIndex--; currentState = history[currentStateIndex] } }
    fun redo() { if (canRedo()) { currentStateIndex++; currentState = history[currentStateIndex] } }

    fun loadAndProcess(context: Context, uri: Uri) {
        viewModelScope.launch {
            isProcessing = true
            error = null
            history.clear()
            currentStateIndex = -1
            tempStrokes.clear()
            redoTempStrokes.clear()
            isBrushEnabled = false
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    BitmapFactory.decodeStream(inputStream)
                }
                originalBitmap = bitmap
                if (bitmap != null) {
                    val result = removeBackgroundUseCase(bitmap)
                    if (result != null) {
                        val initialState = BackgroundRemoverState(result, emptyList())
                        addToHistory(initialState)
                        currentState = initialState
                    } else error = "Failed to remove background"
                }
            } catch (e: Exception) { error = e.message ?: "Unknown error" } finally { isProcessing = false }
        }
    }

    fun saveResult(containerSize: IntSize, onSaved: (Uri) -> Unit) {
        val bitmap = processedBitmap ?: return
        viewModelScope.launch {
            isProcessing = true
            val uri = withContext(Dispatchers.IO) {
                val finalBitmap = composeBackgroundRemovedImageUseCase(
                    originalBitmap = originalBitmap,
                    cutoutBitmap = bitmap,
                    containerSize = containerSize,
                    state = currentState
                )
                saveImageUseCase.savePng(finalBitmap)
            }
            if (uri != null) onSaved(uri)
            isProcessing = false
        }
    }
}
