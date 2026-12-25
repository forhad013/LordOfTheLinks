package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.sheet

import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.testing.FakeCategoryRepository
import com.greenrobotdev.lordofthelinks.testing.present
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SamplePresenterTest {

    @Test
    fun picksSurviveAnotherSampleAndAreAddedInside() = runTest {
        val asked = mutableListOf<String>()
        val answers = ArrayDeque(listOf(listOf("To read", "books", "Finished"), listOf("To read", "Fiction")))
        val suggester = object : CategorySuggester {
            override suspend fun suggest(topic: String) = Result.success(answers.removeFirst()).also { asked += topic }
        }
        val repository = FakeCategoryRepository(
            Category(id = "b", name = "Books"),
            Category(id = "f", name = "finished", parentId = "b"),
        )
        val run = present { SamplePresenter(it, suggester, repository, "b") }

        run.send(SampleEvent.Generate(" by plan "))
        assertEquals(listOf("To read"), run.state.names) // "Finished" is already there
        run.send(SampleEvent.Toggle("To read"), SampleEvent.Generate(""), SampleEvent.Toggle("Fiction"))
        assertEquals(listOf("Books: by plan", "Books"), asked)
        assertEquals(listOf("To read", "Fiction"), run.state.picked)
        assertEquals(listOf("To read"), run.state.kept)
        assertEquals(listOf("Fiction"), run.state.names) // the kept one isn't listed twice
        run.send(SampleEvent.Add)

        val inside = repository.categories.value.filter { it.parentId == "b" }.map { it.name }
        assertEquals(listOf("finished", "To read", "Fiction"), inside)
        run.send(SampleEvent.SetTarget(null))
        assertEquals(emptyList(), run.state.picked)
    }
}
