package com.photo.editor.presentation.screens.splash

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.core.ads.AdsConsentManager
import com.photo.editor.core.ads.NexGenAdManager
import com.photo.editor.core.utils.NetworkUtils
import com.photo.editor.data.prefs.DataStorePrefs
import com.photo.editor.domain.model.ads.SplashAdConfig
import com.photo.editor.domain.repository.AdRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SplashViewModel(
    application: Application,
    private val adRepository: AdRepository,
    private val consentManager: AdsConsentManager,
    private val dataStorePrefs: DataStorePrefs
) : AndroidViewModel(application) {

    private val _navigationState = MutableSharedFlow<NavigationState>(replay = 1)
    val navigationState = _navigationState.asSharedFlow()

    private val _adState = MutableStateFlow<AdState>(AdState.Idle)
    val adState: StateFlow<AdState> = _adState.asStateFlow()

    private val _nativeAdState = MutableStateFlow<com.photo.editor.presentation.states.NativeAdState>(com.photo.editor.presentation.states.NativeAdState.Idle)
    val nativeAdState: StateFlow<com.photo.editor.presentation.states.NativeAdState> = _nativeAdState.asStateFlow()

    init {
        startSplashFlow()
    }

    private fun startSplashFlow() {
        viewModelScope.launch {
            val isPurchased = dataStorePrefs.isPurchased.first()
            if (isPurchased || !NetworkUtils.isInternetAvailable(getApplication())) {
                navigateNext()
                return@launch
            }

            // 1. Fetch Remote Config
            adRepository.fetchAndActivate()
            
            // 2. Load Ads
            loadSplashAds()
        }
    }

    private suspend fun loadSplashAds() {
        val config = adRepository.appConfig.value
        val proConfig = config.splashProAdConfig
        val regConfig = config.splashAdConfig

        _adState.value = AdState.Loading
        _nativeAdState.value = com.photo.editor.presentation.states.NativeAdState.Loading

        // Parallel Preload
        viewModelScope.launch {
            NexGenAdManager.loadBanner(regConfig.bannerId)
            val nativeAd = NexGenAdManager.loadNative(regConfig.nativeId)
            if (nativeAd != null) {
                _nativeAdState.value = com.photo.editor.presentation.states.NativeAdState.Loaded(nativeAd, "splash_native")
            } else {
                _nativeAdState.value = com.photo.editor.presentation.states.NativeAdState.Failed
            }
        }

        val startTime = System.currentTimeMillis()
        var adLoaded = false

        // Attempt Pro Ad
        val proAd = withTimeoutOrNull(5000) {
            if (proConfig.adType == 0) {
                NexGenAdManager.loadInterstitial(proConfig.interId)
            } else {
                NexGenAdManager.loadAppOpen(proConfig.appOpenId)
            }
        }

        if (proAd != null) {
            adLoaded = true
        } else {
            // Fallback to Regular Ad
            val regAd = withTimeoutOrNull(3000) {
                if (regConfig.adType == 0) {
                    NexGenAdManager.loadInterstitial(regConfig.interId)
                } else {
                    NexGenAdManager.loadAppOpen(regConfig.appOpenId)
                }
            }
            if (regAd != null) adLoaded = true
        }

        // Wait for Banner if loaded
        val banner = NexGenAdManager.getBanner(regConfig.bannerId)
        if (banner != null) {
            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < 3000) {
                delay(3000 - elapsed)
            }
        }

        if (adLoaded) {
            _adState.value = AdState.Loaded
        } else {
            _adState.value = AdState.Failed
            _navigationState.emit(NavigationState.ADFailed)
        }
        
        navigateNext()
    }

    private suspend fun navigateNext() {
        val isFirstSplash = dataStorePrefs.isFirstSplash.first()
        val selectedLanguage = dataStorePrefs.selectedLanguage.first()

        if (isFirstSplash) {
            if (selectedLanguage == null) {
                _navigationState.emit(NavigationState.NavigateToLanguage)
            } else {
                _navigationState.emit(NavigationState.NavigateToOnboarding)
            }
        } else {
            // Check if premium screen should be shown after splash
            if (adRepository.appConfig.value.premiumAfterSplashShow) {
                _navigationState.emit(NavigationState.NavigateToPremium)
            } else {
                _navigationState.emit(NavigationState.NavigateToHome)
            }
        }
    }
}
