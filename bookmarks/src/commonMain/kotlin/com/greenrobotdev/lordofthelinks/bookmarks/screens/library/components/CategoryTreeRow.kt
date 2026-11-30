package com.greenrobotdev.lordofthelinks.bookmarks.screens.library.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.CategoryTagChip
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components.categoryBadgeColors
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.Category

/**
 * One category card (design: "Library — Category Tags"), then its subcategories as indented
 * cards. The card opens the category's saves; its tags show as chips under the name.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryTreeRow(
    category: Category,
    all: List<Category>,
    categoryTagNames: Map<String, Set<String>>,
    onOpen: (String) -> Unit,
    depth: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val tags = categoryTagNames[category.id].orEmpty()
    val (badge, badgeIcon) = categoryBadgeColors(category.id)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 24).dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.3f), shape)
            .clickable(onClickLabel = "Open ${category.name}") { onOpen(category.id) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(badge),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    Icons.Outlined.Folder, contentDescription = null, color = badgeIcon,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    category.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${category.count} ${if (category.count == 1) "link" else "links"}" +
                        if (tags.isEmpty()) " · no tags" else "",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.onSurfaceVariant,
                )
            }
            AppIcon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                color = colors.outline, modifier = Modifier.size(16.dp),
            )
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                Modifier.padding(start = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tags.forEach { CategoryTagChip(it) }
            }
        }
    }
    all.filter { it.parentId == category.id }.forEach { child ->
        CategoryTreeRow(child, all, categoryTagNames, onOpen, depth + 1)
    }
}
