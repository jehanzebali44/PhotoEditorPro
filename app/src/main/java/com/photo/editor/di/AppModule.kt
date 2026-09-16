package com.photo.editor.di

import com.google.gson.Gson
import com.photo.editor.core.ads.AdLoadingController
import com.photo.editor.core.ads.AdsConsentManager
import com.photo.editor.core.dispatcher.DefaultDispatcherProvider
import com.photo.editor.core.dispatcher.DispatcherProvider
import com.photo.editor.data.prefs.DataStorePrefs
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single<DispatcherProvider> { DefaultDispatcherProvider() }
    single { Gson() }
    single { DataStorePrefs(androidContext()) }
    single { AdsConsentManager(androidContext()) }
    single { AdLoadingController() }
}
