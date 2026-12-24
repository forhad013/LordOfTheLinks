package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.validateCategoryName
import com.greenrobotdev.lordofthelinks.model.Category

private const val NEW_PREFIX = "new:"

/**
 * The categories still missing for the ticked groups: each topic as a top category (reused if it
 * exists), its ticked names under it. A category that doesn't exist yet gets a "new:" id, which
 * its children point at until it is saved.
 */
fun plannedCategories(groups: List<SuggestGroup>, existing: List<Category>): List<Category> {
    val all = existing.toMutableList()
    val planned = mutableListOf<Category>()

    fun plan(name: String, parentId: String?) {
        if (validateCategoryName(name, parentId, all) != null) return
        val category = Category(id = NEW_PREFIX + planned.size, name = name.trim(), parentId = parentId)
        all += category
        planned += category
    }

    groups.filter { it.checked && !it.loading }.forEach { group ->
        plan(group.topic, null)
        val parent = all.first { it.parentId == null && it.name.equals(group.topic.trim(), ignoreCase = true) }
        group.names.filter { it.checked }.forEach { plan(it.name, parent.id) }
    }
    return planned
}
