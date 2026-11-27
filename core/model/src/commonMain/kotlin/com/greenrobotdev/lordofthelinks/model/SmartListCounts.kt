package com.greenrobotdev.lordofthelinks.model

/** Link counts for the Library tab's smart lists. */
data class SmartListCounts(
    val unopened: Int,
    val favorites: Int,
    val archived: Int,
    val uncategorized: Int,
    val reminders: Int = 0,
)
