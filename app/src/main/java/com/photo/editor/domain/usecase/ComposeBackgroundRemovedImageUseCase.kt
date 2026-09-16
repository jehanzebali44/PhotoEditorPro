package com.photo.editor.domain.usecase

import android.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.photo.editor.domain.model.BrushType
import com.photo.editor.domain.model.DrawingStroke
import com.photo.editor.presentation.screens.bgremove.BackgroundType
import com.photo.editor.presentation.screens.bgremove.BackgroundRemoverState

class ComposeBackgroundRemovedImageUseCase {

    operator fun invoke(
        originalBitmap: Bitmap?,
        cutoutBitmap: Bitmap,
        containerSize: IntSize,
        state: BackgroundRemoverState
    ): Bitmap {
        val originalWidth = cutoutBitmap.width.toFloat()
        val originalHeight = cutoutBitmap.height.toFloat()
        
        if (state.bgType == BackgroundType.None && state.cutoutScale == 1f && state.cutoutOffset == Offset.Zero) {
            return applyStrokesToBitmap(originalBitmap, cutoutBitmap, state.strokes)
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
        when (state.bgType) {
            BackgroundType.Color -> {
                state.bgColor?.let { canvas.drawColor(android.graphics.Color.argb((it.alpha * 255).toInt(), (it.red * 255).toInt(), (it.green * 255).toInt(), (it.blue * 255).toInt())) }
            }
            BackgroundType.Image -> {
                state.bgBitmap?.let { bg ->
                    val src = Rect(0, 0, bg.width, bg.height)
                    val dst = Rect(0, 0, canvasWidth.toInt(), canvasHeight.toInt())
                    canvas.drawBitmap(bg, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }
            else -> {}
        }

        // 2. Isolated layer for subject and strokes
        val saveCount = canvas.saveLayer(0f, 0f, canvasWidth, canvasHeight, null)

        val matrix = Matrix()
        matrix.postScale(state.cutoutScale, state.cutoutScale, originalWidth / 2f, originalHeight / 2f)
        matrix.postTranslate((canvasWidth - originalWidth) / 2f + state.cutoutOffset.x * canvasWidth, (canvasHeight - originalHeight) / 2f + state.cutoutOffset.y * canvasHeight)
        
        canvas.drawBitmap(cutoutBitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.concat(matrix)

        val erasePaint = Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }

        val restorePaint = if (originalBitmap != null) {
            Paint().apply {
                isAntiAlias = true
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
                shader = BitmapShader(originalBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
        } else null

        state.strokes.forEach { stroke ->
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

    private fun applyStrokesToBitmap(originalBitmap: Bitmap?, bitmap: Bitmap, strokes: List<DrawingStroke>): Bitmap {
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

        val restorePaint = if (originalBitmap != null) {
            Paint().apply {
                isAntiAlias = true
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
                shader = BitmapShader(originalBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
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
