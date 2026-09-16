package com.photo.editor.di

import com.photo.editor.domain.usecase.*
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val useCaseModule = module {
    factoryOf(::GetFramesUseCase)
    factoryOf(::GetCreationsUseCase)
    factoryOf(::SaveImageUseCase)
    factoryOf(::RemoveBackgroundUseCase)
    factoryOf(::GetGalleryImagesUseCase)
    factoryOf(::GetGalleryAlbumsUseCase)
    factoryOf(::ResizeImageUseCase)
    factoryOf(::ComposeEditedImageUseCase)
    factoryOf(::ComposeBackgroundRemovedImageUseCase)
    factoryOf(::GetBackgroundAssetsUseCase)
    factoryOf(::ConvertImageUseCase)
    factoryOf(::CompressImageUseCase)
}
