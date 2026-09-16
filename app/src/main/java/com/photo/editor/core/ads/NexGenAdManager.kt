package com.photo.editor.core.ads

import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object NexGenAdManager {
    private val interstitialCache = mutableMapOf<String, InterstitialAd>()
    private val appOpenCache = mutableMapOf<String, AppOpenAd>()
    private val nativeCache = mutableMapOf<String, NativeAd>()
    private val bannerCache = mutableMapOf<String, BannerAd>()
    
    private val nativeCooldown = mutableMapOf<String, Long>()
    private const val COOLDOWN_PERIOD = 30000L // 30s

    private val waiters = mutableMapOf<String, MutableList<CompletableDeferred<Any?>>>()
    private val mutex = Mutex()

    suspend fun loadInterstitial(adUnitId: String): InterstitialAd? {
        if (adUnitId.isEmpty()) return null
        interstitialCache[adUnitId]?.let { return it }

        return withWaiter(adUnitId) {
            val deferred = CompletableDeferred<InterstitialAd?>()
            val request = AdRequest.Builder(adUnitId).build()
            
            InterstitialAd.load(request, object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialCache[adUnitId] = ad
                    deferred.complete(ad)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    deferred.complete(null)
                }
            })
            deferred.await()
        } as? InterstitialAd
    }

    suspend fun loadAppOpen(adUnitId: String): AppOpenAd? {
        if (adUnitId.isEmpty()) return null
        appOpenCache[adUnitId]?.let { return it }

        return withWaiter(adUnitId) {
            val deferred = CompletableDeferred<AppOpenAd?>()
            val request = AdRequest.Builder(adUnitId).build()

            AppOpenAd.load(request, object : AdLoadCallback<AppOpenAd> {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenCache[adUnitId] = ad
                    deferred.complete(ad)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    deferred.complete(null)
                }
            })
            deferred.await()
        } as? AppOpenAd
    }

    suspend fun loadNative(adUnitId: String): NativeAd? {
        if (adUnitId.isEmpty()) return null
        
        val now = System.currentTimeMillis()
        val lastLoad = nativeCooldown[adUnitId] ?: 0L
        if (now - lastLoad < COOLDOWN_PERIOD && nativeCache.containsKey(adUnitId)) {
            return nativeCache[adUnitId]
        }

        return withWaiter(adUnitId) {
            val deferred = CompletableDeferred<NativeAd?>()
            val request = NativeAdRequest.Builder(adUnitId, listOf(NativeAd.NativeAdType.NATIVE)).build()

            NativeAdLoader.load(request, object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: NativeAd) {
                    nativeCache[adUnitId] = nativeAd
                    nativeCooldown[adUnitId] = System.currentTimeMillis()
                    deferred.complete(nativeAd)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    deferred.complete(null)
                }
            })
            deferred.await()
        } as? NativeAd
    }

    suspend fun loadBanner(adUnitId: String, adSize: AdSize = AdSize.BANNER): BannerAd? {
        if (adUnitId.isEmpty()) return null
        bannerCache[adUnitId]?.let { return it }

        return withWaiter(adUnitId) {
            val deferred = CompletableDeferred<BannerAd?>()
            val request = BannerAdRequest.Builder(adUnitId, adSize).build()

            BannerAd.load(request, object : AdLoadCallback<BannerAd> {
                override fun onAdLoaded(ad: BannerAd) {
                    bannerCache[adUnitId] = ad
                    deferred.complete(ad)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    deferred.complete(null)
                }
            })
            deferred.await()
        } as? BannerAd
    }

    private suspend fun withWaiter(key: String, block: suspend () -> Any?): Any? {
        val waiter = CompletableDeferred<Any?>()
        val isFirst: Boolean
        mutex.withLock {
            val currentWaiters = waiters.getOrPut(key) { mutableListOf() }
            isFirst = currentWaiters.isEmpty()
            currentWaiters.add(waiter)
        }

        if (isFirst) {
            val result = block()
            mutex.withLock {
                waiters.remove(key)?.forEach { it.complete(result) }
            }
            return result
        } else {
            return waiter.await()
        }
    }

    fun getInterstitial(adUnitId: String): InterstitialAd? = interstitialCache.remove(adUnitId)
    fun getAppOpen(adUnitId: String): AppOpenAd? = appOpenCache.remove(adUnitId)
    fun getNative(adUnitId: String): NativeAd? = nativeCache[adUnitId]
    fun getBanner(adUnitId: String): BannerAd? = bannerCache[adUnitId]

    fun recordNativeImpression(tag: String) {
        // Implementation for recording impression if needed by the SDK
    }
}
