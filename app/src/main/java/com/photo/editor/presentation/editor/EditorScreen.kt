package com.photo.editor.presentation.editor

import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.FilterFrames
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import coil.compose.AsyncImage
import com.photo.editor.R
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.platform.LocalContext
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.photo.editor.core.repository.FrameRepository
import androidx.compose.ui.graphics.asAndroidBitmap
import com.photo.editor.presentation.editor.components.AdjustmentModeOverlay
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.presentation.editor.components.BlurModeOverlay
import com.photo.editor.presentation.editor.components.CropModeOverlay
import com.photo.editor.presentation.editor.components.FilterModeOverlay
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.presentation.editor.components.EffectsModeOverlay
import com.photo.editor.presentation.editor.components.FrameModeOverlay
import com.photo.editor.presentation.editor.components.FramePreviewOverlay
import com.photo.editor.presentation.editor.components.TextEditorModeOverlay
import com.photo.editor.data.utils.TextLayerPreviewItem
import com.photo.editor.core.processor.EffectsProcessor
import com.photo.editor.presentation.editor.components.DrawingModeOverlay
import com.photo.editor.data.utils.drawStroke
import com.photo.editor.data.utils.drawShape
import com.photo.editor.presentation.editor.viewmodel.*
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    imageUri: Uri,
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onSave: (Uri) -> Unit,
    viewModel: EditorViewModel = koinViewModel()
) {
    LaunchedEffect(imageUri) {
        viewModel.setInitialImage(imageUri)
    }

    var showDiscardDialog by remember { mutableStateOf(false) }

    var isCropMode by remember { mutableStateOf(false) }
    var isFilterMode by remember { mutableStateOf(false) }
    var isAdjustmentMode by remember { mutableStateOf(false) }
    var isEffectsMode by remember { mutableStateOf(false) }
    var isTextMode by remember { mutableStateOf(false) }
    var isBlurMode by remember { mutableStateOf(false) }
    var isFrameMode by remember { mutableStateOf(false) }
    var isDrawingMode by remember { mutableStateOf(false) }
    var isComparing by remember { mutableStateOf(false) }
    var cropInitialStateOverride by remember { mutableStateOf<EditorState?>(null) }

    val state = viewModel.editorState ?: return

    val isAnyEditApplied = remember(state) {
        state.textLayers.isNotEmpty() ||
        state.drawingData.strokes.isNotEmpty() ||
        state.drawingData.shapes.isNotEmpty() ||
        state.frameData.frameWidth > 0f ||
        state.frameData.selectedFrameId != null
    }

    val handleBack = {
        if (isCropMode || isFilterMode || isAdjustmentMode || isEffectsMode || isTextMode || isBlurMode || isFrameMode || isDrawingMode) {
            isCropMode = false
            isFilterMode = false
            isAdjustmentMode = false
            isEffectsMode = false
            isTextMode = false
            isBlurMode = false
            isFrameMode = false
            isDrawingMode = false
        } else {
            showDiscardDialog = true
        }
    }

    BackHandler(onBack = handleBack)

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Are you sure you want to discard your changes and go back?") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onNavigateToHome()
                }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val repository = koinInject<FrameRepository>()
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    val combinedMatrix = remember(state.filterType, state.filterIntensity, state.adjustments) {
        val matrix = FilterProcessor.getColorMatrix(state.filterType, state.filterIntensity)
        matrix.timesAssign(AdjustmentProcessor.getCombinedMatrix(state.adjustments))
        matrix
    }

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

    val context = LocalContext.current
    var effectProcessedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    
    LaunchedEffect(state.imageUri, state.effectType, state.effectIntensity) {
        if (state.effectType == EffectType.None) {
            effectProcessedBitmap = null
            return@LaunchedEffect
        }
        
        withContext(Dispatchers.IO) {
            val inputStream = context.contentResolver.openInputStream(state.imageUri)
            val original = BitmapFactory.decodeStream(inputStream)
            if (original != null) {
                // For preview in main screen, we can use a slightly lower resolution if needed, 
                // but let's try full for now or at least reasonable preview size
                val effectResult = EffectsProcessor.applyEffect(original, state.effectType, state.effectIntensity)
                effectProcessedBitmap = effectResult
            }
        }
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            AnimatedVisibility(
                visible = !isCropMode && !isFilterMode && !isAdjustmentMode && !isEffectsMode && !isTextMode && !isBlurMode && !isFrameMode && !isDrawingMode,
                enter = slideInVertically { -it },
                exit = slideOutVertically { -it }
            ) {
                TopAppBar(
                    title = { Text(stringResource(R.string.editor_title), fontWeight = FontWeight.Bold, color = Color.White) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF121212),
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    navigationIcon = {
                        IconButton(onClick = handleBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = viewModel.canUndo
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.btn_undo),
                                tint = if (viewModel.canUndo) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = viewModel.canRedo
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.btn_redo),
                                tint = if (viewModel.canRedo) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.saveCurrentState(context, onSave)
                            },
                            enabled = viewModel.canUndo
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.btn_save),
                                tint = if (viewModel.canUndo) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !isCropMode && !isFilterMode && !isAdjustmentMode && !isEffectsMode && !isTextMode && !isBlurMode && !isFrameMode && !isDrawingMode,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                Column {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    BottomAppBar(
                        containerColor = Color(0xFF121212),
                        contentColor = Color.White,
                        contentPadding = PaddingValues(0.dp),
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            EditorActionItem(
                                icon = Icons.Default.Crop,
                                text = stringResource(R.string.btn_crop),
                                onClick = {
                                    if (isAnyEditApplied) {
                                        coroutineScope.launch {
                                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                            val cacheUri = viewModel.saveToCache(bitmap)
                                            cropInitialStateOverride = EditorState(
                                                imageUri = cacheUri,
                                                baseAspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
                                            )
                                            isCropMode = true
                                        }
                                    } else {
                                        cropInitialStateOverride = null
                                        isCropMode = true
                                    }
                                }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Default.ColorLens,
                                text = "Filter",
                                onClick = { isFilterMode = true }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Default.Tune,
                                text = stringResource(R.string.btn_adjust),
                                onClick = { isAdjustmentMode = true }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Default.AutoAwesome,
                                text = "Effects",
                                onClick = { isEffectsMode = true }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Default.TextFields,
                                text = stringResource(R.string.btn_text),
                                onClick = { isTextMode = true }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Filled.BlurOn,
                                text = stringResource(R.string.btn_blur),
                                onClick = { isBlurMode = true }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Default.FilterFrames,
                                text = stringResource(R.string.btn_frame),
                                onClick = { isFrameMode = true }
                            )
                        }
                        item {
                            EditorActionItem(
                                icon = Icons.Default.Brush,
                                text = stringResource(R.string.btn_draw),
                                onClick = { isDrawingMode = true }
                            )
                        }
                    }
                }
            }
        }
    }
)
{ padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            // Main Preview Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                val isRotated90 = (kotlin.math.abs(state.rotation) / 90f).toInt() % 2 != 0
                val effectiveBaseAspectRatio = if (isRotated90) 1f / state.baseAspectRatio else state.baseAspectRatio
                
                val containerModifier = if (isComparing) {
                    Modifier
                        .aspectRatio(state.baseAspectRatio)
                        .clip(RectangleShape)
                } else if (state.aspectRatio != null && state.aspectRatio!! > 0f) {
                    Modifier
                        .aspectRatio(state.aspectRatio!!)
                        .clip(RectangleShape)
                } else if (state.cropRect != null && state.cropRect.width > 0f) {
                    val cropAspectRatio = (state.cropRect.width / state.cropRect.height) * effectiveBaseAspectRatio
                    Modifier
                        .aspectRatio(cropAspectRatio)
                        .clip(RectangleShape)
                } else {
                    Modifier
                        .aspectRatio(effectiveBaseAspectRatio)
                        .clip(RectangleShape)
                }

                Box(
                    modifier = containerModifier
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val blurValue = state.adjustments[AdjustmentType.Blur] ?: 0f
                    val vignetteValue = state.adjustments[AdjustmentType.Vignette] ?: 0f
                    val grainValue = state.adjustments[AdjustmentType.Grain] ?: 0f
                    val blurData = state.blurData

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()

                        // Base Image
                        AsyncImage(
                            model = if (isComparing) (viewModel.initialUri ?: state.imageUri) else (effectProcessedBitmap ?: state.imageUri),
                            contentDescription = null,
                            colorFilter = if (isComparing) null else ColorFilter.colorMatrix(combinedMatrix),
                            onSuccess = { successState ->
                                val intrinsicSize = successState.painter.intrinsicSize
                                if (intrinsicSize.width > 0 && intrinsicSize.height > 0) {
                                    viewModel.updateBaseAspectRatio(intrinsicSize.width / intrinsicSize.height)
                                }
                            },
                            modifier = Modifier
                                .then(if (!isComparing && isRotated90) {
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
                                .then(if (isComparing) Modifier else Modifier.graphicsLayer {
                                    rotationZ = state.rotation
                                    scaleX = (if (state.flipH) -1f else 1f)
                                    scaleY = (if (state.flipV) -1f else 1f)
                                })
                                .then(if (isComparing) Modifier else Modifier.graphicsLayer {
                                    state.cropRect?.let { crop ->
                                        if (crop.width > 0f && crop.height > 0f) {
                                            // Apply non-uniform scaling to fill the container with the crop area
                                            scaleX = 1f / crop.width
                                            scaleY = 1f / crop.height
                                            transformOrigin = TransformOrigin(0f, 0f)
                                            translationX = -crop.left * size.width * scaleX
                                            translationY = -crop.top * size.height * scaleY
                                        }
                                    }
                                })
                                .then(if (!isComparing && blurValue > 0f) Modifier.blur(blurValue.dp) else Modifier)
                                .then(if (!isComparing && grainValue > 0f) Modifier.drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = grainBrush,
                                        alpha = (grainValue / 100f) * 0.2f,
                                        blendMode = BlendMode.Overlay
                                    )
                                } else Modifier)
                                .then(if (!isComparing && vignetteValue > 0f) Modifier.drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            0.0f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = (vignetteValue / 100f) * 0.8f),
                                            center = center,
                                            radius = size.maxDimension / 1.5f
                                        ),
                                        blendMode = BlendMode.SrcOver
                                    )
                                } else Modifier),
                            contentScale = ContentScale.FillBounds
                        )

                        // Dedicated Blur Layer
                        if (!isComparing && blurData.type != com.photo.editor.presentation.editor.viewmodel.BlurType.None && blurData.intensity > 0f) {
                            AsyncImage(
                                model = effectProcessedBitmap ?: state.imageUri,
                                contentDescription = null,
                                colorFilter = ColorFilter.colorMatrix(combinedMatrix),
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
                                        rotationZ = state.rotation
                                        scaleX = (if (state.flipH) -1f else 1f)
                                        scaleY = (if (state.flipV) -1f else 1f)
                                    }
                                    .graphicsLayer {
                                        state.cropRect?.let { crop ->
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
                                        if (blurData.type == com.photo.editor.presentation.editor.viewmodel.BlurType.Zoom) {
                                            val zoomScale = 1f + (blurData.intensity / 100f) * 0.1f
                                            scaleX *= zoomScale
                                            scaleY *= zoomScale
                                            transformOrigin = TransformOrigin(blurData.center.x, blurData.center.y)
                                        } else if (blurData.type == com.photo.editor.presentation.editor.viewmodel.BlurType.Motion) {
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

                                        // Focal Blur Masking (Circle, Linear, Radial, Motion, Zoom)
                                        when (blurData.type) {
                                            com.photo.editor.presentation.editor.viewmodel.BlurType.Circle -> {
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
                                            com.photo.editor.presentation.editor.viewmodel.BlurType.Linear,
                                            com.photo.editor.presentation.editor.viewmodel.BlurType.Motion -> {
                                                drawRect(
                                                    brush = Brush.linearGradient(
                                                        0f to Color.Black,
                                                        0.4f to Color.Transparent,
                                                        0.6f to Color.Transparent,
                                                        1f to Color.Black,
                                                        start = Offset(0f, (blurData.center.y - blurData.size/2) * size.height),
                                                        end = Offset(0f, (blurData.center.y + blurData.size/2) * size.height)
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            com.photo.editor.presentation.editor.viewmodel.BlurType.Radial,
                                            com.photo.editor.presentation.editor.viewmodel.BlurType.Zoom -> {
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
                        if (!isComparing) {
                            state.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                                TextLayerPreviewItem(
                                    layer = layer,
                                    containerWidth = containerWidth,
                                    containerHeight = containerHeight
                                )
                            }
                        }

                        // Render Frame
                        if (!isComparing) {
                            FramePreviewOverlay(frameData = state.frameData, repository = repository)
                        }

                        // Render Drawing
                        if (!isComparing) {
                            androidx.compose.foundation.Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = 0.99f
                                    }
                            ) {
                                state.drawingData.strokes.forEach { stroke ->
                                    this.drawStroke(stroke, this.size)
                                }
                                state.drawingData.shapes.forEach { shape ->
                                    this.drawShape(shape, this.size)
                                }
                            }
                        }
                    }
                }
            }

            // Compare Button in Main Screen
            if (viewModel.canUndo && !isCropMode && !isFilterMode && !isAdjustmentMode && !isEffectsMode && !isTextMode && !isBlurMode && !isFrameMode && !isDrawingMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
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

        if (isCropMode) {
            CropModeOverlay(
                initialState = cropInitialStateOverride ?: state,
                processedBitmap = if (cropInitialStateOverride != null) null else effectProcessedBitmap,
                onApply = { newState ->
                    viewModel.applyCrop(newState)
                    isCropMode = false
                    cropInitialStateOverride = null
                },
                onCancel = { 
                    isCropMode = false 
                    cropInitialStateOverride = null
                }
            )
        }
        if (isFilterMode) {
            FilterModeOverlay(
                initialState = state,
                processedBitmap = effectProcessedBitmap,
                onApply = { type, intensity ->
                    viewModel.applyFilter(type, intensity)
                    isFilterMode = false
                },
                onCancel = { isFilterMode = false }
            )
        }
        if (isAdjustmentMode) {
            AdjustmentModeOverlay(
                initialState = state,
                processedBitmap = effectProcessedBitmap,
                onApply = { adjustments ->
                    viewModel.applyAdjustments(adjustments)
                    isAdjustmentMode = false
                },
                onCancel = { isAdjustmentMode = false }
            )
        }
        if (isEffectsMode) {
            EffectsModeOverlay(
                initialState = state,
                onApply = { type, intensity ->
                    viewModel.applyEffect(type, intensity)
                    isEffectsMode = false
                },
                onCancel = { isEffectsMode = false }
            )
        }
        if (isTextMode) {
            TextEditorModeOverlay(
                initialState = state,
                processedBitmap = effectProcessedBitmap,
                onApply = { layers ->
                    viewModel.applyTextLayers(layers)
                    isTextMode = false
                },
                onCancel = { isTextMode = false }
            )
        }
        if (isFrameMode) {
            FrameModeOverlay(
                initialState = state,
                processedBitmap = effectProcessedBitmap,
                onApply = { frameData ->
                    viewModel.applyFrame(frameData)
                    isFrameMode = false
                },
                onCancel = { isFrameMode = false }
            )
        }
        if (isBlurMode) {
            BlurModeOverlay(
                initialState = state,
                processedBitmap = effectProcessedBitmap,
                onApply = { blurData ->
                    viewModel.applyBlur(blurData)
                    isBlurMode = false
                },
                onCancel = { isBlurMode = false }
            )
        }
        if (isDrawingMode) {
            DrawingModeOverlay(
                initialState = state,
                processedBitmap = effectProcessedBitmap,
                onApply = { drawingData ->
                    viewModel.applyDrawing(drawingData)
                    isDrawingMode = false
                },
                onCancel = { isDrawingMode = false }
            )
        }
    }
}

@Composable
fun EditorActionItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .width(72.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
