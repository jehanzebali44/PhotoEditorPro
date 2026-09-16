package com.photo.editor.domain.model

enum class FrameMode {
    ColorFrame, ImageFrame
}

data class FrameData(
    val frameMode: FrameMode = FrameMode.ColorFrame,
    val selectedFrameId: String? = null,
    val selectedFrameCategory: String? = null,
    val frameColor: ColorModel = ColorModel.White,
    val frameWidth: Float = 0f,
    val cornerRadius: Float = 0f,
    val opacity: Float = 1f
)
