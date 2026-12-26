package com.greenrobotdev.lordofthelinks.bookmarks.screens.add

import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.SharedImageCard
import com.greenrobotdev.lordofthelinks.model.isImageUrl
import com.greenrobotdev.lordofthelinks.bookmarks.domain.WebLinkHandler
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import com.greenrobotdev.lordofthelinks.bookmarks.domain.savedAtLabel
import com.greenrobotdev.lordofthelinks.design.theme.ComponentStyle
import com.greenrobotdev.lordofthelinks.design.components.button.StandardButton
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.BookmarkAdded
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.greenrobotdev.lordofthelinks.bookmarks.components.field.CategoryField
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.AiCategoryPick
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.ChipRow
import com.greenrobotdev.lordofthelinks.bookmarks.components.field.ChoiceChip
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.LinkKeptLine
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.LinkPreviewCard
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.NoteField
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.SaveActions
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.SaveHeader
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.SectionTitle
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.SelectedTagChip
import com.greenrobotdev.lordofthelinks.bookmarks.components.field.TagInput
import com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.CategoryPickerSheet
import com.greenrobotdev.lordofthelinks.bookmarks.screens.tagPicker.TagPickerSheet
import com.greenrobotdev.lordofthelinks.bookmarks.components.field.BrowseAllButton
import com.greenrobotdev.lordofthelinks.bookmarks.components.reminder.ReminderPickerSheet
import com.greenrobotdev.lordofthelinks.bookmarks.domain.reminderLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
import com.greenrobotdev.lordofthelinks.bookmarks.domain.savedAtLabel
import com.greenrobotdev.lordofthelinks.design.components.feedback.ErrorMessageCard
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced

/**
 * Save screen (design: "Save screen (share sheet and Add link)").
 * The link is stored as soon as the screen opens ("Link kept"); Save writes the optional
 * details, Discard deletes the link, close/back keeps it as is.
 */
@Composable
fun AddLinkScreen(
    routeKey: NavKey,
    initialUrl: String?,
    onBack: () -> Unit,
    onOpenDetails: (linkId: String) -> Unit = {},
) {
    val viewModel: AddLinkViewModel =
        viewModel<AddLinkViewModel>(key = routeKey.toString()) { AddLinkViewModel(initialUrl) }
    val state by viewModel.models.collectAsState()

    LaunchedEffect(state.success) {
        if (state.success) {
            onBack()
            viewModel.take(AddLinkEvent.Consumed) // VM is cached per route key; don't re-fire on next visit
        }
    }

    LaunchedEffect(state.url) {
        if (shouldAutoFetch(state)) viewModel.take(AddLinkEvent.FetchMetadata)
    }

    var pickCategory by remember { mutableStateOf(false) }
    if (pickCategory) {
        CategoryPickerSheet(
            onDismiss = { pickCategory = false },
            initialSelection = state.selectedCategoryIds.firstOrNull(),
            onApplied = { viewModel.take(AddLinkEvent.SetCategory(it)) },
        )
    }

    var pickTags by remember { mutableStateOf(false) }
    if (pickTags) {
        TagPickerSheet(
            onDismiss = { pickTags = false },
            initialChecked = state.selectedTags,
            onApplied = { viewModel.take(AddLinkEvent.SetTags(it)) },
        )
    }

    var pickReminder by remember { mutableStateOf(false) }
    if (pickReminder) {
        ReminderPickerSheet(
            onDismiss = { pickReminder = false },
            onSet = { viewModel.take(AddLinkEvent.SetReminder(it)) },
            onClear = { viewModel.take(AddLinkEvent.ClearReminder) },
            currentReminderAt = state.reminderAt,
        )
    }

    state.duplicate?.let { duplicate ->
        AlreadySaved(duplicate, onClose = onBack, onView = { onOpenDetails(duplicate.linkId) })
        return
    }

    AddLinkView(
        state = state,
        onEvent = viewModel::take,
        onClose = onBack,
        onPickCategory = { pickCategory = true },
        onBrowseTags = { pickTags = true },
        onPickReminder = { pickReminder = true },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddLinkView(
    state: AddLinkState,
    onEvent: (AddLinkEvent) -> Unit,
    onClose: () -> Unit,
    onPickCategory: () -> Unit,
    onBrowseTags: () -> Unit = {},
    onPickReminder: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val selectedCategory =
        state.availableCategories.firstOrNull { it.id in state.selectedCategoryIds }
    val selectedTags = state.availableTags.filter { it.id in state.selectedTags }
    val mostUsed = state.availableTags
        .filter { it.id !in state.selectedTags }
        .sortedByDescending { it.count }
        .take(8)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .appVerticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SaveHeader(onClose = onClose)
                if (state.savedLinkId != null) LinkKeptLine(if (isImageUrl(state.url)) "Image" else "Link")
            }

            if (state.askForUrl) {
                // Opened without a URL (e.g. quick add): ask for it; saved on Save instead of on open
                AppTextFieldEnhanced(
                    value = state.url,
                    onValueChange = { onEvent(AddLinkEvent.UrlChanged(it)) },
                    label = "Link",
                    placeholder = "https://",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    openStyle = true,
                )
            } else if (isImageUrl(state.url)) {
                SharedImageCard(state)
            } else {
                LinkPreviewCard(
                    type = WebLinkHandler.typeOf(state.url),
                    host = WebLinkHandler.hostOf(state.url),
                    title = state.title,
                    description = state.fetchedMetadata?.description,
                    isFetching = state.isFetching,
                    imageUrl = state.fetchedMetadata?.imageUrl?.takeIf { it.isNotBlank() },
                )
            }

            CategoryField(
                selectedPath = selectedCategory?.path(state.availableCategories),
                onClick = onPickCategory,
            )
            AiCategoryPick(state, onEvent)
            if (state.recentCategories.isNotEmpty()) {
                ChipRow(state.recentCategories, key = { it.id }, label = "Recent") { category ->
                    val selected = category.id in state.selectedCategoryIds
                    ChoiceChip(
                        text = category.path(state.availableCategories),
                        selected = selected,
                        onClick = { onEvent(AddLinkEvent.SetCategory(if (selected) null else category.id)) },
                    )
                }
            }

            // "All tags" opens the tag picker sheet: search and multi-select when there are many tags
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("Tags (optional)", Modifier.weight(1f))
                BrowseAllButton("All tags", onClick = onBrowseTags)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                selectedTags.forEach { tag ->
                    SelectedTagChip(
                        tag.name,
                        onRemove = { onEvent(AddLinkEvent.ToggleTag(tag.id)) })
                }
                TagInput(onAdd = { onEvent(AddLinkEvent.AddTagByName(it)) })
            }
            if (mostUsed.isNotEmpty()) {
                ChipRow(mostUsed, key = { it.id }, label = "Most used") { tag ->
                    ChoiceChip(
                        text = "+ #${tag.name}",
                        selected = false,
                        onClick = { onEvent(AddLinkEvent.ToggleTag(tag.id)) },
                    )
                }
            }

            SectionTitle("Note (optional)", Modifier.padding(top = 4.dp))
            NoteField(
                value = state.notes.orEmpty(),
                onValueChange = { onEvent(AddLinkEvent.NotesChanged(it)) })

            // Reminder
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(onClick = onPickReminder)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    imageVector = if (state.reminderAt != null) Icons.Filled.Notifications
                    else Icons.Outlined.Notifications,
                    contentDescription = "Set reminder",
                    color = if (state.reminderAt != null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))
                val label = state.reminderAt?.let { reminderLabel(it) }
                Text(
                    text = label ?: "Add reminder",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (label != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.error?.let {
                ErrorMessageCard(
                    error = it,
                    onDismiss = { onEvent(AddLinkEvent.ClearError) })
            }
        }

        SaveActions(
            onDiscard = { if (state.savedLinkId != null) onEvent(AddLinkEvent.Discard) else onClose() },
            onSave = { onEvent(AddLinkEvent.Submit) },
            saveEnabled = state.url.isNotBlank(),
            isSaving = state.isLoading,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        )
    }
}

private fun shouldAutoFetch(state: AddLinkState): Boolean =
    state.url.isNotBlank() && (state.url.startsWith("http") || isImageUrl(state.url)) && !state.isFetching && state.title.isBlank()

/** The URL is already saved: no copy is made; offer the existing save instead. */
@Composable
private fun AlreadySaved(duplicate: SavedDuplicate, onClose: () -> Unit, onView: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SaveHeader(onClose = onClose)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        Icons.Filled.BookmarkAdded,
                        contentDescription = null,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(
                    "Already in your library",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Text(
                duplicate.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                savedAtLabel(duplicate.createdAt)?.let { "Saved: $it. Nothing new was added." }
                    ?: "You saved this before. Nothing new was added.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StandardButton(
            text = "View it",
            icon = Icons.Filled.OpenInFull,
            onClick = onView,
            modifier = Modifier.fillMaxWidth(),
        )
        StandardButton(
            text = "Close",
            style = ComponentStyle.Outlined,
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
