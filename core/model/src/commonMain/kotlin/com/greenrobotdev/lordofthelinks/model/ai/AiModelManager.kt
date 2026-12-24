package com.greenrobotdev.lordofthelinks.model.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface AiModelState {
    /** This platform or phone can't run a model: show no AI entry points. */
    data object Unsupported : AiModelState
    data object NotDownloaded : AiModelState
    data class Downloading(val progress: Float) : AiModelState
    data object Ready : AiModelState
    data class Failed(val reason: String) : AiModelState
}

interface AiModelManager {
    val state: StateFlow<AiModelState>
    fun download()
    fun cancel()
    fun delete()
}

/** For platforms without on-device AI. */
class UnsupportedAiModelManager : AiModelManager {
    override val state = MutableStateFlow<AiModelState>(AiModelState.Unsupported)
    override fun download() = Unit
    override fun cancel() = Unit
    override fun delete() = Unit
}
