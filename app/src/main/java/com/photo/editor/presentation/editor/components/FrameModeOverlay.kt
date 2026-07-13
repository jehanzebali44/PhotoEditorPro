package com.photo.editor.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.core.repository.FrameRepository
import com.photo.editor.data.models.FrameData
import com.photo.editor.data.models.FrameMode
import com.photo.editor.data.utils.ColorPicker
import com.photo.editor.data.utils.SliderControl
import com.photo.editor.data.utils.TextLayerPreviewItem
import com.photo.editor.data.utils.drawShape
import com.photo.editor.data.utils.drawStroke
import com.photo.editor.presentation.editor.viewmodel.*
import org.koin.compose.koinInject

@Composable
fun FrameModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (FrameData) -> Unit,
    onCancel: () -> Unit
) {
    val repository = koinInject<FrameRepository>()
    var currentFrameData by remember { mutableStateOf(initialState.frameData) }
    
    // Session History
    val history = remember { mutableStateListOf(initialState.frameData) }
    var historyIndex by remember { mutableIntStateOf(0) }

    fun addToHistory(data: FrameData) {
        if (history.isNotEmpty() && history[historyIndex] == data) return
        while (history.size > historyIndex + 1) {
            history.removeAt(history.size - 1)
        }
        history.add(data.copy())
        historyIndex = history.size - 1
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            currentFrameData = history[historyIndex]
        }
    }

    fun redo() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            currentFrameData = history[historyIndex]
        }
    }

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
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.desc_undo),
                            tint = if (historyIndex > 0) Color.White else Color.Gray
                        )
                    }
                    Text(
                        text = stringResource(R.string.frame_title),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = ::redo, enabled = historyIndex < history.size - 1) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.desc_redo),
                            tint = if (historyIndex < history.size - 1) Color.White else Color.Gray
                        )
                    }
                }

                TextButton(onClick = { onApply(currentFrameData) }) {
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

                Box(modifier = Modifier.padding(24.dp)) {
                    Box(modifier = containerModifier) {
                        // Image Preview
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

                        // Dedicated Blur Layer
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
                                        
                                        // Eraser Mask
                                        blurData.eraserPaths.forEach { pathData ->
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

                                        // Focal Blur Masking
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

                        // Render Text Layers
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val containerWidth = constraints.maxWidth.toFloat()
                            val containerHeight = constraints.maxHeight.toFloat()
                            initialState.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                                TextLayerPreviewItem(
                                    layer = layer,
                                    containerWidth = containerWidth,
                                    containerHeight = containerHeight
                                )
                            }
                        }

                        // Render Drawing
                        androidx.compose.foundation.Canvas(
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

                        // Render Frame
                        FramePreviewOverlay(frameData = currentFrameData, repository = repository)
                    }
                }

                // Floating Reset Button
                if (currentFrameData.frameWidth != 0f || currentFrameData.cornerRadius != 0f || 
                    currentFrameData.opacity != 1f || currentFrameData.selectedFrameId != null ||
                    currentFrameData.frameColor != Color.White) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable {
                                currentFrameData = FrameData()
                                addToHistory(currentFrameData)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.reset),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Controls
            FrameControls(
                currentFrameData = currentFrameData,
                onFrameDataChange = { currentFrameData = it },
                onGestureEnd = { addToHistory(currentFrameData) },
                repository = repository,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }
}

@Composable
fun FramePreviewOverlay(
    frameData: FrameData,
    repository: FrameRepository
) {
    if (frameData.frameMode == FrameMode.ColorFrame) {
        if (frameData.frameWidth > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = frameData.frameWidth.dp,
                        color = frameData.frameColor.copy(alpha = frameData.opacity),
                        shape = RoundedCornerShape(frameData.cornerRadius.dp)
                    )
            )
        }
    } else {
        frameData.selectedFrameId?.let { frameId ->
            val frameAsset = repository.getAllFrames().find { it.id == frameId }
            frameAsset?.let { asset ->
                AsyncImage(
                    model = asset.resId,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                    alpha = frameData.opacity
                )
            }
        }
    }
}

@Composable
fun FrameControls(
    currentFrameData: FrameData,
    onFrameDataChange: (FrameData) -> Unit,
    onGestureEnd: () -> Unit,
    repository: FrameRepository,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(currentFrameData.frameMode) { 
        mutableIntStateOf(if (currentFrameData.frameMode == FrameMode.ColorFrame) 0 else 1) 
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A))
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = Color.White,
            divider = {}
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { 
                    selectedTab = 0
                    val newData = if (currentFrameData.frameWidth == 0f) {
                        currentFrameData.copy(frameMode = FrameMode.ColorFrame, frameWidth = 3f)
                    } else {
                        currentFrameData.copy(frameMode = FrameMode.ColorFrame)
                    }
                    onFrameDataChange(newData)
                    onGestureEnd()
                },
                text = { Text(stringResource(R.string.frame_color)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { 
                    selectedTab = 1
                    onFrameDataChange(currentFrameData.copy(frameMode = FrameMode.ImageFrame))
                    onGestureEnd()
                },
                text = { Text(stringResource(R.string.frame_image)) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedTab == 0) {
            ColorFrameControls(
                frameData = currentFrameData,
                onUpdate = onFrameDataChange,
                onGestureEnd = onGestureEnd
            )
        } else {
            ImageFrameControls(
                frameData = currentFrameData,
                onUpdate = onFrameDataChange,
                onGestureEnd = onGestureEnd,
                repository = repository
            )
        }
    }
}

@Composable
fun ColorFrameControls(
    frameData: FrameData,
    onUpdate: (FrameData) -> Unit,
    onGestureEnd: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(stringResource(R.string.label_color), color = Color.White, style = MaterialTheme.typography.labelSmall)
        ColorPicker(
            selectedColor = frameData.frameColor,
            onColorSelected = {
                val newData = frameData.copy(
                    frameMode = FrameMode.ColorFrame,
                    frameColor = it,
                    frameWidth = if (frameData.frameWidth == 0f) 3f else frameData.frameWidth
                )
                onUpdate(newData)
                onGestureEnd()
            }
        )

        SliderControl(
            value = frameData.frameWidth,
            range = 0f..100f,
            label = stringResource(R.string.label_width),
            onValueChange = { onUpdate(frameData.copy(frameMode = FrameMode.ColorFrame, frameWidth = it)) },
            onFinished = onGestureEnd
        )

        SliderControl(
            value = frameData.cornerRadius,
            range = 0f..100f,
            label = stringResource(R.string.label_radius),
            onValueChange = { onUpdate(frameData.copy(frameMode = FrameMode.ColorFrame, cornerRadius = it)) },
            onFinished = onGestureEnd
        )

        SliderControl(
            value = frameData.opacity * 100f,
            range = 0f..100f,
            label = stringResource(R.string.label_opacity),
            onValueChange = { onUpdate(frameData.copy(opacity = it / 100f)) },
            onFinished = onGestureEnd
        )
    }
}

@Composable
fun ImageFrameControls(
    frameData: FrameData,
    onUpdate: (FrameData) -> Unit,
    onGestureEnd: () -> Unit,
    repository: FrameRepository
) {
    var selectedCategory by remember { mutableStateOf(repository.getCategories().first()) }
    val frames = remember(selectedCategory) { repository.getFramesByCategory(selectedCategory) }

    Column {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(repository.getCategories()) { category ->
                val categoryResId = when (category) {
                    "Simple" -> R.string.frame_cat_simple
                    "Classic" -> R.string.frame_cat_classic
                    "Polaroid" -> R.string.frame_cat_polaroid
                    "Birthday" -> R.string.frame_cat_birthday
                    "Love" -> R.string.frame_cat_love
                    "Nature" -> R.string.frame_cat_nature
                    "Vintage" -> R.string.frame_cat_vintage
                    "Festival" -> R.string.frame_cat_festival
                    else -> R.string.coming_soon
                }
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(stringResource(categoryResId)) },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = Color.White,
                        selectedLabelColor = Color.Black,
                        selectedContainerColor = Color.White
                    )
                )
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.DarkGray)
                        .clickable { 
                            onUpdate(frameData.copy(
                                frameMode = FrameMode.ImageFrame,
                                selectedFrameId = null, 
                                selectedFrameCategory = null
                            ))
                            onGestureEnd()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }
            
            items(frames) { asset ->
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            2.dp,
                            if (frameData.selectedFrameId == asset.id) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { 
                            onUpdate(frameData.copy(
                                frameMode = FrameMode.ImageFrame,
                                selectedFrameId = asset.id, 
                                selectedFrameCategory = asset.category
                            ))
                            onGestureEnd()
                        }
                ) {
                    AsyncImage(
                        model = asset.resId,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }

        SliderControl(
            value = frameData.opacity * 100f,
            range = 0f..100f,
            label = stringResource(R.string.label_opacity),
            onValueChange = { onUpdate(frameData.copy(opacity = it / 100f)) },
            onFinished = onGestureEnd
        )
    }
}

