package com.greenrobotdev.lordofthelinks

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.greenrobotdev.lordofthelinks.database.di.databaseModule
import com.greenrobotdev.lordofthelinks.design.theme.LinkLibraryTheme
import com.greenrobotdev.lordofthelinks.di.appModule
import com.greenrobotdev.lordofthelinks.screens.root.RootScreen
import com.greenrobotdev.lordofthelinks.utils.preferences.ThemePreferenceManager
import kotlinx.coroutines.delay
import com.greenrobotdev.lordofthelinks.di.unsupportedAiModule
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

// Top-level, so it runs once per process when this file is first used.
private val koin = startKoin { modules(appModule, databaseModule, unsupportedAiModule) }

/** iOS entry point, called from SwiftUI (`MainViewControllerKt.MainViewController()`). */
@Suppress("FunctionNaming") // Swift calls it by this name
fun MainViewController(): UIViewController = ComposeUIViewController {
    remember { koin } // touch it so the initializer above is never dropped
    val themePreference = remember { ThemePreferenceManager() }
    val system = isSystemInDarkTheme()
    var darkTheme by remember { mutableStateOf(system) }
    // Same polling as MainActivity: Settings changes the preference, this applies it without a restart
    LaunchedEffect(system) {
        while (true) {
            darkTheme = themePreference.isDarkModeEnabled() ?: system
            delay(1000)
        }
    }
    LinkLibraryTheme(darkTheme = darkTheme) {
        RootScreen() // no iOS share-extension handling in v1
    }
}
