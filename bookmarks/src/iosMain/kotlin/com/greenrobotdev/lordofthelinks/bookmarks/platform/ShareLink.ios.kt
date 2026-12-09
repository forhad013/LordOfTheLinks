package com.greenrobotdev.lordofthelinks.bookmarks.platform

import androidx.compose.runtime.Composable
import com.greenrobotdev.lordofthelinks.utils.presentShareSheet
import platform.Foundation.NSURL

@Composable
internal actual fun rememberShareLink(): (title: String, url: String) -> Unit =
    { _, url -> presentShareSheet(listOf(NSURL.URLWithString(url) ?: url)) }
