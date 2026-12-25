package com.greenrobotdev.lordofthelinks.model.ai

fun interface CategorySuggester {
    /** Folder names for [topic]; may be empty when the model's answer had none. */
    suspend fun suggest(topic: String): Result<List<String>>

    /** Which of [folders] (full paths) [link] belongs in, or null when none or several fit. */
    suspend fun pickFolder(link: String, folders: List<String>): Result<String?> = Result.success(null)

    /** A name for a new subfolder of [folder] that would suit [link]. */
    suspend fun nameSubfolder(link: String, folder: String): Result<String?> = Result.success(null)
}
