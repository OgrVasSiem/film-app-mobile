package com.example.film_app_mobile.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.*
import com.example.film_app_mobile.ads.LocalBannerPremium
import com.example.film_app_mobile.ads.StickyBanner
import com.example.film_app_mobile.analytics.TrackScreen
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.LibraryFolder
import com.example.film_app_mobile.feature.auth.AuthRoute
import com.example.film_app_mobile.feature.author.AuthorRoute
import com.example.film_app_mobile.feature.avatar.AvatarRoute
import com.example.film_app_mobile.feature.deck.DeckRoute
import com.example.film_app_mobile.feature.folder.FolderRoute
import com.example.film_app_mobile.feature.home.HomeScreen
import com.example.film_app_mobile.feature.library.LibraryRoute
import com.example.film_app_mobile.feature.premium.PremiumRoute
import com.example.film_app_mobile.feature.profile.ProfileRoute
import com.example.film_app_mobile.feature.review.ReviewScreen
import com.example.film_app_mobile.feature.settings.SettingsRoute

@Composable
internal fun MovieApp(
    signedIn: Boolean,
    adsEnabled: Boolean = false,
    premium: Boolean = false,
    invitation: String? = null,
    consumed: () -> Unit = {},
) =
    key(signedIn) {
        val stack = rememberNavBackStack(if (signedIn) Page.Home else Page.Auth)
        val current = stack.last()
        val premiumOpen = current is Page.Premium
        val canShowAds = signedIn && adsEnabled && !premium
        val visible = if (premiumOpen) stack.dropLast(1) else stack
        val room = (visible.last() as? Page.RoomSetup)?.let { start ->
            rememberRoomNavigation(
                start = start,
                showAds = canShowAds,
                openPremium = { if (stack.last() == start) stack.add(Page.Premium()) },
                back = { if (stack.last() == start) stack.removeAt(stack.lastIndex) },
            )
        }
        // Replace the active turn in place. Back must never reveal a previous player's cards.
        val base = if (room == null) visible else visible.dropLast(1) + room.page
        val pages = if (premiumOpen) base + current else base
        val showBar = signedIn && !premiumOpen && pages.last() !is Page.Deck && room == null
        when (pages.last()) {
            Page.Home -> TrackScreen("home")
            Page.Library -> TrackScreen("library")
            Page.Profile -> TrackScreen("profile")
            Page.Settings -> TrackScreen("settings")
            Page.Review -> TrackScreen("review")
            is Page.Author -> TrackScreen("author_pack")
            Page.Avatar -> TrackScreen("avatar")
            is Page.Deck -> TrackScreen("deck")
            is Page.RoomSetup -> TrackScreen("room_setup")
            Page.RoomLobby -> TrackScreen("room_lobby")
            Page.PhoneTransfer -> TrackScreen("phone_transfer")
            Page.RoomSwipe -> TrackScreen("room_swipe")
            Page.RoomResults -> TrackScreen("room_results")
            is Page.Folder -> TrackScreen("library_folder")
            is Page.Premium -> TrackScreen("premium")
        }

        fun show(page: Page) {

            if (stack.last() == page) return
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
            if (page != Page.Home) stack.add(page)
        }

        LaunchedEffect(invitation, signedIn) {
            if (signedIn && invitation != null) {
                show(Page.Home)
            }
        }

        val openPremium: () -> Unit = {
            if (stack.last() !is Page.Premium) stack.add(Page.Premium())
        }
        CompositionLocalProvider(LocalBannerPremium provides openPremium) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(AppTheme.colors.surface)
                    .then(
                        if (signedIn) Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .navigationBarsPadding()
                            .imePadding()
                        else Modifier
                    )
            ) {
                AppNavDisplay(
                    modifier = Modifier.weight(1f),
                    pages = pages,
                    onBack = {
                        if (!premiumOpen && room != null) room.back()
                        else if (stack.size > 1) stack.removeAt(stack.lastIndex)
                    },
                    provider = entryProvider {
                        entry<Page.Premium> { page ->
                            PremiumRoute(
                                back = { if (stack.last() == page) stack.removeAt(stack.lastIndex) },
                                dailyCompleted = page.dailyCompleted,
                            )
                        }
                        entry<Page.Auth> { AuthRoute() }
                        entry<Page.Home> {
                            HomeScreen(
                                invitation = invitation,
                                consumed = consumed,
                                openJoint = { type ->
                                    if (stack.lastOrNull() == Page.Home) stack.add(Page.RoomSetup(type))
                                },
                                open = { deck -> stack.add(Page.Deck(deck)) },
                                openReward = {
                                    if (stack.lastOrNull() == Page.Home) {
                                        stack.add(Page.Deck(DeckSource.Personal, startReward = true))
                                    }
                                },
                                adsEnabled = canShowAds,
                                openLater = {
                                    stack.add(
                                        Page.Folder(
                                            LibraryFolder.LATER
                                        )
                                    )
                                }
                            )
                        }
                        roomEntries(room)
                        entry<Page.Library> {
                            LibraryRoute(
                                open = { folder, filter -> stack.add(Page.Folder(folder, filter)) },
                                openJoint = { type ->
                                    if (stack.lastOrNull() == Page.Library) stack.add(Page.RoomSetup(type))
                                },
                            )
                        }

                        entry<Page.Deck> {
                            DeckRoute(
                                deck = it.deck,
                                startReward = it.startReward,
                                back = {
                                    if (stack.lastOrNull() is Page.Deck)
                                        stack.removeAt(stack.lastIndex)
                                },
                                home = {
                                    if (stack.lastOrNull() is Page.Deck) {
                                        show(Page.Home)
                                        if (it.deck is DeckSource.Periodic && !premium) {
                                            stack.add(Page.Premium(dailyCompleted = true))
                                        }
                                    }
                                },
                                adsEnabled = canShowAds,
                            )
                        }

                        entry<Page.Folder> {
                            FolderRoute(it.folder, { stack.removeAt(stack.lastIndex) }, filter = it.filter)
                        }

                        entry<Page.Profile> {
                            ProfileRoute(
                                openFolder = { folder ->
                                    show(Page.Library)
                                    stack.add(Page.Folder(folder))
                                },
                                openPremium = openPremium,
                                openSettings = { stack.add(Page.Settings) },
                                openAvatar = { if (stack.last() == Page.Profile) stack.add(Page.Avatar) },
                            )
                        }

                        entry<Page.Avatar> {
                            AvatarRoute(back = {
                                if (stack.last() == Page.Avatar) stack.removeAt(stack.lastIndex)
                            })
                        }
                        entry<Page.Author> { page ->
                            AuthorRoute(
                                type = page.type,
                                id = page.id,
                                back = { if (stack.last() == page) stack.removeAt(stack.lastIndex) },
                                swipe = {
                                    if (stack.last() == page) stack.add(Page.Deck(DeckSource.Editorial(page.id)))
                                },
                                premium = openPremium,
                            )
                        }
                        entry<Page.Review> {
                            ReviewScreen(
                                open = { deck -> stack.add(Page.Deck(deck)) },
                                openPremium = openPremium,
                                openAuthor = { type, id ->
                                    if (stack.last() == Page.Review) stack.add(Page.Author(type, id))
                                },
                                openDailyPremium = { stack.add(Page.Premium(dailyCompleted = true)) },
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
                    }
                )

                if (showBar) {
                    BottomAppBar(current, ::show)
                }

                if (canShowAds && room?.bannerEnabled != false) {
                    StickyBanner(visible = !premiumOpen)
                }

                if (!premiumOpen) room?.Dialogs()
            }
        }
    }
