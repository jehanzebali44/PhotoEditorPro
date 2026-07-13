package com.photo.editor.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.core.repository.FrameRepository
import com.photo.editor.data.models.BackgroundData
import com.photo.editor.data.models.OutlineData
import com.photo.editor.data.models.ShadowData
import com.photo.editor.data.models.TextLayer
import com.photo.editor.data.utils.ColorPicker
import com.photo.editor.data.utils.ControlItem
import com.photo.editor.data.utils.SliderControl
import com.photo.editor.data.utils.TextLayerContent
import com.photo.editor.data.utils.TextLayerPreviewItem
import com.photo.editor.data.utils.drawShape
import com.photo.editor.data.utils.drawStroke
import com.photo.editor.presentation.editor.viewmodel.*
import org.koin.compose.koinInject
import java.util.*
import kotlin.math.roundToInt

enum class TextStyleOption {
    Main, Color, Font, Style, Size, Background, Shadow, Outline, Curved, Spacing, Alignment, Opacity, Layers, Gradient
}

@Composable
fun TextEditorModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (List<TextLayer>) -> Unit,
    onCancel: () -> Unit
) {
    val repository = koinInject<FrameRepository>()
    val textLayers = remember { mutableStateListOf(*initialState.textLayers.toTypedArray()) }
    var selectedLayerId by remember { mutableStateOf<String?>(null) }
    var isEditingText by remember { mutableStateOf(false) }
    var textToEdit by remember { mutableStateOf("") }
    var editingLayerId by remember { mutableStateOf<String?>(null) }
    var currentOption by remember { mutableStateOf(TextStyleOption.Main) }
    
    val selectedLayer = remember(selectedLayerId) {
        derivedStateOf { textLayers.find { it.id == selectedLayerId } }
    }

    // Session History
    val history = remember { mutableStateListOf(initialState.textLayers) }
    var historyIndex by remember { mutableIntStateOf(0) }

    fun addToHistory(layers: List<TextLayer>) {
        if (history.isNotEmpty() && history[historyIndex] == layers) return
        while (history.size > historyIndex + 1) {
            history.removeAt(history.size - 1)
        }
        history.add(layers.toList())
        historyIndex = history.size - 1
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            textLayers.clear()
            textLayers.addAll(history[historyIndex])
        }
    }

    fun redo() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            textLayers.clear()
            textLayers.addAll(history[historyIndex])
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
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.desc_undo), tint = if (historyIndex > 0) Color.White else Color.Gray)
                    }
                    Text(
                        text = stringResource(R.string.text_title),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = ::redo, enabled = historyIndex < history.size - 1) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.desc_redo), tint = if (historyIndex < history.size - 1) Color.White else Color.Gray)
                    }
                }

                TextButton(onClick = { onApply(textLayers) }) {
                    Text(stringResource(R.string.btn_save), color = MaterialTheme.colorScheme.primary)
                }
            }

            // Preview Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { selectedLayerId = null })
                    },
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

                BoxWithConstraints(modifier = containerModifier) {
                    val containerWidth = constraints.maxWidth.toFloat()
                    val containerHeight = constraints.maxHeight.toFloat()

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

                    // Text Layers
                    textLayers.sortedBy { it.zIndex }.forEach { layer ->
                        key(layer.id) {
                            TextLayerItem(
                                layer = layer,
                                containerWidth = containerWidth,
                                containerHeight = containerHeight,
                                isSelected = selectedLayerId == layer.id,
                                onSelect = { selectedLayerId = layer.id },
                                onDoubleTap = {
                                    editingLayerId = layer.id
                                    textToEdit = layer.text
                                    isEditingText = true
                                },
                                onUpdate = { updated ->
                                    val index = textLayers.indexOfFirst { it.id == updated.id }
                                    if (index != -1) {
                                        textLayers[index] = updated
                                    }
                                },
                                onDelete = {
                                    textLayers.removeAll { it.id == layer.id }
                                    selectedLayerId = null
                                    addToHistory(textLayers.toList())
                                },
                                onGestureEnd = { addToHistory(textLayers.toList()) }
                            )
                        }
                    }

                    // Render Frame
                    FramePreviewOverlay(frameData = initialState.frameData, repository = repository)

                    // Render Drawing
                    androidx.compose.foundation.Canvas(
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

            // Controls
            TextEditorControls(
                selectedLayer = selectedLayer.value,
                textLayersCount = textLayers.size,
                currentOption = currentOption,
                onOptionChange = { opt -> currentOption = opt },
                modifier = Modifier.navigationBarsPadding(),
                onAddText = {
                    editingLayerId = null
                    textToEdit = ""
                    isEditingText = true
                },
                onEditText = { layer ->
                    editingLayerId = layer.id
                    textToEdit = layer.text
                    isEditingText = true
                },
                onUpdateLayer = { updated ->
                    val index = textLayers.indexOfFirst { it.id == updated.id }
                    if (index != -1) {
                        textLayers[index] = updated
                    }
                },
                onDeleteLayer = { id ->
                    textLayers.removeAll { it.id == id }
                    selectedLayerId = null
                    addToHistory(textLayers.toList())
                },
                onDuplicateLayer = { layer ->
                    val newLayer = layer.copy(id = UUID.randomUUID().toString(), position = layer.position + Offset(0.05f, 0.05f), zIndex = textLayers.size.toFloat())
                    textLayers.add(newLayer)
                    selectedLayerId = newLayer.id
                    addToHistory(textLayers.toList())
                },
                onZIndexChange = { id, delta ->
                   val index = textLayers.indexOfFirst { it.id == id }
                   if (index != -1) {
                       val layer = textLayers.removeAt(index)
                       val newIndex = (index + delta).coerceIn(0, textLayers.size)
                       textLayers.add(newIndex, layer)
                       // Re-assign z-indices
                       for (i in textLayers.indices) {
                           textLayers[i] = textLayers[i].copy(zIndex = i.toFloat())
                       }
                       addToHistory(textLayers.toList())
                   }
                },
                onGestureEnd = { addToHistory(textLayers.toList()) }
            )
        }

        if (isEditingText) {
            TextInputDialog(
                initialText = textToEdit,
                onDismiss = { isEditingText = false },
                onConfirm = { newText ->
                    if (editingLayerId == null) {
                        val newLayer = TextLayer(
                            id = UUID.randomUUID().toString(),
                            text = newText,
                            zIndex = textLayers.size.toFloat()
                        )
                        textLayers.add(newLayer)
                        selectedLayerId = newLayer.id
                    } else {
                        val index = textLayers.indexOfFirst { it.id == editingLayerId }
                        if (index != -1) {
                            textLayers[index] = textLayers[index].copy(text = newText)
                        }
                    }
                    addToHistory(textLayers.toList())
                    isEditingText = false
                }
            )
        }
    }
}

@Composable
fun TextInputDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }
    
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initialText.isEmpty()) R.string.add_text else R.string.edit_text)) },
        text = {
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.hint_enter_text)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                enabled = text.isNotBlank()
            ) {
                Text(stringResource(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
fun BoxScope.TextLayerItem(
    layer: TextLayer,
    containerWidth: Float,
    containerHeight: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDoubleTap: () -> Unit,
    onUpdate: (TextLayer) -> Unit,
    onDelete: () -> Unit,
    onGestureEnd: () -> Unit
) {
    val currentLayer by rememberUpdatedState(layer)
    val currentOnUpdate by rememberUpdatedState(onUpdate)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)

    var itemCenter by remember { mutableStateOf(Offset.Zero) }
    var handleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .onGloballyPositioned { coords ->
                itemCenter = coords.localToRoot(Offset(coords.size.width / 2f, coords.size.height / 2f))
            }
            .offset {
                IntOffset(
                    ((layer.position.x - 0.5f) * containerWidth).roundToInt(),
                    ((layer.position.y - 0.5f) * containerHeight).roundToInt()
                )
            }
            .pointerInput(layer.id) {
                detectDragGestures(
                    onDragStart = { currentOnSelect() },
                    onDragEnd = { currentOnGestureEnd() },
                    onDragCancel = { currentOnGestureEnd() }
                ) { change, dragAmount ->
                    change.consume()
                    val newX = (currentLayer.position.x + dragAmount.x / containerWidth).coerceIn(0f, 1f)
                    val newY = (currentLayer.position.y + dragAmount.y / containerHeight).coerceIn(0f, 1f)
                    currentOnUpdate(currentLayer.copy(position = Offset(newX, newY)))
                }
            }
            .pointerInput(layer.id) {
                detectTapGestures(
                    onTap = { currentOnSelect() },
                    onDoubleTap = { currentOnDoubleTap() }
                )
            }
            .graphicsLayer {
                scaleX = layer.scale
                scaleY = layer.scale
                rotationZ = layer.rotation
                alpha = layer.opacity
            }
    ) {
        // Render Text Content
        TextLayerContent(layer = layer)

        // Selected Bounding Box and Handles
        if (isSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            )

            // Cancel (Delete) Button - Top Left
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-12).dp, y = (-12).dp)
                    .size(24.dp)
                    .background(Color.Red, CircleShape)
                    .clickable { onDelete() }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.desc_delete), tint = Color.White, modifier = Modifier.size(16.dp))
            }

            // Rotate/Scale Handle - Bottom Right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 12.dp)
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .onGloballyPositioned { handleCoordinates = it }
                    .pointerInput(layer.id) {
                        var initialTouchAngle = 0f
                        var initialTouchDistance = 0f
                        var initialRotation = 0f
                        var initialScale = 1f
                        
                        detectDragGestures(
                            onDragStart = { offset ->
                                val touchInRoot = handleCoordinates?.localToRoot(offset) ?: Offset.Zero
                                val vector = touchInRoot - itemCenter
                                initialTouchAngle = Math.toDegrees(kotlin.math.atan2(vector.y.toDouble(), vector.x.toDouble())).toFloat()
                                initialTouchDistance = vector.getDistance()
                                initialRotation = currentLayer.rotation
                                initialScale = currentLayer.scale
                            },
                            onDragEnd = { currentOnGestureEnd() },
                            onDragCancel = { currentOnGestureEnd() }
                        ) { change, _ ->
                            change.consume()
                            val touchInRoot = handleCoordinates?.localToRoot(change.position) ?: Offset.Zero
                            val vector = touchInRoot - itemCenter
                            val currentAngle = Math.toDegrees(kotlin.math.atan2(vector.y.toDouble(), vector.x.toDouble())).toFloat()
                            val currentDistance = vector.getDistance()
                            
                            var dAngle = currentAngle - initialTouchAngle
                            while (dAngle > 180) dAngle -= 360
                            while (dAngle < -180) dAngle += 360

                            val scaleFactor = if (initialTouchDistance > 0) currentDistance / initialTouchDistance else 1f
                            
                            currentOnUpdate(currentLayer.copy(
                                rotation = initialRotation + dAngle,
                                scale = (initialScale * scaleFactor).coerceIn(0.1f, 10f)
                            ))
                        }
                    }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.desc_rotate), tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun TextEditorControls(
    selectedLayer: TextLayer?,
    textLayersCount: Int,
    currentOption: TextStyleOption,
    onOptionChange: (TextStyleOption) -> Unit,
    modifier: Modifier = Modifier,
    onAddText: () -> Unit,
    onEditText: (TextLayer) -> Unit,
    onUpdateLayer: (TextLayer) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onDuplicateLayer: (TextLayer) -> Unit,
    onZIndexChange: (String, Int) -> Unit,
    onGestureEnd: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A))
            .padding(vertical = 8.dp)
    ) {
        if (selectedLayer == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                Button(onClick = onAddText) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add_text))
                }
            }
        } else {
            // Sub-menu or Main Options
            if (currentOption != TextStyleOption.Main) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onOptionChange(TextStyleOption.Main) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.desc_back), tint = Color.White)
                    }
                    val title = when (currentOption) {
                        TextStyleOption.Color -> stringResource(R.string.color)
                        TextStyleOption.Font -> stringResource(R.string.font)
                        TextStyleOption.Style -> stringResource(R.string.label_style)
                        TextStyleOption.Size -> stringResource(R.string.size)
                        TextStyleOption.Background -> stringResource(R.string.background)
                        TextStyleOption.Shadow -> stringResource(R.string.shadow)
                        TextStyleOption.Outline -> stringResource(R.string.outline)
                        TextStyleOption.Curved -> stringResource(R.string.curved)
                        TextStyleOption.Spacing -> stringResource(R.string.spacing)
                        TextStyleOption.Alignment -> stringResource(R.string.alignment)
                        TextStyleOption.Opacity -> stringResource(R.string.opacity)
                        TextStyleOption.Layers -> stringResource(R.string.label_order)
                        else -> currentOption.name
                    }
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Specific Option Controls
                when (currentOption) {
                    TextStyleOption.Color -> ColorPicker(
                        selectedColor = selectedLayer.color,
                        onColorSelected = { onUpdateLayer(selectedLayer.copy(color = it)); onGestureEnd() }
                    )
                    TextStyleOption.Font -> FontControl(
                        selectedFont = selectedLayer.fontName,
                        onFontChange = { onUpdateLayer(selectedLayer.copy(fontName = it)); onGestureEnd() }
                    )
                    TextStyleOption.Style -> StyleControl(
                        isBold = selectedLayer.isBold,
                        isItalic = selectedLayer.isItalic,
                        isUnderline = selectedLayer.isUnderline,
                        isStrikethrough = selectedLayer.isStrikethrough,
                        isUppercase = selectedLayer.isUppercase,
                        onBoldChange = { onUpdateLayer(selectedLayer.copy(isBold = it)); onGestureEnd() },
                        onItalicChange = { onUpdateLayer(selectedLayer.copy(isItalic = it)); onGestureEnd() },
                        onUnderlineChange = { onUpdateLayer(selectedLayer.copy(isUnderline = it)); onGestureEnd() },
                        onStrikethroughChange = { onUpdateLayer(selectedLayer.copy(isStrikethrough = it)); onGestureEnd() },
                        onUppercaseChange = { onUpdateLayer(selectedLayer.copy(isUppercase = it)); onGestureEnd() }
                    )
                    TextStyleOption.Size -> SliderControl(
                        value = selectedLayer.fontSize.value,
                        range = 10f..100f,
                        label = stringResource(R.string.label_font_size),
                        onValueChange = { onUpdateLayer(selectedLayer.copy(fontSize = it.sp)) },
                        onFinished = onGestureEnd
                    )
                    TextStyleOption.Opacity -> SliderControl(
                        value = selectedLayer.opacity,
                        range = 0f..1f,
                        label = stringResource(R.string.opacity),
                        onValueChange = { onUpdateLayer(selectedLayer.copy(opacity = it)) },
                        onFinished = onGestureEnd
                    )
                    TextStyleOption.Alignment -> AlignmentControl(
                        alignment = selectedLayer.textAlign,
                        onAlignmentChange = { onUpdateLayer(selectedLayer.copy(textAlign = it)); onGestureEnd() }
                    )
                    TextStyleOption.Background -> BackgroundControl(
                        data = selectedLayer.backgroundData,
                        onUpdate = { onUpdateLayer(selectedLayer.copy(backgroundData = it)); onGestureEnd() }
                    )
                    TextStyleOption.Shadow -> ShadowControl(
                        data = selectedLayer.shadowData,
                        onUpdate = { onUpdateLayer(selectedLayer.copy(shadowData = it)); onGestureEnd() }
                    )
                    TextStyleOption.Outline -> OutlineControl(
                        data = selectedLayer.outlineData,
                        onUpdate = { onUpdateLayer(selectedLayer.copy(outlineData = it)); onGestureEnd() }
                    )
                    TextStyleOption.Curved -> CurvedControl(
                        isCurved = selectedLayer.isCurved,
                        intensity = selectedLayer.curveIntensity,
                        onUpdate = { curved, intens -> onUpdateLayer(selectedLayer.copy(isCurved = curved, curveIntensity = intens)); onGestureEnd() }
                    )
                    TextStyleOption.Spacing -> SpacingControl(
                        letter = selectedLayer.letterSpacing.value,
                        line = selectedLayer.lineSpacing.value,
                        onUpdate = { l, line -> onUpdateLayer(selectedLayer.copy(letterSpacing = l.sp, lineSpacing = line.sp)); onGestureEnd() }
                    )
                    TextStyleOption.Layers -> LayerOrderControl(
                        onBringForward = { onZIndexChange(selectedLayer.id, 1) },
                        onSendBackward = { onZIndexChange(selectedLayer.id, -1) }
                    )
                    else -> Box(Modifier.padding(16.dp)) { Text(stringResource(R.string.coming_soon), color = Color.Gray) }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { ControlItem(Icons.Default.Edit, stringResource(R.string.label_edit)) { onEditText(selectedLayer) } }
                    item { ControlItem(Icons.Default.ColorLens, stringResource(R.string.color)) { onOptionChange(TextStyleOption.Color) } }
                    item { ControlItem(Icons.Default.FontDownload, stringResource(R.string.font)) { onOptionChange(TextStyleOption.Font) } }
                    item { ControlItem(Icons.Default.FormatBold, stringResource(R.string.label_style)) { onOptionChange(TextStyleOption.Style) } }
                    item { ControlItem(Icons.Default.FormatSize, stringResource(R.string.size)) { onOptionChange(TextStyleOption.Size) } }
                    item { ControlItem(Icons.Default.Texture, stringResource(R.string.label_bg)) { onOptionChange(TextStyleOption.Background) } }
                    item { ControlItem(Icons.Default.WbSunny, stringResource(R.string.shadow)) { onOptionChange(TextStyleOption.Shadow) } }
                    item { ControlItem(Icons.Default.Circle, stringResource(R.string.outline)) { onOptionChange(TextStyleOption.Outline) } }
                    item { ControlItem(Icons.Default.Gesture, stringResource(R.string.curved)) { onOptionChange(TextStyleOption.Curved) } }
                    item { ControlItem(Icons.Default.FormatLineSpacing, stringResource(R.string.spacing)) { onOptionChange(TextStyleOption.Spacing) } }
                    item { ControlItem(Icons.AutoMirrored.Filled.FormatAlignLeft, stringResource(R.string.label_align)) { onOptionChange(TextStyleOption.Alignment) } }
                    if (textLayersCount > 1) {
                        item { ControlItem(Icons.Default.Layers, stringResource(R.string.label_order)) { onOptionChange(TextStyleOption.Layers) } }
                    }
                    item { ControlItem(Icons.Default.Opacity, stringResource(R.string.opacity)) { onOptionChange(TextStyleOption.Opacity) } }
                    item { ControlItem(Icons.Default.ContentCopy, stringResource(R.string.label_clone)) { onDuplicateLayer(selectedLayer) } }
                    item { ControlItem(Icons.Default.Delete, stringResource(R.string.delete), isSelected = false) { onDeleteLayer(selectedLayer.id) } }
                }
            }
        }
    }
}

@Composable
fun FontControl(selectedFont: String?, onFontChange: (String?) -> Unit) {
    val fonts = listOf(
        null to stringResource(R.string.font_default),
        "Serif" to stringResource(R.string.font_serif),
        "SansSerif" to stringResource(R.string.font_sans_serif),
        "Monospace" to stringResource(R.string.font_monospace),
        "Cursive" to stringResource(R.string.font_cursive),
        "Casual" to stringResource(R.string.font_casual),
        "Condensed" to stringResource(R.string.font_condensed)
    )
    LazyRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(fonts) { (fontId, fontName) ->
            FilterChip(
                selected = selectedFont == fontId,
                onClick = { onFontChange(fontId) },
                label = { Text(fontName) }
            )
        }
    }
}

@Composable
fun StyleControl(
    isBold: Boolean,
    isItalic: Boolean,
    isUnderline: Boolean,
    isStrikethrough: Boolean,
    isUppercase: Boolean,
    onBoldChange: (Boolean) -> Unit,
    onItalicChange: (Boolean) -> Unit,
    onUnderlineChange: (Boolean) -> Unit,
    onStrikethroughChange: (Boolean) -> Unit,
    onUppercaseChange: (Boolean) -> Unit
) {
    LazyRow(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = isBold,
                onClick = { onBoldChange(!isBold) },
                label = { Text(stringResource(R.string.style_bold), fontWeight = FontWeight.Bold) }
            )
        }
        item {
            FilterChip(
                selected = isItalic,
                onClick = { onItalicChange(!isItalic) },
                label = { Text(stringResource(R.string.style_italic), fontStyle = FontStyle.Italic) }
            )
        }
        item {
            FilterChip(
                selected = isUnderline,
                onClick = { onUnderlineChange(!isUnderline) },
                label = { Text(stringResource(R.string.style_underline), textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline) }
            )
        }
        item {
            FilterChip(
                selected = isStrikethrough,
                onClick = { onStrikethroughChange(!isStrikethrough) },
                label = { Text(stringResource(R.string.style_strikethrough), textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough) }
            )
        }
        item {
            FilterChip(
                selected = isUppercase,
                onClick = { onUppercaseChange(!isUppercase) },
                label = { Text(stringResource(R.string.style_uppercase)) }
            )
        }
    }
}


@Composable
fun AlignmentControl(alignment: TextAlign, onAlignmentChange: (TextAlign) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        ControlItem(
            icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
            label = stringResource(R.string.label_align_left),
            isSelected = alignment == TextAlign.Left,
            onClick = { onAlignmentChange(TextAlign.Left) }
        )
        ControlItem(
            icon = Icons.Default.FormatAlignCenter,
            label = stringResource(R.string.label_align_center),
            isSelected = alignment == TextAlign.Center,
            onClick = { onAlignmentChange(TextAlign.Center) }
        )
        ControlItem(
            icon = Icons.AutoMirrored.Filled.FormatAlignRight,
            label = stringResource(R.string.label_align_right),
            isSelected = alignment == TextAlign.Right,
            onClick = { onAlignmentChange(TextAlign.Right) }
        )
    }
}

@Composable
fun BackgroundControl(data: BackgroundData, onUpdate: (BackgroundData) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = data.enabled, onCheckedChange = { onUpdate(data.copy(enabled = it)) })
            Text(stringResource(R.string.label_enabled), color = Color.White, modifier = Modifier.padding(start = 8.dp))
        }
        if (data.enabled) {
            ColorPicker(
                selectedColor = data.color,
                onColorSelected = { onUpdate(data.copy(color = it)) })
            Spacer(Modifier.height(8.dp))
            SliderControl(
                data.color.alpha,
                0f..1f,
                stringResource(R.string.opacity),
                { onUpdate(data.copy(color = data.color.copy(alpha = it))) },
                {})
            SliderControl(
                data.cornerRadius,
                0f..32f,
                stringResource(R.string.label_corner_radius),
                { onUpdate(data.copy(cornerRadius = it)) },
                {})
            SliderControl(
                data.padding,
                0f..32f,
                stringResource(R.string.label_padding),
                { onUpdate(data.copy(padding = it)) },
                {})
        }
    }
}

@Composable
fun ShadowControl(data: ShadowData, onUpdate: (ShadowData) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = data.enabled, onCheckedChange = { onUpdate(data.copy(enabled = it)) })
            Text(stringResource(R.string.label_enabled), color = Color.White, modifier = Modifier.padding(start = 8.dp))
        }
        if (data.enabled) {
            ColorPicker(
                selectedColor = data.color,
                onColorSelected = { onUpdate(data.copy(color = it)) })
            Spacer(Modifier.height(8.dp))
            SliderControl(
                data.color.alpha,
                0f..1f,
                stringResource(R.string.opacity),
                { onUpdate(data.copy(color = data.color.copy(alpha = it))) },
                {})
            SliderControl(
                data.blurRadius,
                0f..20f,
                stringResource(R.string.label_blur_radius),
                { onUpdate(data.copy(blurRadius = it)) },
                {})
            SliderControl(
                data.offsetX,
                -20f..20f,
                stringResource(R.string.label_offset_x),
                { onUpdate(data.copy(offsetX = it)) },
                {})
            SliderControl(
                data.offsetY,
                -20f..20f,
                stringResource(R.string.label_offset_y),
                { onUpdate(data.copy(offsetY = it)) },
                {})
        }
    }
}

@Composable
fun OutlineControl(data: OutlineData, onUpdate: (OutlineData) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = data.enabled, onCheckedChange = { onUpdate(data.copy(enabled = it)) })
            Text(stringResource(R.string.label_enabled), color = Color.White, modifier = Modifier.padding(start = 8.dp))
        }
        if (data.enabled) {
            ColorPicker(
                selectedColor = data.color,
                onColorSelected = { onUpdate(data.copy(color = it)) })
            Spacer(Modifier.height(8.dp))
            SliderControl(
                data.color.alpha,
                0f..1f,
                stringResource(R.string.opacity),
                { onUpdate(data.copy(color = data.color.copy(alpha = it))) },
                {})
            SliderControl(
                data.width,
                0f..10f,
                stringResource(R.string.label_outline_width),
                { onUpdate(data.copy(width = it)) },
                {})
        }
    }
}

@Composable
fun CurvedControl(isCurved: Boolean, intensity: Float, onUpdate: (Boolean, Float) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = isCurved, onCheckedChange = { onUpdate(it, intensity) })
            Text(stringResource(R.string.label_enabled), color = Color.White, modifier = Modifier.padding(start = 8.dp))
        }
        if (isCurved) {
            SliderControl(
                intensity,
                -100f..100f,
                stringResource(R.string.label_curve_intensity),
                { onUpdate(true, it) },
                {})
        }
    }
}

@Composable
fun SpacingControl(letter: Float, line: Float, onUpdate: (Float, Float) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        SliderControl(
            letter,
            -5f..20f,
            stringResource(R.string.label_letter_spacing),
            { onUpdate(it, line) },
            {})
        SliderControl(
            line,
            0f..50f,
            stringResource(R.string.label_line_spacing),
            { onUpdate(letter, it) },
            {})
    }
}

@Composable
fun LayerOrderControl(onBringForward: () -> Unit, onSendBackward: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {
        ControlItem(
            icon = Icons.Default.ArrowUpward,
            label = stringResource(R.string.bring_forward),
            onClick = onBringForward
        )
        ControlItem(
            icon = Icons.Default.ArrowDownward,
            label = stringResource(R.string.send_backward),
            onClick = onSendBackward
        )
    }
}
