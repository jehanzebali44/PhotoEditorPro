package com.photo.editor.domain.model

enum class TextAlignment {
    Left, Center, Right
}

data class TextLayer(
    val id: String,
    val text: String,
    val position: Point = Point(0.5f, 0.5f), // Normalized 0..1
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val fontSize: Float = 24f,
    val color: ColorModel = ColorModel.White,
    val textAlign: TextAlignment = TextAlignment.Center,
    val fontName: String? = null,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrikethrough: Boolean = false,
    val isUppercase: Boolean = false,
    val letterSpacing: Float = 0f,
    val lineSpacing: Float = 0f,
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
    val color: ColorModel = ColorModel(0f, 0f, 0f, 0.5f),
    val blurRadius: Float = 4f,
    val offsetX: Float = 2f,
    val offsetY: Float = 2f
)

data class OutlineData(
    val enabled: Boolean = false,
    val color: ColorModel = ColorModel.Black,
    val width: Float = 2f
)

data class BackgroundData(
    val enabled: Boolean = false,
    val color: ColorModel = ColorModel(0f, 0f, 0f, 0.5f),
    val cornerRadius: Float = 8f,
    val padding: Float = 8f
)

data class GradientData(
    val startColor: ColorModel,
    val endColor: ColorModel,
    val angle: Float = 0f
)
