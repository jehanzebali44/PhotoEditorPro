package com.photo.editor.domain.usecase

import com.photo.editor.domain.model.FrameAsset
import com.photo.editor.domain.repository.FrameRepository

class GetFramesUseCase(private val repository: FrameRepository) {
    operator fun invoke(): List<FrameAsset> = repository.getAllFrames()
    
    fun getCategories(): List<String> = repository.getCategories()
    
    fun getFramesByCategory(category: String): List<FrameAsset> = 
        repository.getFramesByCategory(category)
}
