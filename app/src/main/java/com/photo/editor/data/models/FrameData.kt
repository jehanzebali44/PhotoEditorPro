package com.photo.editor.data.models

import androidx.compose.ui.graphics.Color

enum class FrameMode {
    ColorFrame, ImageFrame
}

data class FrameData(
    val frameMode: FrameMode = FrameMode.ColorFrame,
    val selectedFrameId: String? = null,
    val selectedFrameCategory: String? = null,
    val frameColor: Color = Color.White,
    val frameWidth: Float = 0f,
    val cornerRadius: Float = 0f,
    val opacity: Float = 1f
)
