package com.greenrobotdev.lordofthelinks.model.ai

interface CategorySuggester {
    /** Folder names for [topic]; may be empty when the model's answer had none. */
    suspend fun suggest(topic: String): Result<List<String>>
}
