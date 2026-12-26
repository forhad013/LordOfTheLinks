package com.greenrobotdev.lordofthelinks.bookmarks.domain

import com.greenrobotdev.lordofthelinks.bookmarks.domain.provider.LinkMetadata

const val UNTITLED_IMAGE = "Shared image"

/** Turns a shared image into what a saved link holds: our thumbnail, and the text read from it. */
interface ImageImporter {
    /** Title is the first line of text, description all of it, imageUrl the thumbnail. */
    suspend fun import(url: String): LinkMetadata
}

fun imageMetadata(url: String, thumbnailUrl: String, text: String): LinkMetadata {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    return LinkMetadata(
        url = url,
        title = lines.firstOrNull()?.take(80) ?: UNTITLED_IMAGE,
        description = lines.joinToString(" "),
        imageUrl = thumbnailUrl,
    )
}
