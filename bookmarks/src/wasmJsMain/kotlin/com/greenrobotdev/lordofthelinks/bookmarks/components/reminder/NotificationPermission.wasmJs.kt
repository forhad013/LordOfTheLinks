package com.greenrobotdev.lordofthelinks.bookmarks.components.reminder

import androidx.compose.runtime.Composable

// No reminder notifications on this platform yet, so there is nothing to ask for or warn about
@Composable
actual fun rememberNotificationPermission(): NotificationPermission = NotificationPermission(granted = true) {}
