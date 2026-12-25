package com.greenrobotdev.lordofthelinks.ai

import android.content.Context
import android.os.Build
import com.greenrobotdev.lordofthelinks.model.ai.AiModelManager
import com.greenrobotdev.lordofthelinks.model.ai.AiModelState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

fun modelFile(context: Context) = File(context.getExternalFilesDir(null), "model.litertlm")

private const val STEPS = 20
private const val STEP_MS = 200L

/** A model file copied to the phone by hand. */
// shortcut: the download is pretend (it ends in "not built yet"), and the state is read only at start
// and on delete; replace with GRE-116 before a release
class LocalAiModelManager(private val modelFile: File) : AiModelManager {
    override val state = MutableStateFlow(current())

    private val scope = CoroutineScope(Dispatchers.Default)
    private var downloading: Job? = null

    override fun download() {
        if (downloading?.isActive == true || modelFile.exists()) return
        downloading = scope.launch {
            for (step in 0 until STEPS) {
                state.value = AiModelState.Downloading(step.toFloat() / STEPS)
                delay(STEP_MS)
            }
            state.value = AiModelState.Failed("Downloading the model isn't built yet")
        }
    }

    override fun cancel() {
        downloading?.cancel()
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
