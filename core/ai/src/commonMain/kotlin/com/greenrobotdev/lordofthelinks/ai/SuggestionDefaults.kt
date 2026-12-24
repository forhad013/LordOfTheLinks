package com.greenrobotdev.lordofthelinks.ai

/** Model settings shared by the suggester and AI Lab; test changes in AI Lab first. */
object SuggestionDefaults {
    const val SYSTEM = "You name folders. Reply with exactly 5 names, one per line. " +
        "No intro, no closing line, no formatting. Do not repeat the topic word."
    const val PROMPT = "Give 5 short folder names for the topic {topic}. Names only."
    const val TEMPERATURE = 0.4
    const val TOP_K = 40
    const val TOP_P = 0.95
}
