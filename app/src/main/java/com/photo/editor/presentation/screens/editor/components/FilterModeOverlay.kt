package com.photo.editor.presentation.screens.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.photo.editor.domain.usecase.GetFramesUseCase
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (FilterType, Float) -> Unit,
    onCancel: () -> Unit
) {
    val getFramesUseCase = koinInject<GetFramesUseCase>()
    var currentFilter by remember { mutableStateOf(initialState.filterType) }
    var currentIntensity by remember { mutableFloatStateOf(initialState.filterIntensity) }
    var selectedCategory by remember { mutableStateOf(FilterCategory.Trending) }

    val categories = FilterCategory.entries
    val filteredFilters = FilterType.entries.filter { it.category == selectedCategory }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    text = stringResource(R.string.filters_title),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onApply(currentFilter, currentIntensity) }) {
                    Text(
                        stringResource(R.string.btn_save),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val isRotated90 = (kotlin.math.abs(initialState.rotation) / 90f).toInt() % 2 != 0
                    val effectiveBaseAspectRatio = if (isRotated90) 1f / initialState.baseAspectRatio else initialState.baseAspectRatio

                    val containerModifier =
                        if (initialState.aspectRatio != null && initialState.aspectRatio!! > 0f) {
                            Modifier
                                .aspectRatio(initialState.aspectRatio!!)
                                .clip(RectangleShape)
                        } else if (initialState.cropRect != null && initialState.cropRect.width > 0f) {
                            val cropAspectRatio =
                                (initialState.cropRect.width / initialState.cropRect.height) * effectiveBaseAspectRatio
                            Modifier
                                .aspectRatio(cropAspectRatio)
                                .clip(RectangleShape)
                        } else {
                            Modifier
                                .aspectRatio(effectiveBaseAspectRatio)
                                .clip(RectangleShape)
                        }

                    Box(modifier = containerModifier) {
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
                                    },
                                colorFilter = ColorFilter.colorMatrix(
                                    FilterProcessor.getColorMatrix(currentFilter, currentIntensity).apply {
                                        timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments))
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
                                        FilterProcessor.getColorMatrix(currentFilter, currentIntensity).apply {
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
                                                            center = blurData.center.toOffset().copy(x = blurData.center.x * size.width, y = blurData.center.y * size.height),
                                                            radius = blurData.size * size.maxDimension
                                                        ),
                                                        center = blurData.center.toOffset().copy(x = blurData.center.x * size.width, y = blurData.center.y * size.height),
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
                                                            center = blurData.center.toOffset().copy(x = blurData.center.x * size.width, y = blurData.center.y * size.height),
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
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .navigationBarsPadding()
                    .padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedVisibility(
                        visible = currentFilter != FilterType.Original,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("0%", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = currentIntensity,
                                onValueChange = { currentIntensity = it },
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "100%",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(stringResource(category.getDisplayNameRes())) },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(
                                    alpha = 0.1f
                                )
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp,
                                enabled = true,
                                selected = selectedCategory == category
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredFilters) { filter ->
                        FilterThumbnail(
                            initialState = initialState,
                            processedBitmap = processedBitmap,
                            filter = filter,
                            isSelected = currentFilter == filter,
                            onClick = {
                                if (currentFilter != filter) {
                                    currentFilter = filter
                                    currentIntensity = 1f
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FilterThumbnail(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    filter: FilterType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .clip(MaterialTheme.shapes.small)
                .border(
                    width = 2.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = MaterialTheme.shapes.small
                )
        ) {
            val isRotated90 = (kotlin.math.abs(initialState.rotation) / 90f).toInt() % 2 != 0
            
            AsyncImage(
                model = processedBitmap ?: initialState.imageUri,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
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
                    },
                colorFilter = ColorFilter.colorMatrix(
                    FilterProcessor.getColorMatrix(filter, 1f).apply {
                        timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments))
                    }
                ),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            text = if (filter.hardcodedName != null) filter.hardcodedName else stringResource(filter.getDisplayNameRes()),
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
