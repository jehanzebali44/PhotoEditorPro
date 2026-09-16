package com.photo.editor.core.extensions

import android.app.Activity
import android.util.Log
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

fun showLogsBanner(message: String) {
    Log.i("banner_ad_log", message)

}
fun showLogsNative(message: String) {
    Log.i("native_ad_log", message)

}

fun showLogsRewarded(message: String) {
    Log.i("rewarded_ad_log", message)

}

fun showLogsAppOpen(message: String) {
    Log.i("app_open_ad_log", message)
}

fun showLogsInter(message: String) {

    Log.i("interstitial_ad_log", message)
}

fun Activity.restoreSystemBars() {
    WindowCompat.getInsetsController(window, window.decorView).show(
        WindowInsetsCompat.Type.systemBars()
    )
}