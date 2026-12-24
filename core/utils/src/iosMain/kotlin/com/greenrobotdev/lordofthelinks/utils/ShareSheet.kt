package com.greenrobotdev.lordofthelinks.utils

import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/**
 * Presents the system share sheet over the top-most view controller.
 * [onDone] gets true if the user completed an action.
 */
@Suppress("DEPRECATION")
fun presentShareSheet(items: List<Any>, onDone: (Boolean) -> Unit = {}) {
    var top: UIViewController = UIApplication.sharedApplication.keyWindow?.rootViewController
        ?: return onDone(false)
    while (true) top = top.presentedViewController ?: break
    val sheet = UIActivityViewController(activityItems = items, applicationActivities = null)
    sheet.completionWithItemsHandler = { _, completed, _, _ -> onDone(completed) }
    sheet.popoverPresentationController?.sourceView = top.view // iPad crashes without an anchor
    top.presentViewController(sheet, animated = true, completion = null)
}
