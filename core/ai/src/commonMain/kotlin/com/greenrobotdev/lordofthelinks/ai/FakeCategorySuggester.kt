package com.greenrobotdev.lordofthelinks.ai

import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester

/** Fixed answers, for building screens without a model. */
class FakeCategorySuggester : CategorySuggester {
    override suspend fun suggest(topic: String): Result<List<String>> =
        Result.success(listOf("Basics", "Guides", "Tools", "Videos", "Ideas"))
}
