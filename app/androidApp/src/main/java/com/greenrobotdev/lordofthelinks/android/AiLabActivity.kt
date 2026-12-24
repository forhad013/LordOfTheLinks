package com.greenrobotdev.lordofthelinks.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced
import com.greenrobotdev.lordofthelinks.design.theme.LinkLibraryTheme

private const val DEFAULT_SYSTEM = "You name folders. Reply with exactly 5 names, one per line. " +
    "No intro, no closing line, no formatting. Do not repeat the topic word."

/** Test screen for running a model on the phone and measuring it. */
class AiLabActivity : ComponentActivity() {
    private val viewModel: AiLabViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LinkLibraryTheme(darkTheme = isSystemInDarkTheme()) {
                Surface(Modifier.fillMaxSize()) { AiLabScreen(viewModel) }
            }
        }
    }
}

@Composable
private fun AiLabScreen(viewModel: AiLabViewModel) {
    var topic by rememberSaveable { mutableStateOf("Android development") }
    var prompt by rememberSaveable { mutableStateOf("Give 5 short folder names for the topic {topic}. Names only.") }
    var system by rememberSaveable { mutableStateOf(DEFAULT_SYSTEM) }
    var temperature by rememberSaveable { mutableStateOf("0.8") }
    var topK by rememberSaveable { mutableStateOf("40") }
    var useGpu by rememberSaveable { mutableStateOf(false) } // CPU loads faster, uses less memory

    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .imePadding()
            .appVerticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("AI Lab", style = MaterialTheme.typography.headlineMedium)
        AppTextFieldEnhanced(system, { system = it }, label = "System instruction", singleLine = false)
        AppTextFieldEnhanced(topic, { topic = it }, label = "Topic")
        AppTextFieldEnhanced(prompt, { prompt = it }, label = "Prompt", singleLine = false)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextFieldEnhanced(temperature, { temperature = it }, Modifier.weight(1f), label = "Temperature")
            AppTextFieldEnhanced(topK, { topK = it }, Modifier.weight(1f), label = "Top-k")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = useGpu, onClick = { useGpu = true }, label = { Text("GPU") })
            FilterChip(selected = !useGpu, onClick = { useGpu = false }, label = { Text("CPU") })
        }
        Button(
            onClick = { viewModel.run(AiLabInput(topic, prompt, system, useGpu, temperature, topK)) },
            enabled = !viewModel.busy && prompt.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (viewModel.busy) "Running…" else "Run")
        }
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(viewModel.output)
                if (viewModel.parsed.isNotEmpty()) {
                    Text("Parsed: ${viewModel.parsed.joinToString()}", style = MaterialTheme.typography.titleMedium)
                }
                Text(viewModel.stats, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
