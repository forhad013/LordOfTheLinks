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
