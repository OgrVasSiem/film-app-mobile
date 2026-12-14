package com.example.film_app_mobile

import androidx.activity.compose.setContent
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
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*

/** Run prepare and restore in separate instrumentation processes with the same unique run ID. */
class PersonalDeckRestartTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun restartAfterOneMinute() {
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
        val fixture = File(app.noBackupFilesDir, "personal-deadline-$runId")
        suspend fun section(t: ContentType) = repo.catalog(t).sections.first { it.key == "FOR_YOU" }
        suspend fun cleanup() {
            try {
                api.delete(account.auth, mapOf("confirmed" to true))
            } finally {
                account.endSession()
                fixture.delete()
            }
        }
        if (args.getString("phase") == "prepare") {
            runBlocking {
                check(!account.signedIn)
                account.start(stack.retrofit.create(AuthApi::class.java).start())
                try {
                    val pack =
                        repo.catalog(type).packs.first { !it.locked && it.availableCount > 0 }
                    val seed =
                        repo
                            .page(type, repo.deckPath(DeckSource.Editorial(pack.id)), null, null)
                            .items
                            .first()
                    repo.decide(type, seed.id, "WILL_WATCH")
                    val initial = section(type)
                    Assert.assertEquals("READY", initial.state)
                    Assert.assertNull(initial.nextRefreshAt)
                    repeat(initial.availableCount.toInt()) {
                        val film =
                            repo
                                .page(type, repo.deckPath(DeckSource.Personal), null, null)
                                .items
                                .first()
                        repo.decide(type, film.id, "WONT_WATCH")
                    }
                    val deadline = section(type)
                    Assert.assertEquals("EXHAUSTED", deadline.state)
                    fixture.writeText(requireNotNull(deadline.nextRefreshAt))
                } catch (error: Throwable) {
                    cleanup()
                    throw error
                }
            }
        } else {
            try {
                runBlocking {
                    account.restore()
                    Assert.assertEquals(fixture.readText(), section(type).nextRefreshAt)
                    Assert.assertNull(section(other).nextRefreshAt)
                }
                val vm = DeckViewModel(repo, ProfileRepository(account, api), selection, com.example.film_app_mobile.core.dataStore.RatingPromptDataStore(app))
                compose.runOnUiThread {
                    app.setContent { AppTheme { DeckRoute(DeckSource.Personal, {}, vm) } }
                }
                compose.waitUntil(15000) {
                    compose
                        .onAllNodesWithText("Следующая подборка через", substring = true)
                        .fetchSemanticsNodes()
                        .isNotEmpty()
                }
                Assert.assertEquals(
                    fixture.readText(),
                    vm.viewState.value.personalSection?.nextRefreshAt,
                )
            } finally {
                runBlocking { cleanup() }
            }
        }
    }
}
