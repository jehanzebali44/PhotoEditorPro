package com.photo.editor.domain.model

data class ColorModel(
    val red: Float,
    val green: Float,
    val blue: Float,
    val alpha: Float = 1f
) {
    companion object {
        val White = ColorModel(1f, 1f, 1f, 1f)
        val Black = ColorModel(0f, 0f, 0f, 1f)
        val Transparent = ColorModel(0f, 0f, 0f, 0f)
    }
}
