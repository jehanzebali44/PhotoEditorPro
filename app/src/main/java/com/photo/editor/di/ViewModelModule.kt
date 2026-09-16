package com.photo.editor.di

import com.photo.editor.presentation.screens.bgremove.BackgroundRemoverViewModel
import com.photo.editor.presentation.screens.converter.CompressImageViewModel
import com.photo.editor.presentation.screens.converter.ConvertImageViewModel
import com.photo.editor.presentation.screens.converter.ResizeImageViewModel
import com.photo.editor.presentation.screens.editor.EditorViewModel
import com.photo.editor.presentation.screens.creations.MyCreationsViewModel
import com.photo.editor.presentation.screens.gallery.GalleryViewModel
import com.photo.editor.presentation.screens.language.LanguageViewModel
import com.photo.editor.presentation.screens.onboarding.OnboardingViewModel
import com.photo.editor.presentation.screens.splash.SplashViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModelOf(::SplashViewModel)
    viewModelOf(::LanguageViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::EditorViewModel)
    viewModelOf(::BackgroundRemoverViewModel)
    viewModelOf(::ConvertImageViewModel)
    viewModelOf(::CompressImageViewModel)
    viewModelOf(::ResizeImageViewModel)
    viewModelOf(::MyCreationsViewModel)
    viewModelOf(::GalleryViewModel)
}
