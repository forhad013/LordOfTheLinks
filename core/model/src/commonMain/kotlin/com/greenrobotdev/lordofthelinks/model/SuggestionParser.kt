package com.greenrobotdev.lordofthelinks.model

private val listMarker = Regex("""^(\d+[.)]|[-*•])\s+""")
private const val MAX_TOPIC_WORDS = 3
private const val MAX_NAME_LENGTH = 40 // anything longer is a sentence, not a folder name

/** Folder names from a model's free-text answer about [topic]; lines that can't be a name are dropped. */
fun parseSuggestions(answer: String, topic: String): List<String> {
    val lines = answer.lines().map { it.trim() }.filter { it.isNotEmpty() }
    // With a list in the answer, the other lines are intro or outro chatter
    val listed = lines.filter { listMarker.containsMatchIn(it) }
    // Only a short topic is a subject to strip; the words of a sentence belong in names too
    val topicWords = topic.lowercase().split(' ').filter { it.isNotBlank() }
        .takeIf { it.size <= MAX_TOPIC_WORDS }.orEmpty().toSet()
    val placeholder = Regex("""${Regex.escape(topic.trim())}[\s-]*\d+""", RegexOption.IGNORE_CASE) // "Travel1"
    return listed.ifEmpty { lines.filterNot { it.endsWith(':') } }
        .map { line ->
            line.replace(listMarker, "")
                .replace("**", "")
                .replace('_', ' ')
                .substringBefore(':')
                .split(' ')
                .dropWhile { it.lowercase() in topicWords }
                .joinToString(" ")
                .trim(' ', '"', '.')
        }
        .filter { name -> name.any { it.isLetter() } && name.length <= MAX_NAME_LENGTH } // no bare years
        .filterNot { placeholder.matches(it) }
        .distinctBy { it.lowercase() }
}

/** The folder path a model's [answer] names, by full path or by its last part; null when none. */
fun matchFolder(answer: String, folders: List<String>): String? {
    val line = answer.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
    val named = line.replace(listMarker, "").replace("**", "").trim(' ', '"', '.')
    fun String.leaf() = substringAfterLast(" › ")
    fun find(name: String) = folders.firstOrNull { it.equals(name, ignoreCase = true) }
        ?: folders.firstOrNull { it.leaf().equals(name, ignoreCase = true) }
    // The model may copy the "(what goes here)" hint along with the name
    return find(named) ?: find(named.substringBefore(" ("))
}

/**
 * Walks down the tree from the top level, [ask]ing which child fits, and returns the deepest category
 * picked. Null when no top-level category fits.
 */
suspend fun pickDeepest(categories: List<Category>, ask: suspend (folders: List<String>) -> String?): Category? {
    var picked: Category? = null
    do {
        val children = categories.filter { it.parentId == picked?.id }.associateBy { it.path(categories) }
        val next = if (children.isEmpty()) null else ask(children.keys.sorted())?.let(children::get)
        picked = next ?: picked
    } while (next != null)
    return picked
}
