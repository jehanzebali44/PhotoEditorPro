package com.photo.editor.presentation.editor.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.core.processor.EffectsProcessor
import com.photo.editor.core.repository.FrameRepository
import com.photo.editor.data.utils.TextLayerPreviewItem
import com.photo.editor.data.utils.drawShape
import com.photo.editor.data.utils.drawStroke
import com.photo.editor.presentation.editor.viewmodel.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@Composable
fun EffectsModeOverlay(
    initialState: EditorState,
    onApply: (EffectType, Float) -> Unit,
    onCancel: () -> Unit
) {
    val repository = koinInject<FrameRepository>()
    var selectedEffect by remember { mutableStateOf(initialState.effectType) }
    var intensity by remember { mutableFloatStateOf(initialState.effectIntensity) }
    
    val context = LocalContext.current
    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    
    val thumbnails = remember { mutableStateMapOf<EffectType, Bitmap>() }

    // Session History
    val history = remember { mutableStateListOf(Pair(initialState.effectType, initialState.effectIntensity)) }
    var historyIndex by remember { mutableIntStateOf(0) }

    fun addToHistory(effect: EffectType, intens: Float) {
        if (history.isNotEmpty() && history[historyIndex].first == effect && history[historyIndex].second == intens) return
        
        while (history.size > historyIndex + 1) {
            history.removeAt(history.size - 1)
        }
        history.add(Pair(effect, intens))
        historyIndex = history.size - 1
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val inputStream = context.contentResolver.openInputStream(initialState.imageUri)
            var fullBitmap = BitmapFactory.decodeStream(inputStream) ?: return@withContext
            
            // 1. Apply Orientation/Rotation/Flip if needed (simplified for now)
            if (initialState.rotation != 0f || initialState.flipH || initialState.flipV) {
                val matrix = android.graphics.Matrix()
                matrix.postRotate(initialState.rotation)
                matrix.postScale(if (initialState.flipH) -1f else 1f, if (initialState.flipV) -1f else 1f)
                fullBitmap = Bitmap.createBitmap(fullBitmap, 0, 0, fullBitmap.width, fullBitmap.height, matrix, true)
            }

            // 2. Apply Crop if needed
            initialState.cropRect?.let { crop ->
                if (crop.width > 0 && crop.height > 0) {
                    val x = (crop.left * fullBitmap.width).toInt().coerceIn(0, fullBitmap.width - 1)
                    val y = (crop.top * fullBitmap.height).toInt().coerceIn(0, fullBitmap.height - 1)
                    val w = (crop.width * fullBitmap.width).toInt().coerceAtMost(fullBitmap.width - x)
                    val h = (crop.height * fullBitmap.height).toInt().coerceAtMost(fullBitmap.height - y)
                    if (w > 0 && h > 0) {
                        fullBitmap = Bitmap.createBitmap(fullBitmap, x, y, w, h)
                    }
                }
            }

            // 3. Create a preview-sized bitmap for faster processing
            val scale = 800f / maxOf(fullBitmap.width, fullBitmap.height).coerceAtLeast(1)
            var previewBase = if (scale < 1f) {
                Bitmap.createScaledBitmap(fullBitmap, (fullBitmap.width * scale).toInt(), (fullBitmap.height * scale).toInt(), true)
            } else {
                fullBitmap
            }

            // 4. Apply Filters and Adjustments to the base for this session
            val filterMatrix = com.photo.editor.core.processor.FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity)
            val adjMatrix = com.photo.editor.core.processor.AdjustmentProcessor.getCombinedMatrix(initialState.adjustments)
            
            val combined = androidx.compose.ui.graphics.ColorMatrix()
            combined.timesAssign(filterMatrix)
            combined.timesAssign(adjMatrix)
            
            val finalBase = Bitmap.createBitmap(previewBase.width, previewBase.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(finalBase)
            val paint = android.graphics.Paint()
            paint.colorFilter = android.graphics.ColorMatrixColorFilter(combined.values)
            canvas.drawBitmap(previewBase, 0f, 0f, paint)
            
            baseBitmap = finalBase
            previewBitmap = finalBase
            
            // Generate thumbnails
            val thumbScale = 150f / maxOf(finalBase.width, finalBase.height).coerceAtLeast(1)
            val thumbBase = Bitmap.createScaledBitmap(finalBase, (finalBase.width * thumbScale).toInt(), (finalBase.height * thumbScale).toInt(), true)
            
            EffectType.entries.forEach { effect ->
                val thumb = EffectsProcessor.applyEffect(thumbBase, effect, 70f)
                thumbnails[effect] = thumb
            }
        }
    }

    LaunchedEffect(selectedEffect, intensity) {
        val base = baseBitmap ?: return@LaunchedEffect
        isProcessing = true
        withContext(Dispatchers.Default) {
            previewBitmap = EffectsProcessor.applyEffect(base, selectedEffect, intensity)
        }
        isProcessing = false
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            selectedEffect = history[historyIndex].first
            intensity = history[historyIndex].second
        }
    }

    fun redo() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            selectedEffect = history[historyIndex].first
            intensity = history[historyIndex].second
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
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (historyIndex > 0) Color.White else Color.Gray)
                    }
                    Text(
                        text = stringResource(R.string.effects_title),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = ::redo, enabled = historyIndex < history.size - 1) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (historyIndex < history.size - 1) Color.White else Color.Gray)
                    }
                }

                TextButton(onClick = { onApply(selectedEffect, intensity) }) {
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
                previewBitmap?.let {
                    val effectAspectRatio = it.width.toFloat() / it.height.toFloat()
                    BoxWithConstraints(
                        modifier = Modifier
                            .padding(16.dp)
                            .aspectRatio(effectAspectRatio)
                            .clip(RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()

                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )

                        // Dedicated Blur Layer
                        val blurData = initialState.blurData
                        if (blurData.type != BlurType.None && blurData.intensity > 0f) {
                            AsyncImage(
                                model = previewBitmap ?: initialState.imageUri, // Use previewBitmap as base if available
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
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

                        // Render Frame
                        FramePreviewOverlay(frameData = initialState.frameData, repository = repository)

                        // Render Drawing
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.99f }) {
                            initialState.drawingData.strokes.forEach { drawStroke(it, size) }
                            initialState.drawingData.shapes.forEach { drawShape(it, size) }
                        }

                        // Render Text Layers
                        initialState.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                            TextLayerPreviewItem(
                                layer = layer,
                                containerWidth = containerWidth,
                                containerHeight = containerHeight
                            )
                        }
                    }
                }
                if (isProcessing) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                // Floating Reset Button
                if (selectedEffect != EffectType.None) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable {
                                selectedEffect = EffectType.None
                                intensity = 0f
                                addToHistory(EffectType.None, 0f)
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A))
                    .navigationBarsPadding()
                    .padding(vertical = 16.dp)
            ) {
                // Intensity Slider Container (Fixed height to prevent UI jumping)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedVisibility(
                        visible = selectedEffect != EffectType.None,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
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
                                    text = "Intensity",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "${intensity.toInt()}%",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Slider(
                                value = intensity,
                                onValueChange = { intensity = it },
                                onValueChangeFinished = {
                                    addToHistory(selectedEffect, intensity)
                                },
                                valueRange = 0f..100f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Effect Options
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(EffectType.entries) { effect ->
                        EffectOption(
                            effect = effect,
                            thumbnail = thumbnails[effect],
                            isSelected = selectedEffect == effect,
                            onClick = {
                                if (selectedEffect != effect) {
                                    selectedEffect = effect
                                    intensity = if (effect == EffectType.None) 0f else 70f // Default intensity
                                    addToHistory(selectedEffect, intensity)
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
fun EffectOption(
    effect: EffectType,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .width(80.dp)
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF333333)),
            contentAlignment = Alignment.Center
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = effect.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                )
            }
        }
        Text(
            text = stringResource(effect.displayNameRes),
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp),
            maxLines = 1
        )
    }
}
