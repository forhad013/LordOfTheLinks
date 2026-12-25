package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.testing.FakeCategoryRepository
import com.greenrobotdev.lordofthelinks.testing.present
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SuggestPresenterTest {

    private val suggester = object : CategorySuggester {
        override suspend fun suggest(topic: String) = Result.success(listOf("Baking", "Grilling", "Soups"))
    }

    @Test
    fun addsOnlyTickedNamesAndSkipsExistingOnes() = runTest {
        val repository = FakeCategoryRepository(
            Category(id = "c", name = "cooking"),
            Category(id = "b", name = "BAKING", parentId = "c"),
        )
        val run = present { SuggestPresenter(it, suggester, repository) }

        run.send(
            SuggestEvent.ToggleInterest("Cooking"),
            SuggestEvent.AddInterest(" Chess "),
            SuggestEvent.Suggest,
            SuggestEvent.ToggleName("Cooking", "Grilling"),
            SuggestEvent.ToggleName("Chess", "Soups"),
        )
        assertEquals(4, run.state.additions.size) // Cooking/Soups, Chess, Chess/Baking, Chess/Grilling
        run.send(SuggestEvent.Add)

        val all = repository.categories.value
        val chess = all.single { it.name == "Chess" }
        assertEquals(listOf("BAKING", "Soups"), all.filter { it.parentId == "c" }.map { it.name })
        assertEquals(listOf("Baking", "Grilling"), all.filter { it.parentId == chess.id }.map { it.name })
        assertEquals(6, all.size)
        assertTrue(run.state.done)

        run.send(SuggestEvent.Reset)
        assertTrue(!run.state.done && run.state.groups == null && run.state.selected.isEmpty())
    }

    @Test
    fun editedTitleIsAskedAboutAndAdded() = runTest {
        val asked = mutableListOf<String>()
        val recording = object : CategorySuggester {
            override suspend fun suggest(topic: String) = Result.success(listOf("Bands")).also { asked += topic }
        }
        val run = present { SuggestPresenter(it, recording, FakeCategoryRepository()) }

        run.send(
            SuggestEvent.ToggleInterest("Music"),
            SuggestEvent.ToggleInterest("Tech"),
            SuggestEvent.Suggest,
            SuggestEvent.Regenerate("Music", " Rock music "),
            SuggestEvent.Regenerate("Rock music", "tech"), // another group's title: kept as it was
        )

        assertEquals(listOf("Music", "Tech", "Rock music", "Rock music"), asked)
        assertEquals(listOf("Rock music", "Tech"), run.state.selected)
        assertEquals("Rock music", run.state.additions.first().name)
    }

    @Test
    fun chipsAddAndRemoveGroupsWhileReviewing() = runTest {
        val run = present { SuggestPresenter(it, suggester, FakeCategoryRepository()) }

        run.send(SuggestEvent.ToggleInterest("Tech"), SuggestEvent.Suggest, SuggestEvent.ToggleInterest("Music"))
        assertEquals(listOf("Tech", "Music"), run.state.groups?.map { it.topic })
        assertEquals(3, run.state.groups?.last()?.names?.size)

        run.send(SuggestEvent.ToggleInterest("Tech"))
        assertEquals(listOf("Music"), run.state.groups?.map { it.topic })

        run.send(SuggestEvent.ToggleInterest("Music"))
        assertEquals(null, run.state.groups)
    }

    @Test
    fun untickedGroupAddsNothing() = runTest {
        val repository = FakeCategoryRepository()
        val run = present { SuggestPresenter(it, suggester, repository) }

        run.send(SuggestEvent.ToggleInterest("Tech"), SuggestEvent.Suggest, SuggestEvent.ToggleGroup("Tech"))

        assertTrue(run.state.additions.isEmpty())
        assertTrue(repository.categories.value.isEmpty())
    }
}
