package com.greenrobotdev.lordofthelinks.bookmarks.domain.category

import com.greenrobotdev.lordofthelinks.model.Category
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryTagsWithInheritedTest {

    private val tree = listOf(
        Category(id = "design", name = "Design"),
        Category(id = "compose", name = "Compose", parentId = "design"),
        Category(id = "work", name = "Work"),
    )
    private val tags = mapOf("design" to setOf("ui"), "compose" to setOf("learning"))

    @Test
    fun subcategoryGetsItsOwnAndItsParentsTags() =
        assertEquals(setOf("ui", "learning"), categoryTagsWithInherited("compose", tree, tags))

    @Test
    fun parentDoesNotGetItsChildrensTags() =
        assertEquals(setOf("ui"), categoryTagsWithInherited("design", tree, tags))

    @Test
    fun untaggedCategoryHasNone() =
        assertEquals(emptySet(), categoryTagsWithInherited("work", tree, tags))
}
