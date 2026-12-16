package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.components.JointMatches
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
import com.example.film_app_mobile.ui.model.Film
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

    private fun overview(matches: String) = MockResponse.Builder().body(
        """{"sections":{"WILL_WATCH":{"totalCount":1,"items":[${card(9, "Личное", 2001, "драма")}]}},
            "jointMatches":[$matches]}"""
    ).build()

    @Test
    fun previewLimitsCombinedGroupsAndEndsWithArrow() {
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
        compose.onNodeWithText("6").assertIsDisplayed()
        compose.onNodeWithText("Смотреть больше").assertDoesNotExist()
        compose.onNodeWithText("Выбор 5").assertDoesNotExist()
        compose.onNodeWithText("Выбор 6").assertDoesNotExist()
        val arrow = compose.onNodeWithContentDescription(activity.getString(R.string.joint_open_folder))
        arrow.performScrollTo().assertIsDisplayed()
        val fourth = compose.onNodeWithText("Выбор 4").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(arrow.fetchSemanticsNode().boundsInRoot.left > fourth.right)
        arrow.performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun moreOpensOnlyMatchesWithFiltersAndContentSwitch() {
        val activity = compose.activity
        MockWebServer().use { server ->
            server.start()
            val first = card(1, "Совместный выбор", 2018, "драма")
            val second = card(2, "Другой выбор", 2025, "комедия")
            repeat(2) { server.enqueue(overview("$first,$second")) }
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
                val library = LibraryViewModel(repo, store)
                val folder = FolderViewModel(repo, store)
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme {
                            val page = current.value
                            if (page == null) LibraryRoute({ current.value = it }, library)
                            else FolderRoute(page, { current.value = null }, folder)
                        }
                    }
                }
                compose.waitUntil(15000) { library.viewState.value.jointMatches.size == 2 }
                compose.onNodeWithContentDescription(activity.getString(R.string.joint_open_folder))
                    .performScrollTo().assertIsDisplayed().performClick()
                compose.runOnIdle { assertEquals(LibraryFolder.JOINT, current.value) }
                compose.waitUntil(15000) { folder.viewState.value.run { !request.busy && cards.size == 2 } }
                compose.onNodeWithText("Совместный выбор").assertIsDisplayed()
                compose.onNodeWithText("Личное").assertDoesNotExist()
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
