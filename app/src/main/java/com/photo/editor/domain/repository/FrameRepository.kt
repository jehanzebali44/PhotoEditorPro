package com.photo.editor.domain.repository

import com.photo.editor.domain.model.FrameAsset

interface FrameRepository {
    fun getAllFrames(): List<FrameAsset>
    fun getCategories(): List<String>
    fun getFramesByCategory(category: String): List<FrameAsset>
}
