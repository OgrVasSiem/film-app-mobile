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
                compose.onNodeWithTag("onboarding-carousel", useUnmergedTree = true)
                    .performTouchInput { swipeLeft() }
                compose.waitUntil(5000) { vm.state.value.wrong }
                assertEquals(0, vm.state.value.step)
                compose.onNodeWithText(activity.getString(R.string.onboarding_step1_title)).performClick()
                compose.waitUntil(5000) { vm.state.value.step == 1 }
                for ((step, label) in listOf(R.string.wont_watch, R.string.watched).withIndex()) {
                    compose.onNodeWithContentDescription(activity.getString(label)).assertIsDisplayed().performClick()
                    compose.waitUntil(5000) { vm.state.value.step == step + 2 }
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
    fun swipeAndUndoRestoresTheSameFilm() = checkUndo(cardCount = 6)

    @Test
    fun undoFinalCardCancelsCompletion() = checkUndo(cardCount = 1)

    private fun checkUndo(cardCount: Int) {
        var exits = 0
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val api = stack.retrofit.create(ProfileApi::class.java)
            val account = AccountSession(activity, api, UUID.randomUUID().toString())
            val store = ContentTypeDataStore(activity, account)
            val deck = DeckSource.Periodic(Period.DAY)
            try {
                runBlocking {
                    account.start(SessionDto("fixture", ProfileDto(1, "fixture", true, false, true, 0)))
                    store.select(ContentType.FILM)
                }
                val films = (1L..cardCount.toLong()).map {
                    FilmDto(it, "Film $it", "", null, null, null, emptyList(), null, emptyList())
                }
                val page = stack.json.encodeToString(FilmPageDto(films, null))
                server.enqueue(MockResponse.Builder().body("""{"packs":[]}""").build())
                server.enqueue(MockResponse.Builder().body(page).build())
                repeat(2) { server.enqueue(MockResponse.Builder().code(204).build()) }
                server.enqueue(MockResponse.Builder().body(page).build())
                val vm = DeckViewModel(
                    SectionRepository(account, stack), ProfileRepository(account, api), store,
                )
                compose.runOnUiThread {
                    activity.setContent { AppTheme { DeckRoute(deck, {}, vm, home = { exits++ }) } }
                }
                compose.waitUntil(10000) { vm.viewState.value.cards.size == cardCount && !vm.request.status.busy }
                val order = vm.viewState.value.cards.map { it.id }
                compose.onNodeWithTag("swipe-deck").performTouchInput { swipeRight() }
                compose.waitUntil(5000) { vm.viewState.value.sessionDecisions == 1 && !vm.request.status.busy }
                val label = activity.getString(R.string.deck_undo_vote)
                if (cardCount == 1) {
                    compose.onNodeWithText(activity.getString(R.string.finished_today_title)).assertIsDisplayed()
                    compose.onNodeWithText(label).performClick()
                } else {
                    compose.onNodeWithContentDescription(label).performClick()
                }
                compose.waitUntil(5000) { vm.viewState.value.sessionDecisions == 0 && !vm.request.status.busy }
                assertEquals(order, vm.viewState.value.cards.map { it.id })
                assertNull(vm.viewState.value.undo)
                assertFalse(vm.viewState.value.completed)
                assertEquals(0, exits)
                compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
                repeat(2) { server.takeRequest() }
                for (method in listOf("PUT", "DELETE")) {
                    val request = server.takeRequest()
                    assertEquals(method, request.method)
                    assertEquals("/api/films/library/" + order.first(), request.url.encodedPath)
                }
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
                        val vm = DeckViewModel(SectionRepository(account, stack), ProfileRepository(account, api), store)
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
                                compose.runOnIdle {
                                    vm.choose(type, deck, vm.viewState.value.cards.first().id, "WONT_WATCH")
                                }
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
    fun tutorialDeckOpensOnEntryForBothContentTypes() {
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val api = stack.retrofit.create(ProfileApi::class.java)
            val session = AccountSession(activity, api, UUID.randomUUID().toString())
            val store = ContentTypeDataStore(activity, session)
            try {
                runBlocking { session.start(SessionDto("fixture", ProfileDto(1, "fixture", false, true, false, 0))) }
                for (type in ContentType.entries) {
                    runBlocking { store.select(type) }
                    val vm = DeckViewModel(
                        SectionRepository(session, stack), ProfileRepository(session, api), store,
                    )
                    val section = CatalogSection("FOR_YOU", "NEEDS_SELECTION", 0)
                    val first = FilmDto(1, "Первый выбор", "", null, 2025, null, emptyList(), null, emptyList())
                    server.enqueue(
                        MockResponse.Builder().body(
                            stack.json.encodeToString(CatalogDto(emptyList(), sections = listOf(section)))
                        ).build()
                    )
                    server.enqueue(
                        MockResponse.Builder().body(
                            stack.json.encodeToString(FilmPageDto(listOf(first), null, "READY", onboarding = true))
                        ).build()
                    )
                    compose.runOnUiThread {
                        activity.setContent {
                            AppTheme { DeckRoute(DeckSource.Personal, {}, vm) }
                        }
                    }
                    // NEEDS_SELECTION: учебная колода создаётся сразу (open=true), без промежуточного экрана.
                    compose.waitUntil(10000) { vm.viewState.value.cards.isNotEmpty() && !vm.request.status.busy }
                    assertEquals("/api/${type.apiKey}/catalog", server.takeRequest().url.encodedPath)
                    val page = server.takeRequest()
                    assertEquals("/api/${type.apiKey}/recommendations/deck", page.url.encodedPath)
                    assertEquals("true", page.url.queryParameter("open"))
                    assertEquals("10", page.url.queryParameter("limit"))
                    assertNull(page.url.queryParameter("cursor"))
                    assertEquals("Первый выбор", vm.viewState.value.cards.single().title)
                    compose.onNodeWithTag("for-you-intro").assertDoesNotExist()
                    compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
                    compose.runOnUiThread { activity.setContent {} }
                    compose.waitForIdle()
                }
            } finally {
                runBlocking { session.endSession() }
            }
        }
    }

    @Test
    fun homeTileUsesRewardAvailabilityAndIgnoresLegacyDeadline() {
        val activity = compose.activity
        val section =
            mutableStateOf(
                com.example.film_app_mobile.core.models.CatalogSection(
                    "FOR_YOU",
                    "EXHAUSTED",
                    0,
                    (Clock.System.now() + 240.seconds).toString(),
                )
            )
        val rewardAvailable = mutableStateOf(true)
        var rewards = 0
        var opens = 0
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    SectionsForYou(
                        emptyList(),
                        section.value,
                        { opens++ },
                        rewardAvailable = rewardAvailable.value,
                        reward = { rewards++ },
                    )
                }
            }
        }
        compose.onNodeWithText("Новая подборка через", substring = true).assertDoesNotExist()
        compose.onNodeWithText(activity.getString(R.string.for_you_reward)).assertIsDisplayed()
        compose.runOnIdle { section.value = com.example.film_app_mobile.core.models.CatalogSection("FOR_YOU", "READY", 17) }
        compose
            .onNodeWithText("Осталось 17 фильмов")
            .assertIsDisplayed()
        compose.onNodeWithText("Новая подборка через", substring = true).assertDoesNotExist()
        compose.runOnIdle { section.value = com.example.film_app_mobile.core.models.CatalogSection("FOR_YOU", "READY", 0) }
        compose.onNodeWithText(activity.getString(R.string.for_you_label)).assertDoesNotExist()
        compose.runOnIdle { section.value = com.example.film_app_mobile.core.models.CatalogSection("FOR_YOU", "NEEDS_SELECTION", 0) }
        compose.onNodeWithText(activity.getString(R.string.for_you_start)).assertIsDisplayed()
        // Исчерпанная колода без таймера: плитка предлагает rewarded за новую подборку.
        compose.runOnIdle { section.value = com.example.film_app_mobile.core.models.CatalogSection("FOR_YOU", "EXHAUSTED", 0) }
        compose.onNodeWithText(activity.getString(R.string.for_you_reward_hint)).assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.for_you_reward)).assertIsDisplayed()
        // Тап по исчерпанной плитке запускает рекламу, а не открывает экран свайпов.
        compose.onNodeWithText(activity.getString(R.string.for_you_reward)).performClick()
        compose.runOnIdle {
            assertEquals(1, rewards)
            assertEquals(0, opens)
        }
        compose.onNodeWithText(activity.getString(R.string.personal_empty)).assertDoesNotExist()
        compose.onNodeWithText("Новая подборка через", substring = true).assertDoesNotExist()
        // Без rewardAvailable (полное исчерпание/premium) плитка скрыта.
        compose.runOnIdle { rewardAvailable.value = false }
        compose.onNodeWithText(activity.getString(R.string.for_you_label)).assertDoesNotExist()
    }

    @Test
    fun premiumNeverOffersRewardOrCountdown() {
        val section = com.example.film_app_mobile.core.models.CatalogSection(
            "FOR_YOU", "EXHAUSTED", 0, (Clock.System.now() + 2.seconds).toString()
        )
        compose.runOnUiThread {
            compose.activity.setContent {
                AppTheme {
                    SectionsForYou(emptyList(), section, {}, premium = true, rewardAvailable = true)
                }
            }
        }
        compose.onNodeWithText("Новая подборка через", substring = true).assertDoesNotExist()
        compose.onNodeWithText(compose.activity.getString(R.string.for_you_reward)).assertDoesNotExist()
    }

    @Test
    fun finalPersonalDecisionExitsToHome() {
        var exits = 0
        var backs = 0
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
            fun catalog(count: Long) =
                reply(
                    stack.json.encodeToString(
                        CatalogDto(
                            emptyList(),
                            recommendations =
                                if (count > 0) null
                                else RecommendationSummary("EXHAUSTED", 0, rewardAvailable = true),
                            sections =
                                listOf(
                                    CatalogSection(
                                        "FOR_YOU",
                                        if (count > 0) "READY" else "EXHAUSTED",
                                        count,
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
                                { backs++ },
                                vm,
                                home = { exits++ },
                                adsEnabled = true,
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
                compose.onNodeWithTag("swipe-deck").performTouchInput { swipeRight() }
                compose.waitUntil(12000) { exits == 1 }
                compose.onAllNodes(isDialog()).assertCountEquals(0)
                assertEquals(0, backs)
            } finally {
                runBlocking { session.endSession() }
            }
        }
    }
}
