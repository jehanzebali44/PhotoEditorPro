package com.photo.editor.presentation.screens.editor.components

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.domain.repository.FrameRepository
import com.photo.editor.domain.model.*
import com.photo.editor.presentation.screens.editor.utils.*
import com.photo.editor.presentation.mapper.*
import com.photo.editor.domain.usecase.GetFramesUseCase
import org.koin.compose.koinInject

@Composable
fun DrawingModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (DrawingData) -> Unit,
    onCancel: () -> Unit
) {
    val getFramesUseCase = koinInject<GetFramesUseCase>()
    var selectedTool by remember { mutableStateOf(DrawingTool.Brush) }
    var selectedBrushType by remember { mutableStateOf(BrushType.Brush) }
    var selectedColor by remember { mutableStateOf(Color.Red) }
    var brushSize by remember { mutableFloatStateOf(20f) }
    var opacity by remember { mutableFloatStateOf(1f) }

    var strokes by remember { mutableStateOf(initialState.drawingData.strokes) }
    var shapes by remember { mutableStateOf(initialState.drawingData.shapes) }

    var currentStrokePoints by remember { mutableStateOf<List<Point>>(emptyList()) }
    var currentShapeStart by remember { mutableStateOf<Point?>(null) }
    var currentShapeEnd by remember { mutableStateOf<Point?>(null) }

    val recentColors = remember { mutableStateListOf(Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Black, Color.White) }

    val history = remember { mutableStateListOf(initialState.drawingData) }
    var historyIndex by remember { mutableIntStateOf(0) }

    val isChanged by remember {
        derivedStateOf { strokes.isNotEmpty() || shapes.isNotEmpty() }
    }

    fun addToHistory(newData: DrawingData) {
        if (historyIndex < history.size - 1) {
            val toRemove = history.size - 1 - historyIndex
            repeat(toRemove) { history.removeAt(history.size - 1) }
        }
        history.add(newData)
        historyIndex = history.size - 1
        strokes = newData.strokes
        shapes = newData.shapes
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            val data = history[historyIndex]
            strokes = data.strokes
            shapes = data.shapes
        }
    }

    fun redo() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            val data = history[historyIndex]
            strokes = data.strokes
            shapes = data.shapes
        }
    }

    fun clearAll() {
        addToHistory(DrawingData(emptyList(), emptyList()))
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isEyedropperActive by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(initialState.imageUri) {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(initialState.imageUri)
            .allowHardware(false)
            .build()
        val result = (loader.execute(request) as? SuccessResult)?.drawable as? android.graphics.drawable.BitmapDrawable
        bitmap = result?.bitmap
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val onBackgroundColor = MaterialTheme.colorScheme.onBackground
            val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
            val surfaceColor = MaterialTheme.colorScheme.surface
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.btn_cancel), color = onBackgroundColor)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = ::undo, enabled = historyIndex > 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (historyIndex > 0) onBackgroundColor else onSurfaceVariantColor
                        )
                    }
                    Text(
                        text = stringResource(R.string.draw_title),
                        color = onBackgroundColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = ::redo, enabled = historyIndex < history.size - 1) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (historyIndex < history.size - 1) onBackgroundColor else onSurfaceVariantColor
                        )
                    }
                }

                TextButton(onClick = {
                    onApply(DrawingData(strokes, shapes))
                }) {
                    Text(stringResource(R.string.btn_apply), color = MaterialTheme.colorScheme.primary)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val isRotated90 = (kotlin.math.abs(initialState.rotation) / 90f).toInt() % 2 != 0
                val effectiveBaseAspectRatio = if (isRotated90) 1f / initialState.baseAspectRatio else initialState.baseAspectRatio

                val containerModifier = if (initialState.aspectRatio != null && initialState.aspectRatio!! > 0f) {
                    Modifier.aspectRatio(initialState.aspectRatio!!).clip(RectangleShape)
                } else if (initialState.cropRect != null && initialState.cropRect.width > 0f) {
                    val cropAspectRatio = (initialState.cropRect.width / initialState.cropRect.height) * effectiveBaseAspectRatio
                    Modifier.aspectRatio(cropAspectRatio).clip(RectangleShape)
                } else {
                    Modifier.aspectRatio(effectiveBaseAspectRatio).clip(RectangleShape)
                }

                Box(
                    modifier = containerModifier
                        .onGloballyPositioned { containerSize = it.size }
                        .pointerInput(selectedTool, isEyedropperActive) {
                            if (isEyedropperActive) {
                                detectTapGestures { offset ->
                                    val activeBitmap = processedBitmap ?: bitmap
                                    activeBitmap?.let { b ->
                                        val x = (offset.x / containerSize.width * b.width).toInt().coerceIn(0, b.width - 1)
                                        val y = (offset.y / containerSize.height * b.height).toInt().coerceIn(0, b.height - 1)
                                        val pixel = b.getPixel(x, y)
                                        selectedColor = Color(pixel)
                                        if (!recentColors.contains(selectedColor)) {
                                            recentColors.add(0, selectedColor)
                                            if (recentColors.size > 10) recentColors.removeAt(10)
                                        }
                                        isEyedropperActive = false
                                    }
                                }
                            } else {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val normalized = Point(
                                            (offset.x / containerSize.width).coerceIn(0f, 1f),
                                            (offset.y / containerSize.height).coerceIn(0f, 1f)
                                        )
                                        when (selectedTool) {
                                            DrawingTool.Brush, DrawingTool.Pencil, DrawingTool.Marker, DrawingTool.NeonBrush, DrawingTool.Eraser -> {
                                                currentStrokePoints = listOf(normalized)
                                            }
                                            DrawingTool.Rectangle, DrawingTool.Circle, DrawingTool.Arrow, DrawingTool.Line -> {
                                                currentShapeStart = normalized
                                                currentShapeEnd = normalized
                                            }
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        val normalized = Point(
                                            (change.position.x / containerSize.width).coerceIn(0f, 1f),
                                            (change.position.y / containerSize.height).coerceIn(0f, 1f)
                                        )
                                        when (selectedTool) {
                                            DrawingTool.Brush, DrawingTool.Pencil, DrawingTool.Marker, DrawingTool.NeonBrush, DrawingTool.Eraser -> {
                                                currentStrokePoints = currentStrokePoints + normalized
                                            }
                                            DrawingTool.Rectangle, DrawingTool.Circle, DrawingTool.Arrow, DrawingTool.Line -> {
                                                currentShapeEnd = normalized
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        when (selectedTool) {
                                            DrawingTool.Brush, DrawingTool.Pencil, DrawingTool.Marker, DrawingTool.NeonBrush, DrawingTool.Eraser -> {
                                                if (currentStrokePoints.isNotEmpty()) {
                                                    val brushType = when(selectedTool) {
                                                        DrawingTool.Pencil -> BrushType.Pencil
                                                        DrawingTool.Marker -> BrushType.Marker
                                                        DrawingTool.NeonBrush -> BrushType.NeonBrush
                                                        DrawingTool.Eraser -> BrushType.Eraser
                                                        else -> BrushType.Brush
                                                    }
                                                    val newStroke = DrawingStroke(
                                                        points = currentStrokePoints,
                                                        brushType = brushType,
                                                        color = selectedColor.toDomainColor(),
                                                        size = brushSize / containerSize.width,
                                                        opacity = opacity
                                                    )
                                                    addToHistory(
                                                        DrawingData(
                                                            strokes + newStroke,
                                                            shapes
                                                        )
                                                    )
                                                    currentStrokePoints = emptyList()
                                                }
                                            }
                                            DrawingTool.Rectangle, DrawingTool.Circle, DrawingTool.Arrow, DrawingTool.Line -> {
                                                if (currentShapeStart != null && currentShapeEnd != null) {
                                                    val newShape = DrawingShape(
                                                        shapeType = selectedTool,
                                                        startPoint = currentShapeStart!!,
                                                        endPoint = currentShapeEnd!!,
                                                        color = selectedColor.toDomainColor(),
                                                        size = brushSize / containerSize.width,
                                                        opacity = opacity
                                                    )
                                                    addToHistory(
                                                        DrawingData(
                                                            strokes,
                                                            shapes + newShape
                                                        )
                                                    )
                                                    currentShapeStart = null
                                                    currentShapeEnd = null
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                ) {
                    AsyncImage(
                        model = processedBitmap ?: initialState.imageUri,
                        contentDescription = null,
                        modifier = Modifier
                            .then(if (isRotated90) {
                                Modifier.layout { measurable, incomingConstraints ->
                                    val placeable = measurable.measure(
                                        Constraints.fixed(
                                            width = incomingConstraints.maxHeight,
                                            height = incomingConstraints.maxWidth
                                        )
                                    )
                                    layout(incomingConstraints.maxWidth, incomingConstraints.maxHeight) {
                                        placeable.place(
                                            (incomingConstraints.maxWidth - placeable.width) / 2,
                                            (incomingConstraints.maxHeight - placeable.height) / 2
                                        )
                                    }
                                }
                            } else Modifier.fillMaxSize())
                            .graphicsLayer {
                                rotationZ = initialState.rotation
                                scaleX = (if (initialState.flipH) -1f else 1f)
                                scaleY = (if (initialState.flipV) -1f else 1f)
                            }
                            .graphicsLayer {
                                initialState.cropRect?.let { crop ->
                                    if (crop.width > 0f && crop.height > 0f) {
                                        scaleX = 1f / crop.width
                                        scaleY = 1f / crop.height
                                        transformOrigin = TransformOrigin(0f, 0f)
                                        translationX = -crop.left * size.width * scaleX
                                        translationY = -crop.top * size.height * scaleY
                                    }
                                }
                            },
                        contentScale = ContentScale.FillBounds,
                        colorFilter = ColorFilter.colorMatrix(
                            FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply {
                                timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments))
                            }
                        )
                    )

                    val blurData = initialState.blurData
                    if (blurData.type != BlurType.None && blurData.intensity > 0f) {
                        AsyncImage(
                            model = processedBitmap ?: initialState.imageUri,
                            contentDescription = null,
                            colorFilter = ColorFilter.colorMatrix(
                                FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply {
                                    timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments))
                                }
                            ),
                            modifier = Modifier
                                .then(if (kotlin.math.abs(initialState.rotation / 90f).toInt() % 2 != 0) {
                                    Modifier.layout { measurable, incomingConstraints ->
                                        val placeable = measurable.measure(
                                            Constraints.fixed(
                                                width = incomingConstraints.maxHeight,
                                                height = incomingConstraints.maxWidth
                                            )
                                        )
                                        layout(incomingConstraints.maxWidth, incomingConstraints.maxHeight) {
                                            placeable.place(
                                                (incomingConstraints.maxWidth - placeable.width) / 2,
                                                (incomingConstraints.maxHeight - placeable.height) / 2
                                            )
                                        }
                                    }
                                } else Modifier.fillMaxSize())
                                .graphicsLayer {
                                    rotationZ = initialState.rotation
                                    scaleX = (if (initialState.flipH) -1f else 1f)
                                    scaleY = (if (initialState.flipV) -1f else 1f)
                                }
                                .graphicsLayer {
                                    initialState.cropRect?.let { crop ->
                                        if (crop.width > 0f && crop.height > 0f) {
                                            scaleX = 1f / crop.width
                                            scaleY = 1f / crop.height
                                            transformOrigin = TransformOrigin(0f, 0f)
                                            translationX = -crop.left * size.width * scaleX
                                            translationY = -crop.top * size.height * scaleY
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    if (blurData.type == BlurType.Zoom) {
                                        val zoomScale = 1f + (blurData.intensity / 100f) * 0.1f
                                        scaleX *= zoomScale
                                        scaleY *= zoomScale
                                        transformOrigin = TransformOrigin(blurData.center.x, blurData.center.y)
                                    } else if (blurData.type == BlurType.Motion) {
                                        translationX += (blurData.intensity / 5f)
                                    }
                                    alpha = 0.99f
                                }
                                .blur((blurData.intensity / 2f).dp)
                                .drawWithContent {
                                    drawContent()
                                    blurData.eraserPaths.forEach { pathData ->
                                        val path = Path()
                                        if (pathData.points.isNotEmpty()) {
                                            path.moveTo(pathData.points[0].x * size.width, pathData.points[0].y * size.height)
                                            for (i in 1 until pathData.points.size) {
                                                path.lineTo(pathData.points[i].x * size.width, pathData.points[i].y * size.height)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = Color.Transparent,
                                            style = Stroke(width = pathData.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                            blendMode = BlendMode.Clear
                                        )
                                    }

                                    when (blurData.type) {
                                        BlurType.Circle -> {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    0f to Color.Transparent,
                                                    0.5f to Color.Transparent,
                                                    1f to Color.Black,
                                                    center = Offset(blurData.center.x * size.width, blurData.center.y * size.height),
                                                    radius = blurData.size * size.maxDimension
                                                ),
                                                center = Offset(blurData.center.x * size.width, blurData.center.y * size.height),
                                                radius = size.maxDimension,
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                        BlurType.Linear, BlurType.Motion -> {
                                            drawRect(
                                                brush = Brush.linearGradient(
                                                    0f to Color.Black,
                                                    0.4f to Color.Transparent,
                                                    0.6f to Color.Transparent,
                                                    1f to Color.Black,
                                                    start = Offset(0f, (blurData.center.y - blurData.size / 2) * size.height),
                                                    end = Offset(0f, (blurData.center.y + blurData.size / 2) * size.height)
                                                ),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                        BlurType.Radial, BlurType.Zoom -> {
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    0f to Color.Transparent,
                                                    1f to Color.Black,
                                                    center = Offset(blurData.center.x * size.width, blurData.center.y * size.height),
                                                    radius = blurData.size * size.maxDimension
                                                ),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                        else -> {}
                                    }
                                },
                            contentScale = ContentScale.FillBounds
                        )
                    }

                    initialState.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                        TextLayerPreviewItem(
                            layer = layer,
                            containerWidth = containerSize.width.toFloat(),
                            containerHeight = containerSize.height.toFloat()
                        )
                    }

                    FramePreviewOverlay(frameData = initialState.frameData, getFramesUseCase = getFramesUseCase)

                    Canvas(modifier = Modifier.fillMaxSize().graphicsLayer(alpha = 0.99f)) {
                        strokes.forEach { stroke -> drawStroke(stroke, size) }
                        shapes.forEach { shape -> drawShape(shape, size) }

                        if (currentStrokePoints.isNotEmpty()) {
                            val bType = when(selectedTool) {
                                DrawingTool.Pencil -> BrushType.Pencil
                                DrawingTool.Marker -> BrushType.Marker
                                DrawingTool.NeonBrush -> BrushType.NeonBrush
                                DrawingTool.Eraser -> BrushType.Eraser
                                else -> BrushType.Brush
                            }
                            drawStroke(DrawingStroke(points = currentStrokePoints, brushType = bType, color = selectedColor.toDomainColor(), size = brushSize / containerSize.width, opacity = opacity), size)
                        }
                        
                        if (currentShapeStart != null && currentShapeEnd != null) {
                            drawShape(DrawingShape(shapeType = selectedTool, startPoint = currentShapeStart!!, endPoint = currentShapeEnd!!, color = selectedColor.toDomainColor(), size = brushSize / containerSize.width, opacity = opacity), size)
                        }
                    }
                }

                if (isChanged) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .size(48.dp)
                            .background(onBackgroundColor.copy(alpha = 0.2f), CircleShape)
                            .clickable { clearAll() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = stringResource(R.string.reset), tint = onBackgroundColor, modifier = Modifier.size(24.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor)
                    .navigationBarsPadding()
                    .padding(vertical = 12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Size", color = onSurfaceColor, style = MaterialTheme.typography.labelSmall)
                        Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 1f..100f, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                        Text("${brushSize.toInt()}", color = onSurfaceColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(24.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Opacity", color = onSurfaceColor, style = MaterialTheme.typography.labelSmall)
                        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                        Text("${(opacity * 100).toInt()}%", color = onSurfaceColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(32.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { isEyedropperActive = !isEyedropperActive }) {
                        Icon(imageVector = Icons.Default.Colorize, contentDescription = "Eyedropper", tint = if (isEyedropperActive) MaterialTheme.colorScheme.primary else onSurfaceColor)
                    }
                    
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recentColors) { color ->
                            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(color).border(2.dp, if (selectedColor == color) onSurfaceColor else Color.Transparent, CircleShape).clickable { selectedColor = color })
                        }
                        item { VerticalDivider(modifier = Modifier.height(32.dp).padding(horizontal = 4.dp), color = onSurfaceVariantColor) }
                        val paletteColors = listOf(Color(0xFFF44336), Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF673AB7), Color(0xFF3F51B5), Color(0xFF2196F3), Color(0xFF03A9F4), Color(0xFF00BCD4), Color(0xFF009688), Color(0xFF4CAF50), Color(0xFF8BC34A), Color(0xFFCDDC39), Color(0xFFFFEB3B), Color(0xFFFFC107), Color(0xFFFF9800), Color(0xFFFF5722), Color(0xFF795548), Color(0xFF9E9E9E), Color(0xFF607D8B), Color.Black, Color.White)
                        items(paletteColors) { color ->
                            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(color).border(2.dp, if (selectedColor == color) onSurfaceColor else Color.Transparent, CircleShape).clickable { 
                                selectedColor = color
                                if (!recentColors.contains(color)) {
                                    recentColors.add(0, color)
                                    if (recentColors.size > 10) recentColors.removeAt(10)
                                }
                            })
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(DrawingTool.entries) { tool ->
                            val isSelected = selectedTool == tool
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { selectedTool = tool }.padding(vertical = 4.dp)) {
                                Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(if (isSelected) MaterialTheme.colorScheme.primary else onSurfaceColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                                    Icon(imageVector = getToolIcon(tool), contentDescription = tool.name, tint = if (isSelected) onPrimaryColor else onSurfaceColor, modifier = Modifier.size(24.dp))
                                }
                                Text(text = tool.name, color = if (isSelected) MaterialTheme.colorScheme.primary else onSurfaceColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getToolIcon(tool: DrawingTool): androidx.compose.ui.graphics.vector.ImageVector {
    return when (tool) {
        DrawingTool.Brush -> Icons.Default.Brush
        DrawingTool.Pencil -> Icons.Default.Create
        DrawingTool.Marker -> Icons.Default.Highlight
        DrawingTool.NeonBrush -> Icons.Default.AutoFixHigh
        DrawingTool.Eraser -> Icons.Default.AutoFixNormal
        DrawingTool.Rectangle -> Icons.Default.Rectangle
        DrawingTool.Circle -> Icons.Default.Circle
        DrawingTool.Arrow -> Icons.Default.NorthEast
        DrawingTool.Line -> Icons.Default.HorizontalRule
    }
}
