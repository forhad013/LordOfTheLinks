package com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.Category

/**
 * Manage › Categories row (design: "Category Tag Editing"). Selected: one bordered card with
 * the header and own tags (purple, × removes). Otherwise a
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
    onClick: () -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    deleting: Boolean = false,
    enabled: Boolean = true,
    subcategories: Int = 0,
    expanded: Boolean = false,
    onToggle: () -> Unit = {},
    /** Ask the AI for subcategories of this one; null hides the button. */
    onSuggest: (() -> Unit)? = null,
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
                        if (subcategories > 0) SubcategoryCount(subcategories)
                        ownTags.forEach { CategoryTagChip(it, small = true) }
                        if (ownTags.isEmpty() && subcategories == 0) {
                            Text(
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
            if (subcategories > 0) ExpandArrow(category.name, expanded, enabled, onToggle)
        }
        if (selected) {
            HorizontalDivider(color = colors.primary.copy(alpha = 0.1f))
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Tags on ${category.name}".uppercase(),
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
                onSuggest?.let { SuggestButton(category.name, enabled, it) }
            }
        }
    }
}

@Composable
private fun SubcategoryCount(count: Int) {
    Text(
        if (count == 1) "1 subcategory" else "$count subcategories",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Suggestions for inside the selected category. */
@Composable
private fun SuggestButton(name: String, enabled: Boolean, onClick: () -> Unit) {
    val label = "Suggest subcategories for $name with AI"
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = MaterialTheme.colorScheme.onPrimaryContainer
        AppIcon(Icons.Filled.AutoAwesome, contentDescription = null, color = color, modifier = Modifier.size(18.dp))
        Text("Suggest subcategories", style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Opens or closes the subcategories; tapping the rest of the card still selects it. */
@Composable
private fun ExpandArrow(name: String, expanded: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val label = if (expanded) "Hide subcategories of $name" else "Show subcategories of $name"
    Box(
        Modifier.size(40.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The design's 2dp tree line that joins a subcategory card to the card above it. */
@Composable
internal fun CategoryTreeConnector(depth: Int) {
    Box(
        Modifier
            .padding(start = treeLineStart(depth))
            .size(width = 2.dp, height = 10.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
    )
}

private fun treeLineStart(level: Int) = (32 + (level - 1) * 24).dp

/** Full-height tree lines beside a nested card, so a parent's line doesn't break around it. */
@Composable
internal fun Modifier.categoryTreeLines(levels: List<Int>): Modifier {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    return drawBehind {
        val width = 2.dp.toPx()
        levels.forEach { level ->
            val start = treeLineStart(level).toPx()
            val x = if (layoutDirection == LayoutDirection.Rtl) size.width - start - width else start
            drawRect(color, topLeft = Offset(x, 0f), size = Size(width, size.height))
        }
    }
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

/** Purple chip for a tag set on a category. Library rows use the regular size. */
@Composable
internal fun CategoryTagChip(name: String, small: Boolean = false) {
    Text(
        "#$name",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(if (small) 6.dp else 8.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .padding(horizontal = if (small) 6.dp else 8.dp, vertical = if (small) 2.dp else 3.dp),
    )
}
