package com.photo.editor.domain.model

import java.util.UUID

enum class DrawingTool {
    Brush, Pencil, Marker, NeonBrush, Eraser, Rectangle, Circle, Arrow, Line
}

enum class BrushType {
    Brush, Pencil, Marker, NeonBrush, Eraser, Restore
}

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<Point>,
    val brushType: BrushType,
    val color: ColorModel,
    val size: Float,
    val opacity: Float
)

data class DrawingShape(
    val id: String = UUID.randomUUID().toString(),
    val shapeType: DrawingTool,
    val startPoint: Point,
    val endPoint: Point,
    val color: ColorModel,
    val size: Float,
    val opacity: Float
)

data class DrawingData(
    val strokes: List<DrawingStroke> = emptyList(),
    val shapes: List<DrawingShape> = emptyList()
)
