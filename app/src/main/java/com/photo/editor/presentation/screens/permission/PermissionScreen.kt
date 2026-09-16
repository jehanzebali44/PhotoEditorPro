package com.photo.editor.presentation.screens.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.photo.editor.R
import androidx.core.content.ContextCompat

@Composable
fun PermissionScreen(onPermissionGranted: () -> Unit) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    
    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        if (permissions.values.all { it }) onPermissionGranted()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 24.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(24.dp))
            Box(modifier = Modifier.size(180.dp).background(Color(0xFF1E1E1E), CircleShape), contentAlignment = Alignment.Center) {
                Icon(imageVector = Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(90.dp), tint = MaterialTheme.colorScheme.primary)
                Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(36.dp).align(Alignment.TopStart).offset(x = 16.dp, y = 16.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(36.dp).align(Alignment.TopEnd).offset(x = (-16).dp, y = 16.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(text = stringResource(R.string.perm_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = stringResource(R.string.perm_desc), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = Color.Gray, lineHeight = 24.sp)
            Spacer(modifier = Modifier.height(32.dp))
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF333333))) {
                Column(modifier = Modifier.padding(16.dp)) {
                    PermissionInfoItem(icon = Icons.Default.Image, iconBgColor = Color(0xFF1A237E), iconTintColor = Color(0xFF4F6EF6), title = stringResource(R.string.perm_item_title_1), description = stringResource(R.string.perm_item_desc_1))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFF2C2C2C))
                    PermissionInfoItem(icon = Icons.Default.AutoFixHigh, iconBgColor = Color(0xFF311B92), iconTintColor = Color(0xFFFF6B6B), title = stringResource(R.string.perm_item_title_2), description = stringResource(R.string.perm_item_desc_2))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFF2C2C2C))
                    PermissionInfoItem(icon = Icons.Default.Shield, iconBgColor = Color(0xFF1B5E20), iconTintColor = Color(0xFF4CAF50), title = stringResource(R.string.perm_item_title_3), description = stringResource(R.string.perm_item_desc_3))
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.perm_privacy_note), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(48.dp))
        }
        Button(onClick = { if (hasPermissions(context, permissionsToRequest)) onPermissionGranted() else launcher.launch(permissionsToRequest) }, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp).height(64.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = stringResource(R.string.btn_allow_access), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PermissionInfoItem(icon: ImageVector, iconBgColor: Color, iconTintColor: Color, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(48.dp).background(iconBgColor.copy(alpha = 0.2f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = iconTintColor) }
        Spacer(modifier = Modifier.width(16.dp))
        Column { Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White); Text(text = description, style = MaterialTheme.typography.bodySmall, color = Color.Gray) }
    }
}

private fun hasPermissions(context: Context, permissions: Array<String>): Boolean {
    return permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
}
