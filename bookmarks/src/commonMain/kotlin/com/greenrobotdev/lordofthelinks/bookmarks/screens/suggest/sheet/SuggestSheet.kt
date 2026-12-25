package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.sheet

import androidx.compose.material3.ModalBottomSheetProperties
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import com.greenrobotdev.lordofthelinks.design.motion.AiThinking
import com.greenrobotdev.lordofthelinks.design.components.cards.SectionContentCard
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.TextButton
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.canAddChildUnder
import com.greenrobotdev.lordofthelinks.bookmarks.domain.category.flattenTree
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced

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
        containerColor = MaterialTheme.colorScheme.background,
        // Ticked names are lost on close, so only the ✕ and Back close it: no outside tap, no drag
        sheetGesturesEnabled = false,
        properties = ModalBottomSheetProperties(shouldDismissOnClickOutside = false),
        dragHandle = null,
    ) {
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().imePadding().appVerticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitle(if (state.samples == 0) "Suggest with AI" else "Suggestions", onDismiss)
            TargetPicker(state) { viewModel.take(SampleEvent.SetTarget(it)) }
            AppTextFieldEnhanced(
                value = prompt,
                onValueChange = { prompt = it },
                label = "What should they be about?",
                placeholder = "e.g. ${if (state.parentId == null) "my hobbies" else "storybooks I want to finish"}",
                singleLine = false,
                showClear = true,
                openStyle = true,
            )
            // Starting points only: once there is a sample, the space belongs to it
            if (state.samples == 0 && !state.loading) Examples(state.parentId == null) { prompt = it }
            Sample(state) { viewModel.take(SampleEvent.Toggle(it)) }
        }
        Actions(
            state = state,
            canAsk = prompt.isNotBlank() || state.parentId != null,
            onCancel = onDismiss,
            onAsk = { viewModel.take(SampleEvent.Generate(prompt)) },
            onAdd = { viewModel.take(SampleEvent.Add) },
        )
    }
}

@Composable
private fun SheetTitle(title: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onClose) { AppIcon(Icons.Filled.Close, contentDescription = "Close") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Examples(topLevel: Boolean, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (if (topLevel) TOP_EXAMPLES else INSIDE_EXAMPLES).forEach { example -> Chip(example) { onPick(example) } }
    }
}

@Composable
private fun TargetPicker(state: SampleState, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (state.parent == null) "Add to" else "Add inside", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            Chip("${state.parent?.name ?: "Top level"} ▾", picked = true) { open = true }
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

/** The names kept from earlier samples in their own card, then the latest sample. */
@Composable
private fun Sample(state: SampleState, onToggle: (String) -> Unit) {
    // Unticked ones stay listed until the next sample, so a mistake is one tap to undo
    if (state.kept.isNotEmpty()) NamesCard("Picked", state.kept, state.picked, onToggle)
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (state.loading || state.names.isNotEmpty()) {
        Box(Modifier.fillMaxWidth().heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
            if (state.names.isNotEmpty()) {
                val dim = Modifier.alpha(if (state.loading) 0.38f else 1f)
                NamesCard("Sample ${state.samples}", state.names, state.picked, onToggle, dim)
            }
            if (state.loading) AiThinking("AI is thinking of names…")
        }
    }
}

@Composable
private fun NamesCard(
    title: String,
    names: List<String>,
    picked: Collection<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionContentCard(modifier = modifier, title = title) {
        Column {
            names.forEach { name ->
                Row(
                    Modifier.fillMaxWidth()
                        .toggleable(name in picked, role = Role.Checkbox) { onToggle(name) }
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Checkbox(checked = name in picked, onCheckedChange = null)
                    Text(name, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** A quiet action on the left, the main one as a pill on the right. */
@Composable
private fun Actions(state: SampleState, canAsk: Boolean, onCancel: () -> Unit, onAsk: () -> Unit, onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val sampled = state.samples > 0
        TextButton(
            onClick = if (sampled) onAsk else onCancel,
            enabled = !sampled || (canAsk && !state.loading),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(if (sampled) "Another sample" else "Cancel", fontWeight = FontWeight.ExtraBold)
        }
        if (!sampled || state.picked.isNotEmpty()) {
            Button(
                onClick = if (sampled) onAdd else onAsk,
                enabled = sampled || (canAsk && !state.loading),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (sampled) "Add ${state.picked.size}" else "Suggest", fontWeight = FontWeight.ExtraBold)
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
            .background(if (picked) colors.primary else colors.surface)
            .border(1.dp, if (picked) colors.primary else colors.outlineVariant, shape)
            .clickable(onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (picked) colors.onPrimary else colors.onSurface,
        )
    }
}
