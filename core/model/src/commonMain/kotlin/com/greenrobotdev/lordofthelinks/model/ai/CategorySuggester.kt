package com.greenrobotdev.lordofthelinks.model.ai

fun interface CategorySuggester {
    /** Folder names for [topic]; may be empty when the model's answer had none. */
    suspend fun suggest(topic: String): Result<List<String>>

    /** Which of [folders] (full paths) [link] belongs in, or null when none fits. */
    suspend fun pickFolder(link: String, folders: List<String>): Result<String?> = Result.success(null)
}
