package com.greenrobotdev.lordofthelinks.di

import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.ai.AiModelManager
import com.greenrobotdev.lordofthelinks.model.ai.UnsupportedAiModelManager
import org.koin.dsl.module

/** For entry points without on-device AI (iOS, desktop). */
val unsupportedAiModule = module {
    single<AiModelManager> { UnsupportedAiModelManager() }
    // The welcome tour builds its suggestion state on every platform
    single<CategorySuggester> { CategorySuggester { Result.success(emptyList()) } }
}
