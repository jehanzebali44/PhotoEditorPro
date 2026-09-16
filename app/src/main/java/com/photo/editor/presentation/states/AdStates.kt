package com.photo.editor.presentation.states

import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd

sealed interface BannerAdState {
    data object Idle : BannerAdState
    data object Loading : BannerAdState
    data object Failed : BannerAdState
    data class Loaded(val bannerAd: BannerAd) : BannerAdState
}

sealed interface NativeAdState {
    data object Idle : NativeAdState
    data object Loading : NativeAdState
    data object Failed : NativeAdState
    data class Loaded(val nativeAd: NativeAd, val tag: String) : NativeAdState
}