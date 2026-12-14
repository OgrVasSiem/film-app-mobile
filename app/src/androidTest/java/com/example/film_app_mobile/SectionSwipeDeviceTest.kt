package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.deck.*
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class SectionSwipeDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun swipeUndoAndCrossDeckFiltering() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveCatalog") == "true")
        val app = compose.activity
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val api = stack.retrofit.create(ProfileApi::class.java)
        val account = AccountSession(app, api, UUID.randomUUID().toString())
        val temporary = runBlocking { stack.retrofit.create(AuthApi::class.java).start() }
        val contentStore = com.example.film_app_mobile.core.dataStore.ContentTypeDataStore(app, account)
        val previousType = runBlocking { contentStore.selection.first() }
        try {
            runBlocking {
                account.start(temporary)
                contentStore.select(ContentType.FILM)
            }
            val repo = SectionRepository(account, stack)
            val vm = DeckViewModel(repo, ProfileRepository(account, api), contentStore, com.example.film_app_mobile.core.dataStore.RatingPromptDataStore(app))
            val deck = runBlocking {
                val pack =
                    repo.catalog(ContentType.FILM).packs.first {
                        !it.locked && it.availableCount > 0
                    }
                DeckSource.Editorial(pack.id)
            }
            var returnedHome = false
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    AppTheme { DeckRoute(deck, {}, vm, home = { returnedHome = true }) }
                }
            }
            compose.waitUntil(15000) {
                vm.viewState.value.cards.isNotEmpty() && !vm.request.status.busy
            }
            val id = vm.viewState.value.cards.first().id
            compose.onNodeWithTag("swipe-deck").performTouchInput { swipeRight() }
            compose.waitUntil(15000) { vm.viewState.value.undo == id && !vm.request.status.busy }
            runBlocking {
                assertTrue(
                    repo.overview(ContentType.FILM).sections.getValue("WILL_WATCH").items.any {
                        it.id == id
                    }
                )
                val catalog = repo.catalog(ContentType.FILM)
                for (section in
                    catalog.sections.filter {
                        it.key in Period.entries.map { period -> period.name } &&
                            it.state == "READY"
                    }) {
                    var page = repo.page(ContentType.FILM, "decks/" + section.key, null, null)
                    while (page.nextCursor != null) page =
                        repo.page(ContentType.FILM, "decks/" + section.key, null, page.nextCursor)
                    assertFalse(page.items.any { it.id == id })
                }
            }
            compose.onNodeWithText(app.getString(R.string.undo_choice)).assertDoesNotExist()
            val watched = vm.viewState.value.cards.first().id
            compose.onNodeWithTag("swipe-deck").performTouchInput {
                down(center)
                moveBy(androidx.compose.ui.geometry.Offset(12.dp.toPx(), 2.dp.toPx()))
                repeat(8) { moveBy(androidx.compose.ui.geometry.Offset(5.dp.toPx(), 6.dp.toPx())) }
                up()
            }
            compose.waitUntil(15000) {
                vm.viewState.value.undo == watched && !vm.request.status.busy
            }
            assertTrue(
                runBlocking {
                    repo.overview(ContentType.FILM).sections.getValue("WATCHED").items.any {
                        it.id == watched
                    }
                }
            )
            while (!vm.viewState.value.completed) {
                compose.waitUntil(15000) {
                    !vm.request.status.busy &&
                        (vm.viewState.value.completed || vm.viewState.value.cards.isNotEmpty())
                }
                if (vm.viewState.value.completed) break
                val next = vm.viewState.value.cards.first().id
                compose.runOnIdle { vm.choose(ContentType.FILM, deck, next, "WONT_WATCH") }
                compose.waitUntil(15000) {
                    vm.viewState.value.undo == next && !vm.request.status.busy
                }
            }
            compose.onNodeWithTag("swipe-deck").assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.finished_pack)).assertDoesNotExist()
            compose.runOnIdle { assertTrue(returnedHome) }
        } finally {
            runBlocking { contentStore.select(previousType) }
            runBlocking { api.delete("Bearer " + temporary.token, mapOf("confirmed" to true)) }
            runBlocking { account.endSession() }
        }
    }
}
