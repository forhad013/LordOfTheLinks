package com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components

import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.AddLinkEvent
import com.greenrobotdev.lordofthelinks.model.pickDeepest
import com.greenrobotdev.lordofthelinks.bookmarks.domain.WebLinkHandler
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.AddLinkState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.bookmarks.components.field.ChoiceChip
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.ai.AiModelManager
import com.greenrobotdev.lordofthelinks.model.ai.AiModelState
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

private const val TYPING_PAUSE_MS = 800L

private data class Pick(
    val thinking: Boolean = false,
    val category: Category? = null,
    val newName: String? = null,
)

/**
 * The model's pick among the user's categories and subcategories for this link, and under a top-level
 * one a new subcategory to create. Chips to tap: nothing is filed or created on its own.
 */
@Composable
internal fun AiCategoryPick(state: AddLinkState, onEvent: (AddLinkEvent) -> Unit) {
    val ai by koinInject<AiModelManager>().state.collectAsState()
    val categories = state.availableCategories
    val link = linkText(state)
    if (ai != AiModelState.Ready || link.isBlank() || categories.isEmpty()) return
    val suggester = koinInject<CategorySuggester>()
    // Keyed on the link only: creating the suggested subcategory must not start the model again
    val pick by produceState(Pick(), link) {
        value = Pick()
        delay(TYPING_PAUSE_MS)
        value = Pick(thinking = true)
        val category = pickDeepest(categories) { suggester.pickFolder(link, it).getOrNull() }
        value = Pick(category = category)
        // shortcut: new subcategories only one level down, matching what the other suggestions make
        if (category != null && category.parentId == null) {
            val name = suggester.nameSubfolder(link, category.name).getOrNull()
            val taken = categories.any { it.parentId == category.id && it.name.equals(name, ignoreCase = true) }
            value = Pick(category = category, newName = name?.takeUnless { taken })
        }
    }

    val category = pick.category
    // Once the user has chosen something else, the suggestion is out of the way
    val outranked = state.selectedCategoryIds.isNotEmpty() && category?.id !in state.selectedCategoryIds
    if (!outranked && (category != null || pick.thinking)) {
        PickRow(pick, categories, state.selectedCategoryIds, onEvent)
    }
}

/**
 * Title and site; blank until the page's title has arrived. The description is left out: an off-topic
 * one ("No Internet Connection" error?) made the small model reject every category.
 */
private fun linkText(state: AddLinkState): String =
    if (state.isFetching || state.title.isBlank()) "" else
        listOfNotNull(state.title, WebLinkHandler.hostOf(state.url)).joinToString(" | ")

/** The pick's category is null while the model is still choosing. */
@Composable
private fun PickRow(
    pick: Pick,
    categories: List<Category>,
    selectedIds: Set<String>,
    onEvent: (AddLinkEvent) -> Unit,
) {
    val category = pick.category
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            Icons.Filled.AutoAwesome,
            contentDescription = null,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        if (category == null) {
            Text("Choosing a category…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val selected = category.id in selectedIds
            Text("Suggested", color = MaterialTheme.colorScheme.onSurfaceVariant)
            ChoiceChip(
                text = category.path(categories),
                selected = selected,
                onClick = { onEvent(AddLinkEvent.SetCategory(if (selected) null else category.id)) },
            )
            pick.newName?.let { name ->
                ChoiceChip(
                    text = "+ New: $name",
                    selected = false,
                    onClick = { onEvent(AddLinkEvent.AddSubcategory(category.id, name)) },
                )
            }
        }
    }
}
