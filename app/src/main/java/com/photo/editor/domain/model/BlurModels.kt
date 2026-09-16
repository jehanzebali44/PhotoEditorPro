package com.photo.editor.domain.model

enum class BlurType {
    None, Blur, Circle, Linear, Radial, Motion, Zoom
}

data class PathData(
    val points: List<Point>,
    val strokeWidth: Float
)

data class BlurData(
    val type: BlurType = BlurType.None,
    val intensity: Float = 0f,
    val center: Point = Point(0.5f, 0.5f),
    val size: Float = 0.3f,
    val angle: Float = 0f,
    val eraserPaths: List<PathData> = emptyList()
)
