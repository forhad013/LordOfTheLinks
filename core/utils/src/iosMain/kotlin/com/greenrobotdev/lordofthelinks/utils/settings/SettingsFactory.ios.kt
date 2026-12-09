package com.greenrobotdev.lordofthelinks.utils.settings

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSUserDefaults

/**
 * iOS implementation of SettingsFactory
 */
actual object SettingsFactory {
    actual fun createSettings(): Settings {
        return NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)
    }

    /**
     * Get the coroutine context for iOS (Main thread dispatcher)
     */
    fun getCoroutineContext() = Dispatchers.Main
}