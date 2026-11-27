package com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder

import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderChangesTest {
    private val now = 1_000L

    @Test
    fun newFutureReminderIsScheduled() {
        val c = reminderChanges(old = emptyMap(), new = mapOf("a" to 2_000L), nowMs = now)
        assertEquals(mapOf("a" to 2_000L), c.toSchedule)
        assertEquals(emptySet(), c.toCancel)
    }

    @Test
    fun unchangedReminderIsLeftAlone() {
        val c = reminderChanges(old = mapOf("a" to 2_000L), new = mapOf("a" to 2_000L), nowMs = now)
        assertEquals(ReminderChanges(emptyMap(), emptySet()), c)
    }

    @Test
    fun movedReminderIsRescheduled() {
        val c = reminderChanges(old = mapOf("a" to 2_000L), new = mapOf("a" to 3_000L), nowMs = now)
        assertEquals(mapOf("a" to 3_000L), c.toSchedule)
    }

    @Test
    fun clearedOrDeletedReminderIsCancelled() {
        val c = reminderChanges(old = mapOf("a" to 2_000L, "b" to 2_500L), new = mapOf("b" to 2_500L), nowMs = now)
        assertEquals(setOf("a"), c.toCancel)
        assertEquals(emptyMap(), c.toSchedule)
    }

    @Test
    fun pastReminderIsNotScheduled() {
        val c = reminderChanges(old = emptyMap(), new = mapOf("a" to 500L, "b" to now), nowMs = now)
        assertEquals(emptyMap(), c.toSchedule)
    }
}
