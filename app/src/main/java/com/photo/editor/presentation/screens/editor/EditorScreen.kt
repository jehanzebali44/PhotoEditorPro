package com.photo.editor.presentation.screens.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.asAndroidBitmap
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.processor.*
import com.photo.editor.domain.model.*
import com.photo.editor.domain.usecase.GetFramesUseCase
import com.photo.editor.presentation.mapper.*
import com.photo.editor.presentation.screens.editor.components.*
import com.photo.editor.presentation.screens.editor.utils.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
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
    LaunchedEffect(imageUri) { viewModel.setInitialImage(imageUri) }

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
        state.textLayers.isNotEmpty() || state.drawingData.strokes.isNotEmpty() || state.drawingData.shapes.isNotEmpty() || state.frameData.frameWidth > 0f || state.frameData.selectedFrameId != null
    }

    val handleBack = {
        if (isCropMode || isFilterMode || isAdjustmentMode || isEffectsMode || isTextMode || isBlurMode || isFrameMode || isDrawingMode) {
            isCropMode = false; isFilterMode = false; isAdjustmentMode = false; isEffectsMode = false; isTextMode = false; isBlurMode = false; isFrameMode = false; isDrawingMode = false
        } else if (viewModel.canUndo) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }
    BackHandler(onBack = handleBack)

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_msg)) },
            confirmButton = { TextButton(onClick = { showDiscardDialog = false; onNavigateToHome() }) { Text(stringResource(R.string.editor_btn_discard), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false }) { Text(stringResource(R.string.btn_cancel)) } }
        )
    }

    val getFramesUseCase = koinInject<GetFramesUseCase>()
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
        for (i in pixels.indices) pixels[i] = android.graphics.Color.argb(Random.nextInt(255), 255, 255, 255)
        b.setPixels(pixels, 0, 128, 0, 0, 128, 128)
        b.asImageBitmap()
    }
    val grainBrush = remember(grainBitmap) { ShaderBrush(ImageShader(grainBitmap, TileMode.Repeated, TileMode.Repeated)) }

    val context = LocalContext.current
    var effectProcessedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    
    LaunchedEffect(state.imageUri, state.effectType, state.effectIntensity) {
        if (state.effectType == EffectType.None) { effectProcessedBitmap = null; return@LaunchedEffect }
        withContext(Dispatchers.IO) {
            val inputStream = context.contentResolver.openInputStream(Uri.parse(state.imageUri))
            BitmapFactory.decodeStream(inputStream)?.let { effectProcessedBitmap = EffectsProcessor.applyEffect(it, state.effectType, state.effectIntensity) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AnimatedVisibility(visible = !isCropMode && !isFilterMode && !isAdjustmentMode && !isEffectsMode && !isTextMode && !isBlurMode && !isFrameMode && !isDrawingMode, enter = slideInVertically { -it }, exit = slideOutVertically { -it }) {
                TopAppBar(
                    title = { Text(stringResource(R.string.editor_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface, navigationIconContentColor = MaterialTheme.colorScheme.onSurface, actionIconContentColor = MaterialTheme.colorScheme.onSurface),
                    navigationIcon = { IconButton(onClick = handleBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back)) } },
                    actions = {
                        IconButton(onClick = { viewModel.undo() }, enabled = viewModel.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.btn_undo), tint = if (viewModel.canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)) }
                        IconButton(onClick = { viewModel.redo() }, enabled = viewModel.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.btn_redo), tint = if (viewModel.canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)) }
                        IconButton(onClick = { viewModel.saveCurrentState(context, onSave) }, enabled = viewModel.canUndo) { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.btn_save), tint = if (viewModel.canUndo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)) }
                    }
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(visible = !isCropMode && !isFilterMode && !isAdjustmentMode && !isEffectsMode && !isTextMode && !isBlurMode && !isFrameMode && !isDrawingMode, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    BottomAppBar(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface, contentPadding = PaddingValues(0.dp), windowInsets = WindowInsets.navigationBars, tonalElevation = 0.dp) {
                        LazyRow(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            item { EditorActionItem(Icons.Default.Crop, stringResource(R.string.btn_crop)) { if (isAnyEditApplied) { coroutineScope.launch { val b = graphicsLayer.toImageBitmap().asAndroidBitmap(); val u = viewModel.saveToCache(b); cropInitialStateOverride = EditorState(imageUri = u.toString(), baseAspectRatio = b.width.toFloat() / b.height.toFloat()); isCropMode = true } } else { cropInitialStateOverride = null; isCropMode = true } } }
                            item { EditorActionItem(Icons.Default.ColorLens, stringResource(R.string.editor_label_filter)) { isFilterMode = true } }
                            item { EditorActionItem(Icons.Default.Tune, stringResource(R.string.btn_adjust)) { isAdjustmentMode = true } }
                            item { EditorActionItem(Icons.Default.AutoAwesome, stringResource(R.string.editor_label_effects)) { isEffectsMode = true } }
                            item { EditorActionItem(Icons.Default.TextFields, stringResource(R.string.btn_text)) { isTextMode = true } }
                            item { EditorActionItem(Icons.Filled.BlurOn, stringResource(R.string.btn_blur)) { isBlurMode = true } }
                            item { EditorActionItem(Icons.Default.FilterFrames, stringResource(R.string.btn_frame)) { isFrameMode = true } }
                            item { EditorActionItem(Icons.Default.Brush, stringResource(R.string.btn_draw)) { isDrawingMode = true } }
                        }
                    }
                }
            }
        }
    ) { padding ->
        val backgroundColor = MaterialTheme.colorScheme.background
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(backgroundColor), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                val isRotated90 = (kotlin.math.abs(state.rotation) / 90f).toInt() % 2 != 0
                val effectiveBaseAspectRatio = if (isRotated90) 1f / state.baseAspectRatio else state.baseAspectRatio
                val containerModifier = if (isComparing) Modifier.aspectRatio(state.baseAspectRatio).clip(RectangleShape)
                    else if (state.aspectRatio != null && state.aspectRatio!! > 0f) Modifier.aspectRatio(state.aspectRatio!!).clip(RectangleShape)
                    else if (state.cropRect != null && state.cropRect!!.width > 0f) Modifier.aspectRatio((state.cropRect!!.width / state.cropRect!!.height) * effectiveBaseAspectRatio).clip(RectangleShape)
                    else Modifier.aspectRatio(effectiveBaseAspectRatio).clip(RectangleShape)

                Box(modifier = containerModifier.drawWithContent { graphicsLayer.record { this@drawWithContent.drawContent() }; drawLayer(graphicsLayer) }, contentAlignment = Alignment.Center) {
                    val blurValue = state.adjustments[AdjustmentType.Blur] ?: 0f
                    val vignetteValue = state.adjustments[AdjustmentType.Vignette] ?: 0f
                    val grainValue = state.adjustments[AdjustmentType.Grain] ?: 0f
                    val blurData = state.blurData
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val containerWidth = constraints.maxWidth.toFloat()
                        val containerHeight = constraints.maxHeight.toFloat()
                        AsyncImage(
                            model = if (isComparing) (viewModel.initialUri ?: state.imageUri) else (effectProcessedBitmap ?: state.imageUri),
                            contentDescription = null,
                            colorFilter = if (isComparing) null else ColorFilter.colorMatrix(combinedMatrix),
                            onSuccess = { successState -> val s = successState.painter.intrinsicSize; if (s.width > 0 && s.height > 0) viewModel.updateBaseAspectRatio(s.width / s.height) },
                            modifier = Modifier
                                .then(if (!isComparing && isRotated90) Modifier.layout { m, c -> val p = m.measure(Constraints.fixed(c.maxHeight, c.maxWidth)); layout(c.maxWidth, c.maxHeight) { p.place((c.maxWidth - p.width) / 2, (c.maxHeight - p.height) / 2) } } else Modifier.fillMaxSize())
                                .then(if (isComparing) Modifier else Modifier.graphicsLayer { rotationZ = state.rotation; scaleX = if (state.flipH) -1f else 1f; scaleY = if (state.flipV) -1f else 1f })
                                .then(if (isComparing) Modifier else Modifier.graphicsLayer { state.cropRect?.let { c -> if (c.width > 0f && c.height > 0f) { scaleX = 1f / c.width; scaleY = 1f / c.height; transformOrigin = TransformOrigin(0f, 0f); translationX = -c.left * size.width * scaleX; translationY = -c.top * size.height * scaleY } } })
                                .then(if (!isComparing && blurValue > 0f) Modifier.blur(blurValue.dp) else Modifier)
                                .then(if (!isComparing && grainValue > 0f) Modifier.drawWithContent { drawContent(); drawRect(brush = grainBrush, alpha = (grainValue / 100f) * 0.2f, blendMode = BlendMode.Overlay) } else Modifier)
                                .then(if (!isComparing && vignetteValue > 0f) Modifier.drawWithContent { drawContent(); drawRect(brush = Brush.radialGradient(0.0f to Color.Transparent, 1.0f to backgroundColor.copy(alpha = (vignetteValue / 100f) * 0.8f), center = center, radius = size.maxDimension / 1.5f), blendMode = BlendMode.SrcOver) } else Modifier),
                            contentScale = ContentScale.FillBounds
                        )

                        if (!isComparing && blurData.type != BlurType.None && blurData.intensity > 0f) {
                            AsyncImage(
                                model = effectProcessedBitmap ?: state.imageUri,
                                contentDescription = null,
                                colorFilter = ColorFilter.colorMatrix(combinedMatrix),
                                modifier = Modifier
                                    .then(if (isRotated90) Modifier.layout { m, c -> val p = m.measure(Constraints.fixed(c.maxHeight, c.maxWidth)); layout(c.maxWidth, c.maxHeight) { p.place((c.maxWidth - p.width) / 2, (c.maxHeight - p.height) / 2) } } else Modifier.fillMaxSize())
                                    .graphicsLayer { rotationZ = state.rotation; scaleX = if (state.flipH) -1f else 1f; scaleY = if (state.flipV) -1f else 1f }
                                    .graphicsLayer { state.cropRect?.let { c -> if (c.width > 0f && c.height > 0f) { scaleX = 1f / c.width; scaleY = 1f / c.height; transformOrigin = TransformOrigin(0f, 0f); translationX = -c.left * size.width * scaleX; translationY = -c.top * size.height * scaleY } } }
                                    .graphicsLayer { if (blurData.type == BlurType.Zoom) { val s = 1f + (blurData.intensity / 100f) * 0.1f; scaleX *= s; scaleY *= s; transformOrigin = TransformOrigin(blurData.center.x, blurData.center.y) } else if (blurData.type == BlurType.Motion) translationX += (blurData.intensity / 5f); alpha = 0.99f }
                                    .blur((blurData.intensity / 2f).dp)
                                    .drawWithContent {
                                        drawContent()
                                        blurData.eraserPaths.forEach { p -> val path = Path(); if (p.points.isNotEmpty()) { path.moveTo(p.points[0].x * size.width, p.points[0].y * size.height); p.points.forEach { path.lineTo(it.x * size.width, it.y * size.height) } }; drawPath(path, Color.Transparent, style = Stroke(p.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear) }
                                        when (blurData.type) {
                                            BlurType.Circle -> drawCircle(Brush.radialGradient(0f to Color.Transparent, 0.5f to Color.Transparent, 1f to Color.Black, center = Offset(blurData.center.x * size.width, blurData.center.y * size.height), radius = blurData.size * size.maxDimension), center = Offset(blurData.center.x * size.width, blurData.center.y * size.height), radius = size.maxDimension, blendMode = BlendMode.DstIn)
                                            BlurType.Linear, BlurType.Motion -> drawRect(Brush.linearGradient(0f to Color.Black, 0.4f to Color.Transparent, 0.6f to Color.Transparent, 1f to Color.Black, start = Offset(0f, (blurData.center.y - blurData.size/2) * size.height), end = Offset(0f, (blurData.center.y + blurData.size/2) * size.height)), blendMode = BlendMode.DstIn)
                                            BlurType.Radial, BlurType.Zoom -> drawRect(Brush.radialGradient(0f to Color.Transparent, 1f to Color.Black, center = Offset(blurData.center.x * size.width, blurData.center.y * size.height), radius = blurData.size * size.maxDimension), blendMode = BlendMode.DstIn)
                                            else -> {}
                                        }
                                    },
                                contentScale = ContentScale.FillBounds
                            )
                        }
                        if (!isComparing) state.textLayers.sortedBy { it.zIndex }.forEach { TextLayerPreviewItem(it, containerWidth, containerHeight) }
                        if (!isComparing) FramePreviewOverlay(state.frameData, getFramesUseCase)
                        if (!isComparing) androidx.compose.foundation.Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 0.99f }) { state.drawingData.strokes.forEach { drawStroke(it, size) }; state.drawingData.shapes.forEach { drawShape(it, size) } }
                    }
                }
            }
            if (viewModel.canUndo && !isCropMode && !isFilterMode && !isAdjustmentMode && !isEffectsMode && !isTextMode && !isBlurMode && !isFrameMode && !isDrawingMode) {
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(48.dp).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f), CircleShape).pointerInput(Unit) { detectTapGestures(onPress = { isComparing = true; tryAwaitRelease(); isComparing = false }) }, contentAlignment = Alignment.Center) { Icon(imageVector = Icons.Default.Compare, contentDescription = stringResource(R.string.editor_desc_compare), tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(24.dp)) }
            }
        }
        if (isCropMode) CropModeOverlay(cropInitialStateOverride ?: state, if (cropInitialStateOverride != null) null else effectProcessedBitmap, { viewModel.applyCrop(it); isCropMode = false; cropInitialStateOverride = null }, { isCropMode = false; cropInitialStateOverride = null })
        if (isFilterMode) FilterModeOverlay(state, effectProcessedBitmap, { t, i -> viewModel.applyFilter(t, i); isFilterMode = false }, { isFilterMode = false })
        if (isAdjustmentMode) AdjustmentModeOverlay(state, effectProcessedBitmap, { viewModel.applyAdjustments(it); isAdjustmentMode = false }, { isAdjustmentMode = false })
        if (isEffectsMode) EffectsModeOverlay(state, { t, i -> viewModel.applyEffect(t, i); isEffectsMode = false }, { isEffectsMode = false })
        if (isTextMode) TextEditorModeOverlay(state, effectProcessedBitmap, { viewModel.applyTextLayers(it); isTextMode = false }, { isTextMode = false })
        if (isFrameMode) FrameModeOverlay(state, effectProcessedBitmap, { viewModel.applyFrame(it); isFrameMode = false }, { isFrameMode = false })
        if (isBlurMode) BlurModeOverlay(state, effectProcessedBitmap, { viewModel.applyBlur(it); isBlurMode = false }, { isBlurMode = false })
        if (isDrawingMode) DrawingModeOverlay(state, effectProcessedBitmap, { viewModel.applyDrawing(it); isDrawingMode = false }, { isDrawingMode = false })
    }
}

@Composable
fun EditorActionItem(icon: ImageVector, text: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp).width(72.dp)) { Icon(imageVector = icon, contentDescription = text, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp)); Spacer(modifier = Modifier.height(6.dp)); Text(text = text, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1) }
}
