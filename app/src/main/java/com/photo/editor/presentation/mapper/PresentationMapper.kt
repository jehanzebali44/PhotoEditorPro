package com.photo.editor.presentation.mapper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.photo.editor.domain.model.ColorModel
import com.photo.editor.domain.model.Point

fun ColorModel.toComposeColor(): Color = Color(red, green, blue, alpha)

fun Color.toDomainColor(): ColorModel = ColorModel(red, green, blue, alpha)

fun Point.toOffset(): Offset = Offset(x, y)

fun Offset.toPoint(): Point = Point(x, y)

fun com.photo.editor.domain.model.TextAlignment.toComposeTextAlign(): androidx.compose.ui.text.style.TextAlign =
    when (this) {
        com.photo.editor.domain.model.TextAlignment.Left -> androidx.compose.ui.text.style.TextAlign.Left
        com.photo.editor.domain.model.TextAlignment.Center -> androidx.compose.ui.text.style.TextAlign.Center
        com.photo.editor.domain.model.TextAlignment.Right -> androidx.compose.ui.text.style.TextAlign.Right
    }

fun androidx.compose.ui.text.style.TextAlign.toDomainTextAlign(): com.photo.editor.domain.model.TextAlignment =
    when (this) {
        androidx.compose.ui.text.style.TextAlign.Left -> com.photo.editor.domain.model.TextAlignment.Left
        androidx.compose.ui.text.style.TextAlign.Center -> com.photo.editor.domain.model.TextAlignment.Center
        androidx.compose.ui.text.style.TextAlign.Right -> com.photo.editor.domain.model.TextAlignment.Right
        else -> com.photo.editor.domain.model.TextAlignment.Center
    }
