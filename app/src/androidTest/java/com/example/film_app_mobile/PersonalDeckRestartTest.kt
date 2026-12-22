package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.deck.*
import com.example.film_app_mobile.feature.deck.state.DeckReward
import com.example.film_app_mobile.feature.home.components.SectionsForYou
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*

/** Run prepare and restore in separate instrumentation processes with the same unique run ID. */
class PersonalDeckRestartTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun restartPreservesRewardOffer() {
        val args = InstrumentationRegistry.getArguments()
        val runId = args.getString("livePersonalRun")
        Assume.assumeTrue(
            runId != null && BuildConfig.API_BASE_URL.startsWith("http://127.0.0.1:8081/")
        )
        val app = compose.activity
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val api = stack.retrofit.create(ProfileApi::class.java)
        val account = AccountSession(app, api, "-personal-test-$runId")
        val repo = SectionRepository(account, stack)
        val selection = ContentTypeDataStore(app, account)
        val type = runBlocking { selection.selection.first() }
        val other = ContentType.entries.first { it != type }
        suspend fun section(t: ContentType) = repo.catalog(t).sections.first { it.key == "FOR_YOU" }
        suspend fun cleanup() {
            try {
                api.delete(account.auth, mapOf("confirmed" to true))
            } finally {
                account.endSession()
            }
        }
        if (args.getString("phase") == "prepare") {
            runBlocking {
                check(!account.signedIn)
                account.start(stack.retrofit.create(AuthApi::class.java).start())
                try {
                    // Начинаем с короткой учебной порции, чтобы в небольшом dev-каталоге
                    // остались кандидаты для награды после перезапуска.
                    val training = repo.page(
                        type = type,
                        path = repo.deckPath(DeckSource.Personal),
                        status = null,
                        cursor = null,
                        open = true,
                    )
                    Assert.assertTrue(training.onboarding)
                    repo.decide(type, training.items.first().id, "WILL_WATCH")
                    val initial = section(type)
                    Assert.assertEquals("READY", initial.state)
                    Assert.assertNull(initial.nextRefreshAt)
                    training.items.drop(1).forEach {
                        repo.decide(type, it.id, "WONT_WATCH")
                    }
                    Assert.assertEquals("EXHAUSTED", section(type).state)
                    Assert.assertNull(section(type).nextRefreshAt)
                    Assert.assertTrue(repo.catalog(type).recommendations?.rewardAvailable == true)
                } catch (error: Throwable) {
                    cleanup()
                    throw error
                }
            }
        } else {
            try {
                val catalog = runBlocking {
                    account.restore()
                    Assert.assertNull(section(other).nextRefreshAt)
                    repo.catalog(type)
                }
                val personal = catalog.sections.first { it.key == "FOR_YOU" }
                Assert.assertTrue(catalog.recommendations?.rewardAvailable == true)
                Assert.assertNull(personal.nextRefreshAt)
                val vm = DeckViewModel(repo, ProfileRepository(account, api), selection)
                val startReward = mutableStateOf(false)
                compose.runOnUiThread {
                    app.setContent {
                        AppTheme {
                            if (startReward.value) {
                                DeckRoute(
                                    deck = DeckSource.Personal,
                                    back = { Assert.fail("Unexpected back") },
                                    viewModel = vm,
                                    adsEnabled = true,
                                    startReward = true,
                                )
                            } else {
                                SectionsForYou(
                                    posters = emptyList(),
                                    section = personal,
                                    open = { Assert.fail("Expected video before next batch") },
                                    type = type,
                                    rewardAvailable = catalog.recommendations?.rewardAvailable == true,
                                    reward = { startReward.value = true },
                                )
                            }
                        }
                    }
                }
                compose.waitUntil(15000) {
                    compose
                        .onAllNodesWithText(app.getString(R.string.for_you_reward))
                        .fetchSemanticsNodes()
                        .isNotEmpty()
                }
                if (args.getString("rewardDemo") == "true") {
                    Assert.assertEquals("demo-rewarded-yandex", BuildConfig.REWARDED_ID)
                    compose.onNodeWithText(app.getString(R.string.for_you_reward)).performClick()
                    compose.waitUntil(240_000) {
                        val state = vm.viewState.value
                        state.cards.isNotEmpty() || state.request.error != null ||
                            state.reward == DeckReward.UNAVAILABLE || state.reward == DeckReward.SKIPPED
                    }
                    val cards = vm.viewState.value.cards
                    Assert.assertTrue(cards.isNotEmpty())
                    compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
                    runBlocking {
                        val current = section(type)
                        Assert.assertEquals("READY", current.state)
                        Assert.assertEquals(cards.size.toLong(), current.availableCount)
                        Assert.assertNull(current.nextRefreshAt)
                    }
                }
            } finally {
                runBlocking { cleanup() }
            }
        }
    }
}
