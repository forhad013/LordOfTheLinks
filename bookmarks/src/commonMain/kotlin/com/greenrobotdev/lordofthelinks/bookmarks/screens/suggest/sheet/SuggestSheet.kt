package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.bookmarks.components.category.SheetBadge
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.canAddChildUnder
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.flattenTree
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced

private val ButtonShape = RoundedCornerShape(16.dp)
// Ways to split a category need that category as their subject; at the top level, offer subjects
private val INSIDE_EXAMPLES = listOf("By genre", "By what I plan to do", "By type of content")
private val TOP_EXAMPLES = listOf("My hobbies", "Work and study", "Things to buy", "Places to visit")

/** "Suggest with AI" over Manage: say what you want, try samples, add the ones that fit. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SuggestSheet(
    initialParentId: String?,
    onAdded: (parentId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel = remember { SampleViewModel(initialParentId) }
    val state by viewModel.models.collectAsState()
    var prompt by remember { mutableStateOf("") }
    LaunchedEffect(state.done) { if (state.done) onAdded(state.parentId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().appVerticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Header(state.parent?.name)
            TargetPicker(state) { viewModel.take(SampleEvent.SetTarget(it)) }
            AppTextFieldEnhanced(
                value = prompt,
                onValueChange = { prompt = it },
                label = "What should they be about?",
                placeholder = "e.g. ${if (state.parentId == null) "my hobbies" else "storybooks to finish"}",
                showClear = true,
                openStyle = true,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val examples = if (state.parentId == null) TOP_EXAMPLES else INSIDE_EXAMPLES
                examples.forEach { example -> Chip(example) { prompt = example } }
            }
            Sample(state) { viewModel.take(SampleEvent.Toggle(it)) }
            Actions(
                state = state,
                canAsk = prompt.isNotBlank() || state.parentId != null,
                onAsk = { viewModel.take(SampleEvent.Generate(prompt)) },
                onAdd = { viewModel.take(SampleEvent.Add) },
            )
        }
    }
}

@Composable
private fun Header(parentName: String?) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        SheetBadge(Icons.Filled.AutoAwesome, colors.primaryContainer, colors.primary, 56)
        Column {
            Text("Suggest with AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                parentName?.let { "New categories inside $it" } ?: "New top-level categories",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TargetPicker(state: SampleState, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Add to", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            Chip("${state.parent?.name ?: "Top level"} ▾") { open = true }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text("Top level") }, onClick = { onPick(null); open = false })
                flattenTree(state.categories, state.categories.map { it.id }.toSet())
                    .filter { canAddChildUnder(it.category.id, state.categories) }
                    .forEach { row ->
                        DropdownMenuItem(
                            text = { Text(row.category.name, Modifier.padding(start = (row.depth * 16).dp)) },
                            onClick = { onPick(row.category.id); open = false },
                        )
                    }
            }
        }
    }
}

/** The ticked names from earlier samples, then the latest sample. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sample(state: SampleState, onToggle: (String) -> Unit) {
    val earlier = state.picked - state.names.toSet()
    // Sets the results apart from the prompt and its examples above
    if (earlier.isNotEmpty() || state.names.isNotEmpty()) HorizontalDivider()
    if (earlier.isNotEmpty()) {
        Text("Picked earlier", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            earlier.forEach { name -> Chip("$name  ✕", picked = true) { onToggle(name) } }
        }
    }
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (state.loading || state.names.isNotEmpty()) Results(state, onToggle)
}

/** The latest sample, dimmed under a spinner while the next one is being made. */
@Composable
private fun Results(state: SampleState, onToggle: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
        if (state.names.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().alpha(if (state.loading) 0.38f else 1f)) {
                Text("Sample ${state.samples}", fontWeight = FontWeight.Bold)
                state.names.forEach { name ->
                    Row(
                        Modifier.fillMaxWidth()
                            .toggleable(name in state.picked, role = Role.Checkbox) { onToggle(name) }
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Checkbox(checked = name in state.picked, onCheckedChange = null)
                        Text(name)
                    }
                }
            }
        }
        if (state.loading) CircularProgressIndicator()
    }
}

@Composable
private fun Actions(state: SampleState, canAsk: Boolean, onAsk: () -> Unit, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val colors = MaterialTheme.colorScheme
        // The main action until something is ticked; then Add takes over
        Button(
            onClick = onAsk,
            enabled = canAsk && !state.loading,
            colors = if (state.picked.isEmpty()) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColors(
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            ),
            shape = ButtonShape,
            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        ) {
            Text(if (state.samples == 0) "Suggest" else "Another sample", fontWeight = FontWeight.Bold)
        }
        if (state.picked.isNotEmpty()) {
            Button(onClick = onAdd, shape = ButtonShape, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                Text("Add ${state.picked.size}", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Chip(label: String, picked: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape)
            .background(if (picked) colors.primaryContainer else colors.primary.copy(alpha = 0.08f))
            .clickable(onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (picked) colors.onPrimaryContainer else colors.primary,
        )
    }
}
