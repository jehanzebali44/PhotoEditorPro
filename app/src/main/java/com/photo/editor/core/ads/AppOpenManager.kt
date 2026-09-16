package com.photo.editor.core.ads

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdActivity
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.photo.editor.PhotoEditorApp
import com.photo.editor.core.extensions.hideNavigationBar
import com.photo.editor.core.extensions.isActivityAlive
import com.photo.editor.core.extensions.isInternetAvailable
import com.photo.editor.core.extensions.restoreSystemBars
import com.photo.editor.core.extensions.showLogsAppOpen
import com.photo.editor.domain.repository.AdRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.Date
import kotlin.getValue
import kotlin.time.Duration.Companion.milliseconds

/**
 * AppOpenManager converted to Google Mobile Ads Next-Gen SDK (ads-mobile-sdk).
 * Note: All ad event callbacks are delivered on a background thread.
 * UI operations are explicitly posted to the main thread.
 */
class AppOpenManager(
    private val application: PhotoEditorApp
) : Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver, KoinComponent
{

    private val adRepository: AdRepository by inject()
    private val adLoadingController: AdLoadingController by inject()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var isLoadingAd = false
    private var isShowingAd = false
    private var isShowPending = false
    private var loadTime: Long = 0L
    private var currentActivity: Activity? = null

    companion object {
        private var appOpenAd: AppOpenAd? = null
    }

    init {
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

    }

    override fun onStart(owner: LifecycleOwner) {

        isShowPending = true
        scope.launch {
            // Small delay to allow To Compose UI to set Splash/Premium flags during cold start or navigation
            delay(200.milliseconds)
            if (isShowPending) {
                if (shouldShowAdPrecondition()) {
                    showAdIfAvailable()
                    isShowPending = false
                } else {
                    val keyguardManager = application.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                    if (!keyguardManager.isKeyguardLocked) {
                        // If it's not locked, but still precondition failed, it's blocked by Splash/Premium etc.
                        // We should not try to show it again in onActivityResumed for this foreground session.
                        isShowPending = false
                    }
                }
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        isShowPending = false
    }

    fun canShowAppOpenAd(): Boolean {
        return shouldShowAdPrecondition()
    }

    private fun shouldShowAdPrecondition(): Boolean {
        if (application.isPurchased) {
            //   showLogsAppOpen("onResumeAppOpen Blocked (Purchased)")
            return false
        }
        val config = adRepository.appConfig.value
        if (!config.appOpenResume.toShow) {
            //  showLogsAppOpen("onResumeAppOpen Blocked (Config disabled)")
            return false
        }

        // Block App Open on resume when Splash or Premium screens are showing
        if (PhotoEditorApp.isSplashShowing || PhotoEditorApp.isPremiumShowing) {
            // showLogsAppOpen("onResumeAppOpen Blocked (Splash: ${MyApp.isSplashShowing}, Premium: ${MyApp.isPremiumShowing})")
            return false
        }

        val keyguardManager = application.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguardManager.isKeyguardLocked) {
            showLogsAppOpen("onResumeAppOpen Blocked (Keyguard locked)")
            return false
        }

        // Block if another ad is already showing (e.g. AdActivity is active)
        val activity = currentActivity
        if (activity == null) {
            showLogsAppOpen("onResumeAppOpen Blocked (No current activity)")
            return false
        }

        val activityName = activity.javaClass.name
        if (activity is AdActivity ||
            activityName.contains("AdActivity", ignoreCase = true) ||
            activityName.contains("com.google.android.gms.ads", ignoreCase = true) ||
            activityName.contains("com.google.android.libraries.ads", ignoreCase = true)) {
            showLogsAppOpen("onResumeAppOpen Blocked by AdActivity ($activityName)")
            return false
        }

        if (!activity.isInternetAvailable()) {
            showLogsAppOpen("onResumeAppOpen Blocked (No internet)")
            return false
        }

        return true
    }

    private fun isAdAvailable(): Boolean {
        return appOpenAd != null && wasLoadTimeLessThanNHoursAgo(4)
    }

    private fun wasLoadTimeLessThanNHoursAgo(numHours: Long): Boolean {
        val dateDifference = System.currentTimeMillis() - loadTime
        val numMilliSecondsPerHour: Long = 3600000
        return dateDifference < numMilliSecondsPerHour * numHours
    }

    private fun showAdIfAvailable() {
        if (currentActivity == null) return

        if (isShowingAd || isLoadingAd) return

        if (!shouldShowAdPrecondition()) return

        if (isAdAvailable()) {
            val ad = appOpenAd ?: return
            isShowingAd = true
            adLoadingController.show(scope, 1000L) {
                val currentAct = currentActivity
                if (currentAct != null && shouldShowAdPrecondition()) {
                    setupAdCallbacksAndShow(currentAct, ad)
                } else {
                    isShowingAd = false
                    AdLoadingState.hide()
                }
            }
        } else {
            isLoadingAd = true
            AdLoadingState.show()
            val adId = adRepository.appConfig.value.appOpenResume.adId
            if (adId.isEmpty()) {
                isLoadingAd = false
                AdLoadingState.hide()
                return
            }
            showLogsAppOpen("onResumeAppOpen Requesting for loading ad")
            val request = AdRequest.Builder(adId).build()
            AppOpenAd.load(request, object : AdLoadCallback<AppOpenAd> {
                override fun onAdLoaded(ad: AppOpenAd) {
                    isLoadingAd = false
                    AdLoadingState.hide()
                    appOpenAd = ad
                    loadTime = System.currentTimeMillis()
                    showLogsAppOpen("onResumeAppOpen ad loaded successfully...")

                    isShowingAd = true
                    adLoadingController.show(scope, 1000L) {
                        val currentAct = currentActivity
                        if (currentAct != null && shouldShowAdPrecondition()) {

                            setupAdCallbacksAndShow(currentAct, ad)
                        } else {
                            showLogsAppOpen("onResumeAppOpen Ad loaded but precondition failed after delay, hiding loading state.")
                            isShowingAd = false
                            AdLoadingState.hide()
                        }
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    isLoadingAd = false
                    AdLoadingState.hide()
                    showLogsAppOpen("onResumeAppOpen Failed to load App Open Ad: ${adError.message}")
                }
            })
        }
    }

    private fun setupAdCallbacksAndShow(activity: Activity, ad: AppOpenAd) {
        isShowPending = false
        ad.adEventCallback = object : AppOpenAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                showLogsAppOpen("onResumeAppOpen Ad Dismissed")
                appOpenAd = null
                isShowingAd = false
                AdLoadingState.hide()
                activity.isActivityAlive {
                    it.restoreSystemBars()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                showLogsAppOpen("onResumeAppOpen Ad Failed to Show: ${error.message}")
                appOpenAd = null
                isShowingAd = false
                AdLoadingState.hide()
                activity.isActivityAlive {
                    it.restoreSystemBars()
                }
            }

            override fun onAdShowedFullScreenContent() {
                showLogsAppOpen("onResumeAppOpen Ad Showed")
                isShowingAd = true
                activity.isActivityAlive { it.hideNavigationBar() }
            }
        }

        isShowingAd = true
        ad.show(activity)
    }

    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
        if (isAdActivity(activity)) {
            activity.hideNavigationBar()
        }
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
        if (isAdActivity(activity)) {
            activity.hideNavigationBar()
        }

        if (isShowPending && shouldShowAdPrecondition()) {
            showAdIfAvailable()
            isShowPending = false
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (isAdActivity(activity)) {
            activity.hideNavigationBar()
        }
    }

    private fun isAdActivity(activity: Activity): Boolean {
        val name = activity.javaClass.name
        return activity is AdActivity ||
                name.contains("AdActivity", ignoreCase = true) ||
                name.contains("com.google.android.gms.ads", ignoreCase = true) ||
                name.contains("com.google.android.libraries.ads", ignoreCase = true)
    }

    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity == activity) {
            currentActivity = null
        }
    }

    private fun clearAd() {
        appOpenAd = null
        isLoadingAd = false
        isShowingAd = false
        loadTime = 0L
    }
}
