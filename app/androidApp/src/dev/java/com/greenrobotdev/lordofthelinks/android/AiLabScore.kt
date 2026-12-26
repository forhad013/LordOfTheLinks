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
internal suspend fun scoreTestSet(tsv: String, pick: suspend (text: String, folders: List<String>) -> String?, report: (String) -> Unit) {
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
