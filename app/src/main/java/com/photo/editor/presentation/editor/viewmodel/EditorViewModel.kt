package com.photo.editor.presentation.editor.viewmodel

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.R
import com.photo.editor.core.processor.AdjustmentProcessor
import com.photo.editor.core.processor.FilterProcessor
import com.photo.editor.core.repository.CreationsRepository
import com.photo.editor.data.models.DrawingData
import com.photo.editor.data.models.FrameData
import com.photo.editor.data.models.TextLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FilterCategory(@StringRes val displayNameRes: Int) {
    Trending(R.string.filter_cat_trending),
    Classic(R.string.filter_cat_classic),
    Hot(R.string.filter_cat_hot),
    CleanHue(R.string.filter_cat_clean_hue),
    CCD(R.string.filter_cat_ccd),
    Cinema(R.string.filter_cat_cinema),
    Aesthetic(R.string.filter_cat_aesthetic),
    Food(R.string.filter_cat_food),
    Vintage(R.string.filter_cat_vintage),
    BW(R.string.filter_cat_bw),
    Color(R.string.filter_cat_color)
}

enum class FilterType(val category: FilterCategory, @StringRes val displayNameRes: Int = 0, val hardcodedName: String? = null) {
    Original(FilterCategory.Classic, R.string.filter_original),

    // Trending Category
    Vivid(FilterCategory.Trending, R.string.filter_vivid),
    HDR_1(FilterCategory.Trending, hardcodedName = "HDR-1"),
    HDR_2(FilterCategory.Trending, hardcodedName = "HDR-2"),
    HDR_3(FilterCategory.Trending, hardcodedName = "HDR-3"),
    Cine_1(FilterCategory.Trending, hardcodedName = "Cine-1"),
    Cine_5(FilterCategory.Trending, hardcodedName = "Cine-5"),
    Story(FilterCategory.Trending, R.string.filter_story),
    Aest_5(FilterCategory.Trending, hardcodedName = "Aest-5"),
    Lomo(FilterCategory.Trending, hardcodedName = "Lomo"),

    // Hot Category
    Bright(FilterCategory.Hot, R.string.filter_bright),
    Natural(FilterCategory.Hot, R.string.filter_natural),
    TR_3(FilterCategory.Hot, hardcodedName = "TR-3"),
    Warm(FilterCategory.Hot, R.string.filter_warm),
    Dark(FilterCategory.Hot, R.string.filter_dark),
    Dew(FilterCategory.Hot, R.string.filter_dew),
    Vi_1(FilterCategory.Hot, hardcodedName = "Vi-1"),
    Ginkgo(FilterCategory.Hot, R.string.filter_ginkgo),
    Antique(FilterCategory.Hot, R.string.filter_antique),
    Mi_6(FilterCategory.Hot, hardcodedName = "Mi-6"),
    Latte(FilterCategory.Hot, R.string.filter_latte),
    Circus(FilterCategory.Hot, R.string.filter_circus),
    Gold(FilterCategory.Hot, R.string.filter_gold),
    Memo(FilterCategory.Hot, R.string.filter_memo),
    Dream(FilterCategory.Hot, R.string.filter_dream),
    Cocoa(FilterCategory.Hot, R.string.filter_cocoa),
    Harvest(FilterCategory.Hot, R.string.filter_harvest),
    Pink(FilterCategory.Hot, R.string.filter_pink),
    K_2(FilterCategory.Hot, hardcodedName = "k-2"),
    Time(FilterCategory.Hot, R.string.filter_time),
    Grape(FilterCategory.Hot, R.string.filter_grape),

    // Clean Hue
    CL_1(FilterCategory.CleanHue, hardcodedName = "CL-1"),
    CL_2(FilterCategory.CleanHue, hardcodedName = "CL-2"),
    CL_3(FilterCategory.CleanHue, hardcodedName = "CL-3"),
    CL_4(FilterCategory.CleanHue, hardcodedName = "CL-4"),
    CL_5(FilterCategory.CleanHue, hardcodedName = "CL-5"),

    // CCD
    CCD_1(FilterCategory.CCD, hardcodedName = "CCD-1"),
    CCD_2(FilterCategory.CCD, hardcodedName = "CCD-2"),
    CCD_3(FilterCategory.CCD, hardcodedName = "CCD-3"),
    CCD_4(FilterCategory.CCD, hardcodedName = "CCD-4"),
    CCD_5(FilterCategory.CCD, hardcodedName = "CCD-5"),
    CCD_6(FilterCategory.CCD, hardcodedName = "CCD-6"),
    CCD_7(FilterCategory.CCD, hardcodedName = "CCD-7"),

    // Cinema
    Cine_2(FilterCategory.Cinema, hardcodedName = "Cine-2"),
    Cine_3(FilterCategory.Cinema, hardcodedName = "Cine-3"),
    Cine_4(FilterCategory.Cinema, hardcodedName = "Cine-4"),

    // Aesthetic
    Aest_1(FilterCategory.Aesthetic, hardcodedName = "Aest-1"),
    Aest_2(FilterCategory.Aesthetic, hardcodedName = "Aest-2"),
    Aest_3(FilterCategory.Aesthetic, hardcodedName = "Aest-3"),
    Aest_4(FilterCategory.Aesthetic, hardcodedName = "Aest-4"),

    // Food
    Food_1(FilterCategory.Food, hardcodedName = "Food-1"),
    Food_2(FilterCategory.Food, hardcodedName = "Food-2"),
    Food_3(FilterCategory.Food, hardcodedName = "Food-3"),

    // Classic
    HighContrast(FilterCategory.Classic, R.string.filter_high_contrast),
    Soft(FilterCategory.Classic, R.string.filter_soft),

    // Color
    Cool(FilterCategory.Color, R.string.filter_cool),
    Cold(FilterCategory.Color, R.string.filter_cold),
    Cyan(FilterCategory.Color, R.string.filter_cyan),
    Magenta(FilterCategory.Color, R.string.filter_magenta),
    Yellow(FilterCategory.Color, R.string.filter_yellow),
    Green(FilterCategory.Color, R.string.filter_green),
    Red(FilterCategory.Color, R.string.filter_red),
    Blue(FilterCategory.Color, R.string.filter_blue),

    // Vintage
    Vintage(FilterCategory.Vintage, R.string.filter_vintage),
    Sepia(FilterCategory.Vintage, R.string.filter_sepia),
    Fade(FilterCategory.Vintage, R.string.filter_fade),
    Film(FilterCategory.Vintage, R.string.filter_film),
    Retro(FilterCategory.Vintage, R.string.filter_retro),
    Urban(FilterCategory.Vintage, R.string.filter_urban),
    Technicolor(FilterCategory.Vintage, R.string.filter_technicolor),
    VI_2(FilterCategory.Vintage, hardcodedName = "VI-2"),
    VI_3(FilterCategory.Vintage, hardcodedName = "VI-3"),
    VI_4(FilterCategory.Vintage, hardcodedName = "VI-4"),
    VI_5(FilterCategory.Vintage, hardcodedName = "VI-5"),
    VI_6(FilterCategory.Vintage, hardcodedName = "VI-6"),

    // B&W
    BlackAndWhite(FilterCategory.BW, R.string.filter_bw),
    Dramatic(FilterCategory.BW, R.string.filter_dramatic),
    Moody(FilterCategory.BW, R.string.filter_moody),
    Noir(FilterCategory.BW, R.string.filter_noir),
    Silver(FilterCategory.BW, R.string.filter_silver)
}


enum class EffectType(@StringRes val displayNameRes: Int, val icon: ImageVector) {
    None(R.string.effect_none, Icons.Default.Block),
    Blur(R.string.effect_blur, Icons.Default.BlurOn),
    MotionBlur(R.string.effect_motion_blur, Icons.Default.BlurLinear),
    ZoomBlur(R.string.effect_zoom_blur, Icons.Default.BlurCircular),
    Pixelate(R.string.effect_pixelate, Icons.Default.GridOn),
    Mosaic(R.string.effect_mosaic, Icons.Default.ViewModule),
    OilPaint(R.string.effect_oil_paint, Icons.Default.Brush),
    Sketch(R.string.effect_sketch, Icons.Default.Edit),
    Cartoon(R.string.effect_cartoon, Icons.Default.Face),
    Emboss(R.string.effect_emboss, Icons.Default.Layers),
    EdgeDetection(R.string.effect_edge_detection, Icons.Default.FilterFrames),
    Neon(R.string.effect_neon, Icons.Default.FlashOn),
    Glow(R.string.effect_glow, Icons.Default.Lightbulb),
    FrostedGlass(R.string.effect_frosted_glass, Icons.Default.Texture),
    Pencil(R.string.effect_pencil, Icons.Default.Create)
}

enum class BlurType(@StringRes val displayNameRes: Int, val icon: ImageVector) {
    None(R.string.blur_type_none, Icons.Default.Block),
    Blur(R.string.blur_type_blur, Icons.Default.BlurOn),
    Circle(R.string.blur_type_circle, Icons.Default.Lens),
    Linear(R.string.blur_type_linear, Icons.Default.LineStyle),
    Radial(R.string.blur_type_radial, Icons.Default.RadioButtonChecked),
    Motion(R.string.blur_type_motion, Icons.Default.BlurLinear),
    Zoom(R.string.blur_type_zoom, Icons.Default.BlurCircular)
}

data class PathData(
    val points: List<Offset>,
    val strokeWidth: Float
)

data class BlurData(
    val type: BlurType = BlurType.None,
    val intensity: Float = 0f,
    val center: Offset = Offset(0.5f, 0.5f),
    val size: Float = 0.3f,
    val angle: Float = 0f,
    val eraserPaths: List<PathData> = emptyList()
)

enum class AdjustmentType(
    @StringRes val displayNameRes: Int,
    val icon: ImageVector,
    val min: Float,
    val max: Float,
    val default: Float
) {
    Brightness(R.string.adj_brightness, Icons.Default.Brightness4, -100f, 100f, 0f),
    Contrast(R.string.adj_contrast, Icons.Default.Contrast, -100f, 100f, 0f),
    Saturation(R.string.adj_saturation, Icons.Default.InvertColors, -100f, 100f, 0f),
    Exposure(R.string.adj_exposure, Icons.Default.Exposure, -100f, 100f, 0f),
    Highlights(R.string.adj_highlights, Icons.Default.WbSunny, -100f, 100f, 0f),
    Shadows(R.string.adj_shadows, Icons.Default.Brightness3, -100f, 100f, 0f),
    Temperature(R.string.adj_temperature, Icons.Default.DeviceThermostat, -100f, 100f, 0f),
    Tint(R.string.adj_tint, Icons.Default.ColorLens, -100f, 100f, 0f),
    Vibrance(R.string.adj_vibrance, Icons.Default.AutoFixHigh, -100f, 100f, 0f),
    Gamma(R.string.adj_gamma, Icons.Default.ExposurePlus1, 0.5f, 2.0f, 1.0f),
    Sharpness(R.string.adj_sharpness, Icons.Default.GridGoldenratio, 0f, 100f, 0f),
    Blur(R.string.adj_blur, Icons.Default.BlurOn, 0f, 100f, 0f),
    Vignette(R.string.adj_vignette, Icons.Default.RadioButtonChecked, 0f, 100f, 0f),
    Fade(R.string.adj_fade, Icons.Default.FilterFrames, 0f, 100f, 0f),
    Grain(R.string.adj_grain, Icons.Default.Grain, 0f, 100f, 0f),
    Hue(R.string.adj_hue, Icons.Default.Palette, -180f, 180f, 0f),
    Opacity(R.string.adj_opacity, Icons.Default.Opacity, 0f, 100f, 100f),
    Clarity(R.string.adj_clarity, Icons.Default.Details, -100f, 100f, 0f),
    Dehaze(R.string.adj_dehaze, Icons.Default.BlurOff, -100f, 100f, 0f),
    Whites(R.string.adj_whites, Icons.Default.Brightness7, -100f, 100f, 0f),
    Blacks(R.string.adj_blacks, Icons.Default.Brightness2, -100f, 100f, 0f)
}

data class EditorState(
    val imageUri: Uri,
    val rotation: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val aspectRatio: Float? = null, // null for free crop, 0 for original, etc.
    val cropRect: Rect? = null, // Normalized 0..1 coordinates
    val baseAspectRatio: Float = 1f,
    val filterType: FilterType = FilterType.Original,
    val filterIntensity: Float = 1f,
    val adjustments: Map<AdjustmentType, Float> = AdjustmentType.entries.associate { it to it.default },
    val effectType: EffectType = EffectType.None,
    val effectIntensity: Float = 0f,
    val blurData: BlurData = BlurData(),
    val textLayers: List<TextLayer> = emptyList(),
    val frameData: FrameData = FrameData(),
    val drawingData: DrawingData = DrawingData()
)

class EditorViewModel(
    private val creationsRepository: CreationsRepository,
    private val frameRepository: com.photo.editor.core.repository.FrameRepository
) : ViewModel() {
    private var _initialUri by mutableStateOf<Uri?>(null)
    val initialUri get() = _initialUri

    var currentUri by mutableStateOf<Uri?>(null)
        private set

    // Observable history list for proper undo/redo status
    private val stateHistory = mutableStateListOf<EditorState>()
    private var currentStateIndex by mutableIntStateOf(-1)

    // Using a derived state to ensure UI updates when history changes
    val editorState: EditorState? by derivedStateOf {
        if (currentStateIndex >= 0 && currentStateIndex < stateHistory.size) {
            stateHistory[currentStateIndex]
        } else {
            null
        }
    }

    fun setInitialImage(uri: Uri) {
        if (_initialUri == null) {
            _initialUri = uri
            currentUri = uri
            val initialState = EditorState(uri)
            stateHistory.clear()
            stateHistory.add(initialState)
            currentStateIndex = 0
        }
    }

    fun applyCrop(newState: EditorState) {
        // Remove all states after current index if we were in the middle of undo chain
        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyFilter(filterType: FilterType, intensity: Float) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            filterType = filterType,
            filterIntensity = intensity
        )
        
        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyAdjustments(adjustments: Map<AdjustmentType, Float>) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            adjustments = adjustments
        )

        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyEffect(effectType: EffectType, intensity: Float) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            effectType = effectType,
            effectIntensity = intensity
        )

        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyBlur(blurData: BlurData) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            blurData = blurData
        )

        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyTextLayers(textLayers: List<TextLayer>) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            textLayers = textLayers
        )

        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyFrame(frameData: FrameData) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            frameData = frameData
        )

        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyDrawing(drawingData: DrawingData) {
        val currentState = editorState ?: return
        val newState = currentState.copy(
            drawingData = drawingData
        )

        while (stateHistory.size > currentStateIndex + 1) {
            stateHistory.removeAt(stateHistory.size - 1)
        }
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun undo() {
        if (currentStateIndex > 0) {
            currentStateIndex--
        }
    }

    fun redo() {
        if (currentStateIndex < stateHistory.size - 1) {
            currentStateIndex++
        }
    }

    fun updateBaseAspectRatio(ratio: Float) {
        val state = editorState ?: return
        if (state.baseAspectRatio == ratio) return
        
        // Update current state and all future states if they have default 1f
        // But for simplicity, let's just update the entire history's baseAspectRatio 
        // if it's currently 1f, as it's a fundamental property of the image.
        for (i in stateHistory.indices) {
            if (stateHistory[i].baseAspectRatio == 1f) {
                stateHistory[i] = stateHistory[i].copy(baseAspectRatio = ratio)
            }
        }
    }
    
    val canUndo: Boolean by derivedStateOf { currentStateIndex > 0 }
    val canRedo: Boolean by derivedStateOf { currentStateIndex < stateHistory.size - 1 }

    fun saveBitmap(bitmap: android.graphics.Bitmap): Uri? {
        return creationsRepository.saveBitmap(bitmap)
    }

    fun saveToCache(bitmap: android.graphics.Bitmap): Uri {
        return creationsRepository.saveBitmapToCache(bitmap)
    }

    fun saveCurrentState(context: android.content.Context, onSaved: (Uri) -> Unit) {
        val state = editorState ?: return
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(state.imageUri)
                    val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream) ?: return@withContext null
                    
                    // 1. Process Base Image with Effects
                    var baseProcessed = if (state.effectType != EffectType.None) {
                        com.photo.editor.core.processor.EffectsProcessor.applyEffect(
                            originalBitmap, 
                            state.effectType, 
                            state.effectIntensity
                        ) ?: originalBitmap
                    } else {
                        originalBitmap
                    }

                    // Apply Adjustment Blur
                    val adjBlur = state.adjustments[AdjustmentType.Blur] ?: 0f
                    if (adjBlur > 0f) {
                        baseProcessed = com.photo.editor.core.processor.EffectsProcessor.applyEffect(
                            baseProcessed,
                            EffectType.Blur,
                            adjBlur
                        )
                    }

                    // 2. Apply Transformations (Rotation, Flip) & Filters/Adjustments
                    val rotatedWidth = if ((state.rotation / 90f).toInt() % 2 != 0) baseProcessed.height else baseProcessed.width
                    val rotatedHeight = if ((state.rotation / 90f).toInt() % 2 != 0) baseProcessed.width else baseProcessed.height
                    
                    val transformedFullBitmap = android.graphics.Bitmap.createBitmap(
                        rotatedWidth,
                        rotatedHeight,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val transformedFullCanvas = android.graphics.Canvas(transformedFullBitmap)
                    val matrix = android.graphics.Matrix()
                    
                    // Rotate around center of original
                    matrix.postRotate(state.rotation, baseProcessed.width / 2f, baseProcessed.height / 2f)
                    
                    // Translate to fit in new dimensions
                    val rectF = android.graphics.RectF(0f, 0f, baseProcessed.width.toFloat(), baseProcessed.height.toFloat())
                    matrix.mapRect(rectF)
                    matrix.postTranslate(-rectF.left, -rectF.top)
                    
                    if (state.flipH || state.flipV) {
                        matrix.postScale(
                            if (state.flipH) -1f else 1f, 
                            if (state.flipV) -1f else 1f, 
                            rotatedWidth / 2f, 
                            rotatedHeight / 2f
                        )
                    }
                    
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                    val colorMatrix = FilterProcessor.getColorMatrix(state.filterType, state.filterIntensity)
                    colorMatrix.timesAssign(AdjustmentProcessor.getCombinedMatrix(state.adjustments))
                    val finalAndroidMatrix = android.graphics.ColorMatrix(colorMatrix.values)
                    paint.colorFilter = android.graphics.ColorMatrixColorFilter(finalAndroidMatrix)
                    
                    transformedFullCanvas.drawBitmap(baseProcessed, matrix, paint)

                    // 3. Apply Focal Blur
                    if (state.blurData.type != BlurType.None && state.blurData.intensity > 0f) {
                        val blurredLayer = com.photo.editor.core.processor.EffectsProcessor.applyEffect(
                            transformedFullBitmap,
                            EffectType.Blur,
                            state.blurData.intensity
                        )
                        
                        val maskBitmap = android.graphics.Bitmap.createBitmap(rotatedWidth, rotatedHeight, android.graphics.Bitmap.Config.ARGB_8888)
                        val maskCanvas = android.graphics.Canvas(maskBitmap)
                        val maskPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        maskPaint.color = android.graphics.Color.BLACK
                        
                        val centerX = state.blurData.center.x * rotatedWidth
                        val centerY = state.blurData.center.y * rotatedHeight
                        val radius = state.blurData.size * kotlin.math.max(rotatedWidth, rotatedHeight)
                        
                        when (state.blurData.type) {
                            BlurType.Circle -> {
                                maskPaint.shader = android.graphics.RadialGradient(
                                    centerX, centerY, radius,
                                    intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK),
                                    floatArrayOf(0.5f, 1f),
                                    android.graphics.Shader.TileMode.CLAMP
                                )
                                maskCanvas.drawRect(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), maskPaint)
                            }
                            BlurType.Linear, BlurType.Motion -> {
                                maskPaint.shader = android.graphics.LinearGradient(
                                    0f, centerY - radius/2, 0f, centerY + radius/2,
                                    intArrayOf(android.graphics.Color.BLACK, android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK),
                                    floatArrayOf(0.4f, 0.5f, 0.6f),
                                    android.graphics.Shader.TileMode.CLAMP
                                )
                                maskCanvas.drawRect(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), maskPaint)
                            }
                            BlurType.Radial, BlurType.Zoom -> {
                                maskPaint.shader = android.graphics.RadialGradient(
                                    centerX, centerY, radius,
                                    intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK),
                                    floatArrayOf(0f, 1f),
                                    android.graphics.Shader.TileMode.CLAMP
                                )
                                maskCanvas.drawRect(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), maskPaint)
                            }
                            else -> {}
                        }
                        
                        maskPaint.shader = null
                        maskPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
                        state.blurData.eraserPaths.forEach { pathData ->
                            val path = android.graphics.Path()
                            if (pathData.points.isNotEmpty()) {
                                path.moveTo(pathData.points[0].x * rotatedWidth, pathData.points[0].y * rotatedHeight)
                                pathData.points.forEach { path.lineTo(it.x * rotatedWidth, it.y * rotatedHeight) }
                            }
                            maskPaint.strokeWidth = pathData.strokeWidth
                            maskPaint.style = android.graphics.Paint.Style.STROKE
                            maskPaint.strokeCap = android.graphics.Paint.Cap.ROUND
                            maskPaint.strokeJoin = android.graphics.Paint.Join.ROUND
                            maskCanvas.drawPath(path, maskPaint)
                        }

                        val finalBlurPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        transformedFullCanvas.saveLayer(0f, 0f, rotatedWidth.toFloat(), rotatedHeight.toFloat(), null)
                        transformedFullCanvas.drawBitmap(blurredLayer, 0f, 0f, finalBlurPaint)
                        finalBlurPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
                        transformedFullCanvas.drawBitmap(maskBitmap, 0f, 0f, finalBlurPaint)
                        transformedFullCanvas.restore()
                    }

                    // 4. Crop
                    val resultBitmap = if (state.cropRect != null) {
                        val left = (state.cropRect.left * rotatedWidth).toInt().coerceIn(0, rotatedWidth - 1)
                        val top = (state.cropRect.top * rotatedHeight).toInt().coerceIn(0, rotatedHeight - 1)
                        val width = (state.cropRect.width * rotatedWidth).toInt().coerceIn(1, rotatedWidth - left)
                        val height = (state.cropRect.height * rotatedHeight).toInt().coerceIn(1, rotatedHeight - top)
                        android.graphics.Bitmap.createBitmap(transformedFullBitmap, left, top, width, height)
                    } else {
                        transformedFullBitmap
                    }
                    
                    val finalCanvas = android.graphics.Canvas(resultBitmap)
                    val finalWidth = resultBitmap.width.toFloat()
                    val finalHeight = resultBitmap.height.toFloat()

                    // 5. Grain & Vignette
                    val grainValue = state.adjustments[AdjustmentType.Grain] ?: 0f
                    if (grainValue > 0f) {
                        val grainBitmap = android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888)
                        for (x in 0 until 128) {
                            for (y in 0 until 128) {
                                val v = kotlin.random.Random.nextInt(255)
                                grainBitmap.setPixel(x, y, android.graphics.Color.argb((v * (grainValue / 100f) * 0.2f).toInt(), 255, 255, 255))
                            }
                        }
                        val grainPaint = android.graphics.Paint()
                        grainPaint.shader = android.graphics.BitmapShader(grainBitmap, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
                        grainPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.OVERLAY)
                        finalCanvas.drawRect(0f, 0f, finalWidth, finalHeight, grainPaint)
                    }
                    
                    val vignetteValue = state.adjustments[AdjustmentType.Vignette] ?: 0f
                    if (vignetteValue > 0f) {
                        val vPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        vPaint.shader = android.graphics.RadialGradient(
                            finalWidth / 2, finalHeight / 2, kotlin.math.max(finalWidth, finalHeight) / 1.5f,
                            intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK),
                            floatArrayOf(0f, 1f),
                            android.graphics.Shader.TileMode.CLAMP
                        )
                        vPaint.alpha = ((vignetteValue / 100f) * 0.8f * 255).toInt()
                        finalCanvas.drawRect(0f, 0f, finalWidth, finalHeight, vPaint)
                    }

                    // 7. Frame
                    if (state.frameData.frameWidth > 0 || state.frameData.selectedFrameId != null) {
                        val fData = state.frameData
                        if (fData.frameMode == com.photo.editor.data.models.FrameMode.ColorFrame) {
                            val fPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                            fPaint.style = android.graphics.Paint.Style.STROKE
                            fPaint.strokeWidth = fData.frameWidth * (finalWidth / 400f)
                            fPaint.color = android.graphics.Color.argb(
                                (fData.opacity * 255).toInt(),
                                (fData.frameColor.red * 255).toInt(),
                                (fData.frameColor.green * 255).toInt(),
                                (fData.frameColor.blue * 255).toInt()
                            )
                            if (fData.cornerRadius > 0) {
                                val radius = fData.cornerRadius * (finalWidth / 400f)
                                finalCanvas.drawRoundRect(0f, 0f, finalWidth, finalHeight, radius, radius, fPaint)
                            } else {
                                finalCanvas.drawRect(0f, 0f, finalWidth, finalHeight, fPaint)
                            }
                        } else {
                            fData.selectedFrameId?.let { fid ->
                                frameRepository.getAllFrames().find { it.id == fid }?.let { asset ->
                                    val fBitmap = android.graphics.BitmapFactory.decodeResource(context.resources, asset.resId)
                                    if (fBitmap != null) {
                                        val fPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                                        fPaint.alpha = (fData.opacity * 255).toInt()
                                        val fRect = android.graphics.Rect(0, 0, fBitmap.width, fBitmap.height)
                                        val dRect = android.graphics.RectF(0f, 0f, finalWidth, finalHeight)
                                        finalCanvas.drawBitmap(fBitmap, fRect, dRect, fPaint)
                                    }
                                }
                            }
                        }
                    }

                    // 8. Text Layers
                    state.textLayers.sortedBy { it.zIndex }.forEach { layer ->
                        val tPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        tPaint.color = android.graphics.Color.argb(
                            (layer.opacity * 255).toInt(),
                            (layer.color.red * 255).toInt(),
                            (layer.color.green * 255).toInt(),
                            (layer.color.blue * 255).toInt()
                        )
                        tPaint.textSize = layer.fontSize.value * (finalWidth / 400f)
                        tPaint.textAlign = when (layer.textAlign) {
                            androidx.compose.ui.text.style.TextAlign.Center -> android.graphics.Paint.Align.CENTER
                            androidx.compose.ui.text.style.TextAlign.Right -> android.graphics.Paint.Align.RIGHT
                            else -> android.graphics.Paint.Align.LEFT
                        }
                        
                        finalCanvas.save()
                        finalCanvas.translate(layer.position.x * finalWidth, layer.position.y * finalHeight)
                        finalCanvas.rotate(layer.rotation)
                        finalCanvas.scale(layer.scale, layer.scale)
                        
                        val text = if (layer.isUppercase) layer.text.uppercase() else layer.text
                        finalCanvas.drawText(text, 0f, 0f, tPaint)
                        finalCanvas.restore()
                    }

                    // 9. Drawing
                    state.drawingData.strokes.forEach { stroke ->
                        val dPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        dPaint.style = android.graphics.Paint.Style.STROKE
                        dPaint.strokeWidth = stroke.size * finalWidth
                        dPaint.strokeCap = android.graphics.Paint.Cap.ROUND
                        dPaint.strokeJoin = android.graphics.Paint.Join.ROUND
                        
                        if (stroke.brushType == com.photo.editor.data.models.BrushType.Eraser) {
                            dPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
                        } else {
                            dPaint.color = android.graphics.Color.argb(
                                (stroke.opacity * 255).toInt(),
                                (stroke.color.red * 255).toInt(),
                                (stroke.color.green * 255).toInt(),
                                (stroke.color.blue * 255).toInt()
                            )
                        }

                        val dPath = android.graphics.Path()
                        if (stroke.points.isNotEmpty()) {
                            dPath.moveTo(stroke.points[0].x * finalWidth, stroke.points[0].y * finalHeight)
                            stroke.points.forEach { dPath.lineTo(it.x * finalWidth, it.y * finalHeight) }
                        }
                        finalCanvas.drawPath(dPath, dPaint)
                    }
                    
                    state.drawingData.shapes.forEach { shape ->
                        val sPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        sPaint.style = android.graphics.Paint.Style.STROKE
                        sPaint.strokeWidth = shape.size * finalWidth
                        sPaint.color = android.graphics.Color.argb(
                            (shape.opacity * 255).toInt(),
                            (shape.color.red * 255).toInt(),
                            (shape.color.green * 255).toInt(),
                            (shape.color.blue * 255).toInt()
                        )
                        
                        val startX = shape.startPoint.x * finalWidth
                        val startY = shape.startPoint.y * finalHeight
                        val endX = shape.endPoint.x * finalWidth
                        val endY = shape.endPoint.y * finalHeight
                        
                        when (shape.shapeType) {
                            com.photo.editor.data.models.DrawingTool.Rectangle -> {
                                finalCanvas.drawRect(kotlin.math.min(startX, endX), kotlin.math.min(startY, endY), kotlin.math.max(startX, endX), kotlin.math.max(startY, endY), sPaint)
                            }
                            com.photo.editor.data.models.DrawingTool.Circle -> {
                                val centerX = (startX + endX) / 2
                                val centerY = (startY + endY) / 2
                                val dx = endX - startX
                                val dy = endY - startY
                                val radius = kotlin.math.sqrt((dx * dx + dy * dy).toDouble()).toFloat() / 2
                                finalCanvas.drawCircle(centerX, centerY, radius, sPaint)
                            }
                            com.photo.editor.data.models.DrawingTool.Line -> {
                                finalCanvas.drawLine(startX, startY, endX, endY, sPaint)
                            }
                            else -> {}
                        }
                    }

                    // Save to repository
                    creationsRepository.saveBitmap(resultBitmap)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
            savedUri?.let { onSaved(it) }
        }
    }
}
