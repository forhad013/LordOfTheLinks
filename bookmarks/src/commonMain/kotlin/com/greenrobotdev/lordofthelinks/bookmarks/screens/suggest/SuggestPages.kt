package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyColumn
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced
import androidx.compose.foundation.rememberScrollState
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll

/** The tour's "what do you save most?" step. */
@Composable
fun InterestsPage(state: SuggestState, onEvent: (SuggestEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.appVerticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Interests(state, onEvent)
    }
}

/** The tour's review step: untick what you don't want. */
@Composable
fun SuggestReviewPage(state: SuggestState, onEvent: (SuggestEvent) -> Unit, modifier: Modifier = Modifier) {
    AppLazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.groups == null) item { Text("Go back and pick an interest to get suggestions.") }
        state.groups.orEmpty().forEachIndexed { index, group ->
            item(key = group.topic) { GroupCard(group, onEvent, startOpen = index == 0) }
        }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
    }
}

@Composable
private fun Interests(state: SuggestState, onEvent: (SuggestEvent) -> Unit) {
    var custom by rememberSaveable { mutableStateOf("") }
    val full = state.selected.size >= MAX_INTERESTS
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Pick 1 to $MAX_INTERESTS.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.interests.forEach { interest ->
                val selected = interest in state.selected
                FilterChip(
                    selected = selected,
                    enabled = selected || !full,
                    onClick = { onEvent(SuggestEvent.ToggleInterest(interest)) },
                    label = { Text(interest) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                )
            }
        }
        AppTextFieldEnhanced(
            value = custom,
            onValueChange = { custom = it.take(MAX_INTEREST_LENGTH) },
            label = "Add your own",
            placeholder = "e.g. Bangladeshi history",
            enabled = !full,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    onEvent(SuggestEvent.AddInterest(custom))
                    custom = ""
                }
            ),
        )
        TextButton(
            enabled = !full && custom.isNotBlank(),
            onClick = {
                onEvent(SuggestEvent.AddInterest(custom))
                custom = ""
            },
        ) { Text("Add") }
    }
}

/** A topic and its names; closed it shows how many are ticked. */
@Composable
private fun GroupCard(group: SuggestGroup, onEvent: (SuggestEvent) -> Unit, startOpen: Boolean) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape).animateContentSize()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        GroupHeader(group, open, onEvent) { open = !open }
        if (open) GroupNames(group, onEvent)
    }
}

@Composable
private fun GroupHeader(group: SuggestGroup, open: Boolean, onEvent: (SuggestEvent) -> Unit, onOpen: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CheckRow(group.topic, group.checked, Modifier.weight(1f), bold = true) {
            onEvent(SuggestEvent.ToggleGroup(group.topic))
        }
        Row(
            Modifier.clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = if (open) "Hide names" else "Show names", onClick = onOpen)
                .heightIn(min = 48.dp).padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (group.loading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    "${group.names.count { it.checked }} of ${group.names.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (open) "Hide ${group.topic}" else "Show ${group.topic}",
            )
        }
    }
}

@Composable
private fun GroupNames(group: SuggestGroup, onEvent: (SuggestEvent) -> Unit) {
    val indent = Modifier.padding(start = 32.dp)
    if (group.loading) {
        Text("Thinking…", indent.padding(bottom = 12.dp))
        return
    }
    if (group.failed) Text("No suggestions this time.", indent)
    group.names.forEach { suggestion ->
        CheckRow(
            suggestion.name,
            checked = group.checked && suggestion.checked,
            enabled = group.checked,
            modifier = indent,
        ) { onEvent(SuggestEvent.ToggleName(group.topic, suggestion.name)) }
    }
    GroupRetry(group, onEvent)
}

/** Ask again, about the same topic or a narrower one typed here. */
@Composable
private fun GroupRetry(group: SuggestGroup, onEvent: (SuggestEvent) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(group.topic) }
    if (!editing) {
        Row {
            TextButton(onClick = { onEvent(SuggestEvent.Regenerate(group.topic)) }) { Text("Try again") }
            TextButton(onClick = { editing = true }) { Text("Change topic") }
        }
        return
    }
    val suggest = {
        editing = false
        onEvent(SuggestEvent.Regenerate(group.topic, draft))
    }
    AppTextFieldEnhanced(
        value = draft,
        onValueChange = { draft = it.take(MAX_INTEREST_LENGTH) },
        label = "Topic",
        openStyle = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { suggest() }),
    )
    TextButton(onClick = suggest, enabled = draft.isNotBlank()) { Text("Suggest again") }
}

@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bold: Boolean = false,
    onToggle: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = 48.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}

private const val MAX_INTEREST_LENGTH = 40
