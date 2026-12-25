package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.validateCategoryName
import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Ask for samples in your own words, tick across them, add. Nothing is written before Add. */
@Composable
fun SamplePresenter(
    events: Flow<SampleEvent>,
    suggester: CategorySuggester,
    repository: CategoryRepository,
    initialParentId: String?,
): SampleState {
    var state by remember { mutableStateOf(SampleState(parentId = initialParentId)) }
    val scope = rememberCoroutineScope()

    suspend fun generate(prompt: String) {
        val parentId = state.parentId
        // The parent's name tells the model what the words are about
        val topic = listOfNotNull(state.parent?.name, prompt.trim().ifEmpty { null }).joinToString(": ")
        if (topic.isEmpty()) return
        state = state.copy(loading = true, error = null) // the last sample stays up meanwhile
        val parentName = state.parent?.name
        val names = suggester.suggest(topic).getOrNull().orEmpty()
            // "Shopping" inside Shopping is the model echoing where it was asked for
            .filterNot { it.equals(parentName, ignoreCase = true) }
            .filter { validateCategoryName(it, parentId, state.categories) == null }
        if (state.parentId != parentId) return // asked for somewhere else
        state = state.sampled(names)
    }

    suspend fun add() {
        for (name in state.picked) {
            val category = Category(id = "", name = name, parentId = state.parentId)
            if (repository.addCategory(category).first().isFailure) {
                state = state.copy(error = "Couldn't add $name. Try again.")
                return
            }
            state = state.copy(picked = state.picked - name)
        }
        state = state.copy(done = true)
    }

    LaunchedEffect(Unit) {
        repository.getCategories().collect { result ->
            result.onSuccess { state = state.copy(categories = it) }
        }
    }

    LaunchedEffect(Unit) {
        events.collect { event ->
            when (event) {
                // Picks belong to the place they were suggested for
                is SampleEvent.SetTarget -> if (event.parentId != state.parentId) {
                    state = SampleState(categories = state.categories, parentId = event.parentId)
                }
                // Off the collector, so ticking keeps working while the model runs
                is SampleEvent.Generate -> if (!state.loading) scope.launch { generate(event.prompt) }
                is SampleEvent.Toggle -> state = state.copy(
                    picked = if (event.name in state.picked) state.picked - event.name else state.picked + event.name,
                )
                SampleEvent.Add -> add()
            }
        }
    }
    return state
}

/** An empty answer keeps the previous sample. What is ticked moves out of the list, into [SampleState.kept]. */
private fun SampleState.sampled(answer: List<String>): SampleState {
    val latest = answer - picked.toSet()
    return copy(
        loading = false,
        names = latest.ifEmpty { names },
        kept = if (latest.isEmpty()) kept else picked.toList(),
        samples = if (latest.isEmpty()) samples else samples + 1,
        error = "No new names this time. Try again or change the words.".takeIf { latest.isEmpty() },
    )
}
