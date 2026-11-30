package com.greenrobotdev.lordofthelinks.bookmarks.components.reminder

import android.Manifest
import android.app.NotificationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    // On 13+ this is also false until POST_NOTIFICATIONS is granted
    fun enabled() = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    var granted by remember { mutableStateOf(enabled()) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = enabled() }
    return NotificationPermission(granted) {
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
