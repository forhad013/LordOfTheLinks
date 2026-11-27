package com.greenrobotdev.lordofthelinks.notification

/** Shows app notifications. One implementation per platform; callers only know this interface. */
interface NotificationManager {
    fun show(notification: AppNotification)
    fun cancel(id: String)
    /** False when the user turned notifications off (or never granted the permission). */
    fun isEnabled(): Boolean
}

/**
 * One notification. [id] is stable per subject (e.g. one per link), so showing it again replaces it.
 * [linkId], when set, is opened when the user taps the notification.
 */
data class AppNotification(
    val id: String,
    val channel: NotificationChannel,
    val title: String,
    val text: String,
    val linkId: String? = null,
)

/** Kinds of notification. A new kind is a new entry; each becomes its own system channel. */
enum class NotificationChannel(val id: String, val displayName: String) {
    Reminders("reminders", "Reminders"),
}
