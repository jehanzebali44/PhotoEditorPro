package com.photo.editor.presentation.screens.gallery

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photo.editor.data.prefs.DataStorePrefs
import com.photo.editor.domain.repository.Album
import com.photo.editor.domain.usecase.GetGalleryAlbumsUseCase
import com.photo.editor.domain.usecase.GetGalleryImagesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PermissionStatus {
    GRANTED, DENIED, LIMITED, NOT_DETERMINED, CHECKING
}

class GalleryViewModel(
    private val getGalleryImagesUseCase: GetGalleryImagesUseCase,
    private val getGalleryAlbumsUseCase: GetGalleryAlbumsUseCase,
    private val dataStorePrefs: DataStorePrefs
) : ViewModel() {

    var images by mutableStateOf<List<Uri>>(emptyList())
        private set

    var albums by mutableStateOf<List<Album>>(emptyList())
        private set

    var selectedAlbumId by mutableStateOf<String?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var permissionStatus by mutableStateOf(PermissionStatus.CHECKING)
        private set

    var deniedCount by mutableIntStateOf(0)
        private set

    var cameraPermissionStatus by mutableStateOf(PermissionStatus.CHECKING)
        private set

    var cameraDeniedCount by mutableIntStateOf(0)
        private set

    var scrollIndex by mutableIntStateOf(0)
    var scrollOffset by mutableIntStateOf(0)

    private var isDataLoaded = false

    init {
        viewModelScope.launch {
            deniedCount = dataStorePrefs.permissionDeniedCount.first()
        }
        viewModelScope.launch {
            cameraDeniedCount = dataStorePrefs.cameraPermissionDeniedCount.first()
        }
    }

    fun updatePermissionStatus(status: PermissionStatus) {
        permissionStatus = status
        
        if (status == PermissionStatus.GRANTED || status == PermissionStatus.LIMITED) {
            if (status == PermissionStatus.GRANTED) {
                resetDeniedCount()
            }
            
            // Only load data if we haven't loaded yet or if albums are empty (fresh start from HomeScreen)
            if (!isDataLoaded || albums.isEmpty()) {
                isDataLoaded = true
                loadGalleryData()
            }
        }
    }

    fun updateCameraPermissionStatus(status: PermissionStatus) {
        cameraPermissionStatus = status
        if (status == PermissionStatus.GRANTED) {
            resetCameraDeniedCount()
        }
    }

    private fun loadGalleryData() {
        loadAlbums()
        loadImages()
    }

    fun loadImages(albumId: String? = selectedAlbumId) {
        selectedAlbumId = albumId
        viewModelScope.launch {
            isLoading = true
            images = withContext(Dispatchers.IO) {
                getGalleryImagesUseCase(albumId)
            }
            isLoading = false
        }
    }

    fun loadAlbums() {
        viewModelScope.launch {
            albums = withContext(Dispatchers.IO) {
                getGalleryAlbumsUseCase()
            }
        }
    }

    fun onPermissionDenied() {
        viewModelScope.launch {
            dataStorePrefs.incrementPermissionDeniedCount()
            deniedCount = dataStorePrefs.permissionDeniedCount.first()
            permissionStatus = PermissionStatus.DENIED
        }
    }

    private fun resetDeniedCount() {
        viewModelScope.launch {
            dataStorePrefs.resetPermissionDeniedCount()
            deniedCount = 0
        }
    }

    fun onCameraPermissionDenied() {
        viewModelScope.launch {
            dataStorePrefs.incrementCameraPermissionDeniedCount()
            cameraDeniedCount = dataStorePrefs.cameraPermissionDeniedCount.first()
            cameraPermissionStatus = PermissionStatus.DENIED
        }
    }

    private fun resetCameraDeniedCount() {
        viewModelScope.launch {
            dataStorePrefs.resetCameraPermissionDeniedCount()
            cameraDeniedCount = 0
        }
    }
}
