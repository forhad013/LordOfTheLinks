package com.greenrobotdev.lordofthelinks.bookmarks.screens.add

import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.Tag
import com.greenrobotdev.lordofthelinks.bookmarks.domain.provider.LinkMetadata
import kotlinx.serialization.Serializable

/** The existing save of a URL being added again. */
@Serializable
data class SavedDuplicate(val linkId: String, val title: String, val createdAt: Long?)

@Serializable
data class AddLinkState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val title: String = "",
    val url: String = "",
    val notes: String? = null,
    val isFavorite: Boolean = false,
    val isFormValid: Boolean = false,
    val success: Boolean = false,
    // Auto-fetch related fields
    val isFetching: Boolean = false,
    val fetchError: String? = null,
    val fetchedMetadata: LinkMetadata? = null,
    // Tag and Category selection fields
    val selectedTags: Set<String> = emptySet(),
    val selectedCategoryIds: Set<String> = emptySet(),
    val availableTags: List<Tag> = emptyList(),
    val availableCategories: List<Category> = emptyList(),
    val isLoadingTagsAndCategories: Boolean = false,
    val recentCategories: List<Category> = emptyList(),
    /** Set once the link is stored (on open when a URL is given); Save then updates it. */
    val savedLinkId: String? = null,
    /** Opened without a URL (quick add): show a URL field; the link is stored on Save instead. */
    val askForUrl: Boolean = false,
    /** Epoch ms fixed when the link is first stored; later updates keep it (Feed sorts by it). */
    val createdAt: Long? = null,
    /** This URL is already saved: nothing new is stored and the screen offers that save instead. */
    val duplicate: SavedDuplicate? = null,
    /** Epoch ms of the reminder, or null if none. */
    val reminderAt: Long? = null,
    // Task-related fields
    val isTask: Boolean = false,
    val taskPriority: String = "Medium",
    val dueTime: String = "09:00"
)

sealed interface AddLinkEvent {
    data class TitleChanged(val title: String) : AddLinkEvent
    data class UrlChanged(val url: String) : AddLinkEvent
    data class NotesChanged(val notes: String) : AddLinkEvent
    data class ToggleFavorite(val isFavorite: Boolean) : AddLinkEvent
    object Submit : AddLinkEvent
    object ClearError : AddLinkEvent
    /** One-shot: reset success after the screen has reacted (VMs are cached per route key). */
    object Consumed : AddLinkEvent
    // Auto-fetch events
    object FetchMetadata : AddLinkEvent
    object ClearFetchError : AddLinkEvent
    data class MetadataFetchResult(val metadata: LinkMetadata) : AddLinkEvent
    data class MetadataFetchError(val error: String) : AddLinkEvent
    // Tag and Category selection events
    object LoadAvailableTagsAndCategories : AddLinkEvent
    data class ToggleTag(val tagId: String) : AddLinkEvent
    data class ToggleCategory(val categoryId: String) : AddLinkEvent
    data class SetCategory(val categoryId: String?) : AddLinkEvent
    /** Create [name] inside [parentId] and file the link there. */
    data class AddSubcategory(val parentId: String, val name: String) : AddLinkEvent
    data class SetTags(val tagIds: Set<String>) : AddLinkEvent
    /** Tag input: select the tag with this name, creating it if needed. */
    data class AddTagByName(val name: String) : AddLinkEvent
    /** Delete the already-saved link and close. */
    object Discard : AddLinkEvent
    object ClearAllCategories : AddLinkEvent
    // Task-related events
    data class ToggleTask(val isTask: Boolean) : AddLinkEvent
    data class SetTaskPriority(val priority: String) : AddLinkEvent
    data class SetDueTime(val time: String) : AddLinkEvent
    data class SetReminder(val reminderAt: Long) : AddLinkEvent
    object ClearReminder : AddLinkEvent
}
