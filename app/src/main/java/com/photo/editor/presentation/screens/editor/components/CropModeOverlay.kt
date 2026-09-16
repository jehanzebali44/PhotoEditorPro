package com.photo.editor.presentation.screens.editor.components


import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.domain.model.BlurType
import com.photo.editor.domain.model.EditorState
import com.photo.editor.domain.model.RectModel
import com.photo.editor.domain.usecase.GetFramesUseCase
import com.photo.editor.presentation.screens.editor.utils.drawShape
import com.photo.editor.presentation.screens.editor.utils.drawStroke
import org.koin.compose.koinInject

enum class DragHandle {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT,
    TOP, BOTTOM, LEFT, RIGHT,
    CENTER
}

data class RatioOption(val id: String, val label: String, val ratio: Float)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropModeOverlay(
    initialState: EditorState,
    processedBitmap: android.graphics.Bitmap? = null,
    onApply: (EditorState) -> Unit,
    onCancel: () -> Unit
) {
    val getFramesUseCase = koinInject<GetFramesUseCase>()
    var rotation by remember { mutableFloatStateOf(initialState.rotation) }
    var flipH by remember { mutableStateOf(initialState.flipH) }
    var flipV by remember { mutableStateOf(initialState.flipV) }
    
    val ratioOptions = listOf(
        RatioOption("free", stringResource(R.string.ratio_free), -1f),
        RatioOption("ig_1_1", stringResource(R.string.ratio_ig_1_1), 1f),
        RatioOption("ig_4_5", stringResource(R.string.ratio_ig_4_5), 0.8f),
        RatioOption("ins_story", stringResource(R.string.ratio_ins_story), 0.5625f),
        RatioOption("movie", stringResource(R.string.ratio_movie), 2.39f),
        RatioOption("5_4", stringResource(R.string.ratio_5_4), 1.25f),
        RatioOption("3_4", stringResource(R.string.ratio_3_4), 0.75f),
        RatioOption("4_3", stringResource(R.string.ratio_4_3), 1.3333334f),
        RatioOption("fb_post", stringResource(R.string.ratio_fb_post), 0.8f),
        RatioOption("fb_cover", stringResource(R.string.ratio_fb_cover), 2.63f),
        RatioOption("3_2", stringResource(R.string.ratio_3_2), 1.5f),
        RatioOption("2_3", stringResource(R.string.ratio_2_3), 0.6666667f),
        RatioOption("9_16", stringResource(R.string.ratio_9_16), 0.5625f),
        RatioOption("16_9", stringResource(R.string.ratio_16_9), 1.7777778f),
        RatioOption("wallpaper", stringResource(R.string.ratio_wallpaper), 0.5625f),
        RatioOption("1_2", stringResource(R.string.ratio_1_2), 0.5f)
    )

    var aspectRatio by remember { mutableFloatStateOf(
        if (initialState.aspectRatio == null || initialState.aspectRatio == 0f) -1f else initialState.aspectRatio!!
    ) }

    var selectedOption by remember { mutableStateOf(
        if (initialState.aspectRatio == null || initialState.aspectRatio == 0f || initialState.aspectRatio == -1f) {
            ratioOptions.first { it.id == "free" }
        } else {
            ratioOptions.find { kotlin.math.abs(it.ratio - initialState.aspectRatio!!) < 0.001f } ?: ratioOptions.first { it.id == "free" }
        }
    ) }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var cropRect by remember { mutableStateOf(Rect.Zero) }
    var imageSize by remember { mutableStateOf(Size.Zero) }

    val visualImageRect = remember(containerSize, imageSize, rotation) {
        if (containerSize == IntSize.Zero || imageSize == Size.Zero) return@remember Rect.Zero
        val cw = containerSize.width.toFloat()
        val ch = containerSize.height.toFloat()
        val isRot90 = (kotlin.math.abs(kotlin.math.round(rotation / 90f).toInt()) % 2 != 0)
        val imgRatio = if (isRot90) imageSize.height / imageSize.width else imageSize.width / imageSize.height
        
        val vw: Float
        val vh: Float
        if (cw / ch > imgRatio) {
            vh = ch
            vw = vh * imgRatio
        } else {
            vw = cw
            vh = vw / imgRatio
        }
        val l = (cw - vw) / 2
        val t = (ch - vh) / 2
        Rect(l, t, l + vw, t + vh)
    }

    fun calculateInitialRect(imageRect: Rect, ratio: Float): Rect {
        if (imageRect == Rect.Zero) return Rect.Zero
        if (ratio == -1f) return imageRect

        val targetRatio = ratio
        val w: Float
        val h: Float
        if (imageRect.width / imageRect.height > targetRatio) {
            h = imageRect.height * 0.9f
            w = h * targetRatio
        } else {
            w = imageRect.width * 0.9f
            h = w / targetRatio
        }
        return Rect(
            offset = Offset(
                imageRect.left + (imageRect.width - w) / 2,
                imageRect.top + (imageRect.height - h) / 2
            ),
            size = Size(w, h)
        )
    }

    var isInitialLoad by remember { mutableStateOf(true) }

    LaunchedEffect(visualImageRect, aspectRatio) {
        if (visualImageRect != Rect.Zero) {
            if (isInitialLoad && initialState.cropRect != null && aspectRatio != 0f) {
                cropRect = Rect(
                    left = visualImageRect.left + initialState.cropRect!!.left * visualImageRect.width,
                    top = visualImageRect.top + initialState.cropRect!!.top * visualImageRect.height,
                    right = visualImageRect.left + initialState.cropRect!!.right * visualImageRect.width,
                    bottom = visualImageRect.top + initialState.cropRect!!.bottom * visualImageRect.height
                )
                isInitialLoad = false
            } else {
                cropRect = calculateInitialRect(visualImageRect, aspectRatio)
                if (isInitialLoad) isInitialLoad = false
            }
        }
    }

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
                TextButton(onClick = onCancel) { Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onBackground) }
                Text(stringResource(R.string.crop_rotate_title), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                TextButton(onClick = {
                    val effectiveRatio = if (imageSize != Size.Zero) imageSize.width / imageSize.height else 1f
                    val normalizedRect = if (aspectRatio != 0f && visualImageRect != Rect.Zero) {
                        RectModel(
                            left = ((cropRect.left - visualImageRect.left) / visualImageRect.width).coerceIn(0f, 1f),
                            top = ((cropRect.top - visualImageRect.top) / visualImageRect.height).coerceIn(0f, 1f),
                            right = ((cropRect.right - visualImageRect.left) / visualImageRect.width).coerceIn(0f, 1f),
                            bottom = ((cropRect.bottom - visualImageRect.top) / visualImageRect.height).coerceIn(0f, 1f)
                        )
                    } else null
                    onApply(initialState.copy(rotation = rotation, flipH = flipH, flipV = flipV, aspectRatio = if (aspectRatio == -1f) null else aspectRatio, cropRect = normalizedRect, baseAspectRatio = effectiveRatio))
                }) {
                    Text(stringResource(R.string.btn_save), color = MaterialTheme.colorScheme.primary)
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { containerSize = it.size }, contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = processedBitmap ?: initialState.imageUri,
                    contentDescription = null,
                    modifier = Modifier
                        .then(if (kotlin.math.abs(kotlin.math.round(rotation / 90f).toInt()) % 2 != 0) {
                            Modifier.layout { measurable, incomingConstraints ->
                                val placeable = measurable.measure(Constraints.fixed(width = incomingConstraints.maxHeight, height = incomingConstraints.maxWidth))
                                layout(incomingConstraints.maxWidth, incomingConstraints.maxHeight) { placeable.place((incomingConstraints.maxWidth - placeable.width) / 2, (incomingConstraints.maxHeight - placeable.height) / 2) }
                            }
                        } else Modifier.fillMaxSize())
                        .graphicsLayer(rotationZ = rotation, scaleX = if (flipH) -1f else 1f, scaleY = if (flipV) -1f else 1f),
                    onSuccess = { state -> imageSize = state.painter.intrinsicSize },
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.colorMatrix(FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply { timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments)) })
                )

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(if (kotlin.math.abs(kotlin.math.round(rotation / 90f).toInt()) % 2 != 0) {
                            Modifier.layout { measurable, incomingConstraints ->
                                val placeable = measurable.measure(Constraints.fixed(width = incomingConstraints.maxHeight, height = incomingConstraints.maxWidth))
                                layout(incomingConstraints.maxWidth, incomingConstraints.maxHeight) { placeable.place((incomingConstraints.maxWidth - placeable.width) / 2, (incomingConstraints.maxHeight - placeable.height) / 2) }
                            }
                        } else Modifier.fillMaxSize())
                        .graphicsLayer { rotationZ = rotation; scaleX = if (flipH) -1f else 1f; scaleY = if (flipV) -1f else 1f }
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()
                        val blurData = initialState.blurData
                        if (blurData.type != BlurType.None && blurData.intensity > 0f) {
                            AsyncImage(
                                model = processedBitmap ?: initialState.imageUri,
                                contentDescription = null,
                                colorFilter = ColorFilter.colorMatrix(FilterProcessor.getColorMatrix(initialState.filterType, initialState.filterIntensity).apply { timesAssign(AdjustmentProcessor.getCombinedMatrix(initialState.adjustments)) }),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (blurData.type == BlurType.Zoom) { val zoomScale = 1f + (blurData.intensity / 100f) * 0.1f; scaleX *= zoomScale; scaleY *= zoomScale; transformOrigin = TransformOrigin(blurData.center.x, blurData.center.y) }
                                        else if (blurData.type == BlurType.Motion) translationX += (blurData.intensity / 5f)
                                        alpha = 0.99f
                                    }
                                    .blur((blurData.intensity / 2f).dp)
                                    .drawWithContent {
                                        drawContent()
                                        blurData.eraserPaths.forEach { pathData ->
                                            val path = Path()
                                            if (pathData.points.isNotEmpty()) {
                                                path.moveTo(pathData.points[0].x * size.width, pathData.points[0].y * size.height)
                                                for (i in 1 until pathData.points.size) path.lineTo(pathData.points[i].x * size.width, pathData.points[i].y * size.height)
                                            }
                                            drawPath(path = path, color = Color.Transparent, style = Stroke(width = pathData.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
                                        }
                                        when (blurData.type) {
                                            BlurType.Circle -> drawCircle(brush = Brush.radialGradient(0f to Color.Transparent, 0.5f to Color.Transparent, 1f to Color.Black, center = Offset(blurData.center.x * size.width, blurData.center.y * size.height), radius = blurData.size * size.maxDimension), center = Offset(blurData.center.x * size.width, blurData.center.y * size.height), radius = size.maxDimension, blendMode = BlendMode.DstIn)
                                            BlurType.Linear, BlurType.Motion -> drawRect(brush = Brush.linearGradient(0f to Color.Black, 0.4f to Color.Transparent, 0.6f to Color.Transparent, 1f to Color.Black, start = Offset(0f, (blurData.center.y - blurData.size / 2) * size.height), end = Offset(0f, (blurData.center.y + blurData.size / 2) * size.height)), blendMode = BlendMode.DstIn)
                                            BlurType.Radial, BlurType.Zoom -> drawRect(brush = Brush.radialGradient(0f to Color.Transparent, 1f to Color.Black, center = Offset(blurData.center.x * size.width, blurData.center.y * size.height), radius = blurData.size * size.maxDimension), blendMode = BlendMode.DstIn)
                                            else -> {}
                                        }
                                    },
                                contentScale = ContentScale.Fit
                            )
                        }
                        initialState.textLayers.sortedBy { it.zIndex }.forEach { layer -> TextLayerPreviewItem(layer = layer, containerWidth = containerWidth, containerHeight = containerHeight) }
                        FramePreviewOverlay(frameData = initialState.frameData, getFramesUseCase = getFramesUseCase)
                        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer(alpha = 0.99f)) { initialState.drawingData.strokes.forEach { drawStroke(it, size) }; initialState.drawingData.shapes.forEach { drawShape(it, size) } }
                    }
                }

                if (cropRect != Rect.Zero && aspectRatio != 0f) {
                    var dragHandle by remember { mutableStateOf<DragHandle?>(null) }
                    val overlayColor = MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
                    val cropBorderColor = MaterialTheme.colorScheme.onBackground
                    val gridLineColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                    
                    Canvas(modifier = Modifier.fillMaxSize().pointerInput(aspectRatio) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val threshold = 30.dp.toPx()
                                        val dL = kotlin.math.abs(offset.x - cropRect.left); val dR = kotlin.math.abs(offset.x - cropRect.right)
                                        val dT = kotlin.math.abs(offset.y - cropRect.top); val dB = kotlin.math.abs(offset.y - cropRect.bottom)
                                        dragHandle = when {
                                            dL < threshold && dT < threshold -> DragHandle.TOP_LEFT; dR < threshold && dT < threshold -> DragHandle.TOP_RIGHT
                                            dL < threshold && dB < threshold -> DragHandle.BOTTOM_LEFT; dR < threshold && dB < threshold -> DragHandle.BOTTOM_RIGHT
                                            dL < threshold && aspectRatio == -1f -> DragHandle.LEFT; dR < threshold && aspectRatio == -1f -> DragHandle.RIGHT
                                            dT < threshold && aspectRatio == -1f -> DragHandle.TOP; dB < threshold && aspectRatio == -1f -> DragHandle.BOTTOM
                                            cropRect.contains(offset) -> DragHandle.CENTER; else -> null
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume(); val handle = dragHandle ?: return@detectDragGestures
                                        val minS = 100f; var nL = cropRect.left; var nT = cropRect.top; var nR = cropRect.right; var nB = cropRect.bottom
                                        val minX = visualImageRect.left; val maxX = visualImageRect.right; val minY = visualImageRect.top; val maxY = visualImageRect.bottom
                                        when (handle) {
                                            DragHandle.CENTER -> { val tr = cropRect.translate(dragAmount); nL = tr.left.coerceIn(minX, maxX - cropRect.width); nT = tr.top.coerceIn(minY, maxY - cropRect.height); nR = nL + cropRect.width; nB = nT + cropRect.height }
                                            DragHandle.TOP_LEFT -> { if (aspectRatio == -1f) { nL = (nL + dragAmount.x).coerceIn(minX, nR - minS); nT = (nT + dragAmount.y).coerceIn(minY, nB - minS) } else { val delta = if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) dragAmount.x else dragAmount.y * aspectRatio; val nxL = (nL + delta).coerceAtLeast(minX); val nxT = nB - (nR - nxL) / aspectRatio; if (nxT >= minY && (nR - nxL) >= minS) { nL = nxL; nT = nxT } } }
                                            DragHandle.TOP_RIGHT -> { if (aspectRatio == -1f) { nR = (nR + dragAmount.x).coerceIn(nL + minS, maxX); nT = (nT + dragAmount.y).coerceIn(minY, nB - minS) } else { val delta = if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) dragAmount.x else -dragAmount.y * aspectRatio; val nxR = (nR + delta).coerceAtMost(maxX); val nxT = nB - (nxR - nL) / aspectRatio; if (nxT >= minY && (nxR - nL) >= minS) { nR = nxR; nT = nxT } } }
                                            DragHandle.BOTTOM_LEFT -> { if (aspectRatio == -1f) { nL = (nL + dragAmount.x).coerceIn(minX, nR - minS); nB = (nB + dragAmount.y).coerceIn(nT + minS, maxY) } else { val delta = if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) dragAmount.x else -dragAmount.y * aspectRatio; val nxL = (nL + delta).coerceAtLeast(minX); val nxB = nT + (nR - nxL) / aspectRatio; if (nxB <= maxY && (nR - nxL) >= minS) { nL = nxL; nB = nxB } } }
                                            DragHandle.BOTTOM_RIGHT -> { if (aspectRatio == -1f) { nR = (nR + dragAmount.x).coerceIn(nL + minS, maxX); nB = (nB + dragAmount.y).coerceIn(nT + minS, maxY) } else { val delta = if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) dragAmount.x else dragAmount.y * aspectRatio; val nxR = (nR + delta).coerceAtMost(maxX); val nxB = nT + (nxR - nL) / aspectRatio; if (nxB <= maxY && (nxR - nL) >= minS) { nR = nxR; nB = nxB } } }
                                            DragHandle.LEFT -> nL = (nL + dragAmount.x).coerceIn(minX, nR - minS); DragHandle.RIGHT -> nR = (nR + dragAmount.x).coerceIn(nL + minS, maxX); DragHandle.TOP -> nT = (nT + dragAmount.y).coerceIn(minY, nB - minS); DragHandle.BOTTOM -> nB = (nB + dragAmount.y).coerceIn(nT + minS, maxY)
                                        }
                                        cropRect = Rect(nL, nT, nR, nB)
                                    },
                                    onDragEnd = { dragHandle = null }, onDragCancel = { dragHandle = null }
                                )
                            }
                    ) {
                        drawRect(overlayColor, topLeft = Offset.Zero, size = Size(size.width, cropRect.top))
                        drawRect(overlayColor, topLeft = Offset(0f, cropRect.top), size = Size(cropRect.left, cropRect.height))
                        drawRect(overlayColor, topLeft = Offset(cropRect.right, cropRect.top), size = Size(size.width - cropRect.right, cropRect.height))
                        drawRect(overlayColor, topLeft = Offset(0f, cropRect.bottom), size = Size(size.width, size.height - cropRect.bottom))
                        drawRect(cropBorderColor, topLeft = cropRect.topLeft, size = cropRect.size, style = Stroke(2.dp.toPx()))
                        if (aspectRatio != 0f) { val hL = 20.dp.toPx(); val hT = 4.dp.toPx(); drawLine(cropBorderColor, cropRect.topLeft, cropRect.topLeft.copy(x = cropRect.left + hL), hT); drawLine(cropBorderColor, cropRect.topLeft, cropRect.topLeft.copy(y = cropRect.top + hL), hT); drawLine(cropBorderColor, cropRect.topRight, cropRect.topRight.copy(x = cropRect.right - hL), hT); drawLine(cropBorderColor, cropRect.topRight, cropRect.topRight.copy(y = cropRect.top + hL), hT); drawLine(cropBorderColor, cropRect.bottomLeft, cropRect.bottomLeft.copy(x = cropRect.left + hL), hT); drawLine(cropBorderColor, cropRect.bottomLeft, cropRect.bottomLeft.copy(y = cropRect.bottom - hL), hT); drawLine(cropBorderColor, cropRect.bottomRight, cropRect.bottomRight.copy(x = cropRect.right - hL), hT); drawLine(cropBorderColor, cropRect.bottomRight, cropRect.bottomRight.copy(y = cropRect.bottom - hL), hT) }
                        val tW = cropRect.width / 3; val tH = cropRect.height / 3; repeat(2) { i -> val x = cropRect.left + tW * (i + 1); drawLine(gridLineColor, Offset(x, cropRect.top), Offset(x, cropRect.bottom)); val y = cropRect.top + tH * (i + 1); drawLine(gridLineColor, Offset(cropRect.left, y), Offset(cropRect.right, y)) }
                    }
                }

                if (rotation != 0f || flipH || flipV || (aspectRatio != -1f && aspectRatio != 0f)) {
                    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(48.dp).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f), CircleShape).clickable { rotation = 0f; flipH = false; flipV = false; aspectRatio = -1f; selectedOption = ratioOptions.first { it.id == "free" }; cropRect = calculateInitialRect(visualImageRect, -1f) }, contentAlignment = Alignment.Center) { Icon(imageVector = Icons.Default.RestartAlt, contentDescription = stringResource(R.string.reset), tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp)) }
                }
            }

            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).navigationBarsPadding().padding(vertical = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.deg_min_45), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
                    Slider(value = rotation, onValueChange = { rotation = it }, valueRange = -45f..45f, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary, inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)))
                    Text(stringResource(R.string.deg_45), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { rotation -= 90f }) { Icon(Icons.AutoMirrored.Filled.RotateLeft, stringResource(R.string.rotate_left), tint = MaterialTheme.colorScheme.onSurface) }
                    IconButton(onClick = { rotation += 90f }) { Icon(Icons.AutoMirrored.Filled.RotateRight, stringResource(R.string.rotate_right), tint = MaterialTheme.colorScheme.onSurface) }
                    IconButton(onClick = { flipH = !flipH }) { Icon(Icons.Default.Flip, stringResource(R.string.flip), tint = MaterialTheme.colorScheme.onSurface) }
                    IconButton(onClick = { flipV = !flipV }) { Icon(Icons.Default.Flip, stringResource(R.string.flip), modifier = Modifier.graphicsLayer(rotationZ = 90f), tint = MaterialTheme.colorScheme.onSurface) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(ratioOptions) { option ->
                        FilterChip(selected = selectedOption == option, onClick = { selectedOption = option; aspectRatio = option.ratio }, label = { Text(option.label) }, colors = FilterChipDefaults.filterChipColors(labelColor = MaterialTheme.colorScheme.onSurface, selectedLabelColor = MaterialTheme.colorScheme.primary, selectedContainerColor = Color.Transparent), border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedOption == option, borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), selectedBorderColor = MaterialTheme.colorScheme.primary, borderWidth = 1.dp, selectedBorderWidth = 1.dp))
                    }
                }
            }
        }
    }
}
