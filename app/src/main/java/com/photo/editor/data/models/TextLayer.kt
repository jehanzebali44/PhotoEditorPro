package com.photo.editor.data.models

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

data class TextLayer(
    val id: String,
    val text: String,
    val position: Offset = Offset(0.5f, 0.5f), // Normalized 0..1
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val fontSize: TextUnit = 24.sp,
    val color: Color = Color.White,
    val textAlign: TextAlign = TextAlign.Center,
    val fontName: String? = null,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrikethrough: Boolean = false,
    val isUppercase: Boolean = false,
    val letterSpacing: TextUnit = 0.sp,
    val lineSpacing: TextUnit = 0.sp,
    val zIndex: Float = 0f,
    val isCurved: Boolean = false,
    val curveIntensity: Float = 0f,
    val shadowData: ShadowData = ShadowData(),
    val outlineData: OutlineData = OutlineData(),
    val backgroundData: BackgroundData = BackgroundData(),
    val gradientData: GradientData? = null
)

data class ShadowData(
    val enabled: Boolean = false,
    val color: Color = Color.Black.copy(alpha = 0.5f),
    val blurRadius: Float = 4f,
    val offsetX: Float = 2f,
    val offsetY: Float = 2f
)

data class OutlineData(
    val enabled: Boolean = false,
    val color: Color = Color.Black,
    val width: Float = 2f
)

data class BackgroundData(
    val enabled: Boolean = false,
    val color: Color = Color.Black.copy(alpha = 0.5f),
    val cornerRadius: Float = 8f,
    val padding: Float = 8f
)

data class GradientData(
    val startColor: Color,
    val endColor: Color,
    val angle: Float = 0f
)
