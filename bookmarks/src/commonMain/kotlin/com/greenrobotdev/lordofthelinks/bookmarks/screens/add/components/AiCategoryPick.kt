package com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components

import com.greenrobotdev.lordofthelinks.bookmarks.domain.WebLinkHandler
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.AddLinkState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
private const val DESCRIPTION_CHARS = 200

private data class Pick(val thinking: Boolean = false, val category: Category? = null)

/**
 * The model's pick among the user's categories for this link. A chip to tap: nothing is filed on its
 * own. Shows nothing without a model, a category or a fit.
 */
@Composable
internal fun AiCategoryPick(state: AddLinkState, onPick: (categoryId: String?) -> Unit) {
    val ai by koinInject<AiModelManager>().state.collectAsState()
    val categories = state.availableCategories
    val link = linkText(state)
    if (ai != AiModelState.Ready || link.isBlank() || categories.isEmpty()) return
    val suggester = koinInject<CategorySuggester>()
    val pick by produceState(Pick(), link, categories.map { it.id }) {
        value = Pick()
        delay(TYPING_PAUSE_MS)
        value = Pick(thinking = true)
        val byPath = categories.associateBy { it.path(categories) }
        val path = suggester.pickFolder(link, byPath.keys.sorted()).getOrNull()
        value = Pick(category = path?.let(byPath::get))
    }

    val category = pick.category
    // Once the user has chosen something else, the suggestion is out of the way
    val outranked = state.selectedCategoryIds.isNotEmpty() && category?.id !in state.selectedCategoryIds
    if (!outranked && (category != null || pick.thinking)) {
        PickRow(category, categories, state.selectedCategoryIds, onPick)
    }
}

/** Title, site and the start of the description; blank until the page's title has arrived. */
private fun linkText(state: AddLinkState): String =
    if (state.isFetching || state.title.isBlank()) "" else listOfNotNull(
        state.title,
        WebLinkHandler.hostOf(state.url),
        state.fetchedMetadata?.description?.take(DESCRIPTION_CHARS),
    ).joinToString(" | ")

/** [category] is null while the model is still choosing. */
@Composable
private fun PickRow(
    category: Category?,
    categories: List<Category>,
    selectedIds: Set<String>,
    onPick: (categoryId: String?) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                onClick = { onPick(if (selected) null else category.id) },
            )
        }
    }
}
