@file:OptIn(ExperimentalForeignApi::class)

package com.greenrobotdev.lordofthelinks.screens.settings.platform

import kotlinx.cinterop.ExperimentalForeignApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.greenrobotdev.lordofthelinks.utils.presentShareSheet
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile

// Writes a temp file and hands it to the share sheet ("Save to Files" is in there)
@Composable
actual fun rememberTextFileSaver(
    mimeType: String,
    onDone: (saved: Boolean) -> Unit,
): (fileName: String, content: String) -> Unit {
    val done = rememberUpdatedState(onDone)
    return remember {
        { fileName, content ->
            val path = NSTemporaryDirectory() + fileName
            val written = NSString.create(string = content)
                .writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
            if (written) {
                presentShareSheet(listOf(NSURL.fileURLWithPath(path))) { done.value(it) }
            } else {
                done.value(false)
            }
        }
    }
}
