package com.greenrobotdev.lordofthelinks.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.app.NotificationChannel as PlatformChannel
import android.app.NotificationManager as PlatformNotificationManager

/** Posts notifications with the platform API (minSdk 28, so channels are always available). */
class AndroidNotificationManager(private val context: Context) : NotificationManager {

    private val platform = context.getSystemService(PlatformNotificationManager::class.java)

    override fun show(notification: AppNotification) {
        if (!isEnabled()) return
        ensureChannel(notification.channel)
        val built = Notification.Builder(context, notification.channel.id)
            // shortcut: system reminder icon, swap for a branded monochrome drawable when one exists
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(notification.title)
            .setContentText(notification.text)
            .setAutoCancel(true)
            .setContentIntent(tapIntent(notification))
            .build()
        // The string id is the tag, so the int id can stay constant
        platform.notify(notification.id, 0, built)
    }

    override fun cancel(id: String) = platform.cancel(id, 0)

    override fun isEnabled(): Boolean = platform.areNotificationsEnabled()

    private fun ensureChannel(channel: NotificationChannel) {
        if (platform.getNotificationChannel(channel.id) == null) {
            platform.createNotificationChannel(
                PlatformChannel(channel.id, channel.displayName, PlatformNotificationManager.IMPORTANCE_DEFAULT),
            )
        }
    }

    /** Opens the app's launcher activity, which reads [EXTRA_LINK_ID]. */
    private fun tapIntent(notification: AppNotification): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        notification.linkId?.let { intent.putExtra(EXTRA_LINK_ID, it) }
        return PendingIntent.getActivity(
            context,
            notification.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val EXTRA_LINK_ID = "com.greenrobotdev.lordofthelinks.extra.LINK_ID"
    }
}
