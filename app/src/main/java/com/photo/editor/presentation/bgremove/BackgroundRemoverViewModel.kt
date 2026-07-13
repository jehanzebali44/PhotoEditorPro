package com.photo.editor.presentation.bgremove

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.photo.editor.core.processor.BackgroundRemoverProcessor
import com.photo.editor.core.repository.CreationsRepository
import com.photo.editor.data.models.BrushType
import com.photo.editor.data.models.DrawingStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BackgroundType {
    None, Color, Image
}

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
    private val creationsRepository: CreationsRepository
) : ViewModel() {
    
    var originalBitmap by mutableStateOf<Bitmap?>(null)
    var isProcessing by mutableStateOf(false)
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

    val currentStrokePoints = mutableStateListOf<androidx.compose.ui.geometry.Offset>()
    val tempStrokes = mutableStateListOf<DrawingStroke>()
    val redoTempStrokes = mutableStateListOf<DrawingStroke>()
    
    var brushSize by mutableStateOf(0.05f)
    var isBrushEnabled by mutableStateOf(false)
    var isRestoreMode by mutableStateOf(false)

    fun startStroke(offset: androidx.compose.ui.geometry.Offset) {
        currentStrokePoints.clear()
        currentStrokePoints.add(offset)
    }

    fun updateStroke(offset: androidx.compose.ui.geometry.Offset) {
        currentStrokePoints.add(offset)
    }

    fun endStroke() {
        if (currentStrokePoints.isNotEmpty()) {
            tempStrokes.add(
                DrawingStroke(
                    points = currentStrokePoints.toList(),
                    brushType = if (isRestoreMode) BrushType.Restore else BrushType.Eraser,
                    color = Color.Transparent,
                    size = brushSize,
                    opacity = 1f
                )
            )
            currentStrokePoints.clear()
            redoTempStrokes.clear()
        }
    }

    fun undoRefine() {
        if (tempStrokes.isNotEmpty()) {
            val stroke = tempStrokes.removeAt(tempStrokes.size - 1)
            redoTempStrokes.add(stroke)
        }
    }

    fun redoRefine() {
        if (redoTempStrokes.isNotEmpty()) {
            val stroke = redoTempStrokes.removeAt(redoTempStrokes.size - 1)
            tempStrokes.add(stroke)
        }
    }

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

    fun setBackgroundColor(color: Color) {
        currentState = currentState.copy(
            bgType = BackgroundType.Color, 
            bgColor = color, 
            bgImageUrl = null, 
            bgBitmap = null
        )
    }

    fun setBackgroundImage(context: Context, url: String) {
        viewModelScope.launch {
            isProcessing = true
            val bitmap = downloadBitmap(context, url)
            if (bitmap != null) {
                currentState = currentState.copy(
                    bgType = BackgroundType.Image, 
                    bgImageUrl = url, 
                    bgBitmap = bitmap, 
                    bgColor = null
                )
            }
            isProcessing = false
        }
    }
    
    fun setNoBackground() {
        currentState = currentState.copy(
            bgType = BackgroundType.None, 
            bgColor = null, 
            bgImageUrl = null, 
            bgBitmap = null
        )
    }

    fun commitBackground() {
        if (currentStateIndex >= 0 && currentState == history[currentStateIndex]) return
        addToHistory(currentState)
    }

    fun updateCutoutTransform(offset: Offset, scale: Float) {
        currentState = currentState.copy(
            cutoutOffset = offset,
            cutoutScale = scale
        )
    }

    fun commitTransform() {
        if (currentStateIndex >= 0 && currentState == history[currentStateIndex]) return
        addToHistory(currentState)
    }

    private suspend fun downloadBitmap(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as android.graphics.drawable.BitmapDrawable).bitmap
            } else null
        } catch (e: Exception) {
            null
        }
    }

    private fun addToHistory(state: BackgroundRemoverState) {
        while (history.size > currentStateIndex + 1) {
            history.removeAt(history.size - 1)
        }
        history.add(state)
        currentStateIndex = history.size - 1
    }

    fun canUndo() = currentStateIndex > 0
    fun canRedo() = currentStateIndex < history.size - 1

    fun undo() {
        if (canUndo()) {
            currentStateIndex--
            currentState = history[currentStateIndex]
        }
    }

    fun redo() {
        if (canRedo()) {
            currentStateIndex++
            currentState = history[currentStateIndex]
        }
    }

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
                    val result = BackgroundRemoverProcessor.removeBackground(bitmap)
                    if (result != null) {
                        val initialState = BackgroundRemoverState(result, emptyList())
                        addToHistory(initialState)
                        currentState = initialState
                    } else {
                        error = "Failed to remove background"
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: "Unknown error"
            } finally {
                isProcessing = false
            }
        }
    }

    fun saveResult(containerSize: IntSize, onSaved: (Uri) -> Unit) {
        val bitmap = processedBitmap ?: return
        viewModelScope.launch {
            isProcessing = true
            val uri = withContext(Dispatchers.IO) {
                val finalBitmap = generateFinalBitmap(bitmap, containerSize)
                creationsRepository.savePng(finalBitmap)
            }
            if (uri != null) {
                onSaved(uri)
            }
            isProcessing = false
        }
    }

    private fun generateFinalBitmap(cutoutBitmap: Bitmap, containerSize: IntSize): Bitmap {
        val originalWidth = cutoutBitmap.width.toFloat()
        val originalHeight = cutoutBitmap.height.toFloat()
        
        if (bgType == BackgroundType.None && cutoutScale == 1f && cutoutOffset == Offset.Zero) {
            return applyStrokesToBitmap(cutoutBitmap)
        }

        val containerRatio = containerSize.width.toFloat() / containerSize.height.toFloat()
        val imageRatio = originalWidth / originalHeight
        
        val canvasWidth: Float
        val canvasHeight: Float
        
        if (containerRatio > imageRatio) {
            canvasHeight = originalHeight
            canvasWidth = originalHeight * containerRatio
        } else {
            canvasWidth = originalWidth
            canvasHeight = originalWidth / containerRatio
        }

        val result = Bitmap.createBitmap(canvasWidth.toInt(), canvasHeight.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        
        // 1. Draw Background
        when (bgType) {
            BackgroundType.Color -> {
                bgColor?.let { canvas.drawColor(it.toArgb()) }
            }
            BackgroundType.Image -> {
                bgBitmap?.let { bg ->
                    val src = android.graphics.Rect(0, 0, bg.width, bg.height)
                    val dst = android.graphics.Rect(0, 0, canvasWidth.toInt(), canvasHeight.toInt())
                    canvas.drawBitmap(bg, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }
            else -> {}
        }

        // 2. Isolated layer for subject and strokes
        val saveCount = canvas.saveLayer(0f, 0f, canvasWidth, canvasHeight, null)

        // Draw Cutout with Transform
        val initialLeft = (canvasWidth - originalWidth) / 2f
        val initialTop = (canvasHeight - originalHeight) / 2f
        
        val matrix = android.graphics.Matrix()
        matrix.postScale(cutoutScale, cutoutScale, originalWidth / 2f, originalHeight / 2f)
        matrix.postTranslate(initialLeft + cutoutOffset.x * canvasWidth, initialTop + cutoutOffset.y * canvasHeight)
        
        canvas.drawBitmap(cutoutBitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG))

        // 3. Apply manual strokes on top of the subject in this layer
        canvas.concat(matrix)

        val erasePaint = Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }

        val original = originalBitmap
        val restorePaint = if (original != null) {
            Paint().apply {
                isAntiAlias = true
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
                shader = BitmapShader(original, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
        } else null

        strokes.forEach { stroke ->
            if (stroke.points.size > 1) {
                val paint = if (stroke.brushType == BrushType.Restore) restorePaint else erasePaint
                if (paint != null) {
                    paint.strokeWidth = stroke.size * originalWidth
                    val path = Path()
                    path.moveTo(stroke.points[0].x * originalWidth, stroke.points[0].y * originalHeight)
                    for (i in 1 until stroke.points.size) {
                        path.lineTo(stroke.points[i].x * originalWidth, stroke.points[i].y * originalHeight)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
        
        canvas.restoreToCount(saveCount)
        
        return result
    }

    private fun applyStrokesToBitmap(bitmap: Bitmap): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val width = bitmap.width.toFloat()
        val height = bitmap.height.toFloat()
        
        val erasePaint = Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }

        val original = originalBitmap
        val restorePaint = if (original != null) {
            Paint().apply {
                isAntiAlias = true
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
                shader = BitmapShader(original, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
        } else null

        strokes.forEach { stroke ->
            if (stroke.points.size > 1) {
                val paint = if (stroke.brushType == BrushType.Restore) restorePaint else erasePaint
                if (paint != null) {
                    paint.strokeWidth = stroke.size * width
                    val path = Path()
                    path.moveTo(stroke.points[0].x * width, stroke.points[0].y * height)
                    for (i in 1 until stroke.points.size) {
                        path.lineTo(stroke.points[i].x * width, stroke.points[i].y * height)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
        return result
    }
}
