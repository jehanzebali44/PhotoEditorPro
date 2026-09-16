package com.photo.editor.di

import com.photo.editor.data.repository.AdRepositoryImpl
import com.photo.editor.data.repository.CreationsRepositoryImpl
import com.photo.editor.data.repository.FrameRepositoryImpl
import com.photo.editor.data.repository.ImageRepositoryImpl
import com.photo.editor.domain.repository.AdRepository
import com.photo.editor.domain.repository.CreationsRepository
import com.photo.editor.domain.repository.FrameRepository
import com.photo.editor.domain.repository.ImageRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val repositoryModule = module {
    single<AdRepository> { AdRepositoryImpl(get()) }
    single<CreationsRepository> { CreationsRepositoryImpl(androidContext()) }
    single<FrameRepository> { FrameRepositoryImpl() }
    single<ImageRepository> { ImageRepositoryImpl(androidContext()) }
}
