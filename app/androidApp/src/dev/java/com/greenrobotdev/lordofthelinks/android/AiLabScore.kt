package com.greenrobotdev.lordofthelinks.android

import android.os.SystemClock
import com.greenrobotdev.lordofthelinks.ai.SuggestionDefaults

/** One saved item with the categories that count as right; [accepted] may hold "NONE". */
private data class Case(val kind: String, val accepted: Set<String>, val text: String)

private const val NONE = "NONE"

private fun parseTestSet(tsv: String, folders: List<String>): List<Case> =
    tsv.lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
        val (kind, accepted, text) = line.split('\t')
        val answers = accepted.split(';').map { it.trim() }.toSet()
        require(answers.all { it == NONE || it in folders }) { "Unknown category in: $line" }
        Case(kind, answers, text)
    }

/**
 * Scores the app's own pick on the test set, against the basic categories only, so a run is
 * repeatable whatever categories the phone has. Run it before and after each change.
 */
internal suspend fun scoreTestSet(
    tsv: String,
    pick: suspend (text: String, folders: List<String>) -> String?,
    report: (String) -> Unit,
) {
    val folders = SuggestionDefaults.FOLDER_HINTS.keys.sorted()
    val cases = parseTestSet(tsv, folders)
    val start = SystemClock.elapsedRealtime()
    val results = cases.mapIndexed { index, case ->
        val picked = pick(case.text, folders) ?: NONE
        val verdict = when {
            picked in case.accepted -> "right"
            picked == NONE -> "no pick"
            else -> "WRONG"
        }
        report("${index + 1}/${cases.size} ${case.kind} $verdict: $picked, expected ${case.accepted.joinToString()}")
        case.kind to verdict
    }
    results.groupBy({ it.first }, { it.second }).plus("all" to results.map { it.second }).forEach { (kind, verdicts) ->
        val count = verdicts.groupingBy { it }.eachCount()
        report("$kind: ${count["right"] ?: 0} right, ${count["WRONG"] ?: 0} wrong, ${count["no pick"] ?: 0} no pick")
    }
    report("Took ${(SystemClock.elapsedRealtime() - start) / 1000} s")
}

// The two variants under test. They stay in AI Lab until one scores better than the app's pick.

private fun about(folder: String) = SuggestionDefaults.FOLDER_HINTS.getValue(folder)

/** The one folder [fits] says yes to, or null when none or several do; a second, [retry] round only when none did. */
private suspend fun only(
    folders: List<String>,
    fits: suspend (String) -> Boolean,
    retry: (suspend (String) -> Boolean)? = null,
): String? {
    val yes = folders.filter { fits(it) }
    return if (yes.isEmpty() && retry != null) only(folders, retry) else yes.singleOrNull()
}

private fun String.isYes() = trim().startsWith("yes", ignoreCase = true)

/** A: ask again, more loosely, when every category says no. */
internal suspend fun pickWithRetry(
    ask: suspend (String, String) -> String,
    text: String,
    folders: List<String>,
): String? = only(
    folders,
    fits = { ask(SuggestionDefaults.FITS_SYSTEM, SuggestionDefaults.fitsPrompt(text, it)).isYes() },
    retry = {
        val question = "Link: $text\nCould this link belong to a folder for ${about(it)}?"
        ask(SuggestionDefaults.FITS_SYSTEM, question).isYes()
    },
)

// Not taken from the test set, so the score stays honest
private val EXAMPLES = """
    ${SuggestionDefaults.FITS_SYSTEM}
    Example: "Spaghetti carbonara | allrecipes.com" is about recipes, cooking: yes
    Example: "Spaghetti carbonara | allrecipes.com" is about trips, hotels, maps: no
""".trimIndent()

/** B: one yes and one no example before the question. */
internal suspend fun pickWithExamples(
    ask: suspend (String, String) -> String,
    text: String,
    folders: List<String>,
): String? =
    only(folders, fits = { ask(EXAMPLES, SuggestionDefaults.fitsPrompt(text, it)).isYes() })
