package com.photo.editor.presentation.states

sealed interface ConsentState {
    object Idle : ConsentState
    object RequiresConsent : ConsentState
    object Completed : ConsentState
}

