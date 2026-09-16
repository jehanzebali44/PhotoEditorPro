package com.photo.editor.domain.usecase

import android.net.Uri
import com.photo.editor.domain.repository.CreationsRepository

class GetCreationsUseCase(private val repository: CreationsRepository) {
    operator fun invoke(): List<Uri> = repository.getAllCreations()
}
