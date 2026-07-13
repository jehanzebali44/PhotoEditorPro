package com.photo.editor.di

import com.photo.editor.core.repository.CreationsRepository
import com.photo.editor.core.repository.FrameRepository
import com.photo.editor.presentation.bgremove.BackgroundRemoverViewModel
import com.photo.editor.presentation.converter.CompressImageViewModel
import com.photo.editor.presentation.converter.ConvertImageViewModel
import com.photo.editor.presentation.converter.ResizeImageViewModel
import com.photo.editor.presentation.editor.viewmodel.EditorViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { CreationsRepository(androidContext()) }
    singleOf(::FrameRepository)
    viewModelOf(::EditorViewModel)
    viewModelOf(::BackgroundRemoverViewModel)
    viewModel { ConvertImageViewModel(get(), androidContext()) }
    viewModel { CompressImageViewModel(get(), androidContext()) }
    viewModel { ResizeImageViewModel(get(), androidContext()) }
}
