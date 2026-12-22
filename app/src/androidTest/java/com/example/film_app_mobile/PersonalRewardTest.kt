package com.example.film_app_mobile

import android.app.Activity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.ads.DeckAd
import com.example.film_app_mobile.ads.playDeckReward
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.RewardVideoResult
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.deck.DeckRoute
import com.example.film_app_mobile.feature.deck.DeckViewModel
import com.example.film_app_mobile.feature.deck.state.DeckReward
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class PersonalRewardTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private lateinit var server: MockWebServer
    private lateinit var stack: NetworkStack
    private lateinit var vm: DeckViewModel
    private var exits = 0
    private var videos = 0
    private val ad: DeckAd = { Text("Test native") }

    private fun withDeck(
        type: ContentType = ContentType.FILM,
        premium: Boolean = false,
        test: () -> Unit,
    ) {
        val activity = compose.activity
        MockWebServer().use {
            server = it
            server.start()
            stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val api = stack.retrofit.create(ProfileApi::class.java)
            val session = AccountSession(activity, api, UUID.randomUUID().toString())
            val store = ContentTypeDataStore(activity, session)
            try {
                runBlocking {
                    session.start(SessionDto("fixture", ProfileDto(1, "fixture", premium, !premium, false, 0)))
                    store.select(type)
                }
                vm = DeckViewModel(SectionRepository(session, stack), ProfileRepository(session, api), store)
                test()
            } finally {
                compose.runOnUiThread { activity.setContent {} }
                runBlocking { session.endSession() }
            }
        }
    }

    private fun render(
        fromHome: Boolean = false,
        ads: Boolean = true,
        play: suspend (Activity) -> RewardVideoResult = { error("Unexpected video") },
    ) {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    DeckRoute(
                        deck = DeckSource.Personal,
                        back = { fail("Unexpected back") },
                        viewModel = vm,
                        home = { exits++ },
                        adsEnabled = ads,
                        startReward = fromHome,
                        loadAd = { ad },
                        playReward = { videos++; play(it) },
                    )
                }
            }
        }
    }

    private fun reply(code: Int = 204) = server.enqueue(MockResponse.Builder().code(code).build())

    private fun catalog(count: Long, reward: Boolean = false) {
        val state = if (count > 0) "READY" else "EXHAUSTED"
        val body = CatalogDto(
            emptyList(),
            recommendations = RecommendationSummary(state, count, rewardAvailable = reward),
            sections = listOf(CatalogSection("FOR_YOU", state, count)),
        )
        server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(body)).build())
    }

    private fun cards(ids: LongRange, cursor: String? = null, delay: Long = 0) {
        val films = ids.map { FilmDto(it, "Film $it", "", null, 2026, null, emptyList(), null, emptyList()) }
        val json = stack.json.encodeToString(FilmPageDto(films, cursor, "READY"))
        server.enqueue(MockResponse.Builder().body(json).bodyDelay(delay, TimeUnit.MILLISECONDS).build())
    }

    private fun card(id: Long) {
        compose.waitUntil(15_000) {
            vm.viewState.value.cards.firstOrNull()?.id == id && !vm.request.status.busy
        }
        compose.onNodeWithText("Film $id").assertIsDisplayed()
    }

    private fun watch() = compose.onNodeWithText(compose.activity.getString(R.string.for_you_reward)).performClick()
    private fun swipe() = compose.onNodeWithTag("swipe-deck").performTouchInput { swipeRight() }
    private fun reward(state: DeckReward) = compose.waitUntil(15_000) {
        vm.viewState.value.reward == state && !vm.request.status.busy
    }

    private fun verifyRequest(method: String, path: String): mockwebserver3.RecordedRequest {
        val request = requireNotNull(server.takeRequest(3, TimeUnit.SECONDS))
        assertEquals(method, request.method)
        assertEquals("/api/$path", request.url.encodedPath)
        return request
    }

    @Test
    fun decliningEveryTrainingCardDoesNotReopenTraining() = withDeck {
        val intro = CatalogDto(
            emptyList(),
            recommendations = RecommendationSummary("NEEDS_SELECTION", 0, onboarding = true),
            sections = listOf(CatalogSection("FOR_YOU", "NEEDS_SELECTION", 0)),
        )
        val catalog = stack.json.encodeToString(intro)
        server.enqueue(MockResponse.Builder().body(catalog).build())
        cards(1L..10L)
        render()
        card(1)
        verifyRequest("GET", "films/catalog")
        assertEquals("true", verifyRequest("GET", "films/recommendations/deck").url.queryParameter("open"))
        for (id in 1L..10L) {
            card(id)
            compose.onNodeWithText("Знакомство · $id из 10").assertIsDisplayed()
            reply()
            compose.onNodeWithTag("swipe-deck").performTouchInput { swipeLeft() }
            compose.waitUntil(10_000) { vm.viewState.value.sessionDecisions == id.toInt() }
            verifyRequest("PUT", "films/library/$id")
        }
        compose.waitUntil(10_000) { exits == 1 }
        assertEquals(12, server.requestCount)
        assertTrue(vm.viewState.value.completed)
        assertEquals(0, videos)
    }

    @Test
    fun resumedSeriesTrainingFinishesBeforeOfferingRewardOnHome() = withDeck(ContentType.SERIES) {
        val intro = CatalogDto(
            emptyList(),
            recommendations = RecommendationSummary("READY", 1, onboarding = true),
            sections = listOf(CatalogSection("FOR_YOU", "READY", 1)),
        )
        server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(intro)).build())
        cards(10L..10L)
        render()
        card(10)
        assertTrue(vm.viewState.value.training)
        reply()
        catalog(0, reward = true)
        swipe()
        compose.waitUntil(10_000) { exits == 1 }
        val state = vm.viewState.value
        assertTrue(state.completed)
        assertNull(state.reward)
        assertEquals(0, videos)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun liveTrainingReturnsHomeWithoutInterstitial() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("liveTraining") == "true")
        check(BuildConfig.API_BASE_URL == "http://127.0.0.1:8081/api/")
        val activity = compose.activity
        val network = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val api = network.retrofit.create(ProfileApi::class.java)
        val account = AccountSession(activity, api, UUID.randomUUID().toString())
        val repo = SectionRepository(account, network)
        val store = ContentTypeDataStore(activity, account)
        val guest = runBlocking {
            network.retrofit.create(com.example.film_app_mobile.core.network.api.AuthApi::class.java).start()
        }
        try {
            runBlocking {
                account.start(guest)
                store.select(ContentType.FILM)
            }
            vm = DeckViewModel(repo, ProfileRepository(account, api), store)
            render()
            compose.waitUntil(15_000) { vm.viewState.value.training }
            assertEquals(10, vm.viewState.value.cards.size)
            for (number in 1..10) {
                compose.onNodeWithText("Знакомство · $number из 10").assertIsDisplayed()
                compose.onNodeWithTag("swipe-deck").performTouchInput { swipeLeft() }
                compose.waitUntil(15_000) { vm.viewState.value.sessionDecisions == number && !vm.request.status.busy }
            }
            compose.waitUntil(5_000) { exits == 1 }
            compose.onAllNodes(isDialog()).assertCountEquals(0)
            assertEquals(0, videos)
            assertTrue(vm.viewState.value.completed)
            val catalog = runBlocking { repo.catalog(ContentType.FILM) }
            assertEquals("NEEDS_SELECTION", catalog.recommendations?.deckState)
            assertEquals(false, catalog.recommendations?.rewardAvailable)
        } finally {
            compose.runOnUiThread { activity.setContent {} }
            runBlocking {
                api.delete(account.auth, mapOf("confirmed" to true))
                account.endSession()
            }
        }
    }

    @Test
    fun sixteenthCardIsExtraAndTwentyDecisionsLeadStraightHome() = withDeck {
        catalog(20)
        cards(1L..20L)
        render()
        card(1)
        verifyRequest("GET", "films/catalog")
        val page = verifyRequest("GET", "films/recommendations/deck")
        assertEquals("25", page.url.queryParameter("limit"))
        for (film in 1L..20L) {
            if (film == 16L) {
                compose.onNodeWithTag("swipe-ad").assertIsDisplayed().performTouchInput { swipeLeft() }
                compose.onNodeWithTag("swipe-ad").assertDoesNotExist()
                assertEquals(15, vm.viewState.value.sessionDecisions)
                assertEquals(5L, vm.viewState.value.personalRemaining)
            }
            card(film)
            reply()
            swipe()
            compose.waitUntil(10_000) { !vm.request.status.busy && vm.viewState.value.sessionDecisions == film.toInt() }
            verifyRequest("PUT", "films/library/$film")
        }
        compose.waitUntil(5_000) { exits == 1 }
        compose.onAllNodes(isDialog()).assertCountEquals(0)
        assertEquals(0, videos)
        assertEquals(22, server.requestCount)
        assertTrue(vm.viewState.value.completed)
        assertNull(vm.viewState.value.reward)
    }

    @Test
    fun seriesSkipFailureAndRetriesKeepTheSameCredit() = withDeck(ContentType.SERIES) {
        val id = UUID.randomUUID().toString()
        catalog(0, reward = true)
        render(fromHome = true) {
            when (videos) {
                1 -> RewardVideoResult.Skipped
                2 -> RewardVideoResult.Unavailable
                3 -> RewardVideoResult.Earned(id)
                else -> error("Duplicate video")
            }
        }
        reward(DeckReward.SKIPPED)
        watch()
        reward(DeckReward.UNAVAILABLE)
        verifyRequest("GET", "series/catalog")
        assertEquals(1, server.requestCount)
        reply(500)
        watch()
        reward(DeckReward.SAVING)
        val first = verifyRequest("POST", "series/recommendations/deck/reward").body!!.utf8()
        assertTrue(first.contains(id))
        reply()
        reply(500)
        compose.onNodeWithText(compose.activity.getString(R.string.retry)).performClick()
        reward(DeckReward.REFILLING)
        val second = verifyRequest("POST", "series/recommendations/deck/reward").body!!.utf8()
        assertEquals(first, second)
        verifyRequest("GET", "series/catalog")
        catalog(1)
        cards(42L..42L)
        compose.onNodeWithText(compose.activity.getString(R.string.retry)).performClick()
        card(42)
        verifyRequest("GET", "series/catalog")
        verifyRequest("GET", "series/recommendations/deck")
        assertEquals(3, videos)
    }

    @Test
    fun rejectedLastDecisionKeepsTheCardAndDoesNotStartAds() = withDeck {
        catalog(1)
        cards(20L..20L)
        render()
        card(20)
        reply(500)
        swipe()
        compose.waitUntil(10_000) { vm.request.status.error != null }
        compose.waitForIdle()
        card(20)
        assertEquals(0, vm.viewState.value.sessionDecisions)
        assertEquals(1L, vm.viewState.value.personalRemaining)
        assertNull(vm.viewState.value.reward)
        assertEquals(3, server.requestCount)
        reply()
        swipe()
        compose.waitUntil(5_000) { exits == 1 }
        compose.runOnIdle {
            assertEquals(1, exits)
            assertEquals(0, videos)
        }
    }

    @Test
    fun exhaustedPageTakesPriorityOverStaleCatalog() = withDeck {
        catalog(1)
        val page = FilmPageDto(emptyList(), state = "EXHAUSTED", rewardAvailable = true)
        server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(page)).build())
        render()
        compose.waitUntil(5_000) { exits == 1 }
        compose.onAllNodes(isDialog()).assertCountEquals(0)
        assertEquals(0, videos)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun premiumContinuesUntilNoCandidatesRemain() = withDeck(premium = true) {
        catalog(1)
        cards(1L..1L)
        render()
        card(1)
        reply()
        catalog(1)
        cards(2L..2L)
        swipe()
        card(2)
        reply()
        catalog(0)
        swipe()
        compose.waitUntil(10_000) { exits == 1 }
        assertEquals(0, videos)
    }

    @Test
    fun overlappingPageDoesNotRestoreDecisions() = withDeck {
        catalog(5)
        cards(1L..3L, "cursor")
        cards(1L..5L, delay = 1500)
        render()
        card(1)
        reply()
        swipe()
        card(2)
        compose.waitUntil(10_000) { vm.viewState.value.cursor == null }
        assertEquals(listOf(2L, 3L, 4L, 5L), vm.viewState.value.cards.map { it.id })
        assertEquals(4L, vm.viewState.value.personalRemaining)
    }

    @Test
    fun yandexDemoRewardContinuesAfterVideoCloses() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("rewardDemo") == "true")
        assertEquals("demo-rewarded-yandex", BuildConfig.REWARDED_ID)
        withDeck {
            catalog(0, reward = true)
            reply()
            catalog(1)
            cards(21L..21L)
            render(fromHome = true, play = ::playDeckReward)
            compose.waitForIdle()
            compose.waitUntil(100_000) {
                val state = vm.viewState.value
                state.reward?.canWatch == true || state.cards.firstOrNull()?.id == 21L
            }
            assertNull(vm.viewState.value.reward)
            card(21)
            assertEquals(1, videos)
            assertEquals(4, server.requestCount)
        }
    }
}
