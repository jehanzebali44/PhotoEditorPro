package com.photo.editor.core.processor

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.tasks.await

object BackgroundRemoverProcessor {
    suspend fun removeBackground(bitmap: Bitmap): Bitmap? {
        return try {
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
            val segmenter = Segmentation.getClient(options)
            val image = InputImage.fromBitmap(bitmap, 0)
            
            val segmentationMask = segmenter.process(image).await()
            val maskBuffer = segmentationMask.buffer
            maskBuffer.rewind()
            
            val width = segmentationMask.width
            val height = segmentationMask.height
            val resultBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            
            var foregroundPixelsCount = 0
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val index = y * width + x
                    val confidence = maskBuffer.float
                    if (confidence < 0.5f) { // Lowered threshold slightly to be more permissive, but detect "nothing"
                        pixels[index] = Color.TRANSPARENT
                    } else {
                        foregroundPixelsCount++
                    }
                }
            }
            
            // If less than 0.1% of pixels are foreground, consider it "no result"
            if (foregroundPixelsCount < (width * height * 0.001)) {
                return null
            }
            
            resultBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            resultBitmap
        } catch (e: Exception) {
            android.util.Log.e("BGRemover", "Error removing background", e)
            null
        }
    }
}
