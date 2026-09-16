package com.photo.editor.domain.model

enum class FilterCategory {
    Trending, Classic, Hot, CleanHue, CCD, Cinema, Aesthetic, Food, Vintage, BW, Color
}

enum class FilterType(val category: FilterCategory, val hardcodedName: String? = null) {
    Original(FilterCategory.Classic),

    // Trending Category
    Vivid(FilterCategory.Trending),
    HDR_1(FilterCategory.Trending, hardcodedName = "HDR-1"),
    HDR_2(FilterCategory.Trending, hardcodedName = "HDR-2"),
    HDR_3(FilterCategory.Trending, hardcodedName = "HDR-3"),
    Cine_1(FilterCategory.Trending, hardcodedName = "Cine-1"),
    Cine_5(FilterCategory.Trending, hardcodedName = "Cine-5"),
    Story(FilterCategory.Trending),
    Aest_5(FilterCategory.Trending, hardcodedName = "Aest-5"),
    Lomo(FilterCategory.Trending, hardcodedName = "Lomo"),

    // Hot Category
    Bright(FilterCategory.Hot),
    Natural(FilterCategory.Hot),
    TR_3(FilterCategory.Hot, hardcodedName = "TR-3"),
    Warm(FilterCategory.Hot),
    Dark(FilterCategory.Hot),
    Dew(FilterCategory.Hot),
    Vi_1(FilterCategory.Hot, hardcodedName = "Vi-1"),
    Ginkgo(FilterCategory.Hot),
    Antique(FilterCategory.Hot),
    Mi_6(FilterCategory.Hot, hardcodedName = "Mi-6"),
    Latte(FilterCategory.Hot),
    Circus(FilterCategory.Hot),
    Gold(FilterCategory.Hot),
    Memo(FilterCategory.Hot),
    Dream(FilterCategory.Hot),
    Cocoa(FilterCategory.Hot),
    Harvest(FilterCategory.Hot),
    Pink(FilterCategory.Hot),
    K_2(FilterCategory.Hot, hardcodedName = "k-2"),
    Time(FilterCategory.Hot),
    Grape(FilterCategory.Hot),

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
    HighContrast(FilterCategory.Classic),
    Soft(FilterCategory.Classic),

    // Color
    Cool(FilterCategory.Color),
    Cold(FilterCategory.Color),
    Cyan(FilterCategory.Color),
    Magenta(FilterCategory.Color),
    Yellow(FilterCategory.Color),
    Green(FilterCategory.Color),
    Red(FilterCategory.Color),
    Blue(FilterCategory.Color),

    // Vintage
    Vintage(FilterCategory.Vintage),
    Sepia(FilterCategory.Vintage),
    Fade(FilterCategory.Vintage),
    Film(FilterCategory.Vintage),
    Retro(FilterCategory.Vintage),
    Urban(FilterCategory.Vintage),
    Technicolor(FilterCategory.Vintage),
    VI_2(FilterCategory.Vintage, hardcodedName = "VI-2"),
    VI_3(FilterCategory.Vintage, hardcodedName = "VI-3"),
    VI_4(FilterCategory.Vintage, hardcodedName = "VI-4"),
    VI_5(FilterCategory.Vintage, hardcodedName = "VI-5"),
    VI_6(FilterCategory.Vintage, hardcodedName = "VI-6"),

    // B&W
    BlackAndWhite(FilterCategory.BW),
    Dramatic(FilterCategory.BW),
    Moody(FilterCategory.BW),
    Noir(FilterCategory.BW),
    Silver(FilterCategory.BW)
}
