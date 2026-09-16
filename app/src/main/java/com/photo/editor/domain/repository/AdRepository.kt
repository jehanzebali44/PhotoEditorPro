package com.photo.editor.domain.repository

import com.photo.editor.domain.model.ads.AppConfig
import kotlinx.coroutines.flow.StateFlow

interface AdRepository {
    val appConfig: StateFlow<AppConfig>
    suspend fun fetchAndActivate()
}
