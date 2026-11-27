package com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.greenrobotdev.lordofthelinks.model.repository.LinkRepository
import com.greenrobotdev.lordofthelinks.notification.AppNotification
import com.greenrobotdev.lordofthelinks.notification.NotificationChannel
import com.greenrobotdev.lordofthelinks.notification.NotificationManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * One unique delayed work per link. WorkManager keeps it across app kills and reboots; it can run
 * a few minutes late while the phone dozes (no exact-alarm permission needed).
 */
class WorkManagerReminderManager(context: Context) : ReminderManager {
    private val workManager = WorkManager.getInstance(context)

    override fun schedule(linkId: String, atMs: Long) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay((atMs - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_LINK_ID to linkId, KEY_REMINDER_AT to atMs))
            .build()
        workManager.enqueueUniqueWork(workName(linkId), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(linkId: String) {
        workManager.cancelUniqueWork(workName(linkId))
    }

    private fun workName(linkId: String) = "reminder-$linkId"
}

/** Says why the notification is here; Android already shows the app name above it. */
internal fun reminderTitle(type: String) = when (type) {
    "video" -> "Time to watch your saved video"
    "article" -> "Time to read your saved article"
    else -> "Time to open your saved link"
}

private const val KEY_LINK_ID = "linkId"
private const val KEY_REMINDER_AT = "reminderAt"

/** Posts the reminder, unless the link was deleted, archived, or its reminder changed meanwhile. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val linkRepository: LinkRepository by inject()
    private val notificationManager: NotificationManager by inject()

    override suspend fun doWork(): Result {
        val linkId = inputData.getString(KEY_LINK_ID) ?: return Result.success()
        val reminderAt = inputData.getLong(KEY_REMINDER_AT, -1L)
        val links = linkRepository.getLinks().first().getOrElse { return Result.retry() }
        val link = links.firstOrNull { it.id == linkId }
            ?.takeIf { !it.isArchived && it.reminderAt == reminderAt }
            ?: return Result.success()

        notificationManager.show(
            AppNotification(
                id = "reminder-$linkId",
                channel = NotificationChannel.Reminders,
                title = reminderTitle(link.type),
                text = listOfNotNull(
                    link.title.takeIf { it.isNotBlank() },
                    link.url.substringAfter("://").substringBefore('/').removePrefix("www."),
                ).joinToString(" · "),
                linkId = linkId,
            ),
        )
        return Result.success()
    }
}
