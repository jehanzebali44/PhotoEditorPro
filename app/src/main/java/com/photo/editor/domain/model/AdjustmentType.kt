package com.photo.editor.domain.model

enum class AdjustmentType(
    val min: Float,
    val max: Float,
    val default: Float
) {
    Brightness(-100f, 100f, 0f),
    Contrast(-100f, 100f, 0f),
    Saturation(-100f, 100f, 0f),
    Exposure(-100f, 100f, 0f),
    Highlights(-100f, 100f, 0f),
    Shadows(-100f, 100f, 0f),
    Temperature(-100f, 100f, 0f),
    Tint(-100f, 100f, 0f),
    Vibrance(-100f, 100f, 0f),
    Gamma(0.5f, 2.0f, 1.0f),
    Sharpness(0f, 100f, 0f),
    Blur(0f, 100f, 0f),
    Vignette(0f, 100f, 0f),
    Fade(0f, 100f, 0f),
    Grain(0f, 100f, 0f),
    Hue(-180f, 180f, 0f),
    Opacity(0f, 100f, 100f),
    Clarity(-100f, 100f, 0f),
    Dehaze(-100f, 100f, 0f),
    Whites(-100f, 100f, 0f),
    Blacks(-100f, 100f, 0f)
}
