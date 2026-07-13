package com.photo.editor.data.utils

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.photo.editor.data.models.BrushType
import com.photo.editor.data.models.DrawingShape
import com.photo.editor.data.models.DrawingStroke
import com.photo.editor.data.models.DrawingTool
import kotlin.math.*

fun DrawScope.drawStroke(stroke: DrawingStroke, canvasSize: Size) {
    if (stroke.points.isEmpty()) return
    val path = Path()
    val firstPoint = stroke.points[0]
    path.moveTo(firstPoint.x * canvasSize.width, firstPoint.y * canvasSize.height)
    for (i in 1 until stroke.points.size) {
        val point = stroke.points[i]
        path.lineTo(point.x * canvasSize.width, point.y * canvasSize.height)
    }

    val color = if (stroke.brushType == BrushType.Eraser) Color.Transparent else stroke.color
    val blendMode = if (stroke.brushType == BrushType.Eraser) BlendMode.Clear else BlendMode.SrcOver
    val strokeWidth = stroke.size * canvasSize.width

    when (stroke.brushType) {
        BrushType.NeonBrush -> {
            drawPath(
                path = path,
                color = color.copy(alpha = stroke.opacity * 0.3f),
                style = Stroke(width = strokeWidth * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = blendMode
            )
            drawPath(
                path = path,
                color = color.copy(alpha = stroke.opacity),
                style = Stroke(width = strokeWidth * 0.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = blendMode
            )
        }
        BrushType.Marker -> {
            drawPath(
                path = path,
                color = color.copy(alpha = stroke.opacity * 0.5f),
                style = Stroke(width = strokeWidth * 1.5f, cap = StrokeCap.Square, join = StrokeJoin.Bevel),
                blendMode = blendMode
            )
        }
        BrushType.Pencil -> {
            drawPath(
                path = path,
                color = color.copy(alpha = stroke.opacity),
                style = Stroke(width = strokeWidth * 0.3f, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
                blendMode = blendMode
            )
        }
        else -> {
            drawPath(
                path = path,
                color = color.copy(alpha = stroke.opacity),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = blendMode
            )
        }
    }
}

fun DrawScope.drawShape(shape: DrawingShape, canvasSize: Size) {
    val start = Offset(shape.startPoint.x * canvasSize.width, shape.startPoint.y * canvasSize.height)
    val end = Offset(shape.endPoint.x * canvasSize.width, shape.endPoint.y * canvasSize.height)
    val color = shape.color.copy(alpha = shape.opacity)
    val strokeWidth = shape.size * canvasSize.width
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (shape.shapeType) {
        DrawingTool.Rectangle -> {
            val topLeft = Offset(minOf(start.x, end.x), minOf(start.y, end.y))
            val size = Size(abs(end.x - start.x), abs(end.y - start.y))
            drawRect(color = color, topLeft = topLeft, size = size, style = stroke)
        }
        DrawingTool.Circle -> {
            val center = Offset((start.x + end.x) / 2, (start.y + end.y) / 2)
            val radius = sqrt((end.x - start.x).pow(2) + (end.y - start.y).pow(2)).toFloat() / 2
            drawCircle(color = color, center = center, radius = radius, style = stroke)
        }
        DrawingTool.Line -> {
            drawLine(color = color, start = start, end = end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
        }
        DrawingTool.Arrow -> {
            drawArrow(color, start, end, strokeWidth)
        }
        else -> {}
    }
}

private fun DrawScope.drawArrow(color: Color, start: Offset, end: Offset, width: Float) {
    drawLine(color = color, start = start, end = end, strokeWidth = width, cap = StrokeCap.Round)
    
    val angle = atan2(end.y - start.y, end.x - start.x)
    val arrowHeadLength = width * 3f
    val arrowHeadAngle = PI / 6
    
    val x1 = end.x - arrowHeadLength * cos(angle - arrowHeadAngle).toFloat()
    val y1 = end.y - arrowHeadLength * sin(angle - arrowHeadAngle).toFloat()
    
    val x2 = end.x - arrowHeadLength * cos(angle + arrowHeadAngle).toFloat()
    val y2 = end.y - arrowHeadLength * sin(angle + arrowHeadAngle).toFloat()
    
    drawLine(color = color, start = end, end = Offset(x1, y1), strokeWidth = width, cap = StrokeCap.Round)
    drawLine(color = color, start = end, end = Offset(x2, y2), strokeWidth = width, cap = StrokeCap.Round)
}
