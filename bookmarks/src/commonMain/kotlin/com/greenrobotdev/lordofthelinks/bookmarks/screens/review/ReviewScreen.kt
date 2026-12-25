package com.greenrobotdev.lordofthelinks.bookmarks.screens.review

import com.greenrobotdev.lordofthelinks.design.motion.AiThinking
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.greenrobotdev.lordofthelinks.bookmarks.components.link.LinkPreviewImage
import com.greenrobotdev.lordofthelinks.bookmarks.components.link.SwipeableFeedCard
import com.greenrobotdev.lordofthelinks.bookmarks.domain.WebLinkHandler
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.CategoryPickerSheet
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyColumn
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.Link

/** The uncategorized links, each with a suggested place: accept one or all, change it, or swipe to delete. */
@Composable
fun ReviewScreen(onBack: () -> Unit, onOpenDetails: (String) -> Unit) {
    val viewModel: ReviewViewModel = viewModel { ReviewViewModel() }
    val state by viewModel.models.collectAsState()
    var changing by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.filed) {
        val count = state.filed.size
        if (count == 0) return@LaunchedEffect
        val message = if (count == 1) "Link filed" else "$count links filed"
        val result = snackbar.showSnackbar(message, "Undo", duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.take(ReviewEvent.Undo)
        }
    }
    changing?.let { id ->
        CategoryPickerSheet(
            onDismiss = { changing = null },
            initialSelection = state.picks[id],
            onApplied = { viewModel.take(ReviewEvent.Choose(id, it)) },
        )
    }
    deleting?.let { id ->
        ConfirmDelete(onDismiss = { deleting = null }) { viewModel.take(ReviewEvent.Delete(id)) }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            ReviewHeader(state, onBack)
            if (!state.isLoading && state.links.isEmpty()) {
                ReviewDone(state.sorted, onBack, Modifier.weight(1f))
            } else AppLazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.links, key = { it.id }) { link ->
                    SwipeableFeedCard(
                        link = link,
                        onArchive = {},
                        onRequestDelete = { deleting = link.id },
                        modifier = Modifier.animateItem(),
                        canArchive = false,
                    ) {
                        ReviewRow(
                            link = link,
                            path = state.categoryOf(link)?.path(state.categories),
                            suggested = link.id !in state.chosen,
                            // One link is asked about at a time: it animates, the rest wait their turn
                            thinking = link.id == state.thinkingId,
                            waiting = state.categories.isNotEmpty() && link.id !in state.picks,
                            onOpen = { onOpenDetails(link.id) },
                            onChange = { changing = link.id },
                            onAccept = { viewModel.take(ReviewEvent.Accept(listOf(link.id))) },
                        )
                    }
                }
            }
            val ready = state.ready
            if (ready.isNotEmpty()) {
                Button(
                    onClick = { viewModel.take(ReviewEvent.Accept(ready)) },
                    modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(acceptLabel(ready, state.chosen))
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun ReviewHeader(state: ReviewState, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            AppIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column(Modifier.padding(start = 8.dp)) {
            Text(
                "Review",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.semantics { heading() },
            )
            val count = state.links.size
            Text(
                when {
                    state.isLoading -> "Loading…"
                    count == 0 -> "All caught up"
                    else -> "$count waiting. Tap a category to change it."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReviewRow(
    link: Link,
    path: String?,
    suggested: Boolean,
    thinking: Boolean,
    waiting: Boolean,
    onOpen: () -> Unit,
    onChange: () -> Unit,
    onAccept: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), shape)
            .clickable(onClickLabel = "Details", onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LinkPreviewImage(
            imageUrl = link.imageUrl?.takeIf { it.isNotBlank() },
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            AppIcon(Icons.Outlined.Link, contentDescription = null)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                WebLinkHandler.hostOf(link.url),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                link.title.ifBlank { link.url },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (thinking) {
                AiThinking("AI is choosing…", Modifier.clickable(onClickLabel = "Change category", onClick = onChange))
            } else {
                CategoryPill(path, suggested, waiting, onChange)
            }
        }
        if (path != null) {
            FilledIconButton(onClick = onAccept) {
                AppIcon(Icons.Filled.Check, contentDescription = "Accept", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

/** The full path, parent first; tapping it opens the picker, also while the model hasn't got there yet. */
@Composable
private fun CategoryPill(path: String?, suggested: Boolean, waiting: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClickLabel = "Change category", onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val color = MaterialTheme.colorScheme.onPrimaryContainer
        if (path != null && suggested) {
            AppIcon(Icons.Filled.AutoAwesome, contentDescription = null, color = color, modifier = Modifier.size(14.dp))
        }
        Text(
            path ?: if (waiting) "Waiting for AI…" else "Choose category",
            style = MaterialTheme.typography.labelLarge,
            color = color,
            modifier = Modifier.weight(1f, fill = false),
        )
        AppIcon(Icons.Filled.ArrowDropDown, contentDescription = null, color = color, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ConfirmDelete(onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this link?") },
        text = { Text("It is removed with its note and tags. This can't be undone.") },
        confirmButton = {
            TextButton(onClick = { onDelete(); onDismiss() }) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** "Suggestion" only while every one of them is the AI's. */
private fun acceptLabel(ready: List<String>, chosen: Set<String>): String {
    val count = ready.size
    return when {
        ready.any { it in chosen } -> if (count == 1) "File 1 link" else "File all $count links"
        count == 1 -> "Accept 1 suggestion"
        else -> "Accept all $count suggestions"
    }
}
