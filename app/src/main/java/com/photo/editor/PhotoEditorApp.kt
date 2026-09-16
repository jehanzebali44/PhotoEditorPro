package com.photo.editor

import android.app.Application
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.photo.editor.core.ads.AppOpenManager
import com.photo.editor.data.prefs.DataStorePrefs
import com.photo.editor.di.appModule
import com.photo.editor.di.repositoryModule
import com.photo.editor.di.useCaseModule
import com.photo.editor.di.viewModelModule
import com.photo.editor.domain.model.ads.AppConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import com.photo.editor.BuildConfig
import com.photo.editor.R

class PhotoEditorApp : Application() {

    var appConfig: AppConfig = AppConfig()
    var isPurchased: Boolean = false
    var appOpenManager: AppOpenManager? = null
    companion object {
        var instance: PhotoEditorApp? = null
        var isSplashShowing = false
        var isPremiumShowing = false
    }
    override fun onCreate() {
        super.onCreate()

        FirebaseApp.initializeApp(this)

        FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled =
            BuildConfig.DEBUG.not()

        // Initialize Next-Gen Ads SDK on a background thread
        CoroutineScope(Dispatchers.IO).launch {
            val admobAppId = getString(R.string.admob_app_id)
            val initConfig = InitializationConfig.Builder(admobAppId).setNativeValidatorDisabled().build()
            MobileAds.initialize(this@PhotoEditorApp, initConfig) {
                Log.d("AdMob", "Next-Gen SDK Initialized")
            }
        }

        startKoin {
            androidLogger()
            androidContext(this@PhotoEditorApp)
            modules(
                listOf(
                    appModule,
                    repositoryModule,
                    useCaseModule,
                    viewModelModule
                )
            )
        }

        appOpenManager = AppOpenManager(this@PhotoEditorApp)

        val dataStorePrefs: DataStorePrefs = get()

        CoroutineScope(Dispatchers.Main).launch {
            dataStorePrefs.isPurchased.collectLatest { purchased ->
                isPurchased = purchased
            }
        }

        CoroutineScope(Dispatchers.Main).launch {
            val languageCode = dataStorePrefs.selectedLanguage.first()
            if (languageCode?.isNotEmpty() == true) {
                val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(languageCode)
                AppCompatDelegate.setApplicationLocales(appLocale)
            }
        }
    }
}
