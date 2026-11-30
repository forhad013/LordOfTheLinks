package com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.categoryTagsWithInherited
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.Category

/** Tags [category] gets from its ancestors (gold, read-only), minus the ones it sets itself. */
internal fun inheritedTags(category: Category, all: List<Category>, tagNames: Map<String, Set<String>>): Set<String> =
    category.parentId?.let { categoryTagsWithInherited(it, all, tagNames) }.orEmpty() - tagNames[category.id].orEmpty()

/**
 * Manage › Categories row (design: "Category Tag Editing"). Selected: one bordered card with
 * the header, inherited tags (gold, read-only) and own tags (purple, × removes). Otherwise a
 * compact card with its tags under the name. Adding tags goes through the Tags action.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ManageCategoryCard(
    category: Category,
    parent: Category?,
    depth: Int,
    selected: Boolean,
    ownTags: Set<String>,
    inherited: Set<String>,
    onClick: () -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    deleting: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val sub = depth > 0
    val (badge, badgeIcon) = categoryBadgeColors(category.id)
    val border = when {
        deleting -> BorderStroke(1.5.dp, colors.error)
        selected -> BorderStroke(1.5.dp, if (sub) colors.primary.copy(alpha = 0.4f) else colors.primary)
        else -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f))
    }
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = (depth * 24).dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(shape)
            .background(if (deleting) colors.errorContainer else colors.surface)
            .border(border, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (selected) colors.primary.copy(alpha = 0.03f) else Color.Transparent)
                .padding(horizontal = if (sub) 14.dp else 16.dp, vertical = if (sub) 12.dp else 14.dp),
            verticalAlignment = if (selected) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(if (sub) 10.dp else 12.dp),
        ) {
            Box(
                Modifier.size(if (sub) 28.dp else 32.dp).clip(RoundedCornerShape(8.dp)).background(badge),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    Icons.Outlined.Folder, contentDescription = null, color = badgeIcon,
                    modifier = Modifier.size(if (sub) 14.dp else 16.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    category.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = if (sub) 14.sp else 15.sp, fontWeight = FontWeight.Bold,
                    ),
                    color = if (deleting) colors.onErrorContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selected) {
                    val links = "${category.count} ${if (category.count == 1) "link" else "links"}"
                    Text(
                        (parent?.let { "Sub-category of ${it.name}" } ?: "Parent category") + " · $links",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ownTags.forEach { CategoryTagChip(it, small = true) }
                        inherited.forEach { InheritedTagChip(it) }
                        when {
                            ownTags.isEmpty() && inherited.isNotEmpty() -> Text(
                                "inherited",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = colors.onSurfaceVariant,
                            )
                            ownTags.isEmpty() -> Text(
                                "No tags",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (selected) AppIcon(
                Icons.Filled.Check, contentDescription = null, color = colors.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        if (selected) {
            if (inherited.isNotEmpty()) {
                HorizontalDivider(color = colors.primary.copy(alpha = 0.08f))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.tertiary.copy(alpha = 0.03f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppIcon(
                            Icons.AutoMirrored.Filled.CallMade, contentDescription = null,
                            color = colors.onTertiaryContainer, modifier = Modifier.size(11.dp),
                        )
                        Text(
                            "INHERITED FROM ${parent?.name?.uppercase().orEmpty()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.onTertiaryContainer,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        inherited.forEach { InheritedTagChip(it) }
                    }
                }
            }
            HorizontalDivider(color = colors.primary.copy(alpha = 0.1f))
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    (if (sub) "Own tags on ${category.name}" else "Tags on ${category.name}").uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp,
                    ),
                    color = colors.onSurfaceVariant,
                )
                if (ownTags.isEmpty()) {
                    Text(
                        "No tags yet. Tap Tags to add some.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ownTags.forEach { name -> RemovableTagChip(name, onRemove = { onRemoveTag(name) }) }
                    }
                }
            }
        }
    }
}

/** The design's 2dp tree line that joins a subcategory card to the card above it. */
@Composable
internal fun CategoryTreeConnector(depth: Int) {
    Box(
        Modifier
            .padding(start = (32 + (depth - 1) * 24).dp)
            .size(width = 2.dp, height = 10.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
    )
}

/** The design tints each category's badge differently; theme containers, picked stably by id. */
@Composable
internal fun categoryBadgeColors(id: String): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    val options = listOf(
        c.primaryContainer to c.primary,
        c.tertiaryContainer to c.onTertiaryContainer,
        c.secondaryContainer to c.secondary,
        c.surfaceVariant to c.onSurfaceVariant,
    )
    return options[id.hashCode().mod(options.size)]
}

@Composable
private fun RemovableTagChip(name: String, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.primary.copy(alpha = 0.08f))
            .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            "#$name",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.primary,
        )
        Box(
            Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f))
                .clickable(role = Role.Button, onClickLabel = "Remove #$name", onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                Icons.Filled.Close, contentDescription = "Remove #$name", color = colors.primary,
                modifier = Modifier.size(10.dp),
            )
        }
    }
}

/** The design's "How category tags work" note, at the end of the Manage list. */
@Composable
internal fun CategoryTagsHelp(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.primary.copy(alpha = 0.03f))
            .border(1.dp, colors.primary.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            "How category tags work",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = colors.primary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryTagChip("Purple", hash = false)
            Text("tags are set directly on the category", style = body, color = colors.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            InheritedTagChip("Gold", hash = false)
            Text("tags are inherited from the parent category", style = body, color = colors.onSurfaceVariant)
        }
        Text(
            "Select a category and tap Tags to add or remove its tags. " +
                "Links in a category match its own and inherited tags when filtering.",
            style = body,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Purple chip for a tag set on a category. Library rows use the regular size. */
@Composable
internal fun CategoryTagChip(name: String, small: Boolean = false, hash: Boolean = true) {
    Text(
        if (hash) "#$name" else name,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(if (small) 6.dp else 8.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .padding(horizontal = if (small) 6.dp else 8.dp, vertical = if (small) 2.dp else 3.dp),
    )
}

@Composable
private fun InheritedTagChip(name: String, hash: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Text(
        if (hash) "#$name" else name,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
        color = colors.onTertiaryContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.tertiary.copy(alpha = 0.08f))
            .border(1.dp, colors.tertiary.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}
