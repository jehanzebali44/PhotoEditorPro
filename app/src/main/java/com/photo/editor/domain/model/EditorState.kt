package com.photo.editor.domain.model

data class EditorState(
    val imageUri: String,
    val rotation: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val aspectRatio: Float? = null,
    val cropRect: RectModel? = null,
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
