package com.photo.editor.domain.model.ads

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import com.photo.editor.BuildConfig

data class AppConfig(
    val splashAdConfig: SplashAdConfig = SplashAdConfig(),
    val splashProAdConfig: SplashAdConfig = SplashAdConfig(),
    @SerializedName("appOpenResume") val appOpenResume: AppOpenAdConfig = AppOpenAdConfig(),

    val premiumAfterSplashShow: Boolean = false,
    val showInterstitialOnOnboardingFinish: Boolean = true
)

data class SplashAdConfig(
    val adType: Int = 0, // 0 = Interstitial, 1 = AppOpen
    val interId: String = "",
    val appOpenId: String = "",
    val nativeId: String = "",
    val bannerId: String = ""
)
@Keep
data class AppOpenAdConfig(
    @SerializedName("toShow") private val _toShow: Boolean? = true,
    @SerializedName("ADID") val adId: String =
        if (BuildConfig.DEBUG) "ca-app-pub-3940256099942544/9257395921" else ""
) {
    val toShow: Boolean get() = _toShow ?: true
}
