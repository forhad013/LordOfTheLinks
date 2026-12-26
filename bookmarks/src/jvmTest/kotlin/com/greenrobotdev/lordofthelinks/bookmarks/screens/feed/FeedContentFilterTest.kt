package com.greenrobotdev.lordofthelinks.bookmarks.screens.feed

import com.greenrobotdev.lordofthelinks.bookmarks.domain.feed.ContentFilter
import com.greenrobotdev.lordofthelinks.bookmarks.domain.feed.FeedFilters
import com.greenrobotdev.lordofthelinks.bookmarks.domain.feed.LinkKind
import com.greenrobotdev.lordofthelinks.model.Link
import kotlin.test.Test
import kotlin.test.assertEquals

class FeedContentFilterTest {

    private val state = FeedState(
        links = listOf(
            Link(id = "link", title = "Kotlin", url = "https://kotlinlang.org"),
            Link(id = "image", title = "Invoice", url = "content://media/1", type = "image"),
        ),
    )

    private fun ids(filters: FeedFilters) = filterFeed(state, filters).map { it.id }.toSet()

    @Test
    fun chipsSeparateLinksFromImages() {
        assertEquals(setOf("link", "image"), ids(FeedFilters()))
        assertEquals(setOf("link"), ids(FeedFilters(show = ContentFilter.LINKS)))
        assertEquals(setOf("image"), ids(FeedFilters(show = ContentFilter.IMAGES)))
    }

    @Test
    fun imagesAreTheirOwnTypeNotArticles() {
        assertEquals(setOf("image"), ids(FeedFilters(kinds = setOf(LinkKind.IMAGE))))
        assertEquals(setOf("link"), ids(FeedFilters(kinds = setOf(LinkKind.ARTICLE))))
    }
}
