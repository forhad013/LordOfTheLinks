package com.greenrobotdev.lordofthelinks.bookmarks.screens.categoryPicker.components

import kotlin.test.Test
import kotlin.test.assertEquals

class PassingLevelsTest {

    @Test
    fun aLinePassesOnlyWhileALaterSiblingNeedsIt() {
        // parent, sub, sub-sub, sub, sub-sub, next parent
        val depths = listOf(0, 1, 2, 1, 2, 0)

        assertEquals(listOf(1), passingLevels(depths, 2))
        assertEquals(emptyList(), passingLevels(depths, 4))
        assertEquals(emptyList(), passingLevels(depths, 1))
    }
}
