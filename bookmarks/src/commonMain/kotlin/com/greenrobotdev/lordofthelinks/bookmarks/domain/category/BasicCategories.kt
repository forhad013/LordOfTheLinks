package com.greenrobotdev.lordofthelinks.bookmarks.domain.category

import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import com.greenrobotdev.lordofthelinks.utils.settings.createPlatformSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.first

/** The categories everyone starts with. */
val BASIC_CATEGORIES = listOf(
    "Work & Study",
    "Bills & Documents",
    "Shopping",
    "Books & Media",
    "Travel & Places",
    "Home & Food",
    "Health & Fitness",
    "Fun",
    "Personal",
)

private const val ADDED = "basic_categories_added"

/** Adds [BASIC_CATEGORIES] one time only, so those the user later renames or deletes don't come back. */
suspend fun addBasicCategoriesOnce(
    repository: CategoryRepository,
    settings: Settings = createPlatformSettings(),
) {
    if (settings.getBoolean(ADDED, false)) return
    val existing = repository.getCategories().first().getOrNull() ?: return
    val taken = existing.filter { it.parentId == null }.map { it.name.lowercase() }.toSet()
    val results = BASIC_CATEGORIES.filterNot { it.lowercase() in taken }
        .map { repository.addCategory(Category(id = "", name = it)).first() }
    // A failure is retried on the next start
    if (results.all { it.isSuccess }) settings.putBoolean(ADDED, true)
}
