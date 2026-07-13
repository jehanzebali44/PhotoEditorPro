package com.photo.editor.core.processor

import androidx.compose.ui.graphics.ColorMatrix
import com.photo.editor.presentation.editor.viewmodel.AdjustmentType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object AdjustmentProcessor {

    fun getCombinedMatrix(adjustments: Map<AdjustmentType, Float>): ColorMatrix {
        val result = ColorMatrix()

        // 1. Exposure & Brightness
        val exposure = adjustments[AdjustmentType.Exposure] ?: 0f
        val brightness = adjustments[AdjustmentType.Brightness] ?: 0f
        val expScale = if (exposure >= 0) 1f + (exposure / 100f) else 1f / (1f + (-exposure / 100f))
        // Brightness offset in ColorMatrix (0..255 range for pixels)
        val brightOffset = brightness 
        
        val ebMatrix = ColorMatrix(floatArrayOf(
            expScale, 0f, 0f, 0f, brightOffset,
            0f, expScale, 0f, 0f, brightOffset,
            0f, 0f, expScale, 0f, brightOffset,
            0f, 0f, 0f, 1f, 0f
        ))
        result.timesAssign(ebMatrix)

        // 2. Highlights & Shadows (Approximation using linear mapping)
        val highlights = adjustments[AdjustmentType.Highlights] ?: 0f
        val shadows = adjustments[AdjustmentType.Shadows] ?: 0f
        if (highlights != 0f || shadows != 0f) {
            val h = highlights / 200f // -0.5 to 0.5
            val s = shadows / 200f    // -0.5 to 0.5
            
            // Lift shadows: Y = (1-s)X + s*255
            // Compress highlights: Y = (1+h)X
            val hsScale = (1f + h) * (1f - s)
            val hsOffset = s * 255f
            
            val hsMatrix = ColorMatrix(floatArrayOf(
                hsScale, 0f, 0f, 0f, hsOffset,
                0f, hsScale, 0f, 0f, hsOffset,
                0f, 0f, hsScale, 0f, hsOffset,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(hsMatrix)
        }

        // 3. Contrast
        val contrast = adjustments[AdjustmentType.Contrast] ?: 0f
        if (contrast != 0f) {
            val scale = if (contrast > 0) 1f + (contrast / 100f) else 1f + (contrast / 100f) * 0.5f
            val translate = (-0.5f * scale + 0.5f) * 255f
            val cMatrix = ColorMatrix(floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(cMatrix)
        }

        // 4. Saturation & Vibrance
        val saturation = adjustments[AdjustmentType.Saturation] ?: 0f
        val vibrance = adjustments[AdjustmentType.Vibrance] ?: 0f
        val totalSat = 1f + ((saturation + vibrance * 0.5f) / 100f)
        if (totalSat != 1f) {
            val sMatrix = ColorMatrix()
            sMatrix.setToSaturation(totalSat)
            result.timesAssign(sMatrix)
        }

        // 5. Hue
        val hue = adjustments[AdjustmentType.Hue] ?: 0f
        if (hue != 0f) {
            val rotate = hue * PI.toFloat() / 180f
            val cosV = cos(rotate.toDouble()).toFloat()
            val sinV = sin(rotate.toDouble()).toFloat()
            val lumR = 0.213f
            val lumG = 0.715f
            val lumB = 0.072f
            val mat = floatArrayOf(
                lumR + cosV * (1f - lumR) + sinV * (-lumR), lumG + cosV * (-lumG) + sinV * (-lumG), lumB + cosV * (-lumB) + sinV * (1f - lumB), 0f, 0f,
                lumR + cosV * (-lumR) + sinV * (0.143f), lumG + cosV * (1f - lumG) + sinV * (0.140f), lumB + cosV * (-lumB) + sinV * (-0.283f), 0f, 0f,
                lumR + cosV * (-lumR) + sinV * (-(1f - lumR)), lumG + cosV * (-lumG) + sinV * (lumG), lumB + cosV * (1f - lumB) + sinV * (lumB), 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            result.timesAssign(ColorMatrix(mat))
        }

        // 6. Temperature & Tint
        val temp = adjustments[AdjustmentType.Temperature] ?: 0f
        val tint = adjustments[AdjustmentType.Tint] ?: 0f
        if (temp != 0f || tint != 0f) {
            val rScale = 1f + (temp / 200f)
            val bScale = 1f - (temp / 200f)
            val gScale = 1f - (tint / 200f)
            val ttMatrix = ColorMatrix(floatArrayOf(
                rScale, 0f, 0f, 0f, 0f,
                0f, gScale, 0f, 0f, 0f,
                0f, 0f, bScale, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(ttMatrix)
        }

        // 7. Opacity
        val opacity = adjustments[AdjustmentType.Opacity] ?: 100f
        if (opacity != 100f) {
            val alpha = opacity / 100f
            val oMatrix = ColorMatrix(floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                0f, 0f, 0f, alpha, 0f
            ))
            result.timesAssign(oMatrix)
        }
        
        // 8. Fade
        val fade = adjustments[AdjustmentType.Fade] ?: 0f
        if (fade > 0f) {
            val amount = fade / 100f
            val fMatrix = ColorMatrix(floatArrayOf(
                1f - 0.2f * amount, 0f, 0f, 0f, 0.1f * amount * 255f,
                0f, 1f - 0.2f * amount, 0f, 0f, 0.1f * amount * 255f,
                0f, 0f, 1f - 0.2f * amount, 0f, 0.1f * amount * 255f,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(fMatrix)
        }

        // 9. Gamma (Linear approximation of mid-tone shift)
        val gamma = adjustments[AdjustmentType.Gamma] ?: 1.0f
        if (gamma != 1.0f) {
            val gScale = 1.0f / gamma
            val gOffset = (1.0f - gScale) * 128f
            val gMatrix = ColorMatrix(floatArrayOf(
                gScale, 0f, 0f, 0f, gOffset,
                0f, gScale, 0f, 0f, gOffset,
                0f, 0f, gScale, 0f, gOffset,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(gMatrix)
        }

        // 10. Sharpness (Matrix approximation via contrast boost)
        val sharpness = adjustments[AdjustmentType.Sharpness] ?: 0f
        if (sharpness > 0f) {
            val sScale = 1f + (sharpness / 100f) * 0.2f
            val sTranslate = (-0.5f * sScale + 0.5f) * 255f
            val sMatrix = ColorMatrix(floatArrayOf(
                sScale, 0f, 0f, 0f, sTranslate,
                0f, sScale, 0f, 0f, sTranslate,
                0f, 0f, sScale, 0f, sTranslate,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(sMatrix)
        }

        // 11. Clarity (Mid-tone contrast approximation)
        val clarity = adjustments[AdjustmentType.Clarity] ?: 0f
        if (clarity != 0f) {
            val cScale = 1f + (clarity / 100f) * 0.3f
            val cTranslate = (-0.5f * cScale + 0.5f) * 255f
            val cMatrix = ColorMatrix(floatArrayOf(
                cScale, 0f, 0f, 0f, cTranslate,
                0f, cScale, 0f, 0f, cTranslate,
                0f, 0f, cScale, 0f, cTranslate,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(cMatrix)
        }

        // 12. Dehaze (Contrast + Saturation + Exposure adjustment)
        val dehaze = adjustments[AdjustmentType.Dehaze] ?: 0f
        if (dehaze != 0f) {
            val dScale = 1f + (dehaze / 100f) * 0.2f
            val dTranslate = (-0.5f * dScale + 0.5f) * 255f - (dehaze * 0.2f)
            val dMatrix = ColorMatrix(floatArrayOf(
                dScale, 0f, 0f, 0f, dTranslate,
                0f, dScale, 0f, 0f, dTranslate,
                0f, 0f, dScale, 0f, dTranslate,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(dMatrix)
            result.timesAssign(ColorMatrix().apply { setToSaturation(1f + (dehaze / 200f)) })
        }

        // 13. Whites & Blacks
        val whites = adjustments[AdjustmentType.Whites] ?: 0f
        val blacks = adjustments[AdjustmentType.Blacks] ?: 0f
        if (whites != 0f || blacks != 0f) {
            val wScale = 1f + (whites / 200f)
            val bOffset = blacks * 0.5f
            val wbMatrix = ColorMatrix(floatArrayOf(
                wScale, 0f, 0f, 0f, bOffset,
                0f, wScale, 0f, 0f, bOffset,
                0f, 0f, wScale, 0f, bOffset,
                0f, 0f, 0f, 1f, 0f
            ))
            result.timesAssign(wbMatrix)
        }

        return result
    }
}
