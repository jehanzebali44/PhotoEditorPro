package com.photo.editor.presentation.screens.splash

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.photo.editor.PhotoEditorApp
import com.photo.editor.R
import com.photo.editor.core.extensions.hideSystemBars
import com.photo.editor.core.extensions.showSystemBars
import org.koin.androidx.compose.koinViewModel

@Composable
fun SplashScreen(
    activity: ComponentActivity,
    viewModel: SplashViewModel = koinViewModel(),
    onNavigateNext: (NavigationState) -> Unit
) {
    DisposableEffect(Unit) {
        PhotoEditorApp.isSplashShowing = true
        onDispose {
            PhotoEditorApp.isSplashShowing = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigationState.collect { state ->
            if (state !is NavigationState.Idle) {
                activity.showSystemBars()
                onNavigateNext(state)
            }
        }
    }
    LaunchedEffect(Unit) {
       activity.hideSystemBars()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 4.dp.toPx()
            val circleColor = Color(0xFF1A1A2E)
            
            // Top-left circles
            drawCircle(color = circleColor, radius = 80.dp.toPx(), center = Offset(0f, 0f), style = Stroke(strokeWidth))
            drawCircle(color = circleColor, radius = 115.dp.toPx(), center = Offset(0f, 0f), style = Stroke(strokeWidth))
            drawCircle(color = circleColor, radius = 150.dp.toPx(), center = Offset(0f, 0f), style = Stroke(strokeWidth))

            // Bottom-right circles
            drawCircle(color = circleColor, radius = 80.dp.toPx(), center = Offset(size.width, size.height), style = Stroke(strokeWidth))
            drawCircle(color = circleColor, radius = 115.dp.toPx(), center = Offset(size.width, size.height), style = Stroke(strokeWidth))
            drawCircle(color = circleColor, radius = 150.dp.toPx(), center = Offset(size.width, size.height), style = Stroke(strokeWidth))
        }
        
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(0.7f))

            Image(
                painter = painterResource(id = R.drawable.img_splash),
                contentDescription = null,
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(20.dp))
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(style = SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 38.sp)) {
                        append("Pixel ")
                    }
                    withStyle(style = SpanStyle(color = Color(0xFF5C7CF2), fontWeight = FontWeight.Bold, fontSize = 38.sp)) {
                        append("Flow")
                    }
                }
            )

            Text(
                text = stringResource(R.string.brand_studio),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.weight(0.5f))

            CircularProgressIndicator(
                modifier = Modifier.size(40.dp),
                color = Color(0xFF5C7CF2),
                strokeWidth = 3.5.dp
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = stringResource(R.string.splash_ads_note),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(56.dp))
        }
    }
}
