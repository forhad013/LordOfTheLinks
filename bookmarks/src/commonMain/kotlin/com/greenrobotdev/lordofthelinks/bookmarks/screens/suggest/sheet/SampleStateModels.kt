package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.sheet

import com.greenrobotdev.lordofthelinks.model.Category

data class SampleState(
    val categories: List<Category> = emptyList(),
    /** Where the names get added; null is the top level. */
    val parentId: String? = null,
    val loading: Boolean = false,
    /** The latest sample, without names that already exist there. */
    val names: List<String> = emptyList(),
    val samples: Int = 0,
    /** Ticked names; they stay when another sample is asked for. */
    val picked: List<String> = emptyList(),
    /** What was ticked when the latest sample arrived: shown on its own, above it. */
    val kept: List<String> = emptyList(),
    val error: String? = null,
    val done: Boolean = false,
) {
    val parent: Category? get() = categories.firstOrNull { it.id == parentId }
}

sealed interface SampleEvent {
    data class SetTarget(val parentId: String?) : SampleEvent
    data class Generate(val prompt: String) : SampleEvent
    data class Toggle(val name: String) : SampleEvent
    data object Add : SampleEvent
}
