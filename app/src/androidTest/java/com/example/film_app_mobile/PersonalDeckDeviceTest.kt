package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Period
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.deck.*
import com.example.film_app_mobile.feature.home.components.SectionsForYou
import java.util.UUID
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PersonalDeckDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun tutorialDecisionsOnlyAdvanceTraining() {
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val account = AccountSession(activity, stack.retrofit.create(ProfileApi::class.java), UUID.randomUUID().toString())
            try {
                runBlocking { account.start(SessionDto("fixture", ProfileDto(1, "fixture", false, true, false, 0))) }
                val films = (1L..4L).map {
                    FilmDto(it, "Film $it", "", null, null, null, emptyList(), null, emptyList())
                }
                server.enqueue(MockResponse.Builder().body("""{"packs":[]}""").build())
                server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(FilmPageDto(films, null))).build())
                val vm = com.example.film_app_mobile.feature.onboarding.OnboardingViewModel(
                    SectionRepository(account, stack), ContentTypeDataStore(activity, account)
                )
                compose.waitUntil(5000) { vm.state.value.cards.size == 4 }
                var done = false
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme {
                            com.example.film_app_mobile.feature.onboarding.OnboardingRoute(vm) { done = true }
                        }
                    }
                }
                for ((step, label) in listOf(R.string.will_watch, R.string.wont_watch, R.string.watched).withIndex()) {
                    compose.onNodeWithContentDescription(activity.getString(label)).assertIsDisplayed().performClick()
                    compose.waitUntil(5000) { vm.state.value.step == step + 1 }
                }
                // Четвёртый шаг — свайп вверх («Решить позже») по карусели.
                compose.onNodeWithTag("onboarding-carousel", useUnmergedTree = true)
                    .performTouchInput { swipeUp() }
                compose.waitUntil(5000) { done }
                assertEquals(4, vm.state.value.step)
                assertEquals("GET", server.takeRequest().method)
                assertEquals("GET", server.takeRequest().method)
                assertNull(server.takeRequest(500, java.util.concurrent.TimeUnit.MILLISECONDS))
            } finally {
                runBlocking { account.endSession() }
            }
        }
    }

    @Test
    fun dailyTotalSurvivesPaginationAndResetsOnReopen() {
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val api = stack.retrofit.create(ProfileApi::class.java)
            val account = AccountSession(activity, api, UUID.randomUUID().toString())
            val store = ContentTypeDataStore(activity, account)
            val deck = DeckSource.Periodic(Period.DAY)
            fun page(ids: LongRange, cursor: String?) {
                val films = ids.map {
                    FilmDto(it, "Film $it", "", null, null, null, emptyList(), null, emptyList())
                }
                server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(FilmPageDto(films, cursor))).build())
            }
            try {
                runBlocking { account.start(SessionDto("fixture", ProfileDto(1, "fixture", true, false, true, 0))) }
                for (type in ContentType.entries) {
                    runBlocking { store.select(type) }
                    for (total in listOf(25L, 24L)) {
                        val section = CatalogSection("DAY", "READY", total)
                        val catalog = CatalogDto(emptyList(), sections = listOf(section))
                        server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(catalog)).build())
                        page(1L..10L, "next")
                        val vm = DeckViewModel(SectionRepository(account, stack), ProfileRepository(account, api), store, com.example.film_app_mobile.core.dataStore.RatingPromptDataStore(activity))
                        var backs = 0
                        var completions = 0
                        compose.runOnUiThread {
                            activity.setContent { AppTheme { DeckRoute(deck, { backs++ }, vm, home = { completions++ }, adsEnabled = true) } }
                        }
                        compose.waitUntil(10000) { vm.viewState.value.cards.size == 10 && !vm.request.status.busy }
                        compose.onNodeWithText("1 из $total").assertIsDisplayed()
                        if (total == 25L) {
                            for (id in 1L..19L) {
                                server.enqueue(MockResponse.Builder().code(204).build())
                                if (id == 7L) page(11L..20L, "last")
                                if (id == 17L) page(21L..25L, null)
                                compose.runOnIdle { vm.choose(type, deck, id, "WONT_WATCH") }
                                compose.waitUntil(5000) {
                                    val state = vm.viewState.value
                                    state.sessionDecisions.toLong() == id && !state.request.busy &&
                                        (state.cursor == null || state.cards.size > 3)
                                }
                                if (id == 9L || id == 19L) {
                                    compose.onNodeWithText((id + 1).toString() + " из 25").assertIsDisplayed()
                                }
                            }
                        }
                        compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
                        compose.runOnIdle {
                            assertEquals(1, backs)
                            assertEquals(0, completions)
                        }
                        compose.runOnUiThread { activity.setContent {} }
                        compose.waitForIdle()
                    }
                }
            } finally {
                runBlocking { account.endSession() }
            }
        }
    }

    @Test
    fun homeTileUsesOnlyCurrentSectionsDeadlineAndCount() {
        val activity = compose.activity
        val section =
            mutableStateOf(
                CatalogSection(
                    "FOR_YOU",
                    "EXHAUSTED",
                    0,
                    (Clock.System.now() + 240.seconds).toString(),
                )
            )
        compose.runOnUiThread {
            activity.setContent { AppTheme { SectionsForYou(emptyList(), section.value, {}) } }
        }
        compose.onNodeWithText("Следующая подборка через", substring = true).assertIsDisplayed()
        compose.runOnIdle { section.value = CatalogSection("FOR_YOU", "READY", 17) }
        compose
            .onNodeWithText(activity.getString(R.string.personal_remaining, 17))
            .assertIsDisplayed()
        compose.onNodeWithText("Следующая подборка через", substring = true).assertDoesNotExist()
        for (state in listOf("READY", "EXHAUSTED")) {
            compose.runOnIdle { section.value = CatalogSection("FOR_YOU", state, 0) }
            compose.onNodeWithText(activity.getString(R.string.home_evening)).assertDoesNotExist()
        }
        compose.runOnIdle { section.value = CatalogSection("FOR_YOU", "NEEDS_SELECTION", 0) }
        compose
            .onNodeWithText(activity.getString(R.string.recommendations_need_selection))
            .assertDoesNotExist()
        compose.onNodeWithText(activity.getString(R.string.home_evening)).assertDoesNotExist()
        compose.runOnIdle { section.value = CatalogSection("FOR_YOU", "EXHAUSTED", 0) }
        compose.onNodeWithText(activity.getString(R.string.personal_empty)).assertDoesNotExist()
        compose.onNodeWithText("Следующая подборка через", substring = true).assertDoesNotExist()
    }

    @Test
    fun premiumHidesCountdownAndDeadlineRefreshesWithoutAnotherGesture() {
        val section = mutableStateOf(
            CatalogSection("FOR_YOU", "EXHAUSTED", 0, (Clock.System.now() + 2.seconds).toString())
        )
        var refreshes = 0
        compose.runOnUiThread {
            compose.activity.setContent {
                AppTheme {
                    SectionsForYou(emptyList(), section.value, {}, premium = true)
                    com.example.film_app_mobile.components.CatalogDeadline(section.value.nextRefreshAt) {
                        refreshes++
                        section.value = CatalogSection("FOR_YOU", "READY", 8)
                    }
                }
            }
        }
        compose.onNodeWithText("Следующая подборка через", substring = true).assertDoesNotExist()
        compose.waitUntil(8000) { section.value.state == "READY" }
        compose.onNodeWithText(compose.activity.getString(R.string.personal_remaining, 8)).assertIsDisplayed()
        assertEquals(1, refreshes)
    }

    @Test
    fun finalPersonalDecisionTriggersExitOnce() {
        var exits = 0
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val api = stack.retrofit.create(ProfileApi::class.java)
            val session = AccountSession(activity, api, UUID.randomUUID().toString())
            runBlocking {
                session.start(
                    SessionDto("fixture", ProfileDto(1, "fixture", false, true, false, 0))
                )
            }
            fun reply(body: String, code: Int = 200) =
                server.enqueue(MockResponse.Builder().code(code).body(body).build())
            fun catalog(count: Long, end: String? = null) =
                reply(
                    stack.json.encodeToString(
                        CatalogDto(
                            emptyList(),
                            sections =
                                listOf(
                                    CatalogSection(
                                        "FOR_YOU",
                                        if (count > 0) "READY" else "EXHAUSTED",
                                        count,
                                        end,
                                    )
                                ),
                        )
                    )
                )
            fun page(id: Long, cursor: String? = null) =
                reply(
                    stack.json.encodeToString(
                        FilmPageDto(
                            listOf(
                                FilmDto(
                                    id,
                                    "Film $id",
                                    "",
                                    null,
                                    null,
                                    null,
                                    emptyList(),
                                    null,
                                    emptyList(),
                                )
                            ),
                            cursor,
                        )
                    )
                )
            val vm =
                DeckViewModel(
                    SectionRepository(session, stack),
                    ProfileRepository(session, api),
                    ContentTypeDataStore(activity, session),
                    com.example.film_app_mobile.core.dataStore.RatingPromptDataStore(activity),
                )
            fun awaitCard(id: Long) =
                compose.waitUntil(10000) {
                    vm.viewState.value.cards.firstOrNull()?.id == id && !vm.request.status.busy
                }
            try {
                catalog(2)
                page(99, "old+cursor")
                reply("""{"code":"DECK_CHANGED"}""", 409)
                page(1)
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme {
                            DeckRoute(
                                DeckSource.Personal,
                                {},
                                vm,
                                home = { exits++ },
                                // Demo interstitials load on real devices and block the exit
                                // callback; the ad path is covered by PackCompletionDeviceTest.
                                adsEnabled = false,
                            )
                        }
                    }
                }
                awaitCard(1)
                server.takeRequest() // Catalog
                assertNull(server.takeRequest().url.queryParameter("cursor"))
                assertEquals("old+cursor", server.takeRequest().url.queryParameter("cursor"))
                assertNull(server.takeRequest().url.queryParameter("cursor"))
                reply("")
                catalog(1)
                page(2)
                compose.onNodeWithTag("swipe-deck").performTouchInput { swipeRight() }
                awaitCard(2)
                reply("")
                catalog(0, (Clock.System.now() + 5.seconds).toString())
                compose.onNodeWithTag("swipe-deck").performTouchInput { swipeRight() }
                compose.waitUntil(12000) { exits == 1 }
                assertTrue(vm.viewState.value.completed)
                assertEquals(9, server.requestCount)
                compose
                    .onNodeWithText(activity.getString(R.string.finished_pack))
                    .assertDoesNotExist()
            } finally {
                runBlocking { session.endSession() }
            }
        }
    }
}
