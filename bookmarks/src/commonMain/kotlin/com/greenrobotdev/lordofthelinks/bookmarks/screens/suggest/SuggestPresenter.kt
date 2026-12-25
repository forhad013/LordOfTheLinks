package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Pick interests, review, add; the chips stay usable during review. Nothing is written before Add. */
@Composable
fun SuggestPresenter(
    events: Flow<SuggestEvent>,
    suggester: CategorySuggester,
    categoryRepository: CategoryRepository,
): SuggestState {
    var state by remember { mutableStateOf(SuggestState()) }
    val scope = rememberCoroutineScope()

    fun updateGroup(topic: String, change: (SuggestGroup) -> SuggestGroup) {
        state = state.withGroup(topic, change)
    }

    suspend fun generate(topic: String) {
        if (state.groups?.none { it.topic == topic } != false) return // unticked while waiting its turn
        updateGroup(topic) { it.copy(loading = true, failed = false, names = emptyList()) }
        val names = suggester.suggest(topic).getOrNull().orEmpty()
        updateGroup(topic) { group ->
            group.copy(loading = false, failed = names.isEmpty(), names = names.map { SuggestedName(it) })
        }
    }

    suspend fun save() {
        state = state.copy(isSaving = true, error = null)
        val failed = categoryRepository.addAll(state.additions)
        state = state.copy(
            isSaving = false,
            done = failed == null,
            error = failed?.let { "Couldn't add $it. Try again." },
        )
    }

    LaunchedEffect(Unit) {
        categoryRepository.getCategories().collect { result ->
            result.onSuccess { state = state.copy(categories = it) }
        }
    }

    LaunchedEffect(Unit) {
        events.collect { event ->
            when (event) {
                is SuggestEvent.Regenerate -> {
                    val title = state.titleFor(event.topic, event.title)
                    state = state.retitled(event.topic, title)
                    scope.launch { generate(title) }
                }
                SuggestEvent.Add -> if (!state.isSaving && !state.done) save()
                else -> {
                    val before = state.groups.orEmpty().map { it.topic }
                    state = state.ticked(event).withGroupPerInterest()
                    val added = state.groups.orEmpty().map { it.topic } - before.toSet()
                    // Off the collector, so ticking keeps working while the model runs
                    scope.launch { added.forEach { generate(it) } }
                }
            }
        }
    }
    return state
}

/**
 * Saves [additions] in order, pointing children at their parent's real id. Returns the name that
 * failed, or null. What was saved stays, so adding again only creates the rest.
 */
private suspend fun CategoryRepository.addAll(additions: List<Category>): String? {
    val savedIds = mutableMapOf<String, String>()
    for (category in additions) {
        val parentId = category.parentId?.let { savedIds[it] ?: it }
        val saved = addCategory(category.copy(id = "", parentId = parentId)).first().getOrNull()
            ?: return category.name
        savedIds[category.id] = saved.id
    }
    return null
}

/** The events that only change what is selected or ticked. */
private fun SuggestState.ticked(event: SuggestEvent): SuggestState = when (event) {
    is SuggestEvent.ToggleInterest -> toggleInterest(event.name)
    is SuggestEvent.AddInterest -> addInterest(event.name)
    is SuggestEvent.ToggleGroup -> withGroup(event.topic) { it.copy(checked = !it.checked) }
    is SuggestEvent.ToggleName -> withGroup(event.topic) { group ->
        group.copy(names = group.names.map { if (it.name == event.name) it.copy(checked = !it.checked) else it })
    }
    SuggestEvent.Suggest -> copy(groups = groups.orEmpty())
    SuggestEvent.Reset -> SuggestState(categories = categories)
    else -> this
}

/** [typed] as the group's new title, or the old one if it is blank or another group's. */
private fun SuggestState.titleFor(topic: String, typed: String): String = typed.trim()
    .takeIf { title ->
        title.isNotEmpty() && groups.orEmpty().none { it.topic != topic && it.topic.equals(title, ignoreCase = true) }
    } ?: topic

private fun SuggestState.retitled(topic: String, title: String): SuggestState = withGroup(topic) {
    it.copy(topic = title)
}.copy(
    interests = if (title in interests) interests else interests + title,
    selected = selected.map { if (it == topic) title else it },
)

/** Once reviewing, a group appears or goes with its chip; with none left it's a fresh start. */
private fun SuggestState.withGroupPerInterest(): SuggestState {
    val current = groups ?: return this
    val synced = selected.map { topic -> current.firstOrNull { it.topic == topic } ?: SuggestGroup(topic) }
    return copy(groups = synced.ifEmpty { null })
}

private fun SuggestState.withGroup(topic: String, change: (SuggestGroup) -> SuggestGroup) =
    copy(groups = groups?.map { if (it.topic == topic) change(it) else it })

private fun SuggestState.toggleInterest(name: String): SuggestState = when {
    name in selected -> copy(selected = selected - name)
    selected.size < MAX_INTERESTS -> copy(selected = selected + name)
    else -> this
}

private fun SuggestState.addInterest(name: String): SuggestState {
    val typed = name.trim()
    if (typed.isEmpty()) return this
    val known = interests.firstOrNull { it.equals(typed, ignoreCase = true) }
    val withChip = if (known == null) copy(interests = interests + typed) else this
    val interest = known ?: typed
    return if (interest in selected) withChip else withChip.toggleInterest(interest)
}
