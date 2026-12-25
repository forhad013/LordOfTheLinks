package com.greenrobotdev.lordofthelinks.ai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.agreedPick
import com.greenrobotdev.lordofthelinks.model.matchFolder
import com.greenrobotdev.lordofthelinks.model.parseSuggestions
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class GemmaCategorySuggester(private val modelFile: File, private val cacheDir: File) : CategorySuggester {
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
        agreedPick(folders) { ordered -> askFolder(link, ordered) }
    }

    private suspend fun askFolder(link: String, folders: List<String>): String? {
        val list = folders.joinToString("\n") { folder ->
            val hint = SuggestionDefaults.FOLDER_HINTS[folder.substringBefore(" › ")]
            if (hint == null) "- $folder" else "- $folder ($hint)"
        }
        val prompt = SuggestionDefaults.PICK_PROMPT.replace("{folders}", list).replace("{link}", link)
        val answer = answer(SuggestionDefaults.PICK_SYSTEM, prompt, SuggestionDefaults.PICK_TEMPERATURE)
        return matchFolder(answer, folders)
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
        return answer.toString()
    }

    private fun load(): Engine = engine ?: Engine(
        EngineConfig(modelPath = modelFile.path, backend = Backend.CPU(), cacheDir = cacheDir.path),
    ).also { loaded ->
        runCatching { loaded.initialize() }.onFailure { loaded.close() }.getOrThrow()
        engine = loaded
    }
}
