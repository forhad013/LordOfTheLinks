@file:OptIn(ExperimentalForeignApi::class)

package com.greenrobotdev.lordofthelinks.screens.settings.platform

import kotlinx.cinterop.ExperimentalForeignApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject

private class PickerDelegate(val onResult: (String?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        val scoped = url?.startAccessingSecurityScopedResource() == true
        val text = url?.let { NSString.stringWithContentsOfURL(it, NSUTF8StringEncoding, null) }
        if (scoped) url?.stopAccessingSecurityScopedResource()
        onResult(text?.takeIf { it.length <= MAX_IMPORT_BYTES })
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onResult(null)
}

@Suppress("DEPRECATION")
@Composable
actual fun rememberTextFileOpener(onPicked: (text: String?) -> Unit): () -> Unit {
    val picked = rememberUpdatedState(onPicked)
    // The picker holds its delegate weakly, so keep it here
    val delegate = remember { PickerDelegate { picked.value(it) } }
    return remember {
        {
            var top: UIViewController? = UIApplication.sharedApplication.keyWindow?.rootViewController
            while (top?.presentedViewController != null) top = top.presentedViewController
            if (top == null) {
                picked.value(null)
            } else {
                val types = listOf(UTTypeJSON, UTTypePlainText)
                val picker = UIDocumentPickerViewController(forOpeningContentTypes = types)
                picker.delegate = delegate
                top.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}
