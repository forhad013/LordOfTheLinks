package com.greenrobotdev.lordofthelinks.bookmarks.screens.review

import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.Link
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.testing.FakeCategoryRepository
import com.greenrobotdev.lordofthelinks.testing.FakeLinkRepository
import com.greenrobotdev.lordofthelinks.testing.present
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ReviewPresenterTest {

    @Test
    fun acceptsSuggestionsAndUndoesThem() = runTest {
        val links = FakeLinkRepository(
            Link(id = "a", title = "Kotlin", url = "https://kotlinlang.org"),
            Link(id = "b", title = "Sunset", url = "https://example.com"),
        )
        val categories = FakeCategoryRepository(Category(id = "w", name = "Work"))
        val suggester = object : CategorySuggester {
            override suspend fun suggest(topic: String) = Result.success(emptyList<String>())
            override suspend fun pickFolder(link: String, folders: List<String>) =
                Result.success("Work".takeIf { "Kotlin" in link })
        }
        val run = present { ReviewPresenter(it, links, categories, suggester) }

        assertEquals(mapOf("a" to "w", "b" to null), run.state.picks)
        assertEquals(listOf("a"), run.state.ready)
        run.send(ReviewEvent.Accept(listOf("a", "b")))
        assertEquals(mapOf("a" to "w"), categories.linkCategories.value) // nothing to file "b" under
        assertEquals(listOf("b"), run.state.links.map { it.id })
        assertEquals(1, run.state.sorted)
        run.send(ReviewEvent.Undo)
        assertEquals(0, run.state.sorted)
        assertEquals(emptyMap(), categories.linkCategories.value)
        assertEquals(listOf("a"), run.state.ready)
        run.send(ReviewEvent.Choose("b", "w"), ReviewEvent.Delete("a"))
        assertEquals(listOf("b"), run.state.ready)
        assertEquals(setOf("b"), run.state.chosen)
    }
}
