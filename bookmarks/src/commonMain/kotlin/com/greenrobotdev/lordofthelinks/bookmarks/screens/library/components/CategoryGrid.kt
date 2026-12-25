package com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.bookmarks.components.category.categoryIcon
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.subtreeIds
import com.greenrobotdev.lordofthelinks.bookmarks.motion.sharedScope
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.categoryBadgeColors
import com.greenrobotdev.lordofthelinks.bookmarks.screens.saved.SavedScope
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.design.motion.AppMotion
import com.greenrobotdev.lordofthelinks.design.motion.rememberReducedMotion
import com.greenrobotdev.lordofthelinks.model.Category
import kotlinx.coroutines.delay

private const val PILL_STAGGER_MS = 30L

/** Saves in the category and everything inside it. */
private fun totalSaves(category: Category, all: List<Category>): Int {
    val ids = subtreeIds(category.id, all)
    return all.filter { it.id in ids }.sumOf { it.count }
}

/**
 * A top-level category. Tapping it shows its subcategories as pills; one without any opens directly.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryCard(
    category: Category,
    all: List<Category>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (expanded) 24.dp else 16.dp)
    val children = all.filter { it.parentId == category.id }.sortedBy { it.name.lowercase() }
    val (badge, badgeIcon) = categoryBadgeColors(category.id)
    val saves = totalSaves(category, all)
    val still = rememberReducedMotion()
    Column(
        modifier = modifier
            .sharedScope(SavedScope.InCategory(category.id).key)
            .clip(shape)
            .background(colors.surface)
            .border(
                if (expanded) 2.dp else 1.dp,
                if (expanded) colors.primary else colors.outlineVariant.copy(alpha = 0.3f),
                shape,
            )
            .then(if (still) Modifier else Modifier.animateContentSize(AppMotion.spatial())),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = when {
                        children.isEmpty() -> "Open ${category.name}"
                        expanded -> "Hide subcategories of ${category.name}"
                        else -> "Show subcategories of ${category.name}"
                    },
                ) { if (children.isEmpty()) onOpen(category.id) else onToggle() }
                .heightIn(min = 84.dp)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(badge),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    categoryIcon(category.name),
                    contentDescription = null,
                    color = badgeIcon,
                    modifier = Modifier.size(18.dp),
                )
            }
            CardLabel(category.name, saves, children.size, expanded)
        }
        if (expanded) {
            FlowRow(
                Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                children.forEachIndexed { index, child ->
                    val more = if (all.any { it.parentId == child.id }) " ›" else ""
                    CategoryPill(
                        "${child.name} ${totalSaves(child, all)}$more",
                        badge,
                        badgeIcon,
                        index,
                        Modifier.sharedScope(SavedScope.InCategory(child.id).key),
                    ) { onOpen(child.id) }
                }
                CategoryPill("Open all ›", Color.Transparent, colors.primary, children.size) { onOpen(category.id) }
            }
        }
    }
}

/** Name, then one line: the saves, or for a card that opens, how many are inside. */
@Composable
private fun RowScope.CardLabel(name: String, saves: Int, subcategories: Int, expanded: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.weight(1f)) {
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subcategories == 0) {
            Text(
                if (saves == 1) "1 save" else "$saves saves",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$subcategories inside",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
                // The row's click label already says what tapping does
                AppIcon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    color = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** A subcategory pill that pops in, each a moment after the one before. */
@Composable
private fun CategoryPill(
    label: String,
    container: Color,
    content: Color,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val still = rememberReducedMotion()
    val entrance = remember { Animatable(if (still) 1f else 0f) }
    val spec = AppMotion.spatialFast<Float>()
    LaunchedEffect(Unit) {
        delay(index * PILL_STAGGER_MS)
        entrance.animateTo(1f, spec)
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = entrance.value.coerceIn(0f, 1f)
                scaleX = 0.8f + 0.2f * entrance.value
                scaleY = scaleX
            }
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(onClickLabel = "Open $label", onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = content)
    }
}

@Composable
internal fun NewCategoryTile(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClickLabel = "New category", onClick = onClick)
            .heightIn(min = 84.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "+ New",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
