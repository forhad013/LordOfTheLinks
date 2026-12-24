package com.greenrobotdev.lordofthelinks.screens.library.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.greenrobotdev.lordofthelinks.bookmarks.screens.details.LinkDetailScreen
import com.greenrobotdev.lordofthelinks.bookmarks.screens.saved.SavedListScreen
import com.greenrobotdev.lordofthelinks.design.motion.LocalSharedTransitionScope
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.greenrobotdev.lordofthelinks.bookmarks.screens.library.LibraryScreen
import com.greenrobotdev.lordofthelinks.bookmarks.screens.manage.ManageScreen
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.SuggestScreen
import com.greenrobotdev.lordofthelinks.screens.root.TabNavigator
import com.greenrobotdev.lordofthelinks.screens.root.DetailPanePlaceholder

/**
 * Organize Tab Navigation - Manages all screens within the Organize tab
 *
 * On expanded window sizes the saved list and link details render side by side; compact windows
 * keep single-pane navigation with shared-element morphs.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun LibraryTabNavigation(
    tabNavigator: TabNavigator,
    /** The Library tab's Reminders tile opens the dedicated Reminders tab. */
    onOpenReminders: () -> Unit = {},
) {
    val tabNavState = tabNavigator.state

    // Shared-element morphs only make sense single-pane. With list and detail visible at once the
    // same keys would fight over their bounds forever (layout write loop, 100% CPU).
    // Same signal the strategy uses: >1 horizontal partition means two panes fit side by side.
    val twoPanesFit = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
        .maxHorizontalPartitions > 1

    if (twoPanesFit) {
        NavDisplay(
            backStack = tabNavState.backStack,
            sceneStrategies = listOf(rememberListDetailSceneStrategy<NavKey>()),
            entryProvider = { route ->
                // Categories and tags = list, saved list = detail, link details = extra. Two panes
                // show the last two: Library | saved list, then saved list | link details.
                // Manage has no metadata, so it stays full-screen.
                val paneMetadata = when (route) {
                    is LibraryNavRoutes.LibraryBase -> ListDetailSceneStrategy.listPane(
                        detailPlaceholder = {
                            DetailPanePlaceholder(
                                title = "Pick a category or tag",
                                description = "Its saved links show here.",
                            )
                        }
                    )
                    is LibraryNavRoutes.SavedList -> ListDetailSceneStrategy.detailPane()
                    is LibraryNavRoutes.LinkDetail -> ListDetailSceneStrategy.extraPane()
                    else -> emptyMap()
                }
                NavEntry(route, metadata = paneMetadata) {
                    LibraryTabEntry(route, tabNavigator, onOpenReminders)
                }
            },
            onBack = { tabNavigator.goBack() },
            modifier = Modifier.fillMaxSize()
        )
    } else {
        // Shared-element host: tiles grow into list headers, cards into Link details
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavDisplay(
                    backStack = tabNavState.backStack,
                    entryProvider = { route ->
                        NavEntry(route) {
                            LibraryTabEntry(route, tabNavigator, onOpenReminders)
                        }
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    onBack = { tabNavigator.goBack() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun LibraryTabEntry(route: NavKey, tabNavigator: TabNavigator, onOpenReminders: () -> Unit) {
    when (route) {
        // Library tab base (design: library_categories_amp_tags)
        is LibraryNavRoutes.LibraryBase -> LibraryScreen(
            onManage = { tabNavigator.navigate(LibraryNavRoutes.Manage) },
            onOpenScope = { tabNavigator.navigate(LibraryNavRoutes.SavedList(it)) },
            onOpenReminders = onOpenReminders,
        )

        is LibraryNavRoutes.SavedList -> SavedListScreen(
            scope = route.scope,
            onBack = { tabNavigator.goBack() },
            onOpenScope = { tabNavigator.navigate(LibraryNavRoutes.SavedList(it)) },
            onOpenDetails = { tabNavigator.navigate(LibraryNavRoutes.LinkDetail(it)) },
        )

        is LibraryNavRoutes.LinkDetail -> LinkDetailScreen(
            routeKey = route,
            linkId = route.linkId,
            onBack = { tabNavigator.goBack() },
        )

        // Manage categories and tags
        is LibraryNavRoutes.Manage -> ManageScreen(
            onBack = { tabNavigator.goBack() },
            onSuggest = { tabNavigator.navigate(LibraryNavRoutes.Suggest) },
        )

        is LibraryNavRoutes.Suggest -> SuggestScreen(
            onBack = { tabNavigator.goBack() }
        )

        else -> error("Unknown organize route: $route")
    }
}
