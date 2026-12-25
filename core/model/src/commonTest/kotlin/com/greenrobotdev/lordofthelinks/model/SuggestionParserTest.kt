package com.greenrobotdev.lordofthelinks.model

import kotlin.test.Test
import kotlinx.coroutines.test.runTest
import kotlin.test.assertEquals

class SuggestionParserTest {
    @Test
    fun stripsNumberingAndRepeatedTopicWord() {
        val answer = "1) Android Project\n2) Android UI\n3) Android Development Workflow"
        assertEquals(listOf("Project", "UI", "Workflow"), parseSuggestions(answer, "Android development"))
    }

    @Test
    fun dropsIntroOutroBoldAndDescriptions() {
        val answer = """
            Okay, here are five names:

            1.  **Testing**
            2.  **Backend: servers and APIs
            - testing

            Let me know if you'd like more!
        """.trimIndent()
        assertEquals(listOf("Testing", "Backend"), parseSuggestions(answer, "Android"))
    }

    @Test
    fun readsPlainLinesAndSkipsTheBareTopic() {
        assertEquals(listOf("Baking"), parseSuggestions("Names:\nCooking\nBaking\n", "Cooking"))
    }

    @Test
    fun dropsNamesWithoutLetters() {
        assertEquals(listOf("3D Printing"), parseSuggestions("2023\n2024\n3D Printing", "Hobbies"))
    }

    @Test
    fun dropsNumberedTopicPlaceholders() {
        assertEquals(listOf("Hotels"), parseSuggestions("Travel1\ntravel-2\nTravel 3\nHotels", "Travel"))
    }

    @Test
    fun readsUnderscoresAsSpaces() {
        assertEquals(listOf("UI Design"), parseSuggestions("1. **Android_UI_Design**", "Android development"))
    }

    @Test
    fun keepsTopicWordsWhenTheTopicIsASentence() {
        assertEquals(listOf("Books to read"), parseSuggestions("1. Books to read", "books I want to read"))
    }

    @Test
    fun matchesAPickedFolderByPathOrLastPart() {
        val folders = listOf("Books & Media", "Books & Media › Fiction", "Fun")

        assertEquals("Books & Media › Fiction", matchFolder("**Fiction**.", folders))
        assertEquals("Fun", matchFolder("\n- fun\nbecause it is social", folders))
        assertEquals(null, matchFolder("NONE", folders))
    }

    @Test
    fun picksDownToTheDeepestFittingCategory() = runTest {
        val categories = listOf(
            Category("1", "Work"),
            Category("2", "Android", parentId = "1"),
            Category("3", "Fun"),
        )

        assertEquals("2", pickDeepest(categories) { it.first { path -> "Fun" !in path } }?.id)
        assertEquals("1", pickDeepest(categories) { folders -> folders.firstOrNull { it == "Work" } }?.id)
        assertEquals(null, pickDeepest(categories) { null })
    }
}
