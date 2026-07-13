package com.photo.editor.presentation.bgremove

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.photo.editor.data.models.BrushType
import com.photo.editor.data.models.DrawingStroke
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundRemoverScreen(
    imageUri: Uri,
    onNavigateToHome: () -> Unit,
    onSave: (Uri) -> Unit,
    viewModel: BackgroundRemoverViewModel = koinViewModel()
) {
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isRefineMode by remember { mutableStateOf(false) }
    var isBackgroundMode by remember { mutableStateOf(false) }
    var isAdjustmentMode by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Color, 1: Image

    val imageRect = remember(containerSize, viewModel.processedBitmap) {
        val bitmap = viewModel.processedBitmap ?: return@remember Rect.Zero
        calculateFitRect(containerSize, IntSize(bitmap.width, bitmap.height))
    }

    val backgroundImages = remember {
        listOf(
            "https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=800&q=60",
            "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?auto=format&fit=crop&w=800&q=60",
            "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&w=800&q=60",
            "https://images.unsplash.com/photo-1501785888041-af3ef285b470?auto=format&fit=crop&w=800&q=60",
            "https://images.unsplash.com/photo-1472214103451-9374bd1c798e?auto=format&fit=crop&w=800&q=60",
            "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=800&q=60",
            "https://images.unsplash.com/photo-1502082553048-f009c37129b9?auto=format&fit=crop&w=800&q=60"
        )
    }

    val backgroundColors = remember {
        listOf(
            Color.White, Color.Black, Color.Red, Color.Green, Color.Blue, 
            Color.Yellow, Color.Cyan, Color.Magenta, Color.DarkGray, Color(0xFFF44336),
            Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF673AB7), Color(0xFF3F51B5),
            Color(0xFF2196F3), Color(0xFF03A9F4), Color(0xFF00BCD4), Color(0xFF009688),
            Color(0xFF4CAF50), Color(0xFF8BC34A), Color(0xFFCDDC39), Color(0xFFFFEB3B),
            Color(0xFFFFC107), Color(0xFFFF9800), Color(0xFFFF5722), Color(0xFF795548)
        )
    }

    BackHandler {
        if (isRefineMode || isBackgroundMode || isAdjustmentMode) {
            isRefineMode = false
            isBackgroundMode = false
            isAdjustmentMode = false
        } else {
            showDiscardDialog = true
        }
    }

    LaunchedEffect(imageUri) {
        viewModel.loadAndProcess(context, imageUri)
    }

    LaunchedEffect(viewModel.error) {
        if (viewModel.error == "Failed to remove background") {
            Toast.makeText(context, "No foreground detected: Background could not be removed", Toast.LENGTH_LONG).show()
            onNavigateToHome()
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Are you sure you want to discard your changes?") },
            confirmButton = {
                TextButton(onClick = onNavigateToHome) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Cancel")
                }
            },
            containerColor = Color(0xFF1E1E1E),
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
                        isRefineMode -> "Manual Refine"
                        isBackgroundMode -> "Background"
                        isAdjustmentMode -> "Adjustment"
                        else -> "Bg Remove"
                    }
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold) 
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF121212)),
                navigationIcon = {
                    IconButton(onClick = { 
                        if (isRefineMode) isRefineMode = false 
                        else if (isBackgroundMode) isBackgroundMode = false 
                        else if (isAdjustmentMode) isAdjustmentMode = false
                        else showDiscardDialog = true 
                    }) {
                        Icon(
                            if (isRefineMode || isBackgroundMode || isAdjustmentMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Back", 
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (isRefineMode) {
                        IconButton(onClick = { 
                            viewModel.commitRefinements()
                            isRefineMode = false 
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else if (isBackgroundMode) {
                        IconButton(onClick = { 
                            viewModel.commitBackground()
                            isBackgroundMode = false 
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else if (isAdjustmentMode) {
                        IconButton(onClick = { 
                            viewModel.commitTransform()
                            isAdjustmentMode = false 
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else if (viewModel.processedBitmap != null && !viewModel.isProcessing) {
                        IconButton(onClick = { viewModel.undo() }, enabled = viewModel.canUndo()) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (viewModel.canUndo()) Color.White else Color.Gray)
                        }
                        IconButton(onClick = { viewModel.redo() }, enabled = viewModel.canRedo()) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (viewModel.canRedo()) Color.White else Color.Gray)
                        }
                        TextButton(onClick = {
                            viewModel.saveResult(containerSize, onSave)
                        }) {
                            Text("Save", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (viewModel.processedBitmap != null && !viewModel.isProcessing) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .shadow(16.dp),
                    color = Color(0xFF1A1A1A),
                    tonalElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        if (isRefineMode) {
                            // Refinement Toolbar
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.undoRefine() },
                                            enabled = viewModel.tempStrokes.isNotEmpty()
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Undo,
                                                contentDescription = "Undo Stroke",
                                                tint = if (viewModel.tempStrokes.isNotEmpty()) Color.White else Color.Gray,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.redoRefine() },
                                            enabled = viewModel.redoTempStrokes.isNotEmpty()
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Redo,
                                                contentDescription = "Redo Stroke",
                                                tint = if (viewModel.redoTempStrokes.isNotEmpty()) Color.White else Color.Gray,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ToolToggleChip(
                                            selected = viewModel.isBrushEnabled && !viewModel.isRestoreMode,
                                            onClick = { 
                                                viewModel.isBrushEnabled = true
                                                viewModel.isRestoreMode = false
                                            },
                                            label = "Eraser",
                                            icon = Icons.Default.AutoFixNormal
                                        )

                                        Spacer(Modifier.width(12.dp))

                                        ToolToggleChip(
                                            selected = viewModel.isBrushEnabled && viewModel.isRestoreMode,
                                            onClick = { 
                                                viewModel.isBrushEnabled = true
                                                viewModel.isRestoreMode = true
                                            },
                                            label = "Restore",
                                            icon = Icons.Default.Brush
                                        )
                                    }
                                    
                                    // Empty spacer to balance the layout if needed, or keep it as is
                                    Spacer(Modifier.width(40.dp))
                                }
                                
                                if (viewModel.isBrushEnabled) {
                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Size", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.width(12.dp))
                                        Slider(
                                            value = viewModel.brushSize,
                                            onValueChange = { viewModel.brushSize = it },
                                            valueRange = 0.01f..0.2f,
                                            modifier = Modifier.weight(1f),
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                                            )
                                        )
                                    }
                                }
                            }
                        } else if (isBackgroundMode) {
                            // Background Toolbar
                            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                                TabRow(
                                    selectedTabIndex = selectedTab,
                                    containerColor = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    indicator = { tabPositions ->
                                        if (selectedTab < tabPositions.size) {
                                            TabRowDefaults.SecondaryIndicator(
                                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                                color = MaterialTheme.colorScheme.primary,
                                                height = 3.dp
                                            )
                                        }
                                    },
                                    divider = {}
                                ) {
                                    Tab(
                                        selected = selectedTab == 0, 
                                        onClick = { selectedTab = 0 },
                                        selectedContentColor = MaterialTheme.colorScheme.primary,
                                        unselectedContentColor = Color.Gray
                                    ) {
                                        Text("Colors", modifier = Modifier.padding(12.dp), fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal)
                                    }
                                    Tab(
                                        selected = selectedTab == 1, 
                                        onClick = { selectedTab = 1 },
                                        selectedContentColor = MaterialTheme.colorScheme.primary,
                                        unselectedContentColor = Color.Gray
                                    ) {
                                        Text("Images", modifier = Modifier.padding(12.dp), fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                if (selectedTab == 0) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        item {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.1f))
                                                    .border(2.dp, if (viewModel.bgType == BackgroundType.None) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                                                    .clickable { viewModel.setNoBackground() },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "None", tint = Color.White, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        items(backgroundColors) { color ->
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .border(2.dp, if (viewModel.bgType == BackgroundType.Color && viewModel.bgColor == color) Color.White else Color.Transparent, CircleShape)
                                                    .clickable { viewModel.setBackgroundColor(color) }
                                                    .shadow(if (viewModel.bgType == BackgroundType.Color && viewModel.bgColor == color) 4.dp else 0.dp, CircleShape)
                                            )
                                        }
                                    }
                                } else {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(backgroundImages) { url ->
                                            AsyncImage(
                                                model = url,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(64.dp, 84.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(2.dp, if (viewModel.bgType == BackgroundType.Image && viewModel.bgImageUrl == url) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(12.dp))
                                                    .clickable { viewModel.setBackgroundImage(context, url) },
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        } else if (isAdjustmentMode) {
                            // Adjustment Toolbar info
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp), 
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.OpenWith, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Pinch to Resize • Drag to Reposition", 
                                        color = Color.White, 
                                        fontSize = 13.sp, 
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        } else {
                            // Main Toolbar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MainToolButton(
                                    label = "Refine",
                                    icon = Icons.Default.AutoFixNormal,
                                    onClick = { 
                                        viewModel.enterRefineMode()
                                        isRefineMode = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                
                                Spacer(Modifier.width(16.dp))

                                MainToolButton(
                                    label = "Background",
                                    icon = Icons.Default.Image,
                                    onClick = { 
                                        isBackgroundMode = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(Modifier.width(16.dp))

                                MainToolButton(
                                    label = "Adjustment",
                                    icon = Icons.Default.OpenWith,
                                    onClick = { 
                                        isAdjustmentMode = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            if (viewModel.isProcessing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Processing...", color = Color.White, fontWeight = FontWeight.Medium)
                }
            } else if (viewModel.error != null && viewModel.error != "Failed to remove background") {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Error: ${viewModel.error}", color = Color.Red)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.loadAndProcess(context, imageUri) }) {
                        Text("Retry")
                    }
                }
            } else {
                val processedBitmap = viewModel.processedBitmap
                val originalBitmap = viewModel.originalBitmap
                val displayBitmap = processedBitmap ?: originalBitmap

                displayBitmap?.let { bitmap ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .onGloballyPositioned { containerSize = it.size }
                    ) {
                        // Background Layer
                        Box(modifier = Modifier.fillMaxSize().clip(RectangleShape)) {
                            when (viewModel.bgType) {
                                BackgroundType.Color -> {
                                    viewModel.bgColor?.let { Box(modifier = Modifier.fillMaxSize().background(it)) }
                                }
                                BackgroundType.Image -> {
                                    viewModel.bgBitmap?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.FillBounds
                                        )
                                    }
                                }
                                BackgroundType.None -> {
                                    // Checkerboard-like background to visualize transparency
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.DarkGray)
                                    )
                                }
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = viewModel.cutoutScale
                                    scaleY = viewModel.cutoutScale
                                    translationX = viewModel.cutoutOffset.x * containerSize.width
                                    translationY = viewModel.cutoutOffset.y * containerSize.height
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .pointerInput(isAdjustmentMode, containerSize, imageRect) {
                                    if (!isAdjustmentMode || containerSize == IntSize.Zero || imageRect == Rect.Zero) return@pointerInput
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (viewModel.cutoutScale * zoom).coerceIn(0.1f, 5f)
                                        
                                        val scaledWidth = imageRect.width * newScale
                                        val scaledHeight = imageRect.height * newScale
                                        
                                        val limitX = Math.abs(containerSize.width - scaledWidth) / 2f / containerSize.width
                                        val limitY = Math.abs(containerSize.height - scaledHeight) / 2f / containerSize.height
                                        
                                        val newOffsetX = (viewModel.cutoutOffset.x + (pan.x / containerSize.width)).coerceIn(-limitX, limitX)
                                        val newOffsetY = (viewModel.cutoutOffset.y + (pan.y / containerSize.height)).coerceIn(-limitY, limitY)
                                        
                                        viewModel.updateCutoutTransform(Offset(newOffsetX, newOffsetY), newScale)
                                    }
                                }
                                .pointerInput(isRefineMode, viewModel.isBrushEnabled, imageRect) {
                                    if (!isRefineMode || !viewModel.isBrushEnabled || imageRect == Rect.Zero) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val normalizedX = (offset.x - imageRect.left) / imageRect.width
                                            val normalizedY = (offset.y - imageRect.top) / imageRect.height
                                            viewModel.startStroke(Offset(normalizedX, normalizedY))
                                        },
                                        onDrag = { change, _ ->
                                            val normalizedX = (change.position.x - imageRect.left) / imageRect.width
                                            val normalizedY = (change.position.y - imageRect.top) / imageRect.height
                                            viewModel.updateStroke(Offset(normalizedX, normalizedY))
                                        },
                                        onDragEnd = { viewModel.endStroke() }
                                    )
                                }
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Processed Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )

                            val shaderBrush = remember(originalBitmap, imageRect) {
                                originalBitmap?.let { b ->
                                    if (imageRect == Rect.Zero) return@remember null
                                    val shader = android.graphics.BitmapShader(
                                        b,
                                        android.graphics.Shader.TileMode.CLAMP,
                                        android.graphics.Shader.TileMode.CLAMP
                                    )
                                    val matrix = android.graphics.Matrix()
                                    matrix.postScale(imageRect.width / b.width, imageRect.height / b.height)
                                    matrix.postTranslate(imageRect.left, imageRect.top)
                                    shader.setLocalMatrix(matrix)
                                    ShaderBrush(shader)
                                }
                            }

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (imageRect == Rect.Zero) return@Canvas
                                
                                val currentStrokes = if (isRefineMode) viewModel.tempStrokes else viewModel.strokes
                                
                                currentStrokes.forEach { stroke ->
                                    drawCustomStroke(stroke, imageRect, shaderBrush)
                                }
                                
                                if (viewModel.currentStrokePoints.isNotEmpty()) {
                                    val currentStroke = DrawingStroke(
                                        points = viewModel.currentStrokePoints.toList(),
                                        brushType = if (viewModel.isRestoreMode) BrushType.Restore else BrushType.Eraser,
                                        color = Color.Transparent,
                                        size = viewModel.brushSize,
                                        opacity = 1f
                                    )
                                    drawCustomStroke(currentStroke, imageRect, shaderBrush)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolToggleChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    icon: ImageVector
) {
    val backgroundColor = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.05f)
    val contentColor = if (selected) Color.Black else Color.White
    
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = backgroundColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = contentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MainToolButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

private fun calculateFitRect(containerSize: IntSize, bitmapSize: IntSize): Rect {
    if (containerSize.width == 0 || containerSize.height == 0) return Rect.Zero
    
    val containerAspectRatio = containerSize.width.toFloat() / containerSize.height
    val bitmapAspectRatio = bitmapSize.width.toFloat() / bitmapSize.height

    return if (containerAspectRatio > bitmapAspectRatio) {
        val newWidth = containerSize.height * bitmapAspectRatio
        val xOffset = (containerSize.width - newWidth) / 2
        Rect(xOffset, 0f, xOffset + newWidth, containerSize.height.toFloat())
    } else {
        val newHeight = containerSize.width / bitmapAspectRatio
        val yOffset = (containerSize.height - newHeight) / 2
        Rect(0f, yOffset, containerSize.width.toFloat(), yOffset + newHeight)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCustomStroke(
    stroke: DrawingStroke,
    imageRect: Rect,
    shaderBrush: ShaderBrush?
) {
    if (stroke.points.isEmpty()) return
    val path = Path()
    path.moveTo(
        stroke.points[0].x * imageRect.width + imageRect.left,
        stroke.points[0].y * imageRect.height + imageRect.top
    )
    for (i in 1 until stroke.points.size) {
        path.lineTo(
            stroke.points[i].x * imageRect.width + imageRect.left,
            stroke.points[i].y * imageRect.height + imageRect.top
        )
    }

    val strokeWidth = stroke.size * imageRect.width

    if (stroke.brushType == BrushType.Restore && shaderBrush != null) {
        drawPath(
            path = path,
            brush = shaderBrush,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    } else if (stroke.brushType == BrushType.Eraser) {
        drawPath(
            path = path,
            color = Color.Transparent,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            blendMode = BlendMode.Clear
        )
    }
}
