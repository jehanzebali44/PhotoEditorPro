package com.photo.editor.presentation.screens.editor.components

import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.photo.editor.domain.model.TextLayer
import com.photo.editor.presentation.mapper.*
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import android.graphics.Path as AndroidPath
import android.graphics.Paint as AndroidPaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.graphics.StrokeJoin

@Composable
fun BoxScope.TextLayerPreviewItem(
    layer: TextLayer,
    containerWidth: Float,
    containerHeight: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .align(Alignment.Center)
            .offset {
                IntOffset(
                    ((layer.position.x - 0.5f) * containerWidth).roundToInt(),
                    ((layer.position.y - 0.5f) * containerHeight).roundToInt()
                )
            }
            .graphicsLayer {
                scaleX = layer.scale
                scaleY = layer.scale
                rotationZ = layer.rotation
                alpha = layer.opacity
            }
    ) {
        TextLayerContent(layer = layer)
    }
}

@Composable
fun BoxScope.TextLayerContent(layer: TextLayer) {
    val density = LocalDensity.current
    val textToDisplay = if (layer.isUppercase) layer.text.uppercase() else layer.text
    
    if (layer.backgroundData.enabled && !layer.isCurved) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    color = layer.backgroundData.color.toComposeColor(),
                    shape = RoundedCornerShape(layer.backgroundData.cornerRadius.dp)
                )
        )
    }

    val fontFamily = when (layer.fontName) {
        "Serif" -> FontFamily.Serif
        "SansSerif" -> FontFamily.SansSerif
        "Monospace" -> FontFamily.Monospace
        "Cursive" -> FontFamily.Cursive
        "Casual" -> FontFamily(Typeface.create("casual", Typeface.NORMAL))
        "Condensed" -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
        else -> FontFamily.Default
    }

    val baseStyle = TextStyle(
        fontSize = layer.fontSize.sp,
        fontFamily = fontFamily,
        fontWeight = if (layer.isBold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (layer.isItalic) FontStyle.Italic else FontStyle.Normal,
        textAlign = layer.textAlign.toComposeTextAlign(),
        letterSpacing = layer.letterSpacing.sp,
        textDecoration = TextDecoration.combine(
            listOfNotNull(
                if (layer.isUnderline) TextDecoration.Underline else null,
                if (layer.isStrikethrough) TextDecoration.LineThrough else null
            )
        ),
        lineHeight = (layer.fontSize * 1.2f + layer.lineSpacing).sp,
        shadow = if (layer.shadowData.enabled) Shadow(
            color = layer.shadowData.color.toComposeColor(),
            offset = layer.position.toOffset(), // Wait, shadow offset? layer.shadowData has offsetX/Y
            blurRadius = layer.shadowData.blurRadius
        ) else null
    )
    
    // Fix shadow offset
    val finalBaseStyle = if (layer.shadowData.enabled) {
        baseStyle.copy(shadow = Shadow(
            color = layer.shadowData.color.toComposeColor(),
            offset = androidx.compose.ui.geometry.Offset(layer.shadowData.offsetX, layer.shadowData.offsetY),
            blurRadius = layer.shadowData.blurRadius
        ))
    } else baseStyle

    if (layer.isCurved) {
        val textPaint = remember(layer, density, textToDisplay) {
            AndroidPaint().apply {
                isAntiAlias = true
                textSize = with(density) { layer.fontSize.sp.toPx() }
                color = layer.color.toComposeColor().toArgb()
                isUnderlineText = layer.isUnderline
                isStrikeThruText = layer.isStrikethrough
                textAlign = AndroidPaint.Align.LEFT
                typeface = Typeface.create(
                    when (layer.fontName) {
                        "Serif" -> Typeface.SERIF
                        "SansSerif" -> Typeface.SANS_SERIF
                        "Monospace" -> Typeface.MONOSPACE
                        "Cursive" -> Typeface.create("cursive", Typeface.NORMAL)
                        "Casual" -> Typeface.create("casual", Typeface.NORMAL)
                        "Condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                        else -> Typeface.DEFAULT
                    },
                    when {
                        layer.isBold && layer.isItalic -> Typeface.BOLD_ITALIC
                        layer.isBold -> Typeface.BOLD
                        layer.isItalic -> Typeface.ITALIC
                        else -> Typeface.NORMAL
                    }
                )
                if (layer.shadowData.enabled) {
                    setShadowLayer(
                        layer.shadowData.blurRadius,
                        layer.shadowData.offsetX,
                        layer.shadowData.offsetY,
                        layer.shadowData.color.toComposeColor().toArgb()
                    )
                }
            }
        }

        val textWidthPx = textPaint.measureText(textToDisplay)
        val intensity = layer.curveIntensity.coerceIn(-100f, 100f)
        val absIntensity = Math.max(0.5f, Math.abs(intensity))
        val radiusPx = (textWidthPx * 50f / absIntensity).coerceAtLeast(textWidthPx / 2.1f)
        val sweepAngle = (textWidthPx / radiusPx) * (180f / Math.PI.toFloat())
        val arcHeightPx = radiusPx * (1f - Math.cos(Math.toRadians(sweepAngle / 2.0)).toFloat())

        val totalWidthDp = with(density) { (textWidthPx + 40f).toDp() }
        val totalHeightDp = with(density) { (arcHeightPx + textPaint.textSize * 2.5f).toDp() }

        Canvas(
            modifier = Modifier
                .padding(if (layer.backgroundData.enabled) layer.backgroundData.padding.dp else 0.dp)
                .padding(12.dp)
                .size(totalWidthDp, totalHeightDp)
        ) {
            val w = size.width
            val h = size.height
            val path = AndroidPath()

            if (intensity > 0) {
                val centerY = h / 2f + radiusPx - arcHeightPx / 2f
                val rectF = RectF(w / 2 - radiusPx, centerY - radiusPx, w / 2 + radiusPx, centerY + radiusPx)
                path.addArc(rectF, 270f - sweepAngle / 2f, sweepAngle)
            } else if (intensity < 0) {
                val centerY = h / 2f - radiusPx + arcHeightPx / 2f
                val rectF = RectF(w / 2 - radiusPx, centerY - radiusPx, w / 2 + radiusPx, centerY + radiusPx)
                path.addArc(rectF, 90f + sweepAngle / 2f, -sweepAngle)
            } else {
                path.moveTo(w / 2 - textWidthPx / 2, h / 2)
                path.lineTo(w / 2 + textWidthPx / 2, h / 2)
            }

            drawIntoCanvas { canvas ->
                if (layer.outlineData.enabled) {
                    val outlinePaint = AndroidPaint(textPaint).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = with(density) { layer.outlineData.width.dp.toPx() }
                        color = layer.outlineData.color.toComposeColor().toArgb()
                        strokeJoin = AndroidPaint.Join.ROUND
                        strokeCap = AndroidPaint.Cap.ROUND
                        clearShadowLayer()
                    }
                    canvas.nativeCanvas.drawTextOnPath(textToDisplay, path, 0f, 0f, outlinePaint)
                }
                canvas.nativeCanvas.drawTextOnPath(textToDisplay, path, 0f, 0f, textPaint)
            }
        }
    } else {
        Box(
            modifier = Modifier
                .padding(if (layer.backgroundData.enabled) layer.backgroundData.padding.dp else 0.dp)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (layer.outlineData.enabled) {
                Text(
                    text = textToDisplay,
                    style = finalBaseStyle.copy(
                        color = layer.outlineData.color.toComposeColor(),
                        drawStyle = ComposeStroke(
                            width = with(density) { layer.outlineData.width.dp.toPx() },
                            join = StrokeJoin.Round
                        )
                    )
                )
            }
            Text(
                text = textToDisplay,
                style = finalBaseStyle.copy(color = layer.color.toComposeColor())
            )
        }
    }
}
