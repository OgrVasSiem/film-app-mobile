package com.example.film_app_mobile

import androidx.activity.compose.setContent
import com.example.film_app_mobile.core.models.Film
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.FilmPick
import com.example.film_app_mobile.components.deck.DeckCarousel
import com.example.film_app_mobile.components.deck.SwipeScreen
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.feature.home.components.DailyRecommendation
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.feature.library.components.LibraryPreview
import com.example.film_app_mobile.feature.library.state.LibraryState
import com.example.film_app_mobile.navigation.MovieApp
import com.example.film_app_mobile.feature.review.components.EditorialRecommendations
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun connectionBadgeKeepsContentAndRetriesAutomatically() {
        val activity = compose.activity
        val status =
            androidx.compose.runtime.mutableStateOf<
                com.example.film_app_mobile.presentation.RequestStatus
            >(
                com.example.film_app_mobile.presentation.RequestStatus.Success
            )
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    com.example.film_app_mobile.components.RequestHost(false, false, {}, true) {
                        com.example.film_app_mobile.components.TrackRequest(status.value, retry = {
                            status.value = com.example.film_app_mobile.presentation.RequestStatus.Success
                        })
                        com.example.film_app_mobile.core.designsystem.component.AppText("fixture")
                    }
                }
            }
        }
        compose.onNodeWithText("fixture").assertIsDisplayed()
        compose.runOnIdle {
            status.value =
                com.example.film_app_mobile.presentation.RequestStatus.Error(
                    R.string.connection_error, autoRetry = true
                )
        }
        compose.onNodeWithText("fixture").assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.connection_error)).assertIsDisplayed()
        compose.waitUntil(8000) { status.value == com.example.film_app_mobile.presentation.RequestStatus.Success }
        compose.onNodeWithText("fixture").assertIsDisplayed()
    }

    @Test
    fun serverMessageBelongsOnlyToCurrentDestination() {
        val activity = compose.activity
        var screen by mutableStateOf(1)
        var retries = 0
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    com.example.film_app_mobile.components.RequestHost(false, false, {}, true) {
                        if (screen == 1) {
                            com.example.film_app_mobile.components.TrackRequest(
                                com.example.film_app_mobile.presentation.RequestStatus.Error(R.string.server_error),
                                { retries++ },
                            )
                        }
                        com.example.film_app_mobile.core.designsystem.component.AppText("content")
                    }
                }
            }
        }
        compose.onNodeWithText(activity.getString(R.string.server_error)).assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.retry)).performClick()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(1, retries)
            screen = 2
        }
        compose.onNodeWithText("content").assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.server_error)).assertDoesNotExist()
    }

    @Test
    fun shimmerAndCardUseSameBoundsAndRefreshRetainsCard() {
        val activity = compose.activity
        var cards by mutableStateOf(emptyList<Film>())
        var status by mutableStateOf<RequestStatus>(RequestStatus.Loading)
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    SwipeScreen(
                        title = "Deck",
                        subtitle = null,
                        cards = cards,
                        type = ContentType.FILM,
                        status = status,
                        premium = false,
                        adsEnabled = false,
                        decisions = 0,
                        back = {},
                        open = {},
                        choose = { _, _, _ -> },
                        action = {},
                    )
                }
            }
        }
        val loading = compose.onNodeWithTag("swipe-skeleton")
        val deck = compose.onNodeWithTag("swipe-deck")
        val bounds = loading.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.runOnIdle {
            cards = listOf(Film(1L, "Fixture", "", null, 2020, null, emptyList(), 90, emptyList()))
            status = RequestStatus.Success
        }
        org.junit.Assert.assertEquals(bounds, deck.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { status = RequestStatus.Loading }
        loading.assertDoesNotExist()
        org.junit.Assert.assertEquals(bounds, deck.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun titleUsesTwoLinesOnNarrowScreenWithLargeText() {
        val title = "Длинное название фильма для маленького экрана"
        val film = Film(42, title, "", null, 2020, null, emptyList(), 90, emptyList())
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalDensity provides
                            androidx.compose.ui.unit.Density(
                                androidx.compose.ui.platform.LocalDensity.current.density,
                                1.5f,
                            )
                    ) {
                        Box(Modifier.size(300.dp, 460.dp)) {
                            com.example.film_app_mobile.components.deck.DeckPoster(
                                film,
                                ContentType.FILM,
                            )
                        }
                    }
                }
            }
        }
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText(title, useUnmergedTree = true).performSemanticsAction(
            androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
        ) {
            it(layouts)
        }
        org.junit.Assert.assertEquals(2, layouts.single().lineCount)
    }

    @Test
    fun editorialGridShowsBothBadgesAndOpensSelectedPack() {
        val activity = compose.activity
        val pack =
            com.example.film_app_mobile.core.models.Pack(
                123,
                "Fixture",
                "Hidden description",
                true,
                true,
                null,
                true,
            )
        var opened: Long? = null
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    EditorialRecommendations(
                        listOf(pack, pack.copy(id = 321, title = "Other", isCompleted = false))
                    ) {
                        opened = it.id
                    }
                }
            }
        }
        compose.onNodeWithText("Hidden description").assertDoesNotExist()
        compose.onNodeWithText(activity.getString(R.string.pack_done_label)).assertIsDisplayed()
        compose
            .onAllNodesWithContentDescription(activity.getString(R.string.pack_premium_label), useUnmergedTree = true)
            .assertCountEquals(2)
        compose.onNodeWithText("Fixture").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(pack.id, opened) }
    }

    @Test
    fun premiumScreenSelectsTermAndCloses() {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    var open by remember { mutableStateOf(true) }
                    if (open)
                        com.example.film_app_mobile.feature.premium.PremiumRoute(
                            back = { open = false }
                        )
                }
            }
        }
        val quarter =
            compose.onNode(hasText(activity.getString(R.string.term_quarter)) and isSelectable())
        quarter.assertIsSelected()
        val year =
            compose.onNode(hasText(activity.getString(R.string.term_year)) and isSelectable())
        year.performScrollTo().performClick()
        year.assertIsSelected()
        for (document in listOf(R.string.privacy_title, R.string.terms_title)) {
            compose.onNodeWithText(activity.getString(document)).performClick()
            compose.onAllNodesWithText(activity.getString(document)).onLast().assertIsDisplayed()
            compose
                .onNodeWithContentDescription(activity.getString(R.string.dismiss_sheet_icon))
                .performClick()
            year.assertIsSelected()
        }
        compose.onNodeWithText(activity.getString(R.string.buy_premium)).assertIsDisplayed()
        compose
            .onNodeWithContentDescription(activity.getString(R.string.nav_back))
            .performClick()
        compose
            .onNodeWithText(activity.getString(R.string.premium_sheet_title))
            .assertDoesNotExist()
    }

    @Test
    fun dailyPickKeepsFilmVisibleAfterDecision() {
        val activity = compose.activity
        val film =
            Film(
                id = 42,
                title = "Daily fixture",
                description = "",
                posterUrl = null,
                year = null,
                director = null,
                actors = emptyList(),
                durationMinutes = null,
                genres = emptyList(),
            )
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    var pick by remember { mutableStateOf(FilmPick(film, "DISCOVERY")) }
                    Column {
                        DailyRecommendation(
                            single = pick,
                            onClickDetails = { _, _ -> },
                            contentType = ContentType.FILM,
                            busy = false,
                            onClickChoose = { _, _, _ -> pick = pick.copy(completedToday = true) },
                        )
                    }
                }
            }
        }

        val watch = activity.getString(R.string.will_watch)
        val tomorrow = activity.getString(R.string.pick_done_film)
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription(watch).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(watch).performClick()
        compose.onNodeWithContentDescription(watch).assertDoesNotExist()
        compose.onNodeWithText(tomorrow).assertIsDisplayed()
        compose.onNodeWithText(film.title).assertIsDisplayed()
    }

    @Test
    fun backFromLibraryReturnsToPacks() {
        org.junit.Assume.assumeTrue(BuildConfig.API_BASE_URL.startsWith("http://127.0.0.1:8081/"))
        val activity = compose.activity
        val stack = com.example.film_app_mobile.core.network.NetworkStack(
            com.example.film_app_mobile.core.network.NetworkConfig(BuildConfig.API_BASE_URL, true)
        )
        val profiles = stack.retrofit.create(com.example.film_app_mobile.core.network.api.ProfileApi::class.java)
        val session = kotlinx.coroutines.runBlocking {
            stack.retrofit.create(com.example.film_app_mobile.core.network.api.AuthApi::class.java).start()
        }
        try {
            kotlinx.coroutines.runBlocking { activity.account.start(session) }
            compose.runOnUiThread { activity.setContent { AppTheme { MovieApp(signedIn = true) } } }
            val series = activity.getString(R.string.content_series)
            compose.waitUntil(10_000) {
                runCatching { compose.onAllNodesWithText(series).fetchSemanticsNodes().isNotEmpty() }
                    .getOrDefault(false)
            }
            compose.onNodeWithText(series).performClick()
            compose.onNodeWithText(activity.getString(R.string.library_title)).performClick()
            compose.onNodeWithText(activity.getString(R.string.content_series)).assertIsSelected()
            compose.onNodeWithText(activity.getString(R.string.content_films)).performClick()
            compose.waitUntil(10_000) {
                compose
                    .onAllNodesWithText(activity.getString(R.string.watched), useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            val seeAll = activity.getString(R.string.see_all)
            val tab = hasText(activity.getString(R.string.library_title)) and isSelectable()
            for ((index, title) in
                listOf(R.string.will_watch, R.string.watched, R.string.archive_title).withIndex()) {
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithText(seeAll).fetchSemanticsNodes().size == 2
                }
                if (index < 2) {
                    compose.onAllNodesWithText(seeAll)[index].performClick()
                } else {
                    compose
                        .onNode(
                            hasText(
                                activity.getString(R.string.archive_n, 0).substringBefore("0"),
                                substring = true,
                            ) and hasClickAction()
                        )
                        .performClick()
                }
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithText(seeAll).fetchSemanticsNodes().isEmpty()
                }
                compose.onNodeWithText(activity.getString(title)).assertIsDisplayed()
                compose.onNode(tab).assertIsSelected()
                compose.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
            }
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText(seeAll).fetchSemanticsNodes().size == 2
            }
            compose.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
            compose
                .onAllNodesWithText(activity.getString(R.string.home_title))
                .onFirst()
                .assertIsDisplayed()
        } finally {
            kotlinx.coroutines.runBlocking {
                profiles.delete("Bearer " + session.token, mapOf("confirmed" to true))
                activity.account.endSession()
            }
        }
    }

    @Test
    fun libraryCardOpensDetailsAndCloses() {
        val activity = compose.activity
        val film =
            Film(
                42,
                "Fixture film",
                "Fixture synopsis",
                null,
                2020,
                "Director",
                listOf("Actor"),
                90,
                listOf("Drama"),
            )
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    var detail by remember { mutableStateOf<Film?>(null) }
                    Column {
                        LibraryPreview(
                            LibraryState(sections = mapOf("WILL_WATCH" to listOf(film))),
                            openList = {},
                            openDetail = { detail = film.takeIf { movie -> movie.id == it } },
                        )
                        detail?.let { FilmDetailSheet(it, dismiss = { detail = null }) }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription(film.title, useUnmergedTree = true).performTouchInput {
            click()
        }
        compose.waitUntil(5000) {
            compose.onAllNodesWithText(film.description).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(film.description).assertIsDisplayed()
        compose.onNodeWithText("Director").assertExists()
        compose
            .onNodeWithContentDescription(activity.getString(R.string.dismiss_sheet_icon))
            .performClick()
        compose.onNodeWithText(film.description).assertDoesNotExist()
    }

    @Test
    fun carouselCancelsShortDragAndRestoresCardAfterRejectedSwipe() {
        val film = Film(1, "First", "", null, null, null, emptyList(), null, emptyList())
        val choices = mutableListOf<String>()
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    Column {
                        DeckCarousel(
                            listOf(film, film.copy(id = 2, title = "Second")),
                            com.example.film_app_mobile.presentation.RequestStatus.Success,
                            Modifier.weight(1f).fillMaxWidth().testTag("carousel"),
                        ) { _, decision, reject ->
                            choices.add(decision)
                            reject()
                        }
                    }
                }
            }
        }
        val carousel = compose.onNodeWithTag("carousel")
        carousel.performTouchInput { swipe(center, center.copy(x = center.x + width * .12f), 300) }
        compose.runOnIdle { org.junit.Assert.assertTrue(choices.isEmpty()) }
        carousel.performTouchInput { swipeRight() }
        carousel.performTouchInput { swipeLeft() }
        carousel.performTouchInput { swipeDown() }
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf("WILL_WATCH", "WONT_WATCH", "WATCHED"), choices)
        }
    }

    @Test
    fun successiveRightSwipesUseQueueOrder() {
        val first = Film(1, "First", "", null, null, null, emptyList(), null, emptyList())
        val decisions = mutableListOf<Pair<Long, String>>()
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                var queue by remember {
                    mutableStateOf(listOf(first, first.copy(id = 2), first.copy(id = 3)))
                }
                AppTheme {
                    Column {
                        DeckCarousel(queue, com.example.film_app_mobile.presentation.RequestStatus.Success, Modifier.weight(1f).testTag("queue")) {
                            movie,
                            status,
                            _ ->
                            decisions.add(movie.id to status)
                            queue = queue.drop(1)
                        }
                    }
                }
            }
        }
        repeat(2) {
            compose.onNodeWithTag("queue").performTouchInput { swipeRight() }
            compose.waitForIdle()
        }
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf(1L to "WILL_WATCH", 2L to "WILL_WATCH"), decisions)
        }
    }

    @Test
    fun requestKeepsContentWhileLoading() {
        val status =
            mutableStateOf<com.example.film_app_mobile.presentation.RequestStatus>(
                com.example.film_app_mobile.presentation.RequestStatus.Idle
            )
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    com.example.film_app_mobile.components.RequestHost(false, false, {}, true) {
                        com.example.film_app_mobile.components.TrackRequest(status.value, {})
                        com.example.film_app_mobile.core.designsystem.component.AppText(
                            "Existing UI"
                        )
                    }
                }
            }
        }
        compose.runOnIdle {
            status.value = com.example.film_app_mobile.presentation.RequestStatus.Loading
        }
        compose.onNodeWithText("Existing UI").assertIsDisplayed()
    }

    @Test
    fun dailyCardUpdatesWhenCompleted() {
        val activity = compose.activity
        var type by mutableStateOf(ContentType.FILM)
        var state by mutableStateOf("READY")
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    com.example.film_app_mobile.feature.home.components.HomeDaily(
                        com.example.film_app_mobile.core.models.Period.DAY,
                        {},
                        com.example.film_app_mobile.core.models.CatalogSection("DAY", state, 0),
                        type = type,
                    )
                }
            }
        }
        compose.onNodeWithText(activity.getString(R.string.daily_ready)).assertIsDisplayed()
        compose.runOnIdle { state = "EXHAUSTED" }
        compose.onNodeWithText(activity.getString(R.string.daily_return)).assertIsDisplayed()
        compose.runOnIdle { type = ContentType.SERIES }
        compose.onNodeWithText(activity.getString(R.string.daily_return_series)).assertIsDisplayed()
        compose
            .onNodeWithContentDescription(activity.getString(R.string.pack_done_label))
            .assertExists()
    }
}
