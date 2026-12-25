package com.greenrobotdev.lordofthelinks.bookmarks.domain.category

import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.testing.FakeCategoryRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BasicCategoriesTest {
    @Test
    fun addedOnceWithoutDuplicates() = runTest {
        val repository = FakeCategoryRepository()
        val settings = MapSettings()
        repository.addCategory(Category(id = "", name = "shopping")).first()
        suspend fun all() = repository.getCategories().first().getOrThrow()

        addBasicCategoriesOnce(repository, settings)
        assertEquals(BASIC_CATEGORIES.size, all().size)

        repository.deleteCategoryTree(all().first { it.name == "Fun" }.id).first()
        addBasicCategoriesOnce(repository, settings)
        assertEquals(BASIC_CATEGORIES.size - 1, all().size)
    }
}
