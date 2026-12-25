package com.greenrobotdev.lordofthelinks.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.design.components.cards.SectionContentCard
import com.greenrobotdev.lordofthelinks.model.ai.AiModelManager
import com.greenrobotdev.lordofthelinks.model.ai.AiModelState
import org.koin.compose.koinInject

/** Get or delete the on-device model; hidden where the phone can't run one. */
@Composable
internal fun AiSection() {
    val manager = koinInject<AiModelManager>()
    val state by manager.state.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    if (state == AiModelState.Unsupported) return

    SectionContentCard(title = "AI suggestions") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Suggests categories on your phone. Nothing you save leaves it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (val current = state) {
                is AiModelState.Downloading -> {
                    LinearProgressIndicator(progress = { current.progress }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = manager::cancel) { Text("Cancel download") }
                }
                AiModelState.Ready -> {
                    Text("The model is on this phone.")
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete model") }
                }
                else -> {
                    if (current is AiModelState.Failed) Text(current.reason, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = manager::download) { Text("Download model (0.6 GB)") }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete the model?") },
            text = { Text("Suggestions stop working until it is downloaded again. Your categories stay.") },
            confirmButton = {
                TextButton(onClick = { manager.delete(); confirmDelete = false }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }
}
