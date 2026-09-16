package com.photo.editor.core.ads

import android.app.Activity
import android.content.Context
import android.provider.Settings
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.math.BigInteger
import java.security.MessageDigest

class AdsConsentManager(private val context: Context) {
    private val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)

    fun interface OnConsentCheckLevelListener {
        fun onConsentCheckLevel(canRequestAds: Boolean)
    }

    fun canRequestAds(): Boolean {
        return consentInformation.canRequestAds()
    }

    fun requestConsentInfoUpdate(
        activity: Activity,
        onConsentCheckLevelListener: OnConsentCheckLevelListener
    ) {
        val debugSettings = ConsentDebugSettings.Builder(context)
            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            .addTestDeviceHashedId(getAdmobDeviceId())
            .build()

        val params = ConsentRequestParameters.Builder()
            .setConsentDebugSettings(debugSettings)
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    onConsentCheckLevelListener.onConsentCheckLevel(canRequestAds())
                }
            },
            { requestConsentError ->
                onConsentCheckLevelListener.onConsentCheckLevel(canRequestAds())
            }
        )
    }

    private fun getAdmobDeviceId(): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        return md5(androidId).uppercase()
    }

    private fun md5(s: String): String {
        val md = MessageDigest.getInstance("MD5")
        return BigInteger(1, md.digest(s.toByteArray())).toString(16).padStart(32, '0')
    }
}
