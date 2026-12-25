package com.greenrobotdev.lordofthelinks.ai

/** Model settings shared by the suggester and AI Lab; test changes in AI Lab first. */
object SuggestionDefaults {
    const val SYSTEM = "You name folders. Reply with exactly 5 names, one per line. " +
        "No intro, no closing line, no formatting. Do not repeat the topic word."
    const val PROMPT = "Give 5 short folder names for the topic {topic}. Names only."
    const val TEMPERATURE = 0.4
    const val TOP_K = 40
    const val TOP_P = 0.95

    const val PICK_SYSTEM = "You file saved links into folders. Reply with one folder from the list, " +
        "exactly as written, or NONE. No other words."
    const val PICK_PROMPT = "Folders:\n{folders}\n\nLink: {link}\nFolder:"
    const val PICK_TEMPERATURE = 0.1

    /** What the basic categories hold; a name alone tells the small model too little. */
    val FOLDER_HINTS = mapOf(
        "Work & Study" to "programming, technology, tutorials, courses, career",
        "Bills & Documents" to "invoices, receipts, contracts, official papers",
        "Shopping" to "products, prices, deals",
        "Books & Media" to "books, films, music, videos",
        "Travel & Places" to "trips, hotels, maps",
        "Home & Food" to "recipes, cooking, furniture, repairs",
        "Health & Fitness" to "exercise, diet, medicine, sleep",
        "Fun" to "jokes, games, memes",
        "Personal" to "family, journal, private notes",
    )

    /** The category pick's prompt, shared with AI Lab so what is tested is what the app sends. */
    fun pickPrompt(link: String, folders: List<String>): String {
        val list = folders.joinToString("\n") { folder ->
            val hint = FOLDER_HINTS[folder.substringBefore(" › ")]
            if (hint == null) "- $folder" else "- $folder ($hint)"
        }
        return PICK_PROMPT.replace("{folders}", list).replace("{link}", link)
    }
}
