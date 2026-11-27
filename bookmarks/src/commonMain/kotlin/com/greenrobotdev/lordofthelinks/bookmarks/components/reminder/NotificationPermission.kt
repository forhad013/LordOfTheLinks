package com.greenrobotdev.lordofthelinks.bookmarks.components.reminder

import androidx.compose.runtime.Composable

/** Whether reminder notifications can show, and a way to ask the user (Android 13+). */
class NotificationPermission(val granted: Boolean, val request: () -> Unit)

@Composable
expect fun rememberNotificationPermission(): NotificationPermission
