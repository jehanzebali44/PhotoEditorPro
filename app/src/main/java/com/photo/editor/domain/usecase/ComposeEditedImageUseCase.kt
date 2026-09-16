package com.photo.editor.domain.usecase

import android.content.Context
import android.graphics.*
import android.net.Uri
import com.photo.editor.core.processor.*
import com.photo.editor.domain.model.*
import com.photo.editor.domain.repository.FrameRepository
import kotlin.math.*
import kotlin.random.Random

class ComposeEditedImageUseCase(
    private val frameRepository: FrameRepository
) {
    operator fun invoke(
        context: Context,
        state: EditorState
    ): Bitmap? {
        return try {
            val inputStream = context.contentResolver.openInputStream(Uri.parse(state.imageUri))
            val originalBitmap = BitmapFactory.decodeStream(inputStream) ?: return null
            
            // 1. Effects
            var baseProcessed = if (state.effectType != EffectType.None) {
                EffectsProcessor.applyEffect(originalBitmap, state.effectType, state.effectIntensity) ?: originalBitmap
            } else originalBitmap

            // 2. Adjustments Blur
            val adjBlur = state.adjustments[AdjustmentType.Blur] ?: 0f
            if (adjBlur > 0f) {
                baseProcessed = EffectsProcessor.applyEffect(baseProcessed, EffectType.Blur, adjBlur) ?: baseProcessed
            }

            // 3. Transformations & Filters
            val rotatedWidth = if ((state.rotation / 90f).toInt() % 2 != 0) baseProcessed.height else baseProcessed.width
            val rotatedHeight = if ((state.rotation / 90f).toInt() % 2 != 0) baseProcessed.width else baseProcessed.height
            
            val transformedFullBitmap = Bitmap.createBitmap(rotatedWidth, rotatedHeight, Bitmap.Config.ARGB_8888)
            val transformedFullCanvas = Canvas(transformedFullBitmap)
            val matrix = Matrix()
            
            matrix.postRotate(state.rotation, baseProcessed.width / 2f, baseProcessed.height / 2f)
            val rectF = RectF(0f, 0f, baseProcessed.width.toFloat(), baseProcessed.height.toFloat())
            matrix.mapRect(rectF)
            matrix.postTranslate(-rectF.left, -rectF.top)
            
            if (state.flipH || state.flipV) {
                matrix.postScale(if (state.flipH) -1f else 1f, if (state.flipV) -1f else 1f, rotatedWidth / 2f, rotatedHeight / 2f)
            }
            
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val colorMatrix = FilterProcessor.getColorMatrix(state.filterType, state.filterIntensity)
            colorMatrix.timesAssign(AdjustmentProcessor.getCombinedMatrix(state.adjustments))
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(colorMatrix.values))
            
            transformedFullCanvas.drawBitmap(baseProcessed, matrix, paint)

            // 4. Focal Blur
            if (state.blurData.type != BlurType.None && state.blurData.intensity > 0f) {
                val blurredLayer = EffectsProcessor.applyEffect(transformedFullBitmap, EffectType.Blur, state.blurData.intensity) ?: transformedFullBitmap
                val maskBitmap = Bitmap.createBitmap(rotatedWidth, rotatedHeight, Bitmap.Config.ARGB_8888)
                val maskCanvas = Canvas(maskBitmap)
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
                
                val cX = state.blurData.center.x * rotatedWidth
                val cY = state.blurData.center.y * rotatedHeight
                val radius = state.blurData.size * max(rotatedWidth, rotatedHeight)
                
                when (state.blurData.type) {
                    BlurType.Circle -> {
                        maskPaint.shader = RadialGradient(cX, cY, radius, intArrayOf(Color.TRANSPARENT, Color.BLACK), floatArrayOf(0.5f, 1f), Shader.TileMode.CLAMP)
                        maskCanvas.drawRect(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), maskPaint)
                    }
                    BlurType.Linear, BlurType.Motion -> {
                        maskPaint.shader = LinearGradient(0f, cY - radius/2, 0f, cY + radius/2, intArrayOf(Color.BLACK, Color.TRANSPARENT, Color.BLACK), floatArrayOf(0.4f, 0.5f, 0.6f), Shader.TileMode.CLAMP)
                        maskCanvas.drawRect(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), maskPaint)
                    }
                    BlurType.Radial, BlurType.Zoom -> {
                        maskPaint.shader = RadialGradient(cX, cY, radius, intArrayOf(Color.TRANSPARENT, Color.BLACK), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                        maskCanvas.drawRect(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), maskPaint)
                    }
                    else -> {}
                }
                
                maskPaint.shader = null
                maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                state.blurData.eraserPaths.forEach { p ->
                    val path = android.graphics.Path()
                    if (p.points.isNotEmpty()) {
                        path.moveTo(p.points[0].x * rotatedWidth, p.points[0].y * rotatedHeight)
                        p.points.forEach { path.lineTo(it.x * rotatedWidth, it.y * rotatedHeight) }
                    }
                    maskPaint.strokeWidth = p.strokeWidth
                    maskPaint.style = Paint.Style.STROKE
                    maskPaint.strokeCap = Paint.Cap.ROUND
                    maskPaint.strokeJoin = Paint.Join.ROUND
                    maskCanvas.drawPath(path, maskPaint)
                }

                val finalBlurPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                transformedFullCanvas.saveLayer(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), null)
                transformedFullCanvas.drawBitmap(blurredLayer, 0f, 0f, finalBlurPaint)
                finalBlurPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                transformedFullCanvas.drawBitmap(maskBitmap, 0f, 0f, finalBlurPaint)
                transformedFullCanvas.restore()
            }

            // 5. Crop
            val resultBitmap = state.cropRect?.let { crop ->
                val left = (crop.left * rotatedWidth).toInt().coerceIn(0, rotatedWidth - 1)
                val top = (crop.top * rotatedHeight).toInt().coerceIn(0, rotatedHeight - 1)
                val width = (crop.width * rotatedWidth).toInt().coerceIn(1, rotatedWidth - left)
                val height = (crop.height * rotatedHeight).toInt().coerceIn(1, rotatedHeight - top)
                Bitmap.createBitmap(transformedFullBitmap, left, top, width, height)
            } ?: transformedFullBitmap
            
            val finalCanvas = Canvas(resultBitmap)
            val fW = resultBitmap.width.toFloat()
            val fH = resultBitmap.height.toFloat()

            // 6. Grain & Vignette
            state.adjustments[AdjustmentType.Grain]?.let { g ->
                if (g > 0f) {
                    val gBitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                    for (x in 0 until 128) for (y in 0 until 128) {
                        val v = Random.nextInt(255)
                        gBitmap.setPixel(x, y, Color.argb((v * (g / 100f) * 0.2f).toInt(), 255, 255, 255))
                    }
                    val gPaint = Paint().apply {
                        shader = BitmapShader(gBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
                    }
                    finalCanvas.drawRect(0f, 0f, fW, fH, gPaint)
                }
            }
            
            state.adjustments[AdjustmentType.Vignette]?.let { v ->
                if (v > 0f) {
                    val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(fW / 2, fH / 2, max(fW, fH) / 1.5f, intArrayOf(Color.TRANSPARENT, Color.BLACK), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                        alpha = ((v / 100f) * 0.8f * 255).toInt()
                    }
                    finalCanvas.drawRect(0f, 0f, fW, fH, vPaint)
                }
            }

            // 7. Frame
            if (state.frameData.frameWidth > 0 || state.frameData.selectedFrameId != null) {
                val fData = state.frameData
                if (fData.frameMode == FrameMode.ColorFrame) {
                    val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = fData.frameWidth * (fW / 400f)
                        color = Color.argb((fData.opacity * 255).toInt(), (fData.frameColor.red * 255).toInt(), (fData.frameColor.green * 255).toInt(), (fData.frameColor.blue * 255).toInt())
                    }
                    if (fData.cornerRadius > 0) {
                        val radius = fData.cornerRadius * (fW / 400f)
                        finalCanvas.drawRoundRect(0f, 0f, fW, fH, radius, radius, fPaint)
                    } else finalCanvas.drawRect(0f, 0f, fW, fH, fPaint)
                } else {
                    fData.selectedFrameId?.let { fid ->
                        frameRepository.getAllFrames().find { it.id == fid }?.let { asset ->
                            BitmapFactory.decodeResource(context.resources, asset.resId)?.let { fBitmap ->
                                val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = (fData.opacity * 255).toInt() }
                                finalCanvas.drawBitmap(fBitmap, Rect(0, 0, fBitmap.width, fBitmap.height), RectF(0f, 0f, fW, fH), fPaint)
                            }
                        }
                    }
                }
            }

            // 8. Text
            state.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((layer.opacity * 255).toInt(), (layer.color.red * 255).toInt(), (layer.color.green * 255).toInt(), (layer.color.blue * 255).toInt())
                    textSize = layer.fontSize * (fW / 400f)
                    textAlign = when (layer.textAlign) {
                        TextAlignment.Center -> Paint.Align.CENTER
                        TextAlignment.Right -> Paint.Align.RIGHT
                        else -> Paint.Align.LEFT
                    }
                }
                finalCanvas.save()
                finalCanvas.translate(layer.position.x * fW, layer.position.y * fH)
                finalCanvas.rotate(layer.rotation)
                finalCanvas.scale(layer.scale, layer.scale)
                finalCanvas.drawText(if (layer.isUppercase) layer.text.uppercase() else layer.text, 0f, 0f, tPaint)
                finalCanvas.restore()
            }

            // 9. Drawing
            state.drawingData.strokes.forEach { s ->
                val dPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s.size * fW
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    if (s.brushType == BrushType.Eraser) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    else color = Color.argb((s.opacity * 255).toInt(), (s.color.red * 255).toInt(), (s.color.green * 255).toInt(), (s.color.blue * 255).toInt())
                }
                val dPath = android.graphics.Path()
                if (s.points.isNotEmpty()) {
                    dPath.moveTo(s.points[0].x * fW, s.points[0].y * fH)
                    s.points.forEach { dPath.lineTo(it.x * fW, it.y * fH) }
                }
                finalCanvas.drawPath(dPath, dPaint)
            }
            
            state.drawingData.shapes.forEach { s ->
                val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s.size * fW
                    color = Color.argb((s.opacity * 255).toInt(), (s.color.red * 255).toInt(), (s.color.green * 255).toInt(), (s.color.blue * 255).toInt())
                }
                val sx = s.startPoint.x * fW; val sy = s.startPoint.y * fH; val ex = s.endPoint.x * fW; val ey = s.endPoint.y * fH
                when (s.shapeType) {
                    DrawingTool.Rectangle -> finalCanvas.drawRect(min(sx, ex), min(sy, ey), max(sx, ex), max(sy, ey), sPaint)
                    DrawingTool.Circle -> finalCanvas.drawCircle((sx + ex) / 2, (sy + ey) / 2, sqrt(((ex - sx) * (ex - sx) + (ey - sy) * (ey - sy)).toDouble()).toFloat() / 2, sPaint)
                    DrawingTool.Line -> finalCanvas.drawLine(sx, sy, ex, ey, sPaint)
                    else -> {}
                }
            }

            resultBitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
