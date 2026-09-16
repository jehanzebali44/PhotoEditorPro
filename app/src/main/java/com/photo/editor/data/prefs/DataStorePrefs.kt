package com.photo.editor.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DataStorePrefs(private val context: Context) {

    companion object {
        val IS_PURCHASED = booleanPreferencesKey("is_purchased")
        val IS_CONSENT = booleanPreferencesKey("is_consent")
        val IS_FIRST_SPLASH = booleanPreferencesKey("is_first_splash")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val SELECTED_LANGUAGE_CODE = stringPreferencesKey("selected_language_code")
        val LANGUAGE_SELECTED = booleanPreferencesKey("language_selected")
        val LANGUAGE_HAND_SHOWN = booleanPreferencesKey("language_hand_shown")
        val SELECTED_LANGUAGE_DATA = stringPreferencesKey("selected_language_data")
        val PERMISSION_DENIED_COUNT = intPreferencesKey("permission_denied_count")
        val CAMERA_PERMISSION_DENIED_COUNT = intPreferencesKey("camera_permission_denied_count")
    }

    val isPurchased: Flow<Boolean> = context.dataStore.data.map { it[IS_PURCHASED] ?: false }
    val isConsent: Flow<Boolean> = context.dataStore.data.map { it[IS_CONSENT] ?: false }
    val isFirstSplash: Flow<Boolean> = context.dataStore.data.map { it[IS_FIRST_SPLASH] ?: true }
    val selectedLanguage: Flow<String?> = context.dataStore.data.map { it[SELECTED_LANGUAGE] }
    val permissionDeniedCount: Flow<Int> = context.dataStore.data.map { it[PERMISSION_DENIED_COUNT] ?: 0 }
    val cameraPermissionDeniedCount: Flow<Int> = context.dataStore.data.map { it[CAMERA_PERMISSION_DENIED_COUNT] ?: 0 }

    fun getSelectedLanguageCode(): Flow<String> = context.dataStore.data.map { it[SELECTED_LANGUAGE_CODE] ?: "" }
    fun getLanguageSelected(): Flow<Boolean> = context.dataStore.data.map { it[LANGUAGE_SELECTED] ?: false }
    fun getLanguageHandShown(): Flow<Boolean> = context.dataStore.data.map { it[LANGUAGE_HAND_SHOWN] ?: false }

    suspend fun setPurchased(purchased: Boolean) {
        context.dataStore.edit { it[IS_PURCHASED] = purchased }
    }

    suspend fun setConsent(consent: Boolean) {
        context.dataStore.edit { it[IS_CONSENT] = consent }
    }

    suspend fun setFirstSplash(firstSplash: Boolean) {
        context.dataStore.edit { it[IS_FIRST_SPLASH] = firstSplash }
    }

    suspend fun setSelectedLanguage(language: String) {
        context.dataStore.edit { it[SELECTED_LANGUAGE] = language }
    }

    suspend fun setSelectedLanguageCode(code: String) {
        context.dataStore.edit { it[SELECTED_LANGUAGE_CODE] = code }
    }

    suspend fun setLanguageSelected(selected: Boolean) {
        context.dataStore.edit { it[LANGUAGE_SELECTED] = selected }
    }

    suspend fun setLanguageHandShown(shown: Boolean) {
        context.dataStore.edit { it[LANGUAGE_HAND_SHOWN] = shown }
    }

    suspend fun setSelectedLanguageData(data: String) {
        context.dataStore.edit { it[SELECTED_LANGUAGE_DATA] = data }
    }

    suspend fun setPermissionDeniedCount(count: Int) {
        context.dataStore.edit { it[PERMISSION_DENIED_COUNT] = count }
    }

    suspend fun incrementPermissionDeniedCount() {
        context.dataStore.edit {
            val current = it[PERMISSION_DENIED_COUNT] ?: 0
            it[PERMISSION_DENIED_COUNT] = current + 1
        }
    }

    suspend fun resetPermissionDeniedCount() {
        context.dataStore.edit { it[PERMISSION_DENIED_COUNT] = 0 }
    }

    suspend fun incrementCameraPermissionDeniedCount() {
        context.dataStore.edit {
            val current = it[CAMERA_PERMISSION_DENIED_COUNT] ?: 0
            it[CAMERA_PERMISSION_DENIED_COUNT] = current + 1
        }
    }

    suspend fun resetCameraPermissionDeniedCount() {
        context.dataStore.edit { it[CAMERA_PERMISSION_DENIED_COUNT] = 0 }
    }
}
