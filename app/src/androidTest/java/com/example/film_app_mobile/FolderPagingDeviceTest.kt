package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.folder.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FolderPagingDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun movingFilmOnSecondPageKeepsScrollAndLoadedPages() {
        MockWebServer().use { server ->
            server.start()
            val activity = compose.activity
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val account = AccountSession(activity, stack.retrofit.create(ProfileApi::class.java), UUID.randomUUID().toString())
            fun enqueue(ids: LongRange, next: String?) {
                val cards = ids.map { FilmDto(it, "Film $it", "", null, null, null, emptyList(), null, emptyList()) }
                server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(FilmPageDto(cards, next))).build())
            }
            try {
                runBlocking { account.start(SessionDto("fixture", ProfileDto(1, "fixture", false, true, false, 0))) }
                val vm = FolderViewModel(SectionRepository(account, stack), ContentTypeDataStore(activity, account))
                enqueue(1L..10L, "second")
                enqueue(11L..20L, null)
                compose.runOnUiThread {
                    activity.setContent { AppTheme { FolderRoute(LibraryFolder.WILL_WATCH, {}, vm) } }
                }
                compose.waitUntil(10000) { vm.viewState.value.cards.size >= 10 }
                val list = compose.onNode(hasScrollToIndexAction())
                list.performScrollToIndex(9)
                compose.waitUntil(10000) { vm.viewState.value.cards.size == 20 && !vm.request.status.busy }
                list.performScrollToIndex(13)
                compose.onNodeWithText("Film 14").assertIsDisplayed()
                server.enqueue(MockResponse.Builder().code(204).build())
                compose.runOnIdle { vm.choose(ContentType.FILM, "WILL_WATCH", 14, "WATCHED") }
                compose.waitUntil(5000) { vm.viewState.value.cards.size == 19 && !vm.request.status.busy }
                compose.onNodeWithText("Film 15").assertIsDisplayed()
                assertEquals(3, server.requestCount)
            } finally {
                runBlocking { account.endSession() }
            }
        }
    }

    @Test
    fun nearEndRetriesSameCursorAndResetsFilters() {
        MockWebServer().use { server ->
            server.start()
            val activity = compose.activity
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val account =
                AccountSession(
                    activity,
                    stack.retrofit.create(ProfileApi::class.java),
                    UUID.randomUUID().toString(),
                )
            val vm =
                FolderViewModel(SectionRepository(account, stack), ContentTypeDataStore(activity, account))
            fun page(id: Long, next: String?) {
                val film =
                    FilmDto(
                        id,
                        "Film " + id,
                        "",
                        null,
                        null,
                        null,
                        emptyList(),
                        null,
                        listOf(if (id == 1L) "драма" else "комедия"),
                    )
                server.enqueue(
                    MockResponse.Builder()
                        .body(stack.json.encodeToString(FilmPageDto(listOf(film), next)))
                        .build()
                )
            }
            try {
                runBlocking {
                    account.start(
                        SessionDto("fixture", ProfileDto(1, "fixture", false, true, false, 0))
                    )
                }
                val cursor = "opaque+/?"
                page(1, cursor)
                server.enqueue(MockResponse.Builder().code(503).build())
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme { FolderRoute(LibraryFolder.WILL_WATCH, {}, vm) }
                    }
                }
                compose.waitUntil(12000) { vm.viewState.value.pageError != null }
                val first = server.takeRequest().url
                assertNull(first.queryParameter("genre"))
                assertEquals("ADDED_DESC", first.queryParameter("sort"))
                assertEquals(cursor, server.takeRequest().url.queryParameter("cursor"))
                page(2, null)
                compose
                    .onNodeWithText(activity.getString(R.string.retry))
                    .performScrollTo()
                    .performClick()
                compose.waitUntil(10000) { vm.viewState.value.cards.size == 2 }
                assertEquals(cursor, server.takeRequest().url.queryParameter("cursor"))
                page(3, null)
                compose.onNodeWithContentDescription(activity.getString(R.string.filter_genre_cd)).performClick()
                compose.onNodeWithText("Комедия").performClick()
                compose.waitUntil(10000) { vm.viewState.value.cards.singleOrNull()?.id == 3L }
                val filtered = server.takeRequest().url
                assertEquals(first.encodedPath, filtered.encodedPath)
                assertEquals("WILL_WATCH", filtered.queryParameter("status"))
                assertEquals("комедия", filtered.queryParameter("genre"))
                assertEquals("ADDED_DESC", filtered.queryParameter("sort"))
                assertNull(filtered.queryParameter("cursor"))
                compose.waitUntil(10000) { !vm.request.status.busy }
                compose.onNodeWithText("Film 1").assertDoesNotExist()
                assertEquals(4, server.requestCount)
                val film = vm.viewState.value.cards.single()
                server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(film)).build())
                val type = vm.viewState.value.contentType!!
                compose.runOnIdle { vm.details(type, film.id) }
                compose.waitUntil(10000) { vm.viewState.value.detail != null && !vm.request.status.busy }
                server.enqueue(MockResponse.Builder().code(204).build())
                compose.runOnIdle { vm.choose(type, "WILL_WATCH", film.id, "WATCHED") }
                compose.waitUntil(10000) { vm.viewState.value.detailStatus == "WATCHED" && !vm.request.status.busy }
                assertEquals(6, server.requestCount)
                assertEquals("комедия", vm.viewState.value.genre)
                compose.onNodeWithText(activity.getString(R.string.watched)).assertIsDisplayed()
                compose.runOnUiThread { activity.setContent {} }
                compose.waitForIdle()
                runBlocking { ContentTypeDataStore(activity, account).select(ContentType.SERIES) }
                compose.waitUntil(5000) { vm.viewState.value.contentType == ContentType.SERIES }
                server.enqueue(MockResponse.Builder().body("""{"items":[],"nextCursor":null}""").build())
                compose.runOnUiThread {
                    activity.setContent { AppTheme { FolderRoute(LibraryFolder.WONT_WATCH, {}, vm) } }
                }
                compose.waitUntil(5000) { vm.viewState.value.status == "WONT_WATCH" && !vm.request.status.busy }
                compose.onNodeWithText(activity.getString(R.string.archive_series_hint)).assertIsDisplayed()
            } finally {
                runBlocking { account.endSession() }
            }
        }
    }
}
