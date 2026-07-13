package com.photo.editor.core.processor

import androidx.compose.ui.graphics.ColorMatrix
import com.photo.editor.presentation.editor.viewmodel.FilterType

object FilterProcessor {

    fun getColorMatrix(type: FilterType, intensity: Float): ColorMatrix {
        val matrix = ColorMatrix()
        if (type == FilterType.Original || intensity == 0f) return matrix

        when (type) {
            FilterType.Bright -> {
                val b = 0.2f * intensity
                matrix.setToScale(1f + b, 1f + b, 1f + b, 1f)
            }
            FilterType.Warm -> {
                matrix.setToScale(1f + (0.2f * intensity), 1f, 1f - (0.1f * intensity), 1f)
            }
            FilterType.Cool -> {
                matrix.setToScale(1f - (0.1f * intensity), 1f, 1f + (0.2f * intensity), 1f)
            }
            FilterType.BlackAndWhite -> {
                val saturation = 1f - intensity
                matrix.setToSaturation(saturation)
            }
            FilterType.Sepia -> {
                val values = floatArrayOf(
                    lerp(1f, 0.393f, intensity), lerp(0f, 0.769f, intensity), lerp(0f, 0.189f, intensity), 0f, 0f,
                    lerp(0f, 0.349f, intensity), lerp(1f, 0.686f, intensity), lerp(0f, 0.168f, intensity), 0f, 0f,
                    lerp(0f, 0.272f, intensity), lerp(0f, 0.534f, intensity), lerp(1f, 0.131f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Vintage -> {
                val values = floatArrayOf(
                    lerp(1f, 0.9f, intensity), 0f, 0f, 0f, lerp(0f, 0.1f, intensity),
                    0f, lerp(1f, 0.8f, intensity), 0f, 0f, lerp(0f, 0.15f, intensity),
                    0f, 0f, lerp(1f, 0.7f, intensity), 0f, lerp(0f, 0.2f, intensity),
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Fade -> {
                val values = floatArrayOf(
                    1f, 0f, 0f, 0f, lerp(0f, 0.1f, intensity),
                    0f, 1f, 0f, 0f, lerp(0f, 0.1f, intensity),
                    0f, 0f, 1f, 0f, lerp(0f, 0.1f, intensity),
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.HighContrast -> {
                val scale = 1f + intensity
                val translate = (-0.5f * scale + 0.5f)
                val values = floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Vivid -> {
                val saturation = 1f + intensity
                matrix.setToSaturation(saturation)
            }
            FilterType.HDR_1 -> {
                val saturation = 1f + 0.4f * intensity
                matrix.setToSaturation(saturation)
                val scale = 1f + 0.3f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Story -> {
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.05f * intensity, 1f, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.2f * intensity) })
            }
            FilterType.Natural -> {
                matrix.setToSaturation(1f + 0.15f * intensity)
                val b = 0.05f * intensity
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f + b, 1f + b, 1f + b, 1f) })
            }
            FilterType.TR_3 -> {
                // Teal & Orange simplified
                val values = floatArrayOf(
                    lerp(1f, 1.1f, intensity), 0f, 0f, 0f, 0f,
                    0f, lerp(1f, 1f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 1.2f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Dark -> {
                val scale = 1f - 0.2f * intensity
                matrix.setToScale(scale, scale, scale, 1f)
                val cScale = 1f + 0.2f * intensity
                val cTranslate = (-0.5f * cScale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    cScale, 0f, 0f, 0f, cTranslate,
                    0f, cScale, 0f, 0f, cTranslate,
                    0f, 0f, cScale, 0f, cTranslate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Dew -> {
                matrix.setToScale(1f, 1f + 0.05f * intensity, 1f + 0.15f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { 
                    val b = 0.1f * intensity
                    setToScale(1f+b, 1f+b, 1f+b, 1f)
                })
            }
            FilterType.Vi_1 -> {
                val scale = 1f + 0.25f * intensity
                val translate = (-0.5f * scale + 0.5f)
                val contrast = ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                matrix.timesAssign(contrast)
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f, 1f, 1f + 0.1f * intensity, 1f) })
            }
            FilterType.Ginkgo -> {
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.1f * intensity, 1f - 0.2f * intensity, 1f)
            }
            FilterType.Antique -> {
                val values = floatArrayOf(
                    lerp(1f, 0.9f, intensity), 0f, 0f, 0f, lerp(0f, 0.1f, intensity),
                    0f, lerp(1f, 0.85f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 0.7f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Mi_6 -> {
                val scale = 1f + 0.3f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.setToScale(scale, scale, scale, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f - 0.1f*intensity, 1f, 1f + 0.2f*intensity, 1f) })
            }
            FilterType.Latte -> {
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.05f * intensity, 1f, 1f)
                matrix.timesAssign(ColorMatrix().apply { 
                    val values = floatArrayOf(
                        1f, 0f, 0f, 0f, 0f,
                        0f, 1f, 0f, 0f, 0f,
                        0f, 0f, 1f, 0f, lerp(0f, -0.1f, intensity),
                        0f, 0f, 0f, 1f, 0f
                    )
                    System.arraycopy(values, 0, this.values, 0, 20)
                })
            }
            FilterType.Circus -> {
                matrix.setToSaturation(1f + 0.6f * intensity)
            }
            FilterType.Gold -> {
                matrix.setToScale(1f + 0.2f * intensity, 1f + 0.15f * intensity, 1f - 0.1f * intensity, 1f)
            }
            FilterType.Memo -> {
                matrix.setToSaturation(1f - 0.3f * intensity)
                val scale = 1f - 0.1f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Dream -> {
                val b = 0.15f * intensity
                matrix.setToScale(1f + b, 1f + b, 1f + b, 1f)
                val scale = 1f - 0.2f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Cocoa -> {
                matrix.setToScale(1f, 1f - 0.1f * intensity, 1f - 0.2f * intensity, 1f)
            }
            FilterType.Harvest -> {
                matrix.setToScale(1f + 0.2f * intensity, 1f + 0.1f * intensity, 1f, 1f)
            }
            FilterType.Pink -> {
                matrix.setToScale(1f + 0.2f * intensity, 1f, 1f + 0.1f * intensity, 1f)
            }
            FilterType.K_2 -> {
                matrix.setToSaturation(0f)
                val scale = 1f + 0.5f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Time -> {
                val saturation = 1f - 0.6f * intensity
                matrix.setToSaturation(saturation)
                val values = floatArrayOf(
                    1f, 0f, 0f, 0f, lerp(0f, 0.1f, intensity),
                    0f, 1f, 0f, 0f, lerp(0f, 0.05f, intensity),
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                matrix.timesAssign(ColorMatrix(values))
            }
            FilterType.Lomo -> {
                val scale = 1f + 0.3f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.setToScale(scale, scale, scale, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.2f * intensity) })
            }
            FilterType.Grape -> {
                matrix.setToScale(1f + 0.1f * intensity, 1f - 0.1f * intensity, 1f + 0.2f * intensity, 1f)
            }
            FilterType.CL_1 -> {
                matrix.setToScale(1f + 0.15f * intensity, 1f + 0.1f * intensity, 1f + 0.2f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.1f * intensity) })
            }
            FilterType.CL_2 -> {
                matrix.setToScale(1f + 0.05f * intensity, 1f + 0.15f * intensity, 1f + 0.1f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.1f * intensity) })
            }
            FilterType.CL_3 -> {
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.05f * intensity, 1f + 0.25f * intensity, 1f)
            }
            FilterType.CL_4 -> {
                matrix.setToScale(1f + 0.2f * intensity, 1f + 0.1f * intensity, 1f + 0.05f * intensity, 1f)
            }
            FilterType.CL_5 -> {
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.2f * intensity, 1f + 0.15f * intensity, 1f)
            }
            FilterType.CCD_1 -> {
                // Bright, slightly cool, low contrast
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.1f * intensity, 1f + 0.2f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.1f * intensity) })
            }
            FilterType.CCD_2 -> {
                // Warm, high saturation
                matrix.setToScale(1f + 0.2f * intensity, 1f + 0.1f * intensity, 1f, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.3f * intensity) })
            }
            FilterType.CCD_3 -> {
                // Faded, yellowish
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.1f * intensity, 1f - 0.2f * intensity, 1f)
                val scale = 1f - 0.1f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.CCD_4 -> {
                // Punchy colors, magenta tint
                matrix.setToScale(1f + 0.15f * intensity, 1f, 1f + 0.15f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.2f * intensity) })
            }
            FilterType.CCD_5 -> {
                // Deep blues and greens
                matrix.setToScale(1f - 0.1f * intensity, 1f + 0.15f * intensity, 1f + 0.2f * intensity, 1f)
            }
            FilterType.CCD_6 -> {
                // Classic digital look, sharp contrast
                val scale = 1f + 0.3f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.setToScale(scale, scale, scale, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.1f * intensity) })
            }
            FilterType.CCD_7 -> {
                // Muted tones, warm shadows
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.05f * intensity, 1f, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.2f * intensity) })
            }
            FilterType.Cine_1 -> {
                // Teal & Orange High End
                val values = floatArrayOf(
                    lerp(1f, 1.2f, intensity), 0f, 0f, 0f, 0f,
                    0f, lerp(1f, 1.0f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 1.4f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.1f * intensity) })
            }
            FilterType.Cine_2 -> {
                // Moody Blue Cinema
                matrix.setToScale(1f - 0.15f * intensity, 1f - 0.05f * intensity, 1f + 0.1f * intensity, 1f)
                val scale = 1f + 0.2f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Cine_3 -> {
                // Classic Warm Movie
                matrix.setToScale(1f + 0.2f * intensity, 1f + 0.1f * intensity, 1f - 0.1f * intensity, 1f)
            }
            FilterType.Cine_4 -> {
                // Desaturated Cold
                matrix.setToSaturation(1f - 0.4f * intensity)
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f - 0.1f*intensity, 1f, 1f + 0.2f*intensity, 1f) })
            }
            FilterType.Cine_5 -> {
                // High Drama Cross Process
                val values = floatArrayOf(
                    lerp(1f, 1.5f, intensity), 0f, 0f, 0f, 0f,
                    0f, lerp(1f, 1.2f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 0.9f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.2f * intensity) })
            }
            FilterType.Aest_1 -> {
                // Soft Pastel
                val b = 0.2f * intensity
                matrix.setToScale(1f + b, 1f + b, 1f + b, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.3f * intensity) })
            }
            FilterType.Aest_2 -> {
                // Dreamy Pink
                matrix.setToScale(1f + 0.3f * intensity, 1f + 0.1f * intensity, 1f + 0.2f * intensity, 1f)
            }
            FilterType.Aest_3 -> {
                // Cool Minimalist
                matrix.setToScale(1f - 0.05f * intensity, 1f, 1f + 0.15f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.2f * intensity) })
            }
            FilterType.Aest_4 -> {
                // Retro Warmth
                matrix.setToScale(1f + 0.15f * intensity, 1f + 0.1f * intensity, 1f, 1f)
                val scale = 1f - 0.1f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Aest_5 -> {
                // Urban Vibe
                matrix.setToSaturation(1f + 0.25f * intensity)
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f - 0.1f*intensity, 1f, 1f + 0.05f*intensity, 1f) })
            }
            FilterType.Food_1 -> {
                // Warm & Delicious
                matrix.setToScale(1f + 0.2f * intensity, 1f + 0.15f * intensity, 1f, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.4f * intensity) })
            }
            FilterType.Food_2 -> {
                // Bright Fresh
                val b = 0.15f * intensity
                matrix.setToScale(1f + b, 1f + b, 1f + b, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.2f * intensity) })
            }
            FilterType.Food_3 -> {
                // Contrast Pop
                val scale = 1f + 0.35f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.setToScale(scale, scale, scale, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f + 0.15f * intensity) })
            }
            FilterType.HDR_2 -> {
                val saturation = 1f + 0.5f * intensity
                matrix.setToSaturation(saturation)
                val scale = 1f + 0.4f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.HDR_3 -> {
                val saturation = 1f + 0.6f * intensity
                matrix.setToSaturation(saturation)
                val scale = 1f + 0.5f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.timesAssign(ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )))
            }
            FilterType.Soft -> {
                val b = -0.1f * intensity
                matrix.setToScale(1f + b, 1f + b, 1f + b, 1f)
            }
            FilterType.Dramatic -> {
                val saturation = 1f - 0.4f * intensity
                matrix.setToSaturation(saturation)
                // Add a bit of contrast too
                val scale = 1f + 0.2f * intensity
                val translate = (-0.5f * scale + 0.5f)
                val temp = ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, translate,
                        0f, scale, 0f, 0f, translate,
                        0f, 0f, scale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.timesAssign(temp)
            }
            FilterType.Film -> {
                val values = floatArrayOf(
                    lerp(1f, 0.8f, intensity), 0f, 0f, 0f, lerp(0f, 0.1f, intensity),
                    0f, lerp(1f, 1.1f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 0.9f, intensity), 0f, lerp(0f, 0.05f, intensity),
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Retro -> {
                val values = floatArrayOf(
                    lerp(1f, 1.1f, intensity), 0f, 0f, 0f, 0f,
                    0f, lerp(1f, 0.9f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 0.8f, intensity), 0f, lerp(0f, 0.1f, intensity),
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.Moody -> {
                val scale = 1f - 0.2f * intensity
                val values = floatArrayOf(
                    scale, 0f, 0f, 0f, 0f,
                    0f, scale, 0f, 0f, 0f,
                    0f, 0f, scale, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.3f * intensity) })
            }
            FilterType.Cold -> {
                matrix.setToScale(1f - (0.2f * intensity), 1f, 1f + (0.3f * intensity), 1f)
            }
            FilterType.Urban -> {
                val saturation = 1f - 0.5f * intensity
                matrix.setToSaturation(saturation)
                val scale = 1f + 0.3f * intensity
                val translate = (-0.5f * scale + 0.5f)
                val contrast = ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                matrix.timesAssign(contrast)
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f, 1f, 1f + 0.1f * intensity, 1f) })
            }
            FilterType.Technicolor -> {
                val values = floatArrayOf(
                    lerp(1f, 1.91f, intensity), lerp(0f, -0.85f, intensity), lerp(0f, -0.05f, intensity), 0f, 0f,
                    lerp(0f, -0.36f, intensity), lerp(1f, 1.47f, intensity), lerp(0f, -0.11f, intensity), 0f, 0f,
                    lerp(0f, -0.75f, intensity), lerp(0f, -0.52f, intensity), lerp(1f, 2.27f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
            }
            FilterType.VI_2 -> {
                // Warm, faded, green shadows
                val values = floatArrayOf(
                    lerp(1f, 1.1f, intensity), 0f, 0f, 0f, 0f,
                    0f, lerp(1f, 1.05f, intensity), 0f, 0f, 0f,
                    0f, 0f, lerp(1f, 0.9f, intensity), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
                System.arraycopy(values, 0, matrix.values, 0, 20)
                val scale = 1f - 0.1f * intensity
                val translate = (-0.5f * scale + 0.5f)
                val contrast = ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                matrix.timesAssign(contrast)
            }
            FilterType.VI_3 -> {
                // High contrast, cool shadows
                val scale = 1f + 0.3f * intensity
                val translate = (-0.5f * scale + 0.5f)
                matrix.setToScale(scale, scale, scale, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f - 0.1f*intensity, 1f, 1f + 0.1f*intensity, 1f) })
            }
            FilterType.VI_4 -> {
                // Faded yellowish
                matrix.setToScale(1f + 0.1f * intensity, 1f + 0.1f * intensity, 1f - 0.15f * intensity, 1f)
                matrix.timesAssign(ColorMatrix().apply { setToSaturation(1f - 0.4f * intensity) })
            }
            FilterType.VI_5 -> {
                // Purple/Magenta tint
                matrix.setToScale(1f + 0.15f * intensity, 1f - 0.05f * intensity, 1f + 0.15f * intensity, 1f)
            }
            FilterType.VI_6 -> {
                // Deep warm tones
                matrix.setToScale(1f + 0.25f * intensity, 1f + 0.1f * intensity, 1f - 0.1f * intensity, 1f)
            }
            FilterType.Noir -> {
                matrix.setToSaturation(0f)
                val scale = 1f + 0.8f * intensity
                val translate = (-0.5f * scale + 0.5f)
                val contrast = ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))
                matrix.timesAssign(contrast)
            }
            FilterType.Silver -> {
                matrix.setToSaturation(0f)
                val b = 0.2f * intensity
                matrix.timesAssign(ColorMatrix().apply { setToScale(1f + b, 1f + b, 1f + b, 1f) })
            }
            FilterType.Cyan -> {
                matrix.setToScale(1f - 0.5f * intensity, 1f, 1f, 1f)
            }
            FilterType.Magenta -> {
                matrix.setToScale(1f, 1f - 0.5f * intensity, 1f, 1f)
            }
            FilterType.Yellow -> {
                matrix.setToScale(1f, 1f, 1f - 0.5f * intensity, 1f)
            }
            FilterType.Green -> {
                matrix.setToScale(1f - 0.3f * intensity, 1f + 0.3f * intensity, 1f - 0.3f * intensity, 1f)
            }
            FilterType.Red -> {
                matrix.setToScale(1f + 0.3f * intensity, 1f - 0.3f * intensity, 1f - 0.3f * intensity, 1f)
            }
            FilterType.Blue -> {
                matrix.setToScale(1f - 0.3f * intensity, 1f - 0.3f * intensity, 1f + 0.3f * intensity, 1f)
            }
            else -> {}
        }

        return matrix
    }

    private fun lerp(start: Float, stop: Float, fraction: Float): Float {
        return start + (stop - start) * fraction
    }
}