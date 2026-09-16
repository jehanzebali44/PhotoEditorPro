package com.photo.editor.data.repository

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.google.gson.Gson
import com.photo.editor.domain.model.ads.AppConfig
import com.photo.editor.domain.repository.AdRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class AdRepositoryImpl(private val gson: Gson) : AdRepository {
    private val remoteConfig: FirebaseRemoteConfig = FirebaseRemoteConfig.getInstance()
    private val _appConfig = MutableStateFlow(AppConfig())
    override val appConfig: StateFlow<AppConfig> = _appConfig.asStateFlow()

    init {
        val configSettings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(3600)
            .build()
        remoteConfig.setConfigSettingsAsync(configSettings)
    }

    override suspend fun fetchAndActivate() {
        try {
            val activated = remoteConfig.fetchAndActivate().await()
            if (activated) {
                val json = remoteConfig.getString("app_config")
                if (json.isNotEmpty()) {
                    val config = gson.fromJson(json, AppConfig::class.java)
                    _appConfig.emit(config)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
