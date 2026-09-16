package com.photo.editor.presentation.screens.editor.utils

import com.photo.editor.R
import com.photo.editor.domain.model.FilterCategory
import com.photo.editor.domain.model.FilterType
import com.photo.editor.domain.model.AdjustmentType
import com.photo.editor.domain.model.EffectType
import com.photo.editor.domain.model.BlurType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

fun FilterCategory.getDisplayNameRes(): Int = when (this) {
    FilterCategory.Trending -> R.string.filter_cat_trending
    FilterCategory.Classic -> R.string.filter_cat_classic
    FilterCategory.Hot -> R.string.filter_cat_hot
    FilterCategory.CleanHue -> R.string.filter_cat_clean_hue
    FilterCategory.CCD -> R.string.filter_cat_ccd
    FilterCategory.Cinema -> R.string.filter_cat_cinema
    FilterCategory.Aesthetic -> R.string.filter_cat_aesthetic
    FilterCategory.Food -> R.string.filter_cat_food
    FilterCategory.Vintage -> R.string.filter_cat_vintage
    FilterCategory.BW -> R.string.filter_cat_bw
    FilterCategory.Color -> R.string.filter_cat_color
}

fun FilterType.getDisplayNameRes(): Int = when (this) {
    FilterType.Original -> R.string.filter_original
    FilterType.Vivid -> R.string.filter_vivid
    FilterType.Story -> R.string.filter_story
    FilterType.Bright -> R.string.filter_bright
    FilterType.Natural -> R.string.filter_natural
    FilterType.Warm -> R.string.filter_warm
    FilterType.Dark -> R.string.filter_dark
    FilterType.Dew -> R.string.filter_dew
    FilterType.Ginkgo -> R.string.filter_ginkgo
    FilterType.Antique -> R.string.filter_antique
    FilterType.Latte -> R.string.filter_latte
    FilterType.Circus -> R.string.filter_circus
    FilterType.Gold -> R.string.filter_gold
    FilterType.Memo -> R.string.filter_memo
    FilterType.Dream -> R.string.filter_dream
    FilterType.Cocoa -> R.string.filter_cocoa
    FilterType.Harvest -> R.string.filter_harvest
    FilterType.Pink -> R.string.filter_pink
    FilterType.Time -> R.string.filter_time
    FilterType.Grape -> R.string.filter_grape
    FilterType.HighContrast -> R.string.filter_high_contrast
    FilterType.Soft -> R.string.filter_soft
    FilterType.Cool -> R.string.filter_cool
    FilterType.Cold -> R.string.filter_cold
    FilterType.Cyan -> R.string.filter_cyan
    FilterType.Magenta -> R.string.filter_magenta
    FilterType.Yellow -> R.string.filter_yellow
    FilterType.Green -> R.string.filter_green
    FilterType.Red -> R.string.filter_red
    FilterType.Blue -> R.string.filter_blue
    FilterType.Vintage -> R.string.filter_vintage
    FilterType.Sepia -> R.string.filter_sepia
    FilterType.Fade -> R.string.filter_fade
    FilterType.Film -> R.string.filter_film
    FilterType.Retro -> R.string.filter_retro
    FilterType.Urban -> R.string.filter_urban
    FilterType.Technicolor -> R.string.filter_technicolor
    FilterType.BlackAndWhite -> R.string.filter_bw
    FilterType.Dramatic -> R.string.filter_dramatic
    FilterType.Moody -> R.string.filter_moody
    FilterType.Noir -> R.string.filter_noir
    FilterType.Silver -> R.string.filter_silver
    else -> 0
}

fun AdjustmentType.getDisplayNameRes(): Int = when (this) {
    AdjustmentType.Brightness -> R.string.adj_brightness
    AdjustmentType.Contrast -> R.string.adj_contrast
    AdjustmentType.Saturation -> R.string.adj_saturation
    AdjustmentType.Exposure -> R.string.adj_exposure
    AdjustmentType.Highlights -> R.string.adj_highlights
    AdjustmentType.Shadows -> R.string.adj_shadows
    AdjustmentType.Temperature -> R.string.adj_temperature
    AdjustmentType.Tint -> R.string.adj_tint
    AdjustmentType.Vibrance -> R.string.adj_vibrance
    AdjustmentType.Gamma -> R.string.adj_gamma
    AdjustmentType.Sharpness -> R.string.adj_sharpness
    AdjustmentType.Blur -> R.string.adj_blur
    AdjustmentType.Vignette -> R.string.adj_vignette
    AdjustmentType.Fade -> R.string.adj_fade
    AdjustmentType.Grain -> R.string.adj_grain
    AdjustmentType.Hue -> R.string.adj_hue
    AdjustmentType.Opacity -> R.string.adj_opacity
    AdjustmentType.Clarity -> R.string.adj_clarity
    AdjustmentType.Dehaze -> R.string.adj_dehaze
    AdjustmentType.Whites -> R.string.adj_whites
    AdjustmentType.Blacks -> R.string.adj_blacks
}

fun AdjustmentType.getIcon(): ImageVector = when (this) {
    AdjustmentType.Brightness -> Icons.Default.Brightness4
    AdjustmentType.Contrast -> Icons.Default.Contrast
    AdjustmentType.Saturation -> Icons.Default.InvertColors
    AdjustmentType.Exposure -> Icons.Default.Exposure
    AdjustmentType.Highlights -> Icons.Default.WbSunny
    AdjustmentType.Shadows -> Icons.Default.Brightness3
    AdjustmentType.Temperature -> Icons.Default.DeviceThermostat
    AdjustmentType.Tint -> Icons.Default.ColorLens
    AdjustmentType.Vibrance -> Icons.Default.AutoFixHigh
    AdjustmentType.Gamma -> Icons.Default.ExposurePlus1
    AdjustmentType.Sharpness -> Icons.Default.GridGoldenratio
    AdjustmentType.Blur -> Icons.Default.BlurOn
    AdjustmentType.Vignette -> Icons.Default.RadioButtonChecked
    AdjustmentType.Fade -> Icons.Default.FilterFrames
    AdjustmentType.Grain -> Icons.Default.Grain
    AdjustmentType.Hue -> Icons.Default.Palette
    AdjustmentType.Opacity -> Icons.Default.Opacity
    AdjustmentType.Clarity -> Icons.Default.Details
    AdjustmentType.Dehaze -> Icons.Default.BlurOff
    AdjustmentType.Whites -> Icons.Default.Brightness7
    AdjustmentType.Blacks -> Icons.Default.Brightness2
}

fun EffectType.getDisplayNameRes(): Int = when (this) {
    EffectType.None -> R.string.effect_none
    EffectType.Blur -> R.string.effect_blur
    EffectType.MotionBlur -> R.string.effect_motion_blur
    EffectType.ZoomBlur -> R.string.effect_zoom_blur
    EffectType.Pixelate -> R.string.effect_pixelate
    EffectType.Mosaic -> R.string.effect_mosaic
    EffectType.OilPaint -> R.string.effect_oil_paint
    EffectType.Sketch -> R.string.effect_sketch
    EffectType.Cartoon -> R.string.effect_cartoon
    EffectType.Emboss -> R.string.effect_emboss
    EffectType.EdgeDetection -> R.string.effect_edge_detection
    EffectType.Neon -> R.string.effect_neon
    EffectType.Glow -> R.string.effect_glow
    EffectType.FrostedGlass -> R.string.effect_frosted_glass
    EffectType.Pencil -> R.string.effect_pencil
}

fun EffectType.getIcon(): ImageVector = when (this) {
    EffectType.None -> Icons.Default.Block
    EffectType.Blur -> Icons.Default.BlurOn
    EffectType.MotionBlur -> Icons.Default.BlurLinear
    EffectType.ZoomBlur -> Icons.Default.BlurCircular
    EffectType.Pixelate -> Icons.Default.GridOn
    EffectType.Mosaic -> Icons.Default.ViewModule
    EffectType.OilPaint -> Icons.Default.Brush
    EffectType.Sketch -> Icons.Default.Edit
    EffectType.Cartoon -> Icons.Default.Face
    EffectType.Emboss -> Icons.Default.Layers
    EffectType.EdgeDetection -> Icons.Default.FilterFrames
    EffectType.Neon -> Icons.Default.FlashOn
    EffectType.Glow -> Icons.Default.Lightbulb
    EffectType.FrostedGlass -> Icons.Default.Texture
    EffectType.Pencil -> Icons.Default.Create
}

fun BlurType.getDisplayNameRes(): Int = when (this) {
    BlurType.None -> R.string.blur_type_none
    BlurType.Blur -> R.string.blur_type_blur
    BlurType.Circle -> R.string.blur_type_circle
    BlurType.Linear -> R.string.blur_type_linear
    BlurType.Radial -> R.string.blur_type_radial
    BlurType.Motion -> R.string.blur_type_motion
    BlurType.Zoom -> R.string.blur_type_zoom
}

fun BlurType.getIcon(): ImageVector = when (this) {
    BlurType.None -> Icons.Default.Block
    BlurType.Blur -> Icons.Default.BlurOn
    BlurType.Circle -> Icons.Default.Lens
    BlurType.Linear -> Icons.Default.LineStyle
    BlurType.Radial -> Icons.Default.RadioButtonChecked
    BlurType.Motion -> Icons.Default.BlurLinear
    BlurType.Zoom -> Icons.Default.BlurCircular
}
