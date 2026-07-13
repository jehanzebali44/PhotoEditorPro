package com.photo.editor.data.models

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class DrawingTool {
    Brush, Pencil, Marker, NeonBrush, Eraser, Rectangle, Circle, Arrow, Line
}

enum class BrushType {
    Brush, Pencil, Marker, NeonBrush, Eraser, Restore
}

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<Offset>,
    val brushType: BrushType,
    val color: Color,
    val size: Float,
    val opacity: Float
)

data class DrawingShape(
    val id: String = UUID.randomUUID().toString(),
    val shapeType: DrawingTool,
    val startPoint: Offset,
    val endPoint: Offset,
    val color: Color,
    val size: Float,
    val opacity: Float
)

data class DrawingData(
    val strokes: List<DrawingStroke> = emptyList(),
    val shapes: List<DrawingShape> = emptyList()
)
