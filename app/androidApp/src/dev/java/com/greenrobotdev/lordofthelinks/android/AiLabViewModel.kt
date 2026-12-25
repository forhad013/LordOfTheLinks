package com.greenrobotdev.lordofthelinks.android

import android.app.Application
import org.koin.core.component.inject
import org.koin.core.component.KoinComponent
import kotlinx.coroutines.flow.first
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import com.greenrobotdev.lordofthelinks.model.matchFolder
import com.greenrobotdev.lordofthelinks.model.agreedPick
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.ai.edge.litertlm.SamplerConfig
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

class AiLabViewModel(app: Application) : AndroidViewModel(app), KoinComponent {
    private val modelFile = modelFile(app)
    private val categories: CategoryRepository by inject()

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
    private var engineUsesGpu = false
    private var loadMillis = 0L

    @Suppress("TooGenericExceptionCaught") // native load failures are Errors, show those too
    fun run(input: AiLabInput) {
        if (busy) return
        val problem = when {
            // The runtime only ships 64-bit libraries
            Build.SUPPORTED_64_BIT_ABIS.isEmpty() -> "This phone is 32-bit, the model runtime needs 64-bit."
            !modelFile.exists() -> "No model file. Copy one with:\nadb push <model>.litertlm ${modelFile.path}"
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

    /** Runs the add screen's category pick for [link] against the app's own categories. */
    @Suppress("TooGenericExceptionCaught") // native load failures are Errors, show those too
    fun testPick(link: String) {
        if (busy || !modelFile.exists()) return
        busy = true
        pickResult = "Running…"
        viewModelScope.launch {
            try {
                lock.withLock { withContext(Dispatchers.IO) { pick(link) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                pickResult = "Failed: $e"
            } finally {
                busy = false
            }
        }
    }

    private suspend fun pick(link: String) {
        val all = categories.getCategories().first().getOrThrow()
        val folders = all.map { it.path(all) }.sorted()
        val rounds = mutableListOf<String>()
        val verdict = agreedPick(folders) { ordered ->
            val config = ConversationConfig(
                systemInstruction = Contents.of(SuggestionDefaults.PICK_SYSTEM),
                samplerConfig = SamplerConfig(
                    topK = SuggestionDefaults.TOP_K,
                    topP = SuggestionDefaults.TOP_P,
                    temperature = SuggestionDefaults.PICK_TEMPERATURE,
                    seed = Random.nextInt(Int.MAX_VALUE),
                ),
            )
            val answer = StringBuilder()
            load(useGpu = false).createConversation(config).use { conversation ->
                conversation.sendMessageStream(SuggestionDefaults.pickPrompt(link, ordered))
                    .collect { answer.append(it.toString()) }
            }
            val match = matchFolder(answer.toString(), ordered)
            rounds += "Round ${rounds.size + 1} (starts ${ordered.firstOrNull()})\n" +
                "  said: ${answer.toString().trim()}\n  matched: ${match ?: "nothing"}"
            match
        }
        // A first round that matches nothing ends it, so there may be only one
        pickResult = "${folders.size} categories\n\n${rounds.joinToString("\n\n")}\n\n" +
            "App would show: ${verdict ?: "no suggestion"}"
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
                appendLine("Backend: ${if (input.useGpu) "GPU" else "CPU"}")
                appendLine("Model load: $loadMillis ms")
                appendLine("First token: %.2f s".format(info.timeToFirstTokenInSecond))
                appendLine("Answer: %.2f s".format(total / MILLIS))
                appendLine("Speed: %.1f tokens/s".format(info.lastDecodeTokensPerSecond))
                append("App memory: ${Debug.getPss() / KB_PER_MB} MB")
            }
        }
    }

    private fun load(useGpu: Boolean): Engine {
        engine?.let { if (engineUsesGpu == useGpu) return it }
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
        engineUsesGpu = useGpu
        engine = loaded
        return loaded
    }

    override fun onCleared() {
        // Waits for a running generation to let go of the engine before freeing it
        CoroutineScope(Dispatchers.IO).launch { lock.withLock { engine?.close() } }
    }

    private companion object {
        const val MILLIS = 1000.0
        const val KB_PER_MB = 1024
    }
}
