package com.photo.editor.presentation.editor.components

import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.core.repository.FrameRepository
import com.photo.editor.data.utils.TextLayerPreviewItem
import com.photo.editor.data.utils.drawShape
import com.photo.editor.data.utils.drawStroke
import com.photo.editor.presentation.editor.viewmodel.BlurData
import com.photo.editor.presentation.editor.viewmodel.BlurType
import com.photo.editor.presentation.editor.viewmodel.EditorState
import com.photo.editor.presentation.editor.viewmodel.PathData
import org.koin.compose.koinInject

@Composable
fun BlurModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (BlurData) -> Unit,
    onCancel: () -> Unit
) {
    val repository = koinInject<FrameRepository>()
    var blurType by remember { mutableStateOf(initialState.blurData.type) }
    var intensity by remember { mutableFloatStateOf(initialState.blurData.intensity) }
    var eraserPaths by remember { mutableStateOf(initialState.blurData.eraserPaths) }
    var centerPoint by remember { mutableStateOf(initialState.blurData.center) }
    var focalAreaSize by remember { mutableFloatStateOf(initialState.blurData.size) }
    var currentPathPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var isEraserMode by remember { mutableStateOf(false) }
    var isComparing by remember { mutableStateOf(false) }
    var brushPosition by remember { mutableStateOf<Offset?>(null) }

    // Session History
    val history = remember { mutableStateListOf(initialState.blurData) }
    var historyIndex by remember { mutableIntStateOf(0) }

    fun addToHistory(newData: BlurData) {
        if (newData == history[historyIndex]) return
        
        // Remove redo states
        while (history.size > historyIndex + 1) {
            history.removeAt(history.size - 1)
        }
        history.add(newData)
        historyIndex = history.size - 1
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            val data = history[historyIndex]
            blurType = data.type
            intensity = data.intensity
            eraserPaths = data.eraserPaths
            centerPoint = data.center
            focalAreaSize = data.size
        }
    }

    fun redo() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            val data = history[historyIndex]
            blurType = data.type
            intensity = data.intensity
            eraserPaths = data.eraserPaths
            centerPoint = data.center
            focalAreaSize = data.size
        }
    }

    var containerSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black.copy(alpha = 0.95f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.btn_cancel), color = Color.White)
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = ::undo, enabled = historyIndex > 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (historyIndex > 0) Color.White else Color.Gray
                        )
                    }
                    Text(
                        text = stringResource(R.string.blur_title),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = ::redo, enabled = historyIndex < history.size - 1) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (historyIndex < history.size - 1) Color.White else Color.Gray
                        )
                    }
                }

                TextButton(onClick = { 
                    onApply(BlurData(
                        type = blurType,
                        intensity = intensity,
                        center = centerPoint,
                        size = focalAreaSize,
                        eraserPaths = eraserPaths
                    )) 
                }) {
                    Text(stringResource(R.string.btn_save), color = MaterialTheme.colorScheme.primary)
                }
            }

            // Preview Area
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
                        .pointerInput(isEraserMode, blurType) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    brushPosition = offset
                                    if (isEraserMode) {
                                        currentPathPoints = listOf(offset)
                                    } else if (blurType == BlurType.Circle || blurType == BlurType.Linear || blurType == BlurType.Radial || blurType == BlurType.Motion || blurType == BlurType.Zoom) {
                                        centerPoint = Offset(offset.x / containerSize.width, offset.y / containerSize.height)
                                    }
                                },
                                onDrag = { change, _ ->
                                    brushPosition = change.position
                                    if (isEraserMode) {
                                        currentPathPoints = currentPathPoints + change.position
                                    } else if (blurType == BlurType.Circle || blurType == BlurType.Linear || blurType == BlurType.Radial || blurType == BlurType.Motion || blurType == BlurType.Zoom) {
                                        centerPoint = Offset(change.position.x / containerSize.width, change.position.y / containerSize.height)
                                    }
                                },
                                onDragEnd = {
                                    brushPosition = null
                                    if (currentPathPoints.isNotEmpty()) {
                                        eraserPaths = eraserPaths + PathData(currentPathPoints, 20f)
                                        currentPathPoints = emptyList()
                                        addToHistory(BlurData(type = blurType, intensity = intensity, center = centerPoint, size = focalAreaSize, eraserPaths = eraserPaths))
                                    } else if (blurType == BlurType.Circle || blurType == BlurType.Linear || blurType == BlurType.Radial || blurType == BlurType.Motion || blurType == BlurType.Zoom) {
                                        addToHistory(BlurData(type = blurType, intensity = intensity, center = centerPoint, size = focalAreaSize, eraserPaths = eraserPaths))
                                    }
                                },
                                onDragCancel = {
                                    brushPosition = null
                                }
                            )
                        }
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()

                        // Original Image (Base)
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

                        // Blurred Image with Masking
                        if (!isComparing && blurType != BlurType.None && intensity > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.alpha = 0.99f }
                                    .blur(radius = (intensity / 2f).dp)
                                    .drawWithContent {
                                        drawContent()
                                        
                                        // Eraser Mask
                                        eraserPaths.forEach { pathData ->
                                            val path = Path()
                                            if (pathData.points.isNotEmpty()) {
                                                path.moveTo(pathData.points[0].x, pathData.points[0].y)
                                                for (i in 1 until pathData.points.size) {
                                                    path.lineTo(pathData.points[i].x, pathData.points[i].y)
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color.Transparent,
                                                style = Stroke(width = pathData.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                                blendMode = BlendMode.Clear
                                            )
                                        }

                                        // Draw current eraser path
                                        if (currentPathPoints.isNotEmpty()) {
                                            val path = Path()
                                            path.moveTo(currentPathPoints[0].x, currentPathPoints[0].y)
                                            for (i in 1 until currentPathPoints.size) {
                                                path.lineTo(currentPathPoints[i].x, currentPathPoints[i].y)
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color.Transparent,
                                                style = Stroke(width = 20f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                                blendMode = BlendMode.Clear
                                            )
                                        }

                                        // Focal Blur Masking
                                        when (blurType) {
                                            BlurType.Circle -> {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        0f to Color.Transparent,
                                                        0.5f to Color.Transparent,
                                                        1f to Color.Black,
                                                        center = Offset(centerPoint.x * size.width, centerPoint.y * size.height),
                                                        radius = focalAreaSize * size.maxDimension
                                                    ),
                                                    center = Offset(centerPoint.x * size.width, centerPoint.y * size.height),
                                                    radius = size.maxDimension,
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            BlurType.Linear -> {
                                                drawRect(
                                                    brush = Brush.linearGradient(
                                                        0f to Color.Black,
                                                        0.4f to Color.Transparent,
                                                        0.6f to Color.Transparent,
                                                        1f to Color.Black,
                                                        start = Offset(0f, (centerPoint.y - focalAreaSize/2) * size.height),
                                                        end = Offset(0f, (centerPoint.y + focalAreaSize/2) * size.height)
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            BlurType.Radial, BlurType.Zoom -> {
                                                drawRect(
                                                    brush = Brush.radialGradient(
                                                        0f to Color.Transparent,
                                                        1f to Color.Black,
                                                        center = Offset(centerPoint.x * size.width, centerPoint.y * size.height),
                                                        radius = focalAreaSize * size.maxDimension
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            BlurType.Motion -> {
                                                drawRect(
                                                    brush = Brush.linearGradient(
                                                        0f to Color.Black,
                                                        0.4f to Color.Transparent,
                                                        0.6f to Color.Transparent,
                                                        1f to Color.Black,
                                                        start = Offset(0f, (centerPoint.y - focalAreaSize/2) * size.height),
                                                        end = Offset(0f, (centerPoint.y + focalAreaSize/2) * size.height)
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            else -> {}
                                        }
                                    }
                            ) {
                                val zoomScale = if (blurType == BlurType.Zoom) 1f + (intensity / 100f) * 0.1f else 1f
                                val motionOffsetX = if (blurType == BlurType.Motion) (intensity / 5f) else 0f
                                
                                AsyncImage(
                                    model = processedBitmap ?: initialState.imageUri,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (blurType == BlurType.Zoom) {
                                                scaleX = zoomScale
                                                scaleY = zoomScale
                                                transformOrigin = TransformOrigin(centerPoint.x, centerPoint.y)
                                            } else if (blurType == BlurType.Motion) {
                                                translationX = motionOffsetX
                                            }
                                        },
                                    contentScale = ContentScale.FillBounds,
                                    colorFilter = ColorFilter.colorMatrix(
                                        FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply {
                                            timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments))
                                        }
                                    )
                                )
                            }
                        }

                        // Render Text Layers
                        initialState.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                            TextLayerPreviewItem(
                                layer = layer,
                                containerWidth = containerWidth,
                                containerHeight = containerHeight
                            )
                        }

                        // Render Frame
                        FramePreviewOverlay(frameData = initialState.frameData, repository = repository)

                        // Render Drawing
                        Canvas(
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
                                    alpha = 0.99f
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
                        ) {
                            initialState.drawingData.strokes.forEach { stroke ->
                                this.drawStroke(stroke, this.size)
                            }
                            initialState.drawingData.shapes.forEach { shape ->
                                this.drawShape(shape, this.size)
                            }
                        }
                    }

                    // Visualize Focal Point Controls
                    if (!isComparing && !isEraserMode && (blurType == BlurType.Circle || blurType == BlurType.Linear || blurType == BlurType.Radial || blurType == BlurType.Motion || blurType == BlurType.Zoom)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cX = centerPoint.x * size.width
                            val cY = centerPoint.y * size.height
                            
                            drawCircle(
                                color = Color.White,
                                radius = 8.dp.toPx(),
                                center = Offset(cX, cY),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            
                            if (blurType == BlurType.Circle || blurType == BlurType.Radial || blurType == BlurType.Zoom) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.5f),
                                    radius = focalAreaSize * size.maxDimension,
                                    center = Offset(cX, cY),
                                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                                )
                            }
                        }
                    }
                    
                    // Eraser Brush Cursor
                    if (isEraserMode && brushPosition != null) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = brushPosition!!,
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.3f),
                                radius = 11.dp.toPx(),
                                center = brushPosition!!,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                }

                // Compare Button
                if (blurType != BlurType.None && intensity > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isComparing = true
                                        tryAwaitRelease()
                                        isComparing = false
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Compare,
                            contentDescription = "Compare",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Controls
            val isFocalBlur = blurType == BlurType.Circle || blurType == BlurType.Linear || blurType == BlurType.Radial || blurType == BlurType.Motion || blurType == BlurType.Zoom

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF121212))
                    .navigationBarsPadding()
                    .padding(vertical = 8.dp)
                    .animateContentSize()
            ) {
                // Eraser Controls Row - Keep it stable
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (blurType != BlurType.None) {
                        IconButton(
                            onClick = { isEraserMode = !isEraserMode },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (isEraserMode) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Brush,
                                contentDescription = "Eraser",
                                tint = if (isEraserMode) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (eraserPaths.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    eraserPaths = emptyList()
                                    isEraserMode = false
                                    addToHistory(BlurData(type = blurType, intensity = intensity, center = centerPoint, size = focalAreaSize, eraserPaths = eraserPaths))
                                },
                                modifier = Modifier.size(36.dp),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Red.copy(alpha = 0.1f))
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Clear Eraser", tint = Color.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        // Empty space to maintain height when None is selected
                        Spacer(modifier = Modifier.height(36.dp))
                    }
                }

                // Size Slider
                AnimatedVisibility(
                    visible = isFocalBlur && !isEraserMode,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Size",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "${(focalAreaSize * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = focalAreaSize,
                            onValueChange = { focalAreaSize = it },
                            onValueChangeFinished = {
                                addToHistory(BlurData(type = blurType, intensity = intensity, center = centerPoint, size = focalAreaSize, eraserPaths = eraserPaths))
                            },
                            valueRange = 0.05f..0.8f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                // Intensity Slider
                AnimatedVisibility(
                    visible = blurType != BlurType.None,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.label_intensity),
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "${intensity.toInt()}%",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = intensity,
                            onValueChange = { intensity = it },
                            onValueChangeFinished = {
                                addToHistory(BlurData(type = blurType, intensity = intensity, center = centerPoint, size = focalAreaSize, eraserPaths = eraserPaths))
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Blur Type Selector
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(BlurType.entries) { type ->
                        BlurOptionItem(
                            imageUri = initialState.imageUri,
                            processedBitmap = processedBitmap,
                            type = type,
                            isSelected = blurType == type,
                            onClick = { 
                                blurType = type 
                                if (intensity == 0f) intensity = 10f
                                addToHistory(BlurData(type = blurType, intensity = intensity, center = centerPoint, size = focalAreaSize, eraserPaths = eraserPaths))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BlurOptionItem(
    imageUri: Uri,
    processedBitmap: android.graphics.Bitmap? = null,
    type: BlurType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, label = "scale")
    val alpha by animateFloatAsState(if (isSelected) 1f else 0.6f, label = "alpha")
    val borderColor by animateColorAsState(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, label = "color")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(Color.White.copy(alpha = 0.05f))
                .border(
                    width = 2.dp,
                    color = borderColor,
                    shape = MaterialTheme.shapes.medium
                ),
            contentAlignment = Alignment.Center
        ) {
            if (type == BlurType.None) {
                Icon(
                    imageVector = type.icon,
                    contentDescription = stringResource(type.displayNameRes),
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = processedBitmap ?: imageUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { this.alpha = 0.99f }
                            .blur(radius = 4.dp)
                            .drawWithContent {
                                drawContent()
                                
                                when (type) {
                                    BlurType.Circle -> {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                0f to Color.Transparent,
                                                0.5f to Color.Transparent,
                                                1f to Color.Black,
                                                center = center,
                                                radius = size.maxDimension * 0.3f
                                            ),
                                            center = center,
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
                                                start = Offset(0f, size.height * 0.35f),
                                                end = Offset(0f, size.height * 0.65f)
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                                    BlurType.Radial, BlurType.Zoom -> {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                0f to Color.Transparent,
                                                1f to Color.Black,
                                                center = center,
                                                radius = size.maxDimension * 0.3f
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                                    else -> {} // BlurType.Blur stays fully blurred
                                }
                            }
                    ) {
                        if (type == BlurType.Zoom || type == BlurType.Motion) {
                            AsyncImage(
                                model = processedBitmap ?: imageUri,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (type == BlurType.Zoom) {
                                            scaleX = 1.1f
                                            scaleY = 1.1f
                                        } else {
                                            translationX = 4f
                                        }
                                    },
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            AsyncImage(
                                model = processedBitmap ?: imageUri,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = stringResource(type.displayNameRes),
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
