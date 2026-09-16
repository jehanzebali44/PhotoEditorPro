package com.photo.editor.presentation.screens.bgremove

import android.annotation.SuppressLint
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.photo.editor.R
import com.photo.editor.core.ui.theme.InActiveTrackColor
import com.photo.editor.core.ui.theme.ItemBackground
import com.photo.editor.core.ui.theme.PrimaryColor
import com.photo.editor.core.ui.theme.UnselectedStroke
import com.photo.editor.domain.model.BrushType
import com.photo.editor.domain.model.ColorModel
import com.photo.editor.domain.model.DrawingStroke
import com.photo.editor.domain.usecase.GetBackgroundAssetsUseCase
import com.photo.editor.presentation.mapper.toPoint
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundRemoverScreen(
    imageUri: Uri,
    onNavigateToHome: () -> Unit,
    onSave: (Uri) -> Unit,
    viewModel: BackgroundRemoverViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val backgroundAssetsUseCase = koinInject<GetBackgroundAssetsUseCase>()
    var showDiscardDialog by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isRefineMode by remember { mutableStateOf(false) }
    var isBackgroundMode by remember { mutableStateOf(false) }
    var isAdjustmentMode by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    var simulatedProcessing by remember { mutableStateOf(false) }
    var processingStep by remember { mutableIntStateOf(1) }
    var animationCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        simulatedProcessing = true
        processingStep = 1
        viewModel.loadAndProcess(context, imageUri)
        kotlinx.coroutines.delay(750.milliseconds)
        processingStep = 2
        kotlinx.coroutines.delay(750.milliseconds)
        processingStep = 3
        kotlinx.coroutines.delay(750.milliseconds)
        processingStep = 4
        kotlinx.coroutines.delay(750.milliseconds)
        animationCompleted = true
        // Wait for real processing to finish if it takes more than 3s
        while (viewModel.isProcessing) {
            kotlinx.coroutines.delay(100.milliseconds)
        }
        simulatedProcessing = false
    }

    val shouldShowOverlay = simulatedProcessing && (!animationCompleted || viewModel.isProcessing)

    val imageRect = remember(containerSize, viewModel.processedBitmap) {
        val bitmap = viewModel.processedBitmap ?: return@remember Rect.Zero
        calculateFitRect(containerSize, IntSize(bitmap.width, bitmap.height))
    }

    val backgroundImages = remember { backgroundAssetsUseCase.getImages() }
    val backgroundColors = remember { backgroundAssetsUseCase.getColors() }

    BackHandler {
        if (isRefineMode || isBackgroundMode || isAdjustmentMode) {
            isRefineMode = false
            isBackgroundMode = false
            isAdjustmentMode = false
        } else showDiscardDialog = true
    }

    LaunchedEffect(viewModel.error) {
        if (viewModel.error == "Failed to remove background") {
            Toast.makeText(context, context.getString(R.string.bg_remover_error_no_foreground), Toast.LENGTH_LONG).show()
            onNavigateToHome()
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.bg_remover_discard_title)) },
            text = { Text(stringResource(R.string.bg_remover_discard_msg)) },
            confirmButton = { TextButton(onClick = onNavigateToHome) { Text(stringResource(R.string.bg_remover_discard_btn), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false }) { Text(stringResource(R.string.btn_cancel)) } },
            containerColor = ItemBackground,
            titleContentColor = Color.White,
            textContentColor = Color.LightGray
        )
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = { 
                    val title = when {
                        shouldShowOverlay -> stringResource(R.string.bg_remover_removing)
                        isRefineMode -> stringResource(R.string.bg_remover_manual_refine)
                        isBackgroundMode -> stringResource(R.string.bg_remover_background)
                        isAdjustmentMode -> stringResource(R.string.bg_remover_adjustment)
                        else -> stringResource(R.string.bg_remover_title)
                    }

                    Text(text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor =  Color.Black),
                navigationIcon = {
                    if (!shouldShowOverlay) {
                        IconButton(onClick = { 
                            if (isRefineMode) isRefineMode = false 
                            else if (isBackgroundMode) isBackgroundMode = false 
                            else if (isAdjustmentMode) isAdjustmentMode = false
                            else showDiscardDialog = true 
                        }) { Icon(if (isRefineMode || isBackgroundMode || isAdjustmentMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back), tint = Color.White) }
                    }
                },
                actions = {
                    if (!shouldShowOverlay) {
                        if (isRefineMode) {
                            IconButton(onClick = { viewModel.undoRefine() }, enabled = viewModel.tempStrokes.isNotEmpty()) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.bg_remover_undo_stroke), tint = if (viewModel.tempStrokes.isNotEmpty()) Color.White else Color.Gray) }
                            IconButton(onClick = { viewModel.redoRefine() }, enabled = viewModel.redoTempStrokes.isNotEmpty()) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.bg_remover_redo_stroke), tint = if (viewModel.redoTempStrokes.isNotEmpty()) Color.White else Color.Gray) }
                            IconButton(onClick = { viewModel.commitRefinements(); isRefineMode = false }) { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.bg_remover_done), tint = PrimaryColor) }
                        } else if (isBackgroundMode) IconButton(onClick = { viewModel.commitBackground(); isBackgroundMode = false }) { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.bg_remover_done), tint = MaterialTheme.colorScheme.primary) }
                        else if (isAdjustmentMode) IconButton(onClick = { viewModel.commitTransform(); isAdjustmentMode = false }) { Icon(Icons.Default.Check, contentDescription = stringResource(R.string.bg_remover_done), tint = MaterialTheme.colorScheme.primary) }
                        else if (viewModel.processedBitmap != null && !viewModel.isProcessing) {
                            IconButton(onClick = { viewModel.undo() }, enabled = viewModel.canUndo()) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.btn_undo), tint = if (viewModel.canUndo()) Color.White else Color.Gray) }
                            IconButton(onClick = { viewModel.redo() }, enabled = viewModel.canRedo()) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.btn_redo), tint = if (viewModel.canRedo()) Color.White else Color.Gray) }
                            TextButton(onClick = { viewModel.saveResult(containerSize, onSave) }) { Text(stringResource(R.string.btn_save), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!shouldShowOverlay && viewModel.processedBitmap != null && !viewModel.isProcessing) {
                Surface(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).shadow(16.dp), color = ItemBackground, tonalElevation = 8.dp) {
                    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().background(ItemBackground)) {
                        if (isRefineMode) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().background(ItemBackground,
                                    RoundedCornerShape(18.dp))
                                    .border(1.dp,UnselectedStroke, RoundedCornerShape(18.dp)), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    RefineToolChip(
                                        selected = !viewModel.isRestoreMode,
                                        onClick = { viewModel.isRestoreMode = false },
                                        label = stringResource(R.string.bg_remover_erase),
                                        icon = R.drawable.ic_bg_remove_erase,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RefineToolChip(
                                        selected = viewModel.isRestoreMode,
                                        onClick = { viewModel.isRestoreMode = true },
                                        label = stringResource(R.string.bg_remover_restore),
                                        icon = R.drawable.ic_bg_remove_restore,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(20.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_bg_remover_brush),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.bg_remover_brush_size),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    val percentage = ((viewModel.brushSize - 0.01f) / (0.2f - 0.01f) * 100).toInt()
                                    Text(
                                        text = "$percentage%",
                                        color = PrimaryColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    StepperControl(
                                        onDecrease = { viewModel.brushSize = (viewModel.brushSize - 0.01f).coerceAtLeast(0.01f) },
                                        onIncrease = { viewModel.brushSize = (viewModel.brushSize + 0.01f).coerceAtMost(0.2f) }
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))

                                Slider(
                                    value = viewModel.brushSize,
                                    onValueChange = { viewModel.brushSize = it },
                                    valueRange = 0.01f..0.2f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp),

                                    thumb = {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(PrimaryColor)
                                        )
                                    },

                                    track = { sliderState ->
                                        val fraction =
                                            (sliderState.value - sliderState.valueRange.start) /
                                                    (sliderState.valueRange.endInclusive - sliderState.valueRange.start)

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(fraction.coerceAtLeast(0.001f))
                                                    .fillMaxHeight()
                                                    .background(PrimaryColor)
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .weight((1f - fraction).coerceAtLeast(0.001f))
                                                    .fillMaxHeight()
                                                    .background(InActiveTrackColor)
                                            )
                                        }
                                    }
                                )
                            }
                        } else if (isBackgroundMode) {
                            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                                TabRow(
                                    selectedTabIndex = selectedTab,
                                    containerColor = Color.Transparent,
                                    contentColor = PrimaryColor,
                                    indicator = { tabPositions ->
                                        if (selectedTab < tabPositions.size) {
                                            TabRowDefaults.SecondaryIndicator(
                                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                                color = PrimaryColor,
                                                height = 2.dp
                                            )
                                        }
                                    },
                                    divider = {}
                                ) {
                                    Tab(
                                        selected = selectedTab == 0,
                                        onClick = { selectedTab = 0 }
                                    ) {
                                        Text(
                                            stringResource(R.string.bg_remover_colors),
                                            modifier = Modifier.padding(12.dp),
                                            color = if (selectedTab == 0) Color.White else Color.Gray,
                                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Tab(
                                        selected = selectedTab == 1,
                                        onClick = { selectedTab = 1 }
                                    ) {
                                        Text(
                                            stringResource(R.string.bg_remover_images),
                                            modifier = Modifier.padding(12.dp),
                                            color = if (selectedTab == 1) Color.White else Color.Gray,
                                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))

                                val itemShape = RoundedCornerShape(12.dp)
                                val itemWidth = 50.dp
                                val itemHeight = 60.dp

                                if (selectedTab == 0) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth()
                                            ,
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        item {
                                            Box(
                                                modifier = Modifier.width(itemWidth).height(itemHeight).clip(itemShape)
                                                    .border(1.dp, if (viewModel.bgType == BackgroundType.None) PrimaryColor else Color.Transparent, itemShape)
                                                    .clickable { viewModel.setNoBackground() }
                                            ) {
                                                CheckeredBackground(modifier = Modifier.fillMaxSize())
                                            }
                                        }
                                        items(backgroundColors) { color ->
                                            Box(
                                                modifier = Modifier.width(itemWidth).height(itemHeight).clip(itemShape)
                                                    .background(color)
                                                    .border(1.dp, if (viewModel.bgType == BackgroundType.Color && viewModel.bgColor == color) PrimaryColor else Color.Transparent, itemShape)
                                                    .clickable { viewModel.setBackgroundColor(color) }
                                            )
                                        }
                                    }
                                } else {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        item {
                                            Box(
                                                modifier = Modifier.width(itemWidth).height(itemHeight).clip(itemShape)
                                                    .border(2.dp, if (viewModel.bgType == BackgroundType.None) PrimaryColor else Color.Transparent, itemShape)
                                                    .clickable { viewModel.setNoBackground() }
                                            ) {
                                                CheckeredBackground(modifier = Modifier.fillMaxSize())
                                            }
                                        }
                                        items(backgroundImages) { url ->
                                            AsyncImage(
                                                model = url,
                                                contentDescription = null,
                                                modifier = Modifier.width(itemWidth).height(itemHeight).clip(itemShape)
                                                    .border(2.dp, if (viewModel.bgType == BackgroundType.Image && viewModel.bgImageUrl == url) PrimaryColor else Color.Transparent, itemShape)
                                                    .clickable { viewModel.setBackgroundImage(context, url) },
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        } else if (isAdjustmentMode) {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.OpenWith, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp)); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.bg_remover_adjustment_hint), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium) } }
                        } else {

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(20.dp).background(ItemBackground,
                                    RoundedCornerShape(18.dp))
                                    .border(1.dp, UnselectedStroke, RoundedCornerShape(16.dp)),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MainToolButton(
                                    label = stringResource(R.string.bg_remover_refine),
                                    icon = R.drawable.ic_bg_remover_refine,
                                    selected = isRefineMode,
                                    onClick = { viewModel.enterRefineMode(); isRefineMode = true },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(16.dp))
                                MainToolButton(
                                    label = stringResource(R.string.bg_remover_background),
                                    icon = R.drawable.ic_bg_remover_background,
                                    selected = isBackgroundMode,
                                    onClick = { isBackgroundMode = true },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(16.dp))
                                MainToolButton(
                                    label = stringResource(R.string.bg_remover_adjustment),
                                    icon = R.drawable.ic_bg_remover_adjust,
                                    selected = isAdjustmentMode,
                                    onClick = { isAdjustmentMode = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (shouldShowOverlay) {
                val infiniteTransition = rememberInfiniteTransition(label = "scanning")
                val scanProgress by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scanLine"
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.bg_remover_wait_desc),
                        color = Color.Gray,
                        fontSize = 14.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .aspectRatio(1f)
                                .background(Color(0xFF0F0F0F))
                        ) {
                            val displayBitmap = viewModel.processedBitmap ?: viewModel.originalBitmap
                            displayBitmap?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cornerLength = 20.dp.toPx()
                                val strokeWidth = 3.dp.toPx()
                                val color = PrimaryColor
                                
                                // Top-left
                                drawLine(color, Offset(0f, 0f), Offset(cornerLength, 0f), strokeWidth)
                                drawLine(color, Offset(0f, 0f), Offset(0f, cornerLength), strokeWidth)
                                
                                // Top-right
                                drawLine(color, Offset(size.width, 0f), Offset(size.width - cornerLength, 0f), strokeWidth)
                                drawLine(color, Offset(size.width, 0f), Offset(size.width, cornerLength), strokeWidth)
                                
                                // Bottom-left
                                drawLine(color, Offset(0f, size.height), Offset(cornerLength, size.height), strokeWidth)
                                drawLine(color, Offset(0f, size.height), Offset(0f, size.height - cornerLength), strokeWidth)
                                
                                // Bottom-right
                                drawLine(color, Offset(size.width, size.height), Offset(size.width - cornerLength, size.height), strokeWidth)
                                drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - cornerLength), strokeWidth)
                                
                                // Scanning line
                                val y = size.height * scanProgress
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, PrimaryColor.copy(alpha = 0.4f), Color.Transparent)
                                    ),
                                    topLeft = Offset(0f, y - 25.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(size.width, 50.dp.toPx())
                                )
                                drawLine(
                                    color = PrimaryColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        StepItem(1, processingStep, stringResource(R.string.bg_remover_step_analyzing))
                        StepItem(2, processingStep, stringResource(R.string.bg_remover_step_detecting))
                        StepItem(3, processingStep, stringResource(R.string.bg_remover_step_removing))
                        StepItem(4, processingStep, stringResource(R.string.bg_remover_step_finalizing))
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = onNavigateToHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_cancel),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            } else if (viewModel.isProcessing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp); Spacer(modifier = Modifier.height(16.dp)); Text(stringResource(R.string.bg_remover_processing), color = Color.White, fontWeight = FontWeight.Medium) }
            }
            else if (viewModel.error != null && viewModel.error != "Failed to remove background") { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Error: ${viewModel.error}", color = Color.Red); Spacer(modifier = Modifier.height(16.dp)); Button(onClick = { viewModel.loadAndProcess(context, imageUri) }) { Text(stringResource(R.string.bg_remover_retry)) } } }
            else {
                val processedBitmap = viewModel.processedBitmap
                val originalBitmap = viewModel.originalBitmap
                val displayBitmap = processedBitmap ?: originalBitmap
                displayBitmap?.let { bitmap ->
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp).onGloballyPositioned { containerSize = it.size }) {
                        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))) {
                            when (viewModel.bgType) {
                                BackgroundType.Color -> viewModel.bgColor?.let { Box(modifier = Modifier.fillMaxSize().background(it)) }
                                BackgroundType.Image -> viewModel.bgBitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                                BackgroundType.None -> CheckeredBackground(modifier = Modifier.fillMaxSize())
                            }
                            if (viewModel.isBgLoading) {
                                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = PrimaryColor, modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                        Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = viewModel.cutoutScale; scaleY = viewModel.cutoutScale; translationX = viewModel.cutoutOffset.x * containerSize.width; translationY = viewModel.cutoutOffset.y * containerSize.height; compositingStrategy = CompositingStrategy.Offscreen }
                            .pointerInput(isAdjustmentMode, containerSize, imageRect) { if (!isAdjustmentMode || containerSize == IntSize.Zero || imageRect == Rect.Zero) return@pointerInput; detectTransformGestures { _, pan, zoom, _ -> val newScale = (viewModel.cutoutScale * zoom).coerceIn(0.1f, 5f); val scaledWidth = imageRect.width * newScale; val scaledHeight = imageRect.height * newScale; val limitX = Math.abs(containerSize.width - scaledWidth) / 2f / containerSize.width; val limitY = Math.abs(containerSize.height - scaledHeight) / 2f / containerSize.height; val newOffsetX = (viewModel.cutoutOffset.x + (pan.x / containerSize.width)).coerceIn(-limitX, limitX); val newOffsetY = (viewModel.cutoutOffset.y + (pan.y / containerSize.height)).coerceIn(-limitY, limitY); viewModel.updateCutoutTransform(Offset(newOffsetX, newOffsetY), newScale) } }
                            .pointerInput(isRefineMode, viewModel.isBrushEnabled, imageRect) { if (!isRefineMode || !viewModel.isBrushEnabled || imageRect == Rect.Zero) return@pointerInput; detectDragGestures(onDragStart = { offset -> val nx = (offset.x - imageRect.left) / imageRect.width; val ny = (offset.y - imageRect.top) / imageRect.height; viewModel.startStroke(Offset(nx, ny)) }, onDrag = { change, _ -> val nx = (change.position.x - imageRect.left) / imageRect.width; val ny = (change.position.y - imageRect.top) / imageRect.height; viewModel.updateStroke(Offset(nx, ny)) }, onDragEnd = { viewModel.endStroke() }) }
                        ) {
                            Image(bitmap = bitmap.asImageBitmap(), contentDescription = stringResource(R.string.home_tool_bg_remover), modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                            val shaderBrush = remember(originalBitmap, imageRect) { originalBitmap?.let { b -> if (imageRect == Rect.Zero) return@remember null; val shader = android.graphics.BitmapShader(b, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP); val matrix = android.graphics.Matrix(); matrix.postScale(imageRect.width / b.width, imageRect.height / b.height); matrix.postTranslate(imageRect.left, imageRect.top); shader.setLocalMatrix(matrix); ShaderBrush(shader) } }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (imageRect == Rect.Zero) return@Canvas
                                val currentStrokes = if (isRefineMode) viewModel.tempStrokes else viewModel.strokes
                                currentStrokes.forEach { stroke -> drawCustomStroke(stroke, imageRect, shaderBrush) }
                                if (viewModel.currentStrokePoints.isNotEmpty()) {
                                    val currentStroke = DrawingStroke(points = viewModel.currentStrokePoints.map { it.toPoint() }, brushType = if (viewModel.isRestoreMode) BrushType.Restore else BrushType.Eraser, color = ColorModel.Transparent, size = viewModel.brushSize, opacity = 1f)
                                    drawCustomStroke(currentStroke, imageRect, shaderBrush)
                                }
                            }
                        }

                        // Comparison Button (Bottom-right of image)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .size(40.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .clickable { /* Compare logic if needed */ },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterCenterFocus, // Looks like the icon in image
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckeredBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val checkSize = 10.dp.toPx()
        val columns = (size.width / checkSize).toInt() + 1
        val rows = (size.height / checkSize).toInt() + 1
        for (i in 0 until columns) {
            for (j in 0 until rows) {
                val color = if ((i + j) % 2 == 0) Color.White else Color.LightGray
                drawRect(
                    color = color,
                    topLeft = Offset(i * checkSize, j * checkSize),
                    size = androidx.compose.ui.geometry.Size(checkSize, checkSize)
                )
            }
        }
    }
}

@Composable
private fun RefineToolChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    icon: Int,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (selected) PrimaryColor else Color.Transparent
    val contentColor = Color.White
    
    Surface(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        color = backgroundColor,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StepperControl(
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier
            .background(ItemBackground, RoundedCornerShape(8.dp))
            .border(1.dp, UnselectedStroke, RoundedCornerShape(8.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDecrease, modifier = Modifier.width(36.dp).height(28.dp)) {
            Icon(imageVector = Icons.Default.Remove, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
        Box(modifier = Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.1f)))
        IconButton(onClick = onIncrease, modifier = Modifier.width(36.dp).height(28.dp)) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun MainToolButton(
    label: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) PrimaryColor else Color.Transparent
    
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (selected) PrimaryColor else Color.White,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = if (selected) PrimaryColor else Color.White,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

private fun calculateFitRect(containerSize: IntSize, bitmapSize: IntSize): Rect {
    if (containerSize.width == 0 || containerSize.height == 0) return Rect.Zero
    val containerRatio = containerSize.width.toFloat() / containerSize.height
    val bitmapRatio = bitmapSize.width.toFloat() / bitmapSize.height
    return if (containerRatio > bitmapRatio) { val newWidth = containerSize.height * bitmapRatio; val xOffset = (containerSize.width - newWidth) / 2; Rect(xOffset, 0f, xOffset + newWidth, containerSize.height.toFloat()) }
    else { val newHeight = containerSize.width / bitmapRatio; val yOffset = (containerSize.height - newHeight) / 2; Rect(0f, yOffset, containerSize.width.toFloat(), yOffset + newHeight) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCustomStroke(stroke: DrawingStroke, imageRect: Rect, shaderBrush: ShaderBrush?) {
    if (stroke.points.isEmpty()) return
    val path = Path()
    path.moveTo(stroke.points[0].x * imageRect.width + imageRect.left, stroke.points[0].y * imageRect.height + imageRect.top)
    for (i in 1 until stroke.points.size) path.lineTo(stroke.points[i].x * imageRect.width + imageRect.left, stroke.points[i].y * imageRect.height + imageRect.top)
    val strokeWidth = stroke.size * imageRect.width
    if (stroke.brushType == BrushType.Restore && shaderBrush != null) drawPath(path = path, brush = shaderBrush, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    else if (stroke.brushType == BrushType.Eraser) drawPath(path = path, color = Color.Transparent, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
}

@Composable
private fun StepItem(stepNumber: Int, currentStep: Int, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            stepNumber < currentStep -> {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(PrimaryColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            stepNumber == currentStep -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = PrimaryColor
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(1.5.dp, Color.Gray.copy(alpha = 0.6f), CircleShape)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = label, color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Normal)
            }
        }
    }
}
