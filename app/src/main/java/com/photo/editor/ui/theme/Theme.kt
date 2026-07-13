package com.photo.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun PhotoEditorTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = lightColorScheme(
        primary = BluePrimary,
        onPrimary = Color.White,
        primaryContainer = BluePrimary.copy(alpha = 0.1f),
        onPrimaryContainer = BluePrimary,
        secondary = BluePrimary,
        onSecondary = Color.White,
        background = Color.White,
        surface = Color.White,
        onSurface = Color.Black,
        onSurfaceVariant = Color.Gray
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
