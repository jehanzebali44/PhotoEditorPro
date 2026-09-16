package com.photo.editor.presentation.screens.splash

sealed interface NavigationState {
    object Idle : NavigationState
    object NavigateToLanguage : NavigationState
    object NavigateToOnboarding : NavigationState
    object NavigateToMain : NavigationState
    object NavigateToHome : NavigationState
    object NavigateToPremium : NavigationState
    object ADFailed : NavigationState
}

sealed interface AdState {
    object Idle : AdState
    object Loading : AdState
    object Loaded : AdState
    object Failed : AdState
    object Shown : AdState
}

sealed interface ConsentState {
    object Idle : ConsentState
    object Required : ConsentState
    object Obtained : ConsentState
    object NotRequired : ConsentState
}
