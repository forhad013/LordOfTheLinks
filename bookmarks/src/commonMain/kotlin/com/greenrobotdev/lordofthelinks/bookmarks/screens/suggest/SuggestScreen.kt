package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.greenrobotdev.lordofthelinks.design.components.cards.SectionContentCard
import com.greenrobotdev.lordofthelinks.design.components.layout.AppLazyColumn
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced

/** AI category suggestions: pick interests, untick what you don't want, add the rest. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestScreen(onBack: () -> Unit) {
    // Outlives a tab switch, so the list and a running suggestion are still there on return
    val viewModel: SuggestViewModel = viewModel { SuggestViewModel() }
    val state by viewModel.models.collectAsState()
    val reviewing = state.groups != null

    LaunchedEffect(state.done) {
        if (state.done) {
            viewModel.take(SuggestEvent.Reset)
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (reviewing) "Suggestions" else "Your interests", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().imePadding().padding(padding).padding(16.dp)) {
            AppLazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 4.dp), // room for the card shadows
            ) {
                item { Interests(state, viewModel::take) }
                state.groups.orEmpty().forEach { group ->
                    item(key = group.topic) { GroupCard(group, viewModel::take) }
                }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }
            BottomButton(state, viewModel::take)
        }
    }
}

@Composable
private fun BottomButton(state: SuggestState, onEvent: (SuggestEvent) -> Unit) {
    val groups = state.groups
    val count = state.additions.size
    val thinking = groups.orEmpty().any { it.loading }
    Button(
        onClick = { onEvent(if (groups == null) SuggestEvent.Suggest else SuggestEvent.Add) },
        enabled = if (groups == null) state.selected.isNotEmpty() else count > 0 && !state.isSaving && !thinking,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 48.dp),
    ) {
        Text(
            when {
                groups == null -> "Suggest categories"
                thinking -> "Waiting for suggestions"
                count == 1 -> "Add 1 category"
                else -> "Add $count categories"
            }
        )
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

@Composable
private fun GroupCard(group: SuggestGroup, onEvent: (SuggestEvent) -> Unit) {
    SectionContentCard {
        Column {
            GroupTitle(group, onEvent)
            when {
                group.loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(start = 32.dp, top = 8.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Thinking…")
                }
                group.failed -> Text("No suggestions this time.", modifier = Modifier.padding(start = 32.dp))
                else -> group.names.forEach { suggestion ->
                    CheckRow(
                        suggestion.name,
                        checked = group.checked && suggestion.checked,
                        enabled = group.checked,
                        modifier = Modifier.padding(start = 32.dp),
                    ) { onEvent(SuggestEvent.ToggleName(group.topic, suggestion.name)) }
                }
            }
            if (!group.loading) {
                TextButton(onClick = { onEvent(SuggestEvent.Regenerate(group.topic)) }) { Text("Try again") }
            }
        }
    }
}

/** The topic with its tick; the pencil turns it into a field, to ask about something narrower. */
@Composable
private fun GroupTitle(group: SuggestGroup, onEvent: (SuggestEvent) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(group.topic) }
    if (!editing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CheckRow(group.topic, group.checked, Modifier.weight(1f), bold = true) {
                onEvent(SuggestEvent.ToggleGroup(group.topic))
            }
            if (!group.loading) {
                IconButton(onClick = { editing = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${group.topic}")
                }
            }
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
