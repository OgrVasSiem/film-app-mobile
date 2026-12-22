package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.feature.library.components.JointMatches
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.LibraryFolder
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.folder.FolderRoute
import com.example.film_app_mobile.feature.folder.FolderViewModel
import com.example.film_app_mobile.feature.library.LibraryRoute
import com.example.film_app_mobile.feature.library.LibraryViewModel
import com.example.film_app_mobile.core.models.Film
import java.util.UUID
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class JointFolderTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun card(id: Int, title: String, year: Int, genre: String) = """
        {"id":$id,"title":"$title","year":$year,"description":"","posterUrl":null,
        "director":null,"actors":[],"durationMinutes":95,"genres":["$genre"]}
    """

    private fun overview(matches: String, groups: String = "null") = MockResponse.Builder().body(
        """{"sections":{"WILL_WATCH":{"totalCount":1,"items":[${card(9, "Личное", 2001, "драма")}]}},
            "jointMatches":[$matches],"jointGroups":$groups}"""
    ).build()

    @Test
    fun previewLimitsCombinedGroupsAndOpensFromHeader() {
        val activity = compose.activity
        val films = (1..6).map {
            Film(it.toLong(), "Выбор $it", "", null, 2026, null, emptyList(), 90, emptyList())
        }
        val groups = mapOf(ContentType.FILM to films.take(2), ContentType.SERIES to films.drop(2))
        var opened = false
        compose.runOnUiThread {
            activity.setContent {
                AppTheme { JointMatches(groups) { opened = true } }
            }
        }
        compose.onNodeWithText("Все 6").assertIsDisplayed()
        compose.onNodeWithText("Смотреть больше").assertDoesNotExist()
        compose.onNodeWithText("Выбор 5").assertDoesNotExist()
        compose.onNodeWithText("Выбор 6").assertDoesNotExist()
        val arrow = compose.onNodeWithContentDescription(activity.getString(R.string.joint_open_folder))
        compose.onNodeWithText("Выбор 4").performScrollTo().assertIsDisplayed()
        arrow.assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun clearOnlySelectedTypeAfterConfirmationAndNoContent() {
        val activity = compose.activity
        val token = UUID.randomUUID().toString()
        val deletes = java.util.concurrent.CopyOnWriteArrayList<String>()
        val first = card(1, "Вместе", 2025, "драма")
        val groups = """[{"key":"pair","kind":"PAIR","names":["Саша"],"filmIds":[1]}]"""
        val cleared = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        MockWebServer().use { server ->
            server.dispatcher = object : mockwebserver3.Dispatcher() {
                override fun dispatch(request: mockwebserver3.RecordedRequest): MockResponse {
                    val path = request.url.encodedPath
                    val type = request.url.pathSegments[1]
                    if (request.headers["Authorization"] != "Bearer $token") {
                        return MockResponse.Builder().code(401).build()
                    }
                    if (request.method == "GET" && path == "/api/$type/library/overview") {
                        return if (type in cleared) overview("", "[]") else overview(first, groups)
                    }
                    if (request.method == "DELETE" && path == "/api/$type/library/joint-matches") {
                        deletes += path
                        when (deletes.size) {
                            1 -> return MockResponse.Builder().code(500).build()
                            2 -> return MockResponse.Builder().code(200).build()
                        }
                        cleared.add(type)
                        return MockResponse.Builder().code(204).build()
                    }
                    return MockResponse.Builder().code(404).build()
                }
            }
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val session = AccountSession(
                activity, stack.retrofit.create(ProfileApi::class.java), UUID.randomUUID().toString(),
            )
            val film = com.example.film_app_mobile.core.network.dto.FilmDto(
                1, "Вместе", "", null, 2025, null, emptyList(), 95, listOf("драма"),
            )
            fun text(id: Int) = compose.onNodeWithText(activity.getString(id))
            fun saved(type: ContentType, owner: Long = 1L) = runBlocking {
                session.jointMatches.read(owner, type).map { it.id }
            }
            try {
                runBlocking {
                    session.start(SessionDto(token, ProfileDto(1, "demo", false, true, true, 0)))
                    session.jointMatches.save(1, "films", listOf(film))
                    session.jointMatches.save(1, "series", listOf(film))
                    session.jointMatches.save(2, "films", listOf(film))
                }
                val repo = SectionRepository(session, stack)
                val store = ContentTypeDataStore(activity, session)
                val library = LibraryViewModel(repo, store)
                val folder = FolderViewModel(repo, store)
                val opened = mutableStateOf(false)
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme {
                            if (opened.value) {
                                FolderRoute(LibraryFolder.JOINT, { opened.value = false }, folder)
                            } else {
                                LibraryRoute({ _, _ -> opened.value = true }, library)
                            }
                        }
                    }
                }
                compose.waitUntil(10000) { library.viewState.value.jointMatches.isNotEmpty() }
                compose.onNodeWithText("Саша").performClick()
                compose.onNodeWithContentDescription(activity.getString(R.string.joint_history_menu)).performClick()
                text(R.string.joint_history_clear).performClick()
                text(R.string.joint_clear_films).assertIsDisplayed()
                text(R.string.cancel).performClick()
                assertTrue(deletes.isEmpty())
                assertEquals("pair", library.viewState.value.selectedGroup)

                compose.onNodeWithContentDescription(activity.getString(R.string.joint_history_menu)).performClick()
                text(R.string.joint_history_clear).performClick()
                text(R.string.joint_clear_confirm).performClick()
                repeat(2) { index ->
                    compose.waitUntil(10000) {
                        deletes.size == index + 1 && library.viewState.value.request.error != null
                    }
                    assertEquals(listOf(1L), saved(ContentType.FILM))
                    assertEquals("pair", library.viewState.value.selectedGroup)
                    assertEquals(1, library.viewState.value.jointMatches.size)
                    text(R.string.retry).performClick()
                }
                compose.waitUntil(10000) { library.viewState.value.jointMatches.isEmpty() }
                assertEquals(List(3) { "/api/films/library/joint-matches" }, deletes.toList())
                assertTrue(saved(ContentType.FILM).isEmpty())
                assertEquals(listOf(1L), saved(ContentType.FILM, owner = 2))
                assertEquals(listOf(1L), saved(ContentType.SERIES))
                assertTrue(library.viewState.value.jointGroups.isEmpty())
                assertNull(library.viewState.value.selectedGroup)
                assertEquals(9L, library.viewState.value.sections.getValue("WILL_WATCH").single().id)
                text(R.string.joint_clear_all).assertDoesNotExist()
                text(R.string.joint_history_empty_films).assertIsDisplayed()

                text(ContentType.SERIES.value).performClick()
                compose.waitUntil(10000) { library.viewState.value.jointMatches.isNotEmpty() }
                compose.onNodeWithContentDescription(activity.getString(R.string.joint_open_folder))
                    .performScrollTo().performClick()
                compose.waitUntil(10000) { folder.viewState.value.cards.isNotEmpty() }
                compose.onNodeWithText("Саша").performClick()
                text(R.string.joint_clear_all).performClick()
                text(R.string.joint_clear_series).assertIsDisplayed()
                text(R.string.joint_clear_confirm).performClick()
                compose.waitUntil(10000) { folder.viewState.value.cards.isEmpty() }
                assertEquals("/api/series/library/joint-matches", deletes.last())
                assertEquals(4, deletes.size)
                assertTrue(saved(ContentType.SERIES).isEmpty())
                assertTrue(folder.viewState.value.groups.isEmpty())
                assertNull(folder.viewState.value.groupKey)
                text(R.string.joint_clear_all).assertDoesNotExist()
                compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
                compose.waitUntil(10000) { library.viewState.value.jointMatches.isEmpty() }
                assertTrue(library.viewState.value.jointGroups.isEmpty())
                text(R.string.joint_history_empty_series).assertIsDisplayed()

                // Opening an old room can still return its original results.
                runBlocking {
                    session.jointMatches.save(1, "films", listOf(film))
                    assertTrue(repo.overview(ContentType.FILM).jointMatches.isEmpty())
                }
            } finally {
                compose.runOnUiThread { activity.setContent {} }
                compose.waitForIdle()
                runBlocking {
                    session.jointMatches.clear(1)
                    session.jointMatches.clear(2)
                    session.endSession()
                }
            }
        }
    }

    @Test
    fun moreOpensOnlyMatchesWithFiltersAndContentSwitch() {
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val first = card(1, "Совместный выбор", 2018, "драма")
            val second = card(2, "Другой выбор", 2025, "комедия")
            val groups = """[{"key":"abc","kind":"PAIR","names":["Саша"],"filmIds":[1]},
                {"key":"xyz","kind":"COMPANY","names":["Саша","Иван"],"filmIds":[2,1]}]"""
            repeat(2) { server.enqueue(overview("$first,$second", groups)) }
            server.enqueue(MockResponse.Builder().code(204).build())
            server.enqueue(overview(card(1, "Мини-сериал", 2024, "драма")))
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val session = AccountSession(activity, stack.retrofit.create(ProfileApi::class.java), UUID.randomUUID().toString())
            try {
                runBlocking {
                    session.start(SessionDto(UUID.randomUUID().toString(), ProfileDto(1, "demo", false, true, true, 0)))
                }
                val repo = SectionRepository(session, stack)
                val store = ContentTypeDataStore(activity, session)
                val current = mutableStateOf<LibraryFolder?>(null)
                var filter: com.example.film_app_mobile.core.models.JointFilter? = null
                val library = LibraryViewModel(repo, store)
                val folder = FolderViewModel(repo, store)
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme {
                            val page = current.value
                            if (page == null) LibraryRoute({ target, selected ->
                                filter = selected
                                current.value = target
                            }, library)
                            else FolderRoute(page, { current.value = null }, folder, filter)
                        }
                    }
                }
                compose.waitUntil(15000) { library.viewState.value.jointMatches.size == 2 }
                compose.onNodeWithText("Саша").performClick()
                compose.onNodeWithText("Другой выбор").assertDoesNotExist()
                compose.onNodeWithContentDescription(activity.getString(R.string.joint_open_folder))
                    .performScrollTo().assertIsDisplayed().performClick()
                compose.runOnIdle { assertEquals(LibraryFolder.JOINT, current.value) }
                compose.waitUntil(15000) { folder.viewState.value.run { !request.busy && cards.size == 2 } }
                compose.onNodeWithText("Совместный выбор").assertIsDisplayed()
                compose.onNodeWithText("Личное").assertDoesNotExist()
                assertEquals("abc", folder.viewState.value.groupKey)
                assertEquals(listOf(1L), folder.viewState.value.visibleCards.map { it.id })
                compose.onNodeWithText("Саша, Иван").performScrollTo().performClick()
                assertEquals(listOf(2L, 1L), folder.viewState.value.visibleCards.map { it.id })
                compose.runOnIdle {
                    folder.filter(ContentType.FILM, "JOINT", "комедия", "YEAR_DESC")
                    assertEquals(listOf(2L), folder.viewState.value.visibleCards.map { it.id })
                    folder.filter(ContentType.FILM, "JOINT", null, "YEAR_DESC")
                    assertEquals(listOf(2L, 1L), folder.viewState.value.visibleCards.map { it.id })
                    folder.choose(ContentType.FILM, "JOINT", 1, "WATCHED")
                }
                compose.waitUntil(15000) { !folder.viewState.value.request.busy }
                assertEquals(2, folder.viewState.value.cards.size)
                compose.onNodeWithText(activity.getString(ContentType.SERIES.value)).performClick()
                compose.waitUntil(15000) { folder.viewState.value.cards.singleOrNull()?.title == "Мини-сериал" }
                compose.onNodeWithText("Мини-сериал").assertIsDisplayed()
                assertEquals("/api/films/library/overview", server.takeRequest().url.encodedPath)
                assertEquals("/api/films/library/overview", server.takeRequest().url.encodedPath)
                assertEquals("/api/films/library/1", server.takeRequest().url.encodedPath)
                assertEquals("/api/series/library/overview", server.takeRequest().url.encodedPath)
            } finally {
                compose.runOnUiThread { activity.setContent {} }
                compose.waitForIdle()
                runBlocking { session.endSession() }
            }
        }
    }
}
