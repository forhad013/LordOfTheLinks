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

class GemmaCategorySuggester(private val modelFile: File, private val cacheDir: File) : CategorySuggester {
    private val lock = Mutex()

    // shortcut: stays loaded (about 1 GB) until the process ends; free it when the suggest screens close
    private var engine: Engine? = null

    @Suppress("TooGenericExceptionCaught") // native load failures are Errors
    override suspend fun suggest(topic: String): Result<List<String>> = withContext(Dispatchers.IO) {
        lock.withLock {
            try {
                Result.success(parseSuggestions(answer(topic), topic))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }
    }

    private suspend fun answer(topic: String): String {
        val config = ConversationConfig(
            systemInstruction = Contents.of(SuggestionDefaults.SYSTEM),
            samplerConfig = SamplerConfig(
                topK = SuggestionDefaults.TOP_K,
                topP = SuggestionDefaults.TOP_P,
                temperature = SuggestionDefaults.TEMPERATURE,
                seed = Random.nextInt(Int.MAX_VALUE), // the default is fixed: same prompt, same answer
            ),
        )
        val answer = StringBuilder()
        load().createConversation(config).use { conversation ->
            conversation.sendMessageStream(SuggestionDefaults.PROMPT.replace("{topic}", topic))
                .collect { answer.append(it.toString()) }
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
