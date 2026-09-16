package com.photo.editor.presentation.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.data.prefs.DataStorePrefs
import kotlinx.coroutines.launch

class OnboardingViewModel(private val dataStorePrefs: DataStorePrefs) : ViewModel() {
    fun completeOnboarding(onFinish: () -> Unit) {
        viewModelScope.launch {
            dataStorePrefs.setFirstSplash(false)
            onFinish()
        }
    }
}
