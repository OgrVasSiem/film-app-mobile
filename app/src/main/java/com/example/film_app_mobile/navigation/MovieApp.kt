package com.example.film_app_mobile.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.*
import androidx.navigation3.ui.NavDisplay
import com.example.film_app_mobile.ads.StickyBanner
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.auth.AuthRoute
import com.example.film_app_mobile.feature.deck.DeckRoute
import com.example.film_app_mobile.feature.folder.FolderRoute
import com.example.film_app_mobile.feature.home.HomeScreen
import com.example.film_app_mobile.feature.library.LibraryRoute
import com.example.film_app_mobile.feature.profile.ProfileRoute
import com.example.film_app_mobile.feature.settings.SettingsRoute

@Composable
internal fun MovieApp(signedIn: Boolean, adsEnabled: Boolean = false) =
    key(signedIn) {
        val stack = rememberNavBackStack(if (signedIn) Page.Home else Page.Auth)
        val current = stack.last()
        val premiumOpen = current == Page.Premium
        fun show(page: Page) {
            if (stack.last() == page) return
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
            if (page != Page.Home) stack.add(page)
        }

        Column(
            Modifier.fillMaxSize()
                .background(AppTheme.colors.surface)
                .then(
                    if (signedIn) Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .navigationBarsPadding()
                        .imePadding()
                    else Modifier
                )
        ) {
            NavDisplay(
                modifier = Modifier.weight(1f),
                backStack = if (premiumOpen) stack.dropLast(1) else stack,
                onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                entryProvider =
                    entryProvider {
                        entry<Page.Auth> { AuthRoute() }
                        entry<Page.Home> {
                            HomeScreen(
                                open = { deck -> stack.add(Page.Deck(deck)) },
                                openPremium = { stack.add(Page.Premium) },
                            )
                        }
                        entry<Page.Library> {
                            LibraryRoute(open = { folder -> stack.add(Page.Folder(folder)) })
                        }
                        entry<Page.Deck> {
                            DeckRoute(
                                deck = it.deck,
                                back = {
                                    if (stack.lastOrNull() is Page.Deck)
                                        stack.removeAt(stack.lastIndex)
                                },
                                home = { show(Page.Home) },
                                adsEnabled = adsEnabled,
                            )
                        }
                        entry<Page.Folder> {
                            FolderRoute(it.folder, { stack.removeAt(stack.lastIndex) })
                        }
                        entry<Page.Profile> {
                            ProfileRoute(
                                openFolder = { folder ->
                                    show(Page.Library)
                                    stack.add(Page.Folder(folder))
                                },
                                openPremium = { stack.add(Page.Premium) },
                                openSettings = { stack.add(Page.Settings) },
                            )
                        }
                        entry<Page.Settings> {
                            SettingsRoute(
                                back = {
                                    if (stack.lastOrNull() == Page.Settings)
                                        stack.removeAt(stack.lastIndex)
                                }
                            )
                        }
                    },
            )
            if (signedIn && current !is Page.Deck)
                BottomAppBar(if (premiumOpen) stack[stack.lastIndex - 1] else current, ::show)
            if (signedIn && adsEnabled) StickyBanner()
            if (premiumOpen)
                com.example.film_app_mobile.feature.premium.PremiumRoute(
                    back = { stack.removeAt(stack.lastIndex) }
                )
        }
    }
