package com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder

import com.greenrobotdev.lordofthelinks.model.repository.LinkRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Schedules the "reminder time arrived" notification for a link. One platform implementation each. */
interface ReminderManager {
    /** Schedules (or reschedules) the reminder for [linkId] at [atMs]; replaces any earlier one. */
    fun schedule(linkId: String, atMs: Long)
    fun cancel(linkId: String)
}

/** What to tell the [ReminderManager] when the saved reminders go from one map (linkId → time) to another. */
data class ReminderChanges(val toSchedule: Map<String, Long>, val toCancel: Set<String>)

internal fun reminderChanges(old: Map<String, Long>, new: Map<String, Long>, nowMs: Long) = ReminderChanges(
    // New or moved times still ahead; a past time (already fired) stays in Overdue and needs nothing
    toSchedule = new.filter { (id, at) -> at > nowMs && old[id] != at },
    // Cleared, deleted or archived
    toCancel = old.keys - new.keys,
)

/**
 * Keeps scheduled reminders in step with the database. Watching the link list covers every way a
 * reminder changes (set, edit, clear, delete, archive, undo, restore) without touching each screen.
 */
@OptIn(ExperimentalTime::class)
class ReminderSync(
    private val linkRepository: LinkRepository,
    private val reminderManager: ReminderManager,
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    /** Runs until cancelled. The first emission reschedules every future reminder (REPLACE is harmless). */
    suspend fun run() {
        var previous = emptyMap<String, Long>()
        linkRepository.getLinks().collect { result ->
            val links = result.getOrNull() ?: return@collect
            val current = links.filter { !it.isArchived }
                .mapNotNull { link -> link.reminderAt?.let { link.id to it } }
                .toMap()
            val changes = reminderChanges(previous, current, nowMs())
            changes.toCancel.forEach(reminderManager::cancel)
            changes.toSchedule.forEach { (id, at) -> reminderManager.schedule(id, at) }
            previous = current
        }
    }
}
