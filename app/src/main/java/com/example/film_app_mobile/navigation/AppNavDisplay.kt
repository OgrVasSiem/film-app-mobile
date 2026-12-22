package com.example.film_app_mobile.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec
import com.example.film_app_mobile.core.models.Tabs

@Composable
internal fun AppNavDisplay(
    modifier: Modifier,
    pages: List<NavKey>,
    onBack: () -> Unit,
    provider: (NavKey) -> NavEntry<NavKey>,
) {
    // Keep tab state and ViewModels for this account, but compose only the visible stack.
    val tabs = remember { Tabs.entries.map { it.page } }
    val keys = if (pages.first() == Page.Home) (tabs + pages).distinct() else pages
    val entries = rememberDecoratedNavEntries(
        entries = keys.map(provider),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
    )
    val tab = pages.last() in tabs
    NavDisplay(
        modifier = modifier,
        entries = pages.map { entries[keys.indexOf(it)] },
        onBack = onBack,
        transitionSpec = if (tab) {
            { EnterTransition.None togetherWith ExitTransition.None }
        } else defaultTransitionSpec(),
        popTransitionSpec = if (tab) {
            { EnterTransition.None togetherWith ExitTransition.None }
        } else defaultPopTransitionSpec(),
    )
}
