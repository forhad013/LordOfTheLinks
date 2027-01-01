package com.greenrobotdev.lordofthelinks.ai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.parseSuggestions
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class GemmaCategorySuggester(
    private val modelFile: File,
    private val cacheDir: File,
    private val useGpu: Boolean = true, // falls back to CPU when the GPU engine does not load
) : CategorySuggester {
    private val lock = Mutex()

    // shortcut: stays loaded (about 1 GB) until the process ends; free it when the suggest screens close
    private var engine: Engine? = null

    override suspend fun suggest(topic: String): Result<List<String>> = run {
        parseSuggestions(
            answer(
                SuggestionDefaults.SYSTEM,
                SuggestionDefaults.PROMPT.replace("{topic}", topic),
                SuggestionDefaults.TEMPERATURE,
            ),
            topic,
        )
    }

    override suspend fun pickFolder(link: String, folders: List<String>): Result<String?> = run {
        folders.filter { folder ->
            val prompt = SuggestionDefaults.fitsPrompt(link, folder)
            val answer = answer(SuggestionDefaults.FITS_SYSTEM, prompt, SuggestionDefaults.PICK_TEMPERATURE)
            answer.trim().startsWith("yes", ignoreCase = true)
        }.singleOrNull()
    }

    override suspend fun nameSubfolder(link: String, folder: String): Result<String?> = run {
        val prompt = SuggestionDefaults.subfolderPrompt(link)
        val answer = answer(SuggestionDefaults.SUBFOLDER_SYSTEM, prompt, SuggestionDefaults.TEMPERATURE)
        parseSuggestions(answer, folder).firstOrNull()
    }

    /** Frees the loaded model, after any call in progress. */
    suspend fun close() = lock.withLock {
        engine?.close()
        engine = null
    }

    /** One model call at a time, off the main thread. */
    @Suppress("TooGenericExceptionCaught") // native load failures are Errors
    private suspend fun <T> run(call: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        lock.withLock {
            try {
                Result.success(call())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }
    }

    private suspend fun answer(system: String, prompt: String, temperature: Double): String {
        val config = ConversationConfig(
            systemInstruction = Contents.of(system),
            samplerConfig = SamplerConfig(
                topK = SuggestionDefaults.TOP_K,
                topP = SuggestionDefaults.TOP_P,
                temperature = temperature,
                seed = Random.nextInt(Int.MAX_VALUE), // the default is fixed: same prompt, same answer
            ),
        )
        val answer = StringBuilder()
        load().createConversation(config).use { conversation ->
            conversation.sendMessageStream(prompt).collect { answer.append(it.toString()) }
        }
        // Reasoning models such as Qwen may think first; only what follows is the answer
        return answer.toString().substringAfter("</think>")
    }

    private fun load(): Engine = engine ?: (
        (if (useGpu) runCatching { start(Backend.GPU()) }.getOrNull() else null) ?: start(Backend.CPU())
        ).also { engine = it }

    private fun start(backend: Backend): Engine {
        val loaded = Engine(EngineConfig(modelPath = modelFile.path, backend = backend, cacheDir = cacheDir.path))
        runCatching { loaded.initialize() }.onFailure { loaded.close() }.getOrThrow()
        return loaded
    }
}
