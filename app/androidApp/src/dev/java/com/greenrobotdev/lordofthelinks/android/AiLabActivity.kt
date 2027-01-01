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
import com.greenrobotdev.lordofthelinks.ai.SuggestionDefaults
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll
import com.greenrobotdev.lordofthelinks.design.components.textfield.AppTextFieldEnhanced
import com.greenrobotdev.lordofthelinks.design.theme.LinkLibraryTheme

/** Test screen for running a model on the phone and measuring it. */
class AiLabActivity : ComponentActivity() {
    private val viewModel: AiLabViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // --es model qwen.litertlm runs on another model file than model.litertlm
        if (savedInstanceState == null) intent.getStringExtra("model")?.let(viewModel::select)
        // adb can start the comparison without any taps: am start ... --ez compare true
        if (savedInstanceState == null && intent.getBooleanExtra("compare", false)) viewModel.compare()
        if (savedInstanceState == null && intent.getBooleanExtra("score", false)) {
            // --es set <file>.tsv scores another set (built in or copied), --ez gpu false runs it on the CPU
            val gpu = intent.getBooleanExtra("gpu", true)
            intent.getStringExtra("set")?.let { viewModel.score(it, gpu) } ?: viewModel.score(useGpu = gpu)
        }
        if (savedInstanceState == null && intent.getBooleanExtra("variants", false)) viewModel.scoreVariants()
        // A scoring run takes many minutes and needs the screen
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
    var prompt by rememberSaveable { mutableStateOf(SuggestionDefaults.PROMPT) }
    var system by rememberSaveable { mutableStateOf(SuggestionDefaults.SYSTEM) }
    var temperature by rememberSaveable { mutableStateOf(SuggestionDefaults.TEMPERATURE.toString()) }
    var topK by rememberSaveable { mutableStateOf(SuggestionDefaults.TOP_K.toString()) }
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
        ModelPicker(viewModel)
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
        CategoryPickTest(viewModel)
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

/** Which model file everything below runs on. */
@Composable
private fun ModelPicker(viewModel: AiLabViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Model: ${viewModel.selected}", style = MaterialTheme.typography.titleMedium)
        viewModel.models.forEach { name ->
            FilterChip(
                selected = name == viewModel.selected,
                onClick = { viewModel.select(name) },
                enabled = !viewModel.busy,
                label = { Text(name) },
            )
        }
        Button(onClick = viewModel::refreshFiles) { Text("Look for new model and test files") }
    }
}

/** Which test set the score buttons run. */
@Composable
private fun TestSetPicker(viewModel: AiLabViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Test set", style = MaterialTheme.typography.titleMedium)
        viewModel.testSets.forEach { name ->
            FilterChip(
                selected = name == viewModel.testSet,
                onClick = { viewModel.selectTestSet(name) },
                enabled = !viewModel.busy,
                label = { Text(name) },
            )
        }
    }
}

/** The add screen's category suggestion, with the model's raw answers. */
@Composable
private fun CategoryPickTest(viewModel: AiLabViewModel) {
    var link by rememberSaveable {
        mutableStateOf("The Offline-First Pattern with Room and Kotlin Flow | m.benigumo.com")
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Category pick", style = MaterialTheme.typography.titleLarge)
        AppTextFieldEnhanced(link, { link = it }, label = "Title | site | description", singleLine = false)
        Button(
            onClick = { viewModel.testPick(link) },
            enabled = !viewModel.busy && link.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Test category pick") }
        TestSetPicker(viewModel)
        Button(onClick = { viewModel.score() }, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Score test set")
        }
        Button(onClick = viewModel::scoreVariants, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Score variants A and B (slow)")
        }
        Button(onClick = viewModel::compare, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Compare prompts on 5 links")
        }
        SelectionContainer { Text(viewModel.pickResult) }
    }
}
