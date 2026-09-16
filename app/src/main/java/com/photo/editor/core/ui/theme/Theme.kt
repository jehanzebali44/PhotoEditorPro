package com.photo.editor.core.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryColor,
    onPrimary = PrimaryText,
    primaryContainer = PrimaryColor.copy(alpha = 0.2f),
    onPrimaryContainer = PrimaryColor,
    secondary = SecondaryText,
    onSecondary = PrimaryText,
    background = AppBackground,
    onBackground = PrimaryText,
    surface = ItemBackground,
    onSurface = PrimaryText,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = SecondaryText,
    outline = UnselectedStroke,
    error = Color(0xFFCF6679),
    onError = Color.Black
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryColor,
    onPrimary = Color.White,
    primaryContainer = PrimaryColor.copy(alpha = 0.1f),
    onPrimaryContainer = PrimaryColor,
    secondary = GrayText,
    onSecondary = Color.White,
    background = LightGrayBackground,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = GrayText,
    outline = Color(0xFFCCCCCC),
    error = Color(0xFFB00020),
    onError = Color.White
)

@Composable
fun PhotoEditorTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
