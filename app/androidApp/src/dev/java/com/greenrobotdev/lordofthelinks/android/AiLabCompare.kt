package com.greenrobotdev.lordofthelinks.android

import android.os.SystemClock
import com.greenrobotdev.lordofthelinks.ai.SuggestionDefaults
import com.greenrobotdev.lordofthelinks.model.matchFolder

/** Links with a known right folder, to score the category pick prompts against. */
private val CASES = listOf(
    "The Offline-First Pattern with Room and Kotlin Flow | m.benigumo.com" to "Work & Study",
    "Easy chicken curry recipe ready in 30 minutes | bbcgoodfood.com" to "Home & Food",
    "Wireless noise cancelling headphones, price and deals | amazon.de" to "Shopping",
    "Three days in Lisbon: what to see and where to stay | lonelyplanet.com" to "Travel & Places",
    "A beginner's running plan for your first 5 km | runnersworld.com" to "Health & Fitness",
)

private const val EXAMPLE_PROMPT = "Link: {link}\n\nFolders:\n{folders}\n\n" +
    "Example: \"Best phones under 300 euros\" goes in Shopping.\n" +
    "The link \"{link}\" goes in:"
private const val TOPIC_SYSTEM = "You say what a link is about in a few words. No other words."

internal typealias Ask = suspend (system: String, prompt: String) -> String

/** Each way of asking returns a folder, or null when it has no answer. */
private val METHODS: List<Pair<String, suspend (Ask, String, List<String>) -> String?>> = listOf(
    "A current" to { ask, link, folders ->
        matchFolder(ask(SuggestionDefaults.PICK_SYSTEM, SuggestionDefaults.pickPrompt(link, folders)), folders)
    },
    "B link first + example" to { ask, link, folders ->
        val prompt = EXAMPLE_PROMPT.replace("{link}", link)
            .replace("{folders}", SuggestionDefaults.folderList(folders))
        matchFolder(ask(SuggestionDefaults.PICK_SYSTEM, prompt), folders)
    },
    "C topic, then folder" to { ask, link, folders ->
        val topic = ask(TOPIC_SYSTEM, "Link: $link\nAbout:").trim()
        matchFolder(ask(SuggestionDefaults.PICK_SYSTEM, SuggestionDefaults.pickPrompt(topic, folders)), folders)
    },
    // Every folder is asked about on its own, so list order can't decide; only a single yes counts
    "D yes/no per folder" to { ask, link, folders ->
        folders.filter { folder ->
            val about = SuggestionDefaults.FOLDER_HINTS[folder] ?: folder
            val question = "Link: $link\nIs this link about $about?"
            ask("Answer yes or no.", question).trim().startsWith("yes", ignoreCase = true)
        }.singleOrNull()
    },
)

/** Runs every method on every case, in both list orders, reporting one line at a time. */
internal suspend fun comparePrompts(ask: Ask, folders: List<String>, report: (String) -> Unit) {
    METHODS.forEach { (name, pick) ->
        report(name)
        var right = 0
        var wrong = 0
        val start = SystemClock.elapsedRealtime()
        CASES.forEach { (link, expected) ->
            val first = pick(ask, link, folders)
            val second = pick(ask, link, folders.reversed())
            // What the app would show: an answer only when both orders agree
            val shown = first.takeIf { it == second }
            if (shown == expected) right++ else if (shown != null) wrong++
            report("  $expected: $first / $second")
        }
        val seconds = (SystemClock.elapsedRealtime() - start) / (CASES.size * 1000.0)
        report("  right $right, wrong $wrong, of ${CASES.size}; %.1f s a link".format(seconds))
    }
}
