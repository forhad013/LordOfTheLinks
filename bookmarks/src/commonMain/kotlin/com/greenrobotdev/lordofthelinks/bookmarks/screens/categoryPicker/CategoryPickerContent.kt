package com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker

import com.greenrobotdev.lordofthelinks.bookmarks.domain.DeletePhase
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.CategoryActionBar
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.CategoryDeletePanel
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.CategoryList
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.CategorySearchHeader
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.CategorySelectionFooter
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.rememberCategoryEditState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.greenrobotdev.lordofthelinks.bookmarks.screens.tagPicker.TagPickerSheet
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Picker body shared by the sheet and full-screen hosts: search, recent chips, tree/search list,
 * footer, and the mode-dependent action bar.
 */
@Composable
internal fun CategoryPickerContent(
    state: CategoryPickerState,
    onEvent: (CategoryPickerEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showUseThis: Boolean = true,
    /** Filtering: pick one category only. No create, rename or delete; bar is Clear + Apply. */
    selectOnly: Boolean = false,
    /** Manage: rows show their tags, and a Tags action opens the tag sheet for the selection. */
    editTags: Boolean = false,
    onSuggest: ((categoryId: String) -> Unit)? = null,
) {
    val edit = rememberCategoryEditState(state, onEvent)
    // Manage: the category whose Tags sheet is open
    var taggingId by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CategorySearchHeader(state, onEvent, edit.isEditing, selectOnly)
        CategoryList(state, onEvent, edit, selectOnly, Modifier.weight(1f), editTags, onSuggest)
        // Manage has nothing to act on until a card is selected, unless adding or deleting
        val idle = editTags && state.selectedCategoryId == null &&
            !edit.isEditing && state.deletePhase == DeletePhase.NONE
        if (!idle) {
            CategorySelectionFooter(state, edit, selectOnly)
            CategoryDeletePanel(state, onEvent)
            CategoryActionBar(
                state, onEvent, edit, showUseThis, selectOnly,
                onTags = if (editTags) ({ taggingId = state.selectedCategoryId }) else null,
            )
        }
    }

    taggingId?.let { categoryId ->
        val names = state.categoryTagNames[categoryId].orEmpty()
        TagPickerSheet(
            onDismiss = { taggingId = null },
            initialChecked = state.allTags.filter { it.name in names }.map { it.id }.toSet(),
            onApplied = { onEvent(CategoryPickerEvent.SetCategoryTags(categoryId, it)) },
            title = "Tags for ${state.allCategories.firstOrNull { it.id == categoryId }?.name.orEmpty()}",
        )
    }
}
