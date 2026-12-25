package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import com.greenrobotdev.lordofthelinks.model.Category

const val MAX_INTERESTS = 5

private val PRESET_INTERESTS =
    listOf("Cooking", "Gardening", "Fitness", "Tech", "Finance", "Travel", "Music", "History")

data class SuggestedName(val name: String, val checked: Boolean = true)

data class SuggestGroup(
    val topic: String,
    val checked: Boolean = true,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val names: List<SuggestedName> = emptyList(),
)

data class SuggestState(
    val interests: List<String> = PRESET_INTERESTS,
    val selected: List<String> = emptyList(),
    /** Null until Suggest is pressed; then one per selected interest. */
    val groups: List<SuggestGroup>? = null,
    val categories: List<Category> = emptyList(),
    val isSaving: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,
) {
    /** What Add would create, parents before their children. */
    val additions: List<Category> get() = plannedCategories(groups.orEmpty(), categories)
}

sealed interface SuggestEvent {
    data class ToggleInterest(val name: String) : SuggestEvent
    data class AddInterest(val name: String) : SuggestEvent
    data object Suggest : SuggestEvent
    data class ToggleGroup(val topic: String) : SuggestEvent
    data class ToggleName(val topic: String, val name: String) : SuggestEvent
    /** New suggestions for a group, under [title] if the user changed it. */
    data class Regenerate(val topic: String, val title: String = topic) : SuggestEvent
    data object Add : SuggestEvent
    /** Back to a blank interests step, once the categories are added. */
    data object Reset : SuggestEvent
}
