package com.photo.editor.presentation.screens.language

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.photo.editor.R
import androidx.compose.ui.unit.sp
import com.photo.editor.core.ui.theme.AppBackground
import com.photo.editor.core.ui.theme.ItemBackground
import com.photo.editor.core.ui.theme.PrimaryColor
import com.photo.editor.core.ui.theme.PrimaryText
import com.photo.editor.core.ui.theme.SecondaryText
import com.photo.editor.core.ui.theme.UnselectedCircle
import com.photo.editor.core.ui.theme.UnselectedStroke
import com.photo.editor.domain.model.LanguageModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(
    viewModel: LanguageViewModel = koinViewModel(),
    onProceed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val languages = uiState.languages

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.lang_select_title),
                            color = PrimaryText,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.lang_select_subtitle),
                            color = SecondaryText,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.saveLanguage(onProceed) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isSaveEnabled) PrimaryColor else Color.DarkGray,
                            contentColor = PrimaryText
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(stringResource(R.string.btn_next))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground)
            )
        },
        containerColor = AppBackground
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(languages) { language ->
                    LanguageItem(
                        language = language,
                        isSelected = language.isSelected,
                        onClick = { viewModel.onLanguageClick(language) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(100.dp)) // Space for native ad
                }
            }

            // Hand Icon Overlay for first launch
            if (uiState.showHandAnimation) {
                // You can add a hand icon animation here
            }

            // Native Ad Placeholder
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(90.dp)
                    .background(ItemBackground)
            ) {
                Text(
                    text = stringResource(R.string.label_ad),
                    color = PrimaryText,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun LanguageItem(language: LanguageModel, isSelected: Boolean, onClick: () -> Unit) {
    val borderColor = if (isSelected) PrimaryColor else UnselectedStroke

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(ItemBackground)
            .border(1.dp, borderColor, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = language.flags),
            contentDescription = null,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = language.languageName,
            color = PrimaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )

        if (isSelected) {
            Icon(
                modifier = Modifier
                    .size(16.dp),
                painter = painterResource(R.drawable.ic_language_selected),
                contentDescription = null,
                tint = PrimaryColor
            )
        } else {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(1.dp, UnselectedCircle, CircleShape)
            )
        }
    }
}
