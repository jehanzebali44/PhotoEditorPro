package com.photo.editor.presentation.screens.editor

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.core.dispatcher.DispatcherProvider
import com.photo.editor.domain.model.*
import com.photo.editor.domain.usecase.ComposeEditedImageUseCase
import com.photo.editor.domain.usecase.SaveImageUseCase
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditorViewModel(
    private val composeEditedImageUseCase: ComposeEditedImageUseCase,
    private val saveImageUseCase: SaveImageUseCase,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {
    private var _initialUri by mutableStateOf<Uri?>(null)
    val initialUri get() = _initialUri

    var currentUri by mutableStateOf<Uri?>(null)
        private set

    private val stateHistory = mutableStateListOf<EditorState>()
    private var currentStateIndex by mutableIntStateOf(-1)

    val editorState: EditorState? by derivedStateOf {
        if (currentStateIndex >= 0 && currentStateIndex < stateHistory.size) stateHistory[currentStateIndex] else null
    }

    fun setInitialImage(uri: Uri) {
        if (_initialUri == null) {
            _initialUri = uri
            currentUri = uri
            val initialState = EditorState(uri.toString())
            stateHistory.clear()
            stateHistory.add(initialState)
            currentStateIndex = 0
        }
    }

    private fun updateHistory(newState: EditorState) {
        while (stateHistory.size > currentStateIndex + 1) stateHistory.removeAt(stateHistory.size - 1)
        stateHistory.add(newState)
        currentStateIndex = stateHistory.size - 1
    }

    fun applyCrop(newState: EditorState) = updateHistory(newState)
    fun applyFilter(filterType: FilterType, intensity: Float) { editorState?.let { updateHistory(it.copy(filterType = filterType, filterIntensity = intensity)) } }
    fun applyAdjustments(adjustments: Map<AdjustmentType, Float>) { editorState?.let { updateHistory(it.copy(adjustments = adjustments)) } }
    fun applyEffect(effectType: EffectType, intensity: Float) { editorState?.let { updateHistory(it.copy(effectType = effectType, effectIntensity = intensity)) } }
    fun applyBlur(blurData: BlurData) { editorState?.let { updateHistory(it.copy(blurData = blurData)) } }
    fun applyTextLayers(textLayers: List<TextLayer>) { editorState?.let { updateHistory(it.copy(textLayers = textLayers)) } }
    fun applyFrame(frameData: FrameData) { editorState?.let { updateHistory(it.copy(frameData = frameData)) } }
    fun applyDrawing(drawingData: DrawingData) { editorState?.let { updateHistory(it.copy(drawingData = drawingData)) } }

    fun undo() { if (currentStateIndex > 0) currentStateIndex-- }
    fun redo() { if (currentStateIndex < stateHistory.size - 1) currentStateIndex++ }

    val canUndo: Boolean by derivedStateOf { currentStateIndex > 0 }
    val canRedo: Boolean by derivedStateOf { currentStateIndex < stateHistory.size - 1 }

    fun updateBaseAspectRatio(ratio: Float) {
        val state = editorState ?: return
        if (state.baseAspectRatio == ratio) return
        for (i in stateHistory.indices) { if (stateHistory[i].baseAspectRatio == 1f) stateHistory[i] = stateHistory[i].copy(baseAspectRatio = ratio) }
    }

    fun saveToCache(bitmap: Bitmap): Uri = saveImageUseCase.saveToCache(bitmap)

    fun saveCurrentState(context: Context, onSaved: (Uri) -> Unit) {
        val state = editorState ?: return
        viewModelScope.launch(dispatcherProvider.main) {
            val savedUri = withContext(dispatcherProvider.io) {
                val composedBitmap = composeEditedImageUseCase(context, state) ?: return@withContext null
                saveImageUseCase.saveBitmap(composedBitmap, "EDITOR")
            }
            savedUri?.let { onSaved(it) }
        }
    }
}
