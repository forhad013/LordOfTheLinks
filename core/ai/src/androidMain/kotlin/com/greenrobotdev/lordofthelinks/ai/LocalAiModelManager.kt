package com.greenrobotdev.lordofthelinks.ai

import android.content.Context
import android.os.Build
import com.greenrobotdev.lordofthelinks.model.ai.AiModelManager
import com.greenrobotdev.lordofthelinks.model.ai.AiModelState
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow

fun modelFile(context: Context) = File(context.getExternalFilesDir(null), "model.litertlm")

/** A model file copied to the phone by hand. */
// shortcut: no download yet, and the state is read only at start and on delete; replace with GRE-116
class LocalAiModelManager(private val modelFile: File) : AiModelManager {
    override val state = MutableStateFlow(current())

    override fun download() {
        state.value = AiModelState.Failed("Downloading the model isn't built yet")
    }

    override fun cancel() {
        state.value = current()
    }

    override fun delete() {
        modelFile.delete()
        state.value = current()
    }

    private fun current() = when {
        // The runtime only ships 64-bit libraries
        Build.SUPPORTED_64_BIT_ABIS.isEmpty() -> AiModelState.Unsupported
        modelFile.exists() -> AiModelState.Ready
        else -> AiModelState.NotDownloaded
    }
}
