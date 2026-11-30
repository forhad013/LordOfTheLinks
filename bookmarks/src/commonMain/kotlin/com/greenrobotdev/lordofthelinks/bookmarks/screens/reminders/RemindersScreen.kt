package com.greenrobotdev.lordofthelinks.bookmarks.screens.reminders

import com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder.reminderSection
import com.greenrobotdev.lordofthelinks.bookmarks.domain.WebLinkHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.greenrobotdev.lordofthelinks.bookmarks.domain.reminderLabel
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyColumn
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.Link
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp

/**
 * The Reminders tab (design: "Reminders Tab" artboard): every link with a reminder, grouped into
 * urgency sections (Overdue, Today, Tomorrow, This week, Later), soonest first.
 * Tapping a row opens its Link Detail; swiping right clears the reminder (Undo in the snackbar).
 */
@OptIn(ExperimentalTime::class)
@Composable
fun RemindersScreen(onOpenDetails: (linkId: String) -> Unit = {}) {
    val viewModel: RemindersViewModel = viewModel { RemindersViewModel() }
    val state by viewModel.models.collectAsState()
    val nowMs = remember { Clock.System.now().toEpochMilliseconds() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
        ) {
            item(key = "title") {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            Icons.Outlined.Notifications,
                            contentDescription = null,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        "Reminders",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            if (!state.isLoading && state.links.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 44.dp,
                                        topEnd = 20.dp,
                                        bottomEnd = 44.dp,
                                        bottomStart = 20.dp
                                    )
                                )
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                Icons.Filled.Alarm,
                                contentDescription = null,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        Text(
                            "No reminders yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "Set a reminder while saving a link, or from a link's details.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Sorted soonest first, so each urgency section is one consecutive run
            state.links.groupBy {
                reminderSection(
                    it.reminderAt!!,
                    nowMs
                )
            }.entries.forEachIndexed { index, (section, sectionLinks) ->
                item(key = "section-$section") {
                    SectionHeader(
                        section = section,
                        style = sectionStyle(section),
                        // Design: 20dp under each section, on top of the last card's 8dp
                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 20.dp)
                            .animateItem(),
                    )
                }
                items(sectionLinks, key = { it.id }) { link ->
                    // Same fresh-state trick as the Feed's SwipeableFeedCard: a saveable swipe state
                    // would still be "swiped" after Undo and clear the reminder again.
                    val threshold = SwipeToDismissBoxDefaults.positionalThreshold
                    val dismissState = remember {
                        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold)
                    }
                    val clear = {
                        viewModel.take(RemindersEvent.Clear(link.id))
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            if (snackbar.showSnackbar(
                                    "Reminder removed",
                                    "Undo",
                                    duration = SnackbarDuration.Short
                                ) ==
                                SnackbarResult.ActionPerformed
                            ) {
                                viewModel.take(RemindersEvent.Restore(link))
                            }
                        }
                    }
                    // Reminder gone from the flow: reset so a returning row (Undo) starts settled
                    LaunchedEffect(link.reminderAt) {
                        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) dismissState.reset()
                    }
                    SwipeToDismissBox(
                        state = dismissState,
                        modifier = Modifier.animateItem().padding(bottom = 8.dp).clip(RowShape),
                        enableDismissFromEndToStart = false,
                        onDismiss = { direction ->
                            if (direction == SwipeToDismissBoxValue.StartToEnd) clear()
                        },
                        backgroundContent = {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RowShape)
                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                                    .padding(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppIcon(
                                    Icons.Outlined.Alarm,
                                    contentDescription = null,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    "Clear reminder",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        },
                    ) {
                        ReminderRow(
                            link = link,
                            overdue = section == "Overdue",
                            style = sectionStyle(section),
                            onOpen = { onOpenDetails(link.id) },
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

private val RowShape = RoundedCornerShape(20.dp)

/** One section's colors and badge icon; the design's hexes mapped to theme roles. */
private data class SectionStyle(
    val accent: Color,
    val label: Color,
    val container: Color,
    val icon: ImageVector,
)

@Composable
private fun sectionStyle(section: String): SectionStyle {
    val c = MaterialTheme.colorScheme
    return when (section) {
        "Overdue" -> SectionStyle(c.error, c.error, c.errorContainer, Icons.Outlined.Schedule)
        "Today" -> SectionStyle(
            c.tertiary,
            c.onTertiaryContainer,
            c.tertiaryContainer,
            Icons.Outlined.CalendarToday
        )

        "Tomorrow" -> SectionStyle(
            c.primary,
            c.primary,
            c.primaryContainer,
            Icons.Outlined.Description
        )

        "This week" -> SectionStyle(
            c.secondary,
            c.secondary,
            c.secondaryContainer,
            Icons.Outlined.Public
        )
        // Later isn't in the design: a neutral take on the same row
        else -> SectionStyle(c.outline, c.onSurfaceVariant, c.surfaceVariant, Icons.Outlined.Event)
    }
}

/** Section header: colored dot + uppercase label. */
@Composable
private fun SectionHeader(section: String, style: SectionStyle, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(style.accent))
        Text(
            section.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = style.label,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** One reminder: tinted badge, title, host, bell + time. Tap opens Link Detail. */
@Composable
private fun ReminderRow(
    link: Link,
    overdue: Boolean,
    style: SectionStyle,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border = if (overdue) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, border, RowShape)
            .clickable(onClickLabel = "Open details", onClick = onOpen)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                .background(style.container),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                style.icon,
                contentDescription = null,
                color = style.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                link.title.ifBlank { link.url },
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                WebLinkHandler.hostOf(link.url),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    Icons.Filled.Notifications,
                    contentDescription = null,
                    color = style.accent,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    reminderLabel(link.reminderAt),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = style.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
