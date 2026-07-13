package com.photo.editor.core.processor

import android.graphics.*
import com.photo.editor.presentation.editor.viewmodel.EffectType
import kotlin.math.*

object EffectsProcessor {
    fun applyEffect(bitmap: Bitmap, effectType: EffectType, intensity: Float): Bitmap {
        if (effectType == EffectType.None || intensity <= 0f) return bitmap

        when (effectType) {
            EffectType.Blur -> return applyBlur(bitmap, intensity)
            EffectType.Pixelate -> return applyPixelate(bitmap, intensity)
            EffectType.Mosaic -> return applyMosaic(bitmap, intensity)
            EffectType.Sketch -> return applySketch(bitmap, intensity)
            EffectType.EdgeDetection -> return applyEdgeDetection(bitmap, intensity)
            EffectType.Emboss -> return applyEmboss(bitmap, intensity)
            EffectType.MotionBlur -> return applyMotionBlur(bitmap, intensity)
            EffectType.ZoomBlur -> return applyZoomBlur(bitmap, intensity)
            EffectType.OilPaint -> return applyOilPaint(bitmap, intensity)
            EffectType.Cartoon -> return applyCartoon(bitmap, intensity)
            EffectType.Neon -> return applyNeon(bitmap, intensity)
            EffectType.Glow -> return applyGlow(bitmap, intensity)
            EffectType.FrostedGlass -> return applyFrostedGlass(bitmap, intensity)
            EffectType.Pencil -> return applyPencil(bitmap, intensity)
            else -> {}
        }
        return bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
    }

    private fun applyBlur(bitmap: Bitmap, intensity: Float): Bitmap {
        val scaleDown = (1f + (intensity / 10f)).coerceAtLeast(2f)
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, (bitmap.width / scaleDown).toInt().coerceAtLeast(1), (bitmap.height / scaleDown).toInt().coerceAtLeast(1), false)
        // Basic box blur approximation by scaling down and up
        return Bitmap.createScaledBitmap(scaledBitmap, bitmap.width, bitmap.height, true)
    }

    private fun applyPixelate(bitmap: Bitmap, intensity: Float): Bitmap {
        val pixelSize = (intensity / 100f * 50f).coerceAtLeast(1f).toInt()
        val width = bitmap.width
        val height = bitmap.height
        val scaledWidth = (width / pixelSize).coerceAtLeast(1)
        val scaledHeight = (height / pixelSize).coerceAtLeast(1)
        
        val scaled = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, false)
        return Bitmap.createScaledBitmap(scaled, width, height, false)
    }

    private fun applyMosaic(bitmap: Bitmap, intensity: Float): Bitmap {
        // Similar to pixelate but with a different style or larger blocks
        val blockSize = (intensity / 100f * 80f).coerceAtLeast(1f).toInt()
        val width = bitmap.width
        val height = bitmap.height
        val scaledWidth = (width / blockSize).coerceAtLeast(1)
        val scaledHeight = (height / blockSize).coerceAtLeast(1)
        
        val scaled = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, false)
        return Bitmap.createScaledBitmap(scaled, width, height, false)
    }

    private fun applySketch(bitmap: Bitmap, intensity: Float): Bitmap {
        val gray = toGrayscale(bitmap)
        val inverted = invert(gray)
        val blurred = applyBlur(inverted, intensity)
        return colorDodge(gray, blurred)
    }

    private fun toGrayscale(bitmap: Bitmap): Bitmap {
        val bmpGrayscale = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmpGrayscale)
        val paint = Paint()
        val colorMatrix = ColorMatrix()
        colorMatrix.setSaturation(0f)
        val colorMatrixFilter = ColorMatrixColorFilter(colorMatrix)
        paint.colorFilter = colorMatrixFilter
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return bmpGrayscale
    }

    private fun invert(bitmap: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        val colorMatrix = ColorMatrix(floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        ))
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return output
    }

    private fun colorDodge(base: Bitmap, blend: Bitmap): Bitmap {
        val output = base.copy(base.config ?: Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint()
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        canvas.drawBitmap(blend, 0f, 0f, paint)
        return output
    }

    private fun applyEdgeDetection(bitmap: Bitmap, intensity: Float): Bitmap {
        val gray = toGrayscale(bitmap)
        val output = Bitmap.createBitmap(gray.width, gray.height, gray.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        // Simple edge detection kernel approximation, scale effect by intensity
        val matrixValues = floatArrayOf(
            -1f, -1f, -1f, 0f, 255f * (intensity / 100f),
            -1f, 8f, -1f, 0f, 0f,
            -1f, -1f, -1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        val colorMatrix = ColorMatrix(matrixValues)
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(gray, 0f, 0f, paint)
        return output
    }

    private fun applyEmboss(bitmap: Bitmap, intensity: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        val colorMatrix = ColorMatrix(floatArrayOf(
            -2f, -1f, 0f, 0f, 128f,
            -1f, 1f, 1f, 0f, 0f,
            0f, 1f, 2f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return output
    }

    private fun applyMotionBlur(bitmap: Bitmap, intensity: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        
        val steps = 5
        val stepAlpha = (150 / steps).coerceAtLeast(10)
        paint.alpha = stepAlpha
        
        val maxOffset = intensity / 2f
        for (i in 1..steps) {
            val offset = (maxOffset * i) / steps
            canvas.drawBitmap(bitmap, offset, 0f, paint)
            canvas.drawBitmap(bitmap, -offset, 0f, paint)
        }
        return output
    }

    private fun applyZoomBlur(bitmap: Bitmap, intensity: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        
        val paint = Paint()
        val steps = 5
        val stepAlpha = (150 / steps).coerceAtLeast(10)
        paint.alpha = stepAlpha
        
        val maxScale = 1f + (intensity / 100f) * 0.1f
        for (i in 1..steps) {
            val scale = 1f + (maxScale - 1f) * i / steps
            val matrix = Matrix()
            matrix.postScale(scale, scale, bitmap.width / 2f, bitmap.height / 2f)
            canvas.drawBitmap(bitmap, matrix, paint)
        }
        return output
    }

    private fun applyOilPaint(bitmap: Bitmap, intensity: Float): Bitmap {
        // Simplified version: Pixelate + slight blur + Saturation boost
        val pixelated = applyPixelate(bitmap, intensity / 2f)
        val canvas = Canvas(pixelated)
        val paint = Paint()
        val cm = ColorMatrix()
        cm.setSaturation(1f + intensity / 50f)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(pixelated, 0f, 0f, paint)
        return pixelated
    }

    private fun applyCartoon(bitmap: Bitmap, intensity: Float): Bitmap {
        val edges = applyEdgeDetection(bitmap, intensity)
        val blurred = applyBlur(bitmap, intensity / 2f)
        val output = blurred.copy(blurred.config ?: Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint()
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
        canvas.drawBitmap(edges, 0f, 0f, paint)
        return output
    }

    private fun applyNeon(bitmap: Bitmap, intensity: Float): Bitmap {
        val edges = applyEdgeDetection(bitmap, intensity)
        val output = Bitmap.createBitmap(edges.width, edges.height, edges.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        val cm = ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 0.5f, 0f, 0f, 0f,
            0f, 0f, 2f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(edges, 0f, 0f, paint)
        return output
    }

    private fun applyGlow(bitmap: Bitmap, intensity: Float): Bitmap {
        val blurred = applyBlur(bitmap, intensity)
        val output = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint()
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        canvas.drawBitmap(blurred, 0f, 0f, paint)
        return output
    }

    private fun applyFrostedGlass(bitmap: Bitmap, intensity: Float): Bitmap {
        val blurred = applyBlur(bitmap, intensity)
        // Add noise/texture
        val output = blurred.copy(blurred.config ?: Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint()
        paint.alpha = 30
        // Simulating noise with a random pattern would be better, but for now just light overlay
        paint.color = Color.WHITE
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), paint)
        return output
    }

    private fun applyPencil(bitmap: Bitmap, intensity: Float): Bitmap {
        val gray = toGrayscale(bitmap)
        val edges = applyEdgeDetection(gray, intensity)
        return invert(edges)
    }
}
