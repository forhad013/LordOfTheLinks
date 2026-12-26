package com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components

import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.AddLinkState
import com.greenrobotdev.lordofthelinks.design.motion.AiThinking
import androidx.compose.material.icons.outlined.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.height
import com.greenrobotdev.lordofthelinks.bookmarks.components.link.LinkPreviewImage
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.design.theme.LordsExtraColors

// Pieces of the "Save to Lords of Links" screen (design: Save screen, share sheet and Add link)

@Composable
internal fun SaveHeader(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Save to Lords of Links",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                Icons.Filled.Close,
                contentDescription = "Close",
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun LinkKeptLine(noun: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppIcon(
            Icons.Filled.Check,
            contentDescription = null,
            color = LordsExtraColors.success,
            modifier = Modifier.size(18.dp)
        )
        Text(
            "$noun kept. Details are optional.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = LordsExtraColors.success,
        )
    }
}

/** The shared image and the start of the text read from it. */
@Composable
internal fun SharedImageCard(state: AddLinkState, modifier: Modifier = Modifier) {
    val text = state.fetchedMetadata?.description.orEmpty()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LinkPreviewImage(
            imageUrl = state.fetchedMetadata?.imageUrl,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LordsExtraColors.mediaPlaceholder),
            contentScale = ContentScale.Fit,
            fallback = { AppIcon(Icons.Outlined.Image, contentDescription = null) },
        )
        if (state.isFetching) {
            AiThinking("Reading the image\u2026")
        } else {
            Text(
                when {
                    state.fetchError != null -> "The image couldn't be read."
                    text.isBlank() -> "No text in this image, so there is no suggestion."
                    else -> "Text in image: $text"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Thumbnail block + "Type · host", title, two-line description. */
@Composable
internal fun LinkPreviewCard(
    type: String,
    host: String,
    title: String,
    description: String?,
    isFetching: Boolean,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The page's preview image; the type icon while there's none or if it fails
        LinkPreviewImage(
            imageUrl = imageUrl,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LordsExtraColors.mediaPlaceholder),
            fallback = {
                AppIcon(
                    imageVector = when (type) {
                        "video" -> Icons.Filled.PlayArrow
                        "social" -> Icons.Filled.Forum
                        "article" -> Icons.AutoMirrored.Filled.Article
                        else -> Icons.Filled.Language
                    },
                    contentDescription = null,
                    color = MaterialTheme.colorScheme.secondary,
                )
            },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${type.replaceFirstChar { it.uppercaseChar() }} · $host",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                title.ifBlank { if (isFetching) "Fetching details…" else host },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Bordered field matching CategoryField: bell icon, "Reminder (optional)" over the selected time. Opens the picker. */
@Composable
internal fun ReminderField(
    reminderAt: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = reminderAt?.let { com.greenrobotdev.lordofthelinks.bookmarks.domain.reminderLabel(it) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon(
            imageVector =if (reminderAt != null) Icons.Filled.Notifications
            else Icons.Outlined.Notifications,
            contentDescription = null,
            color = if (reminderAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Column(Modifier.weight(1f)) {
            Text(
                "Reminder (optional)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                label ?: "No reminder",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (label != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppIcon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Horizontally scrolling chips with an optional leading label ("Most used"). */
@Composable
internal fun <T> ChipRow(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    label: String? = null,
    chip: @Composable (T) -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        label?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
        AppLazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = key) { chip(it) }
        }
    }
}

/** Selected tag: "#name ✕" on secondaryContainer; ✕ removes it. */
@Composable
internal fun SelectedTagChip(name: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "#$name",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                Icons.Filled.Close,
                contentDescription = "Remove tag $name",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

/** Outlined multi-line note box. */
@Composable
internal fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        minLines = 2,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp)
                    )
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (value.isEmpty()) {
                    Text(
                        "Why are you saving this?",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            }
        },
    )
}

/** Discard (danger tonal, 1 part) + Save (primary with bookmark, 2 parts). */
@Composable
internal fun SaveActions(
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean,
    isSaving: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .clickable(role = Role.Button, enabled = !isSaving, onClick = onDiscard),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Discard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        Row(
            modifier = Modifier
                .weight(2f)
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (saveEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )
                .clickable(
                    role = Role.Button,
                    enabled = saveEnabled && !isSaving,
                    onClick = onSave
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val fg =
                if (saveEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(
                    alpha = 0.38f
                )
            AppIcon(
                Icons.Outlined.BookmarkBorder,
                contentDescription = null,
                color = fg,
                modifier = Modifier.size(20.dp)
            )
            Text(
                if (isSaving) "  Saving…" else "  Save",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
            )
        }
    }
}
