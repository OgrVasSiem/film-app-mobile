package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.author.AuthorRoute
import com.example.film_app_mobile.feature.author.AuthorViewModel
import com.example.film_app_mobile.feature.avatar.AvatarRoute
import com.example.film_app_mobile.feature.avatar.AvatarViewModel
import com.example.film_app_mobile.feature.review.ReviewScreenContent
import com.example.film_app_mobile.feature.review.components.GenreRow
import java.util.UUID
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CatalogV40UiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val author = Pack(1, "Author", "", false, false, availableCount = 0, totalCount = 20)

    @Test
    fun heartDoesNotOpenCompletedAuthorAndPremiumStaysLocked() {
        val activity = compose.activity
        val paid = author.copy(id = 2, title = "Gold", premium = true, locked = true)
        var opened: Long? = null
        var liked: Long? = null
        var premium = false
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    ReviewScreenContent(
                        contentType = ContentType.FILM,
                        selectContentType = {},
                        catalog = Catalog(listOf(author, paid)),
                        open = { fail("Should not start a deck") },
                        hasPremium = false,
                        exhausted = null,
                        onChangeExhausted = {},
                        openDailyPremium = {},
                        openPremium = { premium = true },
                        like = { liked = it.id },
                        openAuthor = { opened = it.id },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription(activity.getString(R.string.pack_like, author.title))
            .performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(author.id, liked)
            assertNull(opened)
        }
        compose.onNodeWithText(author.title).performClick()
        compose.runOnIdle { assertEquals(author.id, opened) }
        compose.onNodeWithText(paid.title).performScrollTo().performClick()
        compose.runOnIdle { assertTrue(premium) }
        compose.onNodeWithContentDescription(activity.getString(R.string.pack_like, paid.title))
            .assertDoesNotExist()
    }

    @Test
    fun genrePosterAndSeeAllAreSeparateActions() {
        val activity = compose.activity
        val genre = author.copy(isAuthor = false, availableCount = 12,
            preview = (1L..10L).map { PackPreview(it, "Series $it", 2023, "") })
        var opened = false
        var id: Long? = null
        compose.runOnUiThread {
            activity.setContent {
                AppTheme { GenreRow(genre, { opened = true }, { id = it }) }
            }
        }
        val label = activity.getString(R.string.pack_preview_title, "Series 10", 2023)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(9)
        compose.onNodeWithContentDescription(label).performClick()
        compose.runOnIdle {
            assertEquals(10L, id)
            assertFalse(opened)
        }
        compose.onNodeWithText(activity.getString(R.string.pack_see_all)).performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    private fun fixture(block: (MockWebServer, AccountSession, NetworkStack) -> Unit) {
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val account = AccountSession(
                compose.activity,
                stack.retrofit.create(ProfileApi::class.java),
                UUID.randomUUID().toString(),
            )
            val profile = ProfileDto(1, "test", false, true, false, 0,
                avatarId = "dino-1", avatarUrl = "/api/avatars/dino-1")
            runBlocking { account.start(SessionDto("fixture", profile)) }
            try {
                block(server, account, stack)
            } finally {
                runBlocking { account.endSession() }
            }
        }
    }

    @Test
    fun afterDeckReturnProgressChangesAndGridPositionRemains() = fixture { server, account, stack ->
        val activity = compose.activity
        val vm = AuthorViewModel(SectionRepository(account, stack))
        val visible = mutableStateOf(true)
        fun catalog(count: Int) {
            server.enqueue(MockResponse.Builder().body(
                """{"packs":[{"id":1,"title":"Author","description":"About","premium":false,
                    "locked":false,"availableCount":$count,"totalCount":30}]}"""
            ).build())
        }
        catalog(1)
        val films = (1..30).joinToString {
            """{"id":$it,"title":"Film $it","description":"","year":2000,"posterUrl":null,
                "director":null,"actors":[],"durationMinutes":90,"genres":[]}"""
        }
        server.enqueue(MockResponse.Builder().body("""{"items":[$films],"nextCursor":null}""").build())
        catalog(0)
        try {
            compose.runOnUiThread {
                activity.setContent {
                    AppTheme {
                        val holder = rememberSaveableStateHolder()
                        if (visible.value) holder.SaveableStateProvider("author") {
                            AuthorRoute(ContentType.SERIES, 1, {}, { visible.value = false }, {}, vm)
                        }
                    }
                }
            }
            compose.waitUntil(5000) { vm.viewState.value.items.size == 30 }
            compose.waitUntil(5000) {
                compose.onAllNodesWithContentDescription("Film 1").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasScrollToIndexAction()).performScrollToIndex(27)
            val target = compose.onNodeWithContentDescription("Film 27")
            target.assertIsDisplayed()
            val top = target.fetchSemanticsNode().boundsInRoot.top
            compose.onNodeWithText(activity.getString(R.string.pack_swipe_continue)).performClick()
            compose.runOnIdle { assertFalse(visible.value) }
            compose.runOnIdle { visible.value = true }
            compose.waitUntil(5000) { vm.viewState.value.pack?.finished == true }
            compose.onNodeWithText(activity.getString(R.string.pack_swipe_done)).assertIsNotEnabled()
            target.assertIsDisplayed()
            assertEquals(top, target.fetchSemanticsNode().boundsInRoot.top, 1f)
            assertEquals(3, server.requestCount)
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test
    fun avatarScreenMarksSelectionAndAppliesServerResponse() = fixture { server, account, stack ->
        val activity = compose.activity
        val options = (1..6).joinToString { """{"avatarId":"dino-$it","avatarUrl":"/api/avatars/dino-$it"}""" }
        server.enqueue(MockResponse.Builder().body("[$options]").build())
        server.enqueue(MockResponse.Builder().body(
            """{"id":1,"login":"test","premium":false,"adsEnabled":true,"passwordProtected":false,
                "streakDays":0,"avatarId":"dino-3","avatarUrl":"/api/avatars/dino-3"}"""
        ).build())
        val vm = AvatarViewModel(ProfileRepository(account, stack.retrofit.create(ProfileApi::class.java)), activity)
        var back = false
        try {
            compose.runOnUiThread {
                activity.setContent { AppTheme { AvatarRoute({ back = true }, vm) } }
            }
            compose.waitUntil(5000) { vm.viewState.value.choices?.size == 6 }
            compose.onNodeWithContentDescription(activity.getString(R.string.avatar_choice, 1)).assertIsSelected()
            compose.onNodeWithContentDescription(activity.getString(R.string.avatar_choice, 3)).performClick()
            compose.waitUntil(5000) { back }
            assertEquals("dino-3", account.profileChanges.value?.avatarId)
        } finally {
            vm.viewModelScope.cancel()
        }
    }
}
