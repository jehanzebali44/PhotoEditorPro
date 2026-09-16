package com.photo.editor.core.extensions

import com.photo.editor.R
import com.photo.editor.domain.model.LanguageModel


fun getLocalizationList(): ArrayList<LanguageModel> {
    return arrayListOf(
        LanguageModel(R.drawable.english_flag, "English", "English", "en", "English"),
        LanguageModel(R.drawable.hindi_flag, "Hindi", "Hindi", "hi", "हिन्दी"),
        LanguageModel(R.drawable.turkish_flag, "Turkish", "Turkish", "tr", "Türkçe"),
        LanguageModel(R.drawable.portuguese_flag, "Portuguese", "Portuguese", "pt", "Português"),
        LanguageModel(R.drawable.spainish_flag, "Spanish", "Spanish", "es", "Español"),
        LanguageModel(R.drawable.saudia_flag, "Arabic", "Arabic", "ar", "العربية"),
        LanguageModel(R.drawable.vietnamese_flag, "Vietnamese", "Vietnamese", "vi", "Tiếng Việt"),
        LanguageModel(R.drawable.french_flag, "French", "French", "fr", "Français"),
        LanguageModel(R.drawable.german_flag, "German", "German", "de", "Deutsch"),
        LanguageModel(R.drawable.japanese_flag, "Japanese", "Japanese", "ja", "日本語"),
        LanguageModel(R.drawable.korean_flag, "Korean", "Korean", "ko", "한국어"),
        LanguageModel(R.drawable.malaysia_flag, "Malay", "Malay", "ms", "Malay"),
        LanguageModel(R.drawable.russian_flag, "Russian", "Russian", "ru", "русский"),
        LanguageModel(R.drawable.thai_flag, "Thai", "Thai", "th", "ไทย")
    )
}
