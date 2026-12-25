package com.greenrobotdev.lordofthelinks.bookmarks.screens.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyRow
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.canAddChildUnder
import com.greenrobotdev.lordofthelinks.model.Category

/**
 * The subcategories of a category as up to two rows of pills (levels two and three). [picked] is the
 * chosen path below [rootId]; tapping filters the list in place, holding a pill offers its actions.
 */
@Composable
internal fun CategoryPillRows(
    rootId: String,
    picked: List<String>,
    state: SavedListState,
    onPick: (List<String>) -> Unit,
    onAdd: (parentId: String) -> Unit,
) {
    val all = state.categories
    fun childrenOf(id: String) = all.filter { it.parentId == id }.sortedBy { it.name.lowercase() }

    fun pills(parentId: String, selected: String?, addLabel: String?, pick: (String?) -> Unit): List<PillModel> {
        val children = childrenOf(parentId)
        val everything = PillModel("All", selected == null, { pick(null) }).takeIf { children.isNotEmpty() }
        val rows = children.map { child ->
            val count = state.visible(SavedScope.InCategory(child.id)).size
            val more = if (childrenOf(child.id).isNotEmpty()) " ›" else ""
            PillModel("${child.name} $count$more", selected == child.id, { pick(child.id) })
        }
        val add = addLabel?.takeIf { canAddChildUnder(parentId, all) }
            ?.let { PillModel(it, false, { onAdd(parentId) }) }
        return listOfNotNull(everything) + rows + listOfNotNull(add)
    }

    Column(Modifier.padding(top = 12.dp, start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val second = picked.getOrNull(0)
        // Only one Add on screen: it moves to wherever the user is
        PillLine(pills(rootId, second, "+ Add".takeIf { second == null }) { onPick(listOfNotNull(it)) })
        if (second != null) {
            val name = all.firstOrNull { it.id == second }?.name.orEmpty()
            val label = if (childrenOf(second).isEmpty()) "+ Add in $name" else "+ Add"
            key(second) {
                PillLine(pills(second, picked.getOrNull(1), label) { onPick(listOfNotNull(second, it)) })
            }
        }
    }
}

/** More pills than this and the row offers to open up. */
private const val ONE_LINE_PILLS = 3

private data class PillModel(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** One line of pills that scrolls sideways; the arrow lays them all out when the user wants to see them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillLine(pills: List<PillModel>) {
    var all by rememberSaveable { mutableStateOf(false) }
    // Open where the chosen pill is visible
    val state = rememberLazyListState(pills.indexOfFirst { it.selected }.coerceAtLeast(0))
    Row(verticalAlignment = Alignment.Top) {
        if (all) {
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pills.forEach { Pill(it) }
            }
        } else {
            AppLazyRow(Modifier.weight(1f), state = state, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pills.size) { Pill(pills[it]) }
            }
        }
        if (pills.size > ONE_LINE_PILLS) {
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .clickable(onClickLabel = if (all) "Show one line" else "Show all") { all = !all },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    if (all) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (all) "Show one line" else "Show all",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun Pill(model: PillModel) {
    val label = model.label
    val selected = model.selected
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.primary else colors.surface)
            .clickable(onClick = model.onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) colors.onPrimary else colors.onSurface,
        )
    }
}
