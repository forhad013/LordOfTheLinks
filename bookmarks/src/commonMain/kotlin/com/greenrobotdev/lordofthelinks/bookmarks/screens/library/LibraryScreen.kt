package com.greenrobotdev.lordofthelinks.bookmarks.screens.library

import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components.LibraryEmptyHint
import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components.SectionLabel
import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components.TagTile
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.foundation.layout.size
import com.greenrobotdev.lordofthelinks.bookmarks.screens.saved.SavedScope
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyColumn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.greenrobotdev.lordofthelinks.bookmarks.components.category.CategoryNameSheet
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.gridRows
import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components.CategoryCard
import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components.NewCategoryTile
import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components.SmartChip
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.greenrobotdev.lordofthelinks.model.Category

/**
 * Library tab base (design: Library categories & tags):
 * smart-list chips, a category grid whose cards open into subcategory pills, then tags.
 */
private const val NEW_TILE = "new-category"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    onManage: () -> Unit,
    onOpenScope: (SavedScope) -> Unit,
) {
    val viewModel: LibraryViewModel = viewModel { LibraryViewModel() }
    val state by viewModel.models.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    var adding by remember { mutableStateOf(false) }

    if (adding) {
        CategoryNameSheet(
            title = "New category",
            categories = state.categories,
            parentId = null,
            onConfirm = {
                viewModel.take(LibraryEvent.AddCategory(it))
                adding = false
            },
            onDismiss = { adding = false },
        )
    }

    AppLazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Library",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                // Same pill style as the mock's "+ Category" (creation lives in Manage)
                Text(
                    "Manage",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onManage)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmartChip(SavedScope.Uncategorized, "Inbox ${state.uncategorizedCount}", onOpenScope)
                SmartChip(SavedScope.Unopened, "Unopened ${state.unopenedCount}", onOpenScope)
                SmartChip(SavedScope.Favorites, "Favorites", onOpenScope)
                SmartChip(SavedScope.Archived, "Archived", onOpenScope)
            }
        }

        categorySection(
            categories = state.categories,
            expanded = expanded,
            onExpandedChange = { expanded = it },
            onNew = { adding = true },
            onOpen = { onOpenScope(SavedScope.InCategory(it)) },
        )

        // Tags — two-column grid of white pills, or how to make the first tag
        item { SectionLabel("Tags", Modifier.padding(top = 8.dp)) }
        if (state.tags.isEmpty()) {
            item {
                LibraryEmptyHint(
                    icon = Icons.Filled.Tag,
                    title = "No tags yet",
                    message = "Tags are quick labels like #kotlin or #recipes. " +
                        "Add them in Manage, or while saving a link.",
                    actionLabel = "Add a tag",
                    onAction = onManage,
                )
            }
        }
        if (state.tags.isNotEmpty()) {
            items(state.tags.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { tag ->
                        TagTile("#${tag.name}", Modifier.weight(1f)) { onOpenScope(SavedScope.WithTag(tag.name)) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** "Categories" with Expand all, then the grid. Tapping a card keeps only that one open. */
private fun LazyListScope.categorySection(
    categories: List<Category>,
    expanded: List<String>,
    onExpandedChange: (List<String>) -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val roots = categories.filter { it.parentId == null }.sortedBy { it.name.lowercase() }

    // Only categories with something inside can open up
    val parents = roots.map { it.id }.filter { id -> categories.any { it.parentId == id } }

    item {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Categories", Modifier.weight(1f))
            if (parents.isNotEmpty()) {
                val allOpen = expanded.containsAll(parents)
                TextButton(onClick = { onExpandedChange(if (allOpen) emptyList() else parents) }) {
                    Text(if (allOpen) "Collapse all" else "Expand all")
                }
            }
        }
    }

    if (categories.isEmpty()) {
        item {
            LibraryEmptyHint(
                icon = Icons.Filled.FolderOpen,
                title = "No categories yet",
                message = "Group links by topic, like Dev › Android. " +
                    "Create your first category here, or while saving a link.",
                actionLabel = "Add a category",
                onAction = onNew,
            )
        }
    } else {
        items(gridRows(roots.map { it.id } + NEW_TILE, expanded.toSet()), key = { it.first() }) { row ->
            Row(
                modifier = Modifier.fillMaxWidth().animateItem(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { id ->
                    val category = roots.firstOrNull { it.id == id }
                    if (category == null) {
                        NewCategoryTile(Modifier.weight(1f), onNew)
                    } else {
                        CategoryCard(
                            category = category,
                            all = categories,
                            expanded = id in expanded,
                            onToggle = { onExpandedChange(if (id in expanded) expanded - id else listOf(id)) },
                            onOpen = onOpen,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (row.size == 1 && row.first() !in expanded) Spacer(Modifier.weight(1f))
            }
        }
    }
}
