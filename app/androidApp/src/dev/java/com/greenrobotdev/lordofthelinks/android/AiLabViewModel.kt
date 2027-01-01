package com.greenrobotdev.lordofthelinks.android

import android.app.Application
import org.koin.core.component.inject
import org.koin.core.component.KoinComponent
import kotlinx.coroutines.flow.first
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import com.greenrobotdev.lordofthelinks.model.pickDeepest
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Backend
import com.greenrobotdev.lordofthelinks.ai.GemmaCategorySuggester
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import com.greenrobotdev.lordofthelinks.ai.SuggestionDefaults
import com.greenrobotdev.lordofthelinks.ai.modelFile
import com.greenrobotdev.lordofthelinks.model.parseSuggestions
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AiLabInput(
    val topic: String,
    val prompt: String,
    val system: String,
    val useGpu: Boolean,
    val temperature: String,
    val topK: String,
)

@Suppress("TooManyFunctions") // dev-only test screen: one function per experiment
class AiLabViewModel(app: Application) : AndroidViewModel(app), KoinComponent {
    private val modelDir = modelFile(app).parentFile

    /** Every model copied to the phone; the app itself only reads model.litertlm. */
    var models by mutableStateOf(listModels())
        private set
    var selected by mutableStateOf(modelFile(app).name)
        private set
    private val modelFile: File get() = File(modelDir, selected)
    private val categories: CategoryRepository by inject()
    private var picker: GemmaCategorySuggester? = null
    private var pickerKey: Pair<String, Boolean>? = null

    /** What the category pick test found: both rounds' raw answers and the verdict. */
    var pickResult by mutableStateOf("")
        private set

    var output by mutableStateOf("")
        private set
    var stats by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var parsed by mutableStateOf(emptyList<String>())
        private set

    private val lock = Mutex()
    private var engine: Engine? = null
    private var engineKey: Pair<String, Boolean>? = null
    private var loadMillis = 0L

    @Suppress("TooGenericExceptionCaught") // native load failures are Errors, show those too
    fun run(input: AiLabInput) {
        if (busy) return
        val problem = when {
            // The runtime only ships 64-bit libraries
            Build.SUPPORTED_64_BIT_ABIS.isEmpty() -> "This phone is 32-bit, the model runtime needs 64-bit."
            !modelFile.exists() -> "No model file $selected. Copy one with:\nadb push <model>.litertlm $modelDir/"
            else -> null
        }
        if (problem != null) {
            output = problem
            return
        }
        busy = true
        output = ""
        parsed = emptyList()
        stats = "Running…"
        viewModelScope.launch {
            try {
                lock.withLock { withContext(Dispatchers.IO) { generate(input) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                output = "Failed: $e"
                stats = ""
            } finally {
                busy = false
            }
        }
    }

    private fun listModels() =
        modelDir?.list()?.filter { it.endsWith(".litertlm") }?.sorted().orEmpty()

    /** Built into the app from data/ai/test, plus any .tsv copied beside the models. */
    var testSets by mutableStateOf(listTestSets())
        private set
    var testSet by mutableStateOf(TEST_SET)
        private set

    private fun listTestSets(): List<String> {
        val builtIn = getApplication<Application>().assets.list("").orEmpty().toList()
        val copied = modelDir?.list().orEmpty().toList()
        return (builtIn + copied).filter { it.endsWith(".tsv") }.distinct().sorted()
    }

    fun selectTestSet(name: String) {
        if (!busy) testSet = name
    }

    /** A copied file wins over a built-in one of the same name, so a set can be edited without a rebuild. */
    private fun readTestSet(name: String): String {
        val copied = File(modelDir, name)
        val input = if (copied.exists()) copied.inputStream() else getApplication<Application>().assets.open(name)
        return input.bufferedReader().use { it.readText() }
    }

    fun refreshFiles() {
        models = listModels()
        testSets = listTestSets()
    }

    /** Only switches the name: the next run frees the old model before loading this one. */
    fun select(name: String) {
        if (busy || name == selected) return
        selected = name
        output = ""
        stats = ""
        pickResult = ""
        parsed = emptyList()
    }

    private suspend fun release() {
        engine?.close()
        engine = null
        picker?.close()
        picker = null
    }

    /** The app's own pick code, on the selected model. Only one engine stays loaded. */
    private suspend fun suggester(useGpu: Boolean = true): GemmaCategorySuggester {
        engine?.close()
        engine = null
        picker?.let { if (pickerKey == selected to useGpu) return it }
        picker?.close()
        pickerKey = selected to useGpu
        return GemmaCategorySuggester(modelFile, getApplication<Application>().cacheDir, useGpu)
            .also { picker = it }
    }

    /** Runs the add screen's category pick for [link] against the app's own categories. */
    fun testPick(link: String) = onModel { pick(link) }

    /** Scores several ways of asking for the category on a fixed set of links. */
    fun compare() = onModel {
        val lines = mutableListOf<String>()
        comparePrompts(::askPick, folders()) { line ->
            Log.i("AiLab", line)
            lines += line
            pickResult = lines.joinToString("\n")
        }
        Log.i("AiLab", "done")
    }

    /** How many of the test set's items the app's pick gets right. */
    fun score(testSet: String = this.testSet, useGpu: Boolean = true) = onModel {
        val lines = mutableListOf<String>()
        val picker = suggester(useGpu)
        show(lines, "$selected, ${if (useGpu) "GPU" else "CPU"}, $testSet")
        scoreWith(lines, testSet) { text, folders -> picker.pickFolder(text, folders).getOrThrow() }
    }

    /** The same score for the two variants, one after the other. */
    fun scoreVariants() = onModel {
        val lines = mutableListOf<String>()
        val testSet = testSet
        show(lines, "$selected, $testSet, variant A: ask again when all say no")
        scoreWith(lines, testSet) { text, folders -> pickWithRetry(::askPick, text, folders) }
        show(lines, "Variant B: examples in the question")
        scoreWith(lines, testSet) { text, folders -> pickWithExamples(::askPick, text, folders) }
        show(lines, "Variants done")
    }

    private suspend fun scoreWith(
        lines: MutableList<String>,
        testSet: String,
        pick: suspend (String, List<String>) -> String?,
    ) {
        val tsv = readTestSet(testSet)
        scoreTestSet(tsv, pick) { show(lines, it) }
    }

    private fun show(lines: MutableList<String>, line: String) {
        Log.i("AiLab", line)
        lines += line
        pickResult = lines.asReversed().joinToString("\n") // newest first, so the totals end on top
    }

    @Suppress("TooGenericExceptionCaught") // native load failures are Errors, show those too
    private fun onModel(block: suspend () -> Unit) {
        if (busy) return
        if (!modelFile.exists()) {
            pickResult = "No model file $selected in $modelDir"
            return
        }
        busy = true
        pickResult = "Running…"
        viewModelScope.launch {
            try {
                lock.withLock { withContext(Dispatchers.IO) { block() } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                pickResult = "Failed: $e"
                Log.e("AiLab", pickResult)
            } finally {
                busy = false
            }
        }
    }

    private suspend fun folders(): List<String> {
        val all = categories.getCategories().first().getOrThrow()
        return all.map { it.path(all) }.sorted()
    }

    private suspend fun askPick(system: String, prompt: String): String {
        val config = ConversationConfig(
            systemInstruction = Contents.of(system),
            samplerConfig = SamplerConfig(
                topK = SuggestionDefaults.TOP_K,
                topP = SuggestionDefaults.TOP_P,
                temperature = SuggestionDefaults.PICK_TEMPERATURE,
                seed = Random.nextInt(Int.MAX_VALUE),
            ),
        )
        val answer = StringBuilder()
        load(useGpu = false).createConversation(config).use { conversation ->
            conversation.sendMessageStream(prompt).collect { answer.append(it.toString()) }
        }
        return answer.toString()
    }

    /** The same calls the add screen makes. */
    private suspend fun pick(link: String) {
        val all = categories.getCategories().first().getOrThrow()
        val suggester = suggester()
        val start = SystemClock.elapsedRealtime()
        val category = pickDeepest(all) { suggester.pickFolder(link, it).getOrThrow() }
        val newName = category?.takeIf { it.parentId == null }
            ?.let { suggester.nameSubfolder(link, it.name).getOrThrow() }
        pickResult = "Category: ${category?.path(all) ?: "no suggestion"}\n" +
            "New subcategory: ${newName ?: "none"}\n" +
            "%.1f s".format((SystemClock.elapsedRealtime() - start) / MILLIS)
        Log.i("AiLab", pickResult)
    }

    @OptIn(ExperimentalApi::class)
    private suspend fun generate(input: AiLabInput) {
        ExperimentalFlags.enableBenchmark = true
        val sampler = SamplerConfig(
            topK = input.topK.toIntOrNull()?.coerceAtLeast(1) ?: SuggestionDefaults.TOP_K,
            topP = SuggestionDefaults.TOP_P,
            temperature = input.temperature.toDoubleOrNull()?.coerceAtLeast(0.0) ?: SuggestionDefaults.TEMPERATURE,
            seed = Random.nextInt(Int.MAX_VALUE), // the default is fixed: same prompt, same answer
        )
        val config = ConversationConfig(
            systemInstruction = input.system.takeIf { it.isNotBlank() }?.let { Contents.of(it) },
            samplerConfig = sampler,
        )
        load(input.useGpu).createConversation(config).use { conversation ->
            val start = SystemClock.elapsedRealtime()
            val prompt = input.prompt.replace("{topic}", input.topic)
            conversation.sendMessageStream(prompt).collect { output += it.toString() }
            val total = SystemClock.elapsedRealtime() - start
            val info = conversation.getBenchmarkInfo()
            parsed = parseSuggestions(output, input.topic)
            stats = buildString {
                appendLine("Model: $selected")
                appendLine("Backend: ${if (input.useGpu) "GPU" else "CPU"}")
                appendLine("Model load: $loadMillis ms")
                appendLine("First token: %.2f s".format(info.timeToFirstTokenInSecond))
                appendLine("Answer: %.2f s".format(total / MILLIS))
                appendLine("Speed: %.1f tokens/s".format(info.lastDecodeTokensPerSecond))
                append("App memory: ${Debug.getPss() / KB_PER_MB} MB")
            }
        }
    }

    private suspend fun load(useGpu: Boolean): Engine {
        picker?.close()
        picker = null
        engine?.let { if (engineKey == selected to useGpu) return it }
        engine?.close()
        engine = null
        val start = SystemClock.elapsedRealtime()
        val loaded = Engine(
            EngineConfig(
                modelPath = modelFile.path,
                backend = if (useGpu) Backend.GPU() else Backend.CPU(),
                cacheDir = getApplication<Application>().cacheDir.path,
            ),
        )
        runCatching { loaded.initialize() }.onFailure { loaded.close() }.getOrThrow()
        loadMillis = SystemClock.elapsedRealtime() - start
        engineKey = selected to useGpu
        engine = loaded
        return loaded
    }

    override fun onCleared() {
        // Waits for a running generation to let go of the engine before freeing it
        CoroutineScope(Dispatchers.IO).launch { lock.withLock { release() } }
    }

    private companion object {
        const val TEST_SET = "category-test-set.tsv"
        const val MILLIS = 1000.0
        const val KB_PER_MB = 1024
    }
}
