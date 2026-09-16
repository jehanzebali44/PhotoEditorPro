package com.photo.editor.presentation.screens.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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
import com.photo.editor.domain.model.*
import com.photo.editor.domain.repository.FrameRepository
import com.photo.editor.presentation.screens.editor.utils.*
import com.photo.editor.presentation.mapper.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.photo.editor.domain.usecase.GetFramesUseCase
import org.koin.compose.koinInject
import kotlin.random.Random

@Composable
fun AdjustmentModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (Map<AdjustmentType, Float>) -> Unit,
    onCancel: () -> Unit
) {
    val getFramesUseCase = koinInject<GetFramesUseCase>()
    var currentAdjustments by remember { mutableStateOf(initialState.adjustments) }
    var selectedType by remember { mutableStateOf(AdjustmentType.Brightness) }

    val grainBitmap = remember {
        val b = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(128 * 128)
        for (i in pixels.indices) {
            val v = Random.nextInt(255)
            pixels[i] = android.graphics.Color.argb(v, 255, 255, 255)
        }
        b.setPixels(pixels, 0, 128, 0, 0, 128, 128)
        b.asImageBitmap()
    }
    val grainBrush = remember(grainBitmap) {
        ShaderBrush(ImageShader(grainBitmap, TileMode.Repeated, TileMode.Repeated))
    }

    var processedAdjustments by remember { mutableStateOf(currentAdjustments) }
    var isProcessing by remember { mutableStateOf(false) }

    LaunchedEffect(currentAdjustments) {
        isProcessing = true
        withContext(Dispatchers.Default) {
            processedAdjustments = currentAdjustments
        }
        isProcessing = false
    }

    val history = remember { mutableStateListOf(initialState.adjustments) }
    var historyIndex by remember { mutableIntStateOf(0) }

    fun addToHistory(newAdjustments: Map<AdjustmentType, Float>) {
        if (newAdjustments == history[historyIndex]) return
        while (history.size > historyIndex + 1) {
            history.removeAt(history.size - 1)
        }
        history.add(newAdjustments)
        historyIndex = history.size - 1
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            currentAdjustments = history[historyIndex]
        }
    }

    fun redo() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            currentAdjustments = history[historyIndex]
        }
    }

    fun reset() {
        val defaultAdjustments = AdjustmentType.entries.associate { it to it.default }
        currentAdjustments = defaultAdjustments
        addToHistory(defaultAdjustments)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val onBackgroundColor = MaterialTheme.colorScheme.onBackground
            val backgroundThemeColor = MaterialTheme.colorScheme.background
            val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
            val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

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
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.btn_undo), tint = if (historyIndex > 0) onBackgroundColor else onSurfaceVariantColor)
                    }
                    Text(
                        text = stringResource(R.string.adjust_title),
                        color = onBackgroundColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = ::redo, enabled = historyIndex < history.size - 1) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.btn_redo), tint = if (historyIndex < history.size - 1) onBackgroundColor else onSurfaceVariantColor)
                    }
                }

                TextButton(onClick = { onApply(currentAdjustments) }) {
                    Text(stringResource(R.string.btn_save), color = MaterialTheme.colorScheme.primary)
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

                Box(modifier = containerModifier) {
                    val blurValue = currentAdjustments[AdjustmentType.Blur] ?: 0f
                    val vignetteValue = currentAdjustments[AdjustmentType.Vignette] ?: 0f
                    val grainValue = currentAdjustments[AdjustmentType.Grain] ?: 0f
                    
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()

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
                                }
                                .then(if (blurValue > 0f) Modifier.blur(blurValue.dp) else Modifier)
                                .then(if (grainValue > 0f) Modifier.drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = grainBrush,
                                        alpha = (grainValue / 100f) * 0.2f,
                                        blendMode = BlendMode.Overlay
                                    )
                                } else Modifier)
                                .then(if (vignetteValue > 0f) Modifier.drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            0.0f to Color.Transparent,
                                            1.0f to backgroundThemeColor.copy(alpha = (vignetteValue / 100f) * 0.8f),
                                            center = center,
                                            radius = size.maxDimension / 1.5f
                                        ),
                                        blendMode = BlendMode.SrcOver
                                    )
                                } else Modifier),
                            colorFilter = ColorFilter.colorMatrix(
                                FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply {
                                    timesAssign(AdjustmentProcessor.getCombinedMatrix(currentAdjustments))
                                }
                            ),
                            contentScale = ContentScale.FillBounds
                        )

                        val blurData = initialState.blurData
                        if (blurData.type != BlurType.None && blurData.intensity > 0f) {
                            AsyncImage(
                                model = processedBitmap ?: initialState.imageUri,
                                contentDescription = null,
                                colorFilter = ColorFilter.colorMatrix(
                                    FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply {
                                        timesAssign(AdjustmentProcessor.getCombinedMatrix(currentAdjustments))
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
                                                        center = androidx.compose.ui.geometry.Offset(blurData.center.x * size.width, blurData.center.y * size.height),
                                                        radius = blurData.size * size.maxDimension
                                                    ),
                                                    center = androidx.compose.ui.geometry.Offset(blurData.center.x * size.width, blurData.center.y * size.height),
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
                                                        start = androidx.compose.ui.geometry.Offset(0f, (blurData.center.y - blurData.size / 2) * size.height),
                                                        end = androidx.compose.ui.geometry.Offset(0f, (blurData.center.y + blurData.size / 2) * size.height)
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            BlurType.Radial, BlurType.Zoom -> {
                                                drawRect(
                                                    brush = Brush.radialGradient(
                                                        0f to Color.Transparent,
                                                        1f to Color.Black,
                                                        center = androidx.compose.ui.geometry.Offset(blurData.center.x * size.width, blurData.center.y * size.height),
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
                                containerWidth = containerWidth,
                                containerHeight = containerHeight
                            )
                        }

                        FramePreviewOverlay(frameData = initialState.frameData, getFramesUseCase = getFramesUseCase)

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
                    }
                }

                if (currentAdjustments.any { it.value != it.key.default }) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .size(48.dp)
                            .background(onBackgroundColor.copy(alpha = 0.2f), CircleShape)
                            .clickable { reset() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.reset),
                            tint = onBackgroundColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceVariantColor)
                    .navigationBarsPadding()
                    .padding(vertical = 16.dp)
            ) {
                val currentValue = currentAdjustments[selectedType] ?: selectedType.default
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(selectedType.getDisplayNameRes()),
                            color = onBackgroundColor,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = currentValue.toInt().toString(),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    
                    Slider(
                        value = currentValue,
                        onValueChange = { newValue ->
                            currentAdjustments = currentAdjustments.toMutableMap().apply {
                                put(selectedType, newValue)
                            }
                        },
                        onValueChangeFinished = {
                            addToHistory(currentAdjustments)
                        },
                        valueRange = selectedType.min..selectedType.max,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(AdjustmentType.entries) { type ->
                        AdjustmentOption(
                            type = type,
                            isSelected = selectedType == type,
                            onClick = { selectedType = type }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdjustmentOption(
    type: AdjustmentType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.small)
                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = type.getIcon(),
                contentDescription = stringResource(type.getDisplayNameRes()),
                tint = if (isSelected) MaterialTheme.colorScheme.primary else onSurfaceColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = stringResource(type.getDisplayNameRes()),
            color = if (isSelected) MaterialTheme.colorScheme.primary else onSurfaceColor,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
