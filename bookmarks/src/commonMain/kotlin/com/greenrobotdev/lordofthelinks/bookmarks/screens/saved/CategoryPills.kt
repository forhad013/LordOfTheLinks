package com.greenrobotdev.lordofthelinks.bookmarks.screens.saved

import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.greenrobotdev.lordofthelinks.design.motion.AppMotion
import com.greenrobotdev.lordofthelinks.design.motion.rememberReducedMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyRow
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.model.Category

/**
 * The subcategories of a category as one line of pills. The chosen one shows its own subcategories
 * beside it, inside one outline. [picked] is the chosen path below [rootId]; tapping filters in place.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryPillRows(
    rootId: String,
    picked: List<String>,
    state: SavedListState,
    showAll: Boolean,
    onOverflow: (Boolean) -> Unit,
    onPick: (List<String>) -> Unit,
) {
    val all = state.categories
    fun childrenOf(id: String) = all.filter { it.parentId == id }.sortedBy { it.name.lowercase() }
    fun label(category: Category) =
        "${category.name} (${state.visible(SavedScope.InCategory(category.id)).size})"

    val children = childrenOf(rootId)
    if (children.isEmpty()) return
    val second = picked.getOrNull(0)
    val third = picked.getOrNull(1)

    val pills: List<PillItem> = buildList {
        add(PillItem("all") { Pill("All", second == null) { onPick(emptyList()) } })
        children.forEach { child ->
            // Tapping the chosen one again goes back to all, unless one of its own is chosen
            val tap = { onPick(if (picked == listOf(child.id)) emptyList() else listOf(child.id)) }
            add(
                PillItem(child.id) {
                    val inside = childrenOf(child.id)
                    ParentPill(label(child), child.id == second, inside.isNotEmpty(), tap) {
                        inside.forEach { sub ->
                            SubPill(label(sub), sub.id == third) {
                                onPick(listOfNotNull(child.id, sub.id.takeIf { it != third }))
                            }
                        }
                    }
                }
            )
        }
    }
    val chosen = children.indexOfFirst { it.id == second } + 1
    PillLine(pills, chosen, showAll, onOverflow, Modifier.padding(top = 12.dp, start = 12.dp))
}

private class PillItem(val key: String, val content: @Composable () -> Unit)

/**
 * A second-level pill. Once chosen, its outline grows and its own subcategories slide out from
 * behind it, so they read as part of it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParentPill(
    label: String,
    selected: Boolean,
    hasSubs: Boolean,
    onClick: () -> Unit,
    subPills: @Composable () -> Unit,
) {
    val still = rememberReducedMotion()
    val grow = AppMotion.spatial<IntSize>()
    val slide = AppMotion.spatial<IntOffset>()
    val fade = AppMotion.effects<Float>()
    val outline by animateColorAsState(
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = if (selected && hasSubs) 0.16f else 0f),
        AppMotion.effects(),
    )
    FlowRow(
        // Drawn around the pills, taking no room, so every pill keeps the same size and spacing
        Modifier.drawBehind {
            val edge = 4.dp.toPx()
            drawRoundRect(
                color = outline,
                topLeft = Offset(-edge, -edge),
                size = Size(size.width + edge * 2, size.height + edge * 2),
                cornerRadius = CornerRadius(26.dp.toPx()),
            )
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Pill(label, selected, onClick)
        AnimatedVisibility(
            visible = selected && hasSubs,
            enter = if (still) {
                EnterTransition.None
            } else {
                expandHorizontally(grow, Alignment.Start) + slideInHorizontally(slide) { -it / 2 } + fadeIn(fade)
            },
            exit = if (still) {
                ExitTransition.None
            } else {
                shrinkHorizontally(grow, Alignment.Start) + slideOutHorizontally(slide) { -it / 2 } + fadeOut(fade)
            },
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                subPills()
            }
        }
    }
}

/** The arrow at the end of the title: all the pills laid out, or back to one line. */
@Composable
internal fun ShowAllToggle(showAll: Boolean, onToggle: () -> Unit) {
    val label = if (showAll) "Show one line" else "Show all"
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = label, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            if (showAll) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = label,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** One line of pills that scrolls sideways, or all of them when [showAll]. */
@Composable
private fun PillLine(
    pills: List<PillItem>,
    chosen: Int,
    showAll: Boolean,
    onOverflow: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Open where the chosen pill is visible
    val state = rememberLazyListState(chosen)
    // Measured, not counted: long names or an opened group can fill the line with only a few pills
    val overflows by remember { derivedStateOf { state.canScrollForward || state.canScrollBackward } }
    if (!showAll) LaunchedEffect(overflows) { onOverflow(overflows) }
    if (showAll) {
        AllPills(pills, modifier.fillMaxWidth())
    } else {
        AppLazyRow(modifier, state = state, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(pills, key = { it.key }) { Box(Modifier.animateItem()) { it.content() } }
        }
    }
}

/**
 * Every pill at once. A group too wide for the space left takes a line of its own, so its
 * subcategories stay to the right of the parent. Pills glide when the group opens or closes.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun AllPills(pills: List<PillItem>, modifier: Modifier = Modifier) {
    val still = rememberReducedMotion()
    val glide = AppMotion.spatial<Rect>()
    LookaheadScope {
        FlowRow(
            modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            pills.forEach { pill ->
                key(pill.key) {
                    val moving = if (still) {
                        Modifier
                    } else {
                        Modifier.animateBounds(this@LookaheadScope, boundsTransform = { _, _ -> glide })
                    }
                    Box(moving) { pill.content() }
                }
            }
        }
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    PillBox(
        label,
        container = if (selected) colors.primary else colors.surface,
        content = if (selected) colors.onPrimary else colors.onSurface,
        height = 44,
        onClick = onClick,
    )
}

/** A third-level pill: smaller and in another colour, so it reads as part of the pill before it. */
@Composable
private fun SubPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    PillBox(
        label,
        container = if (selected) colors.tertiary else colors.tertiaryContainer,
        content = if (selected) colors.onTertiary else colors.onTertiaryContainer,
        height = 36,
        onClick = onClick,
    )
}

@Composable
private fun PillBox(label: String, container: Color, content: Color, height: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            // The line is 44dp tall; a smaller pill sits in its middle
            .padding(vertical = ((44 - height) / 2).dp)
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(onClick = onClick)
            .heightIn(min = height.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = content)
    }
}
