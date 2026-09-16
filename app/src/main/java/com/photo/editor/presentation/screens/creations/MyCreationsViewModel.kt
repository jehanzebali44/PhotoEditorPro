package com.photo.editor.presentation.screens.creations

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.domain.usecase.GetCreationsUseCase
import kotlinx.coroutines.launch

class MyCreationsViewModel(
    private val getCreationsUseCase: GetCreationsUseCase
) : ViewModel() {

    var creations by mutableStateOf<List<Uri>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    fun loadCreations() {
        viewModelScope.launch {
            isLoading = true
            creations = getCreationsUseCase()
            isLoading = false
        }
    }
}
