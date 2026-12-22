package com.example.film_app_mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.navigation.Dialogs
import com.example.film_app_mobile.navigation.Page
import com.example.film_app_mobile.navigation.rememberRoomNavigation
import com.example.film_app_mobile.presentation.room.RoomSession
import com.example.film_app_mobile.feature.roomSetup.RoomSetupViewModel
import com.example.film_app_mobile.components.room.RoomDialogsViewModel
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.navigation.RoomNavigationViewModel
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class JointQuotaTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val creates = AtomicInteger()
    private val joins = AtomicInteger()
    private val deletes = AtomicInteger()
    @Volatile private var remaining: Int? = 0
    @Volatile private var unlimited = false
    @Volatile private var waiting = false
    private val rewards = java.util.concurrent.CopyOnWriteArrayList<String>()
    @Volatile private var failOnce = false
    private var openedPremium = false
    private var exits = 0
    private lateinit var entry: com.example.film_app_mobile.feature.home.JointEntryViewModel
    private lateinit var vm: RoomNavigationViewModel

    @Volatile private var snapshot: String? = null
    private val room = """{"roomId":7,"code":"ABC123","inviteUrl":"test","creator":true,
        "contentType":"films","round":0,"status":"WAITING","version":1}"""

    private val api = object : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            if (request.method == "DELETE") deletes.incrementAndGet()
            val json = when (request.url.encodedPath) {
                "/api/joint/catalog" -> """
                    {"contentType":"films","packs":[{"id":1,"title":"Test"}],
                     "sessionsRemaining":$remaining,"unlimited":$unlimited,"adsEnabled":${!unlimited},
                     "room":${if (waiting) room else "null"}}
                """
                "/api/joint/rooms" -> {
                    creates.incrementAndGet()
                    waiting = true
                    room
                }
                "/api/joint/rooms/7/state" -> snapshot ?: room
                "/api/films/library/overview" -> """{"sections":{}}"""
                "/api/joint/reward" -> {
                    rewards += request.body!!.utf8()
                    if (failOnce) {
                        failOnce = false
                        return MockResponse.Builder().code(500).build()
                    }
                    remaining = 1
                    """{"sessionsRemaining":1}"""
                }
                "/api/joint/rooms/join" -> {
                    joins.incrementAndGet()
                    room.replace("\"creator\":true", "\"creator\":false")
                }
                else -> return MockResponse.Builder().code(404).build()
            }
            return MockResponse.Builder().body(json).build()
        }
    }

    private fun withRoom(compact: Boolean = false, block: () -> Unit) {
        val activity = compose.activity
        MockWebServer().use { server ->
            server.dispatcher = api
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val account = AccountSession(activity, stack.retrofit.create(ProfileApi::class.java), UUID.randomUUID().toString())
            try {
                runBlocking {
                    account.start(SessionDto(UUID.randomUUID().toString(), ProfileDto(1, "demo", unlimited, !unlimited, true, 0)))
                }
                compose.runOnUiThread {
                    entry = com.example.film_app_mobile.feature.home.JointEntryViewModel(JointRepository(account, stack))
                    vm = RoomNavigationViewModel(JointRepository(account, stack))
                    activity.setContent {
                        AppTheme(darkTheme = !compact) {
                            Box(if (compact) Modifier.size(360.dp, 640.dp) else Modifier) {
                                RoomTestHost(ContentType.FILM, { openedPremium = true }, { exits++ }, false, vm)
                            }
                        }
                    }
                }
                awaitCatalog()
                block()
            } finally {
                compose.runOnUiThread { activity.setContent {} }
                compose.waitForIdle()
                runBlocking { account.endSession() }
            }
        }
    }

    private fun awaitCatalog() {
        compose.waitUntil(15000) { vm.session.snapshot.value.run { catalog != null && !busy } }
    }

    private fun text(id: Int) = compose.onNodeWithText(compose.activity.getString(id))

    private fun copyCode() = compose.onNodeWithContentDescription(compose.activity.getString(R.string.joint_copy))

    private fun systemBack() {
        val activity = compose.activity
        compose.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun groupInvitationHasCurrentPlayersAndCancelIsReversible() {
        waiting = true
        remaining = 3
        snapshot = """
            {"roomId":7,"code":"ABC123","inviteUrl":"test","creator":true,
             "mode":"COMPANY","contentType":"films","round":0,"status":"WAITING","version":2,
             "capacity":4,"players":[{"login":"host","me":true,"online":true},{"login":"guest","online":true}]}
        """
        withRoom(compact = true) {
            compose.waitUntil(8000) { vm.session.snapshot.value.room?.players?.size == 2 }
            text(R.string.joint_wait).assertIsDisplayed()
            compose.onNodeWithText("guest").assertIsDisplayed()
            compose.onNodeWithText("Участники · 2 из 4").assertIsDisplayed()
            compose.onNodeWithText("Фильмы · Компанией").assertIsDisplayed()
            copyCode().performScrollTo().assertHasClickAction()
            text(R.string.joint_share).performScrollTo().assertIsEnabled()
            compose.onNodeWithText("Доступно 3 круга").performScrollTo().assertIsDisplayed()
            text(R.string.joint_cancel_invite).performScrollTo().performClick()
            text(R.string.joint_close_title).assertIsDisplayed()
            text(R.string.joint_cancel).performClick()
            text(R.string.joint_invitation).assertIsDisplayed()
            assertEquals(0, deletes.get())
        }
    }

    @Test
    fun reopenAfterLeavingLobbyUsesLatestServerState() {
        waiting = true
        remaining = 1
        withRoom {
            copyCode().assertExists()
            systemBack()
            assertEquals(1, exits)
        }
        waiting = false
        withRoom {
            copyCode().assertDoesNotExist()
            text(R.string.joint_create).assertExists()
            assertEquals(0, deletes.get())
        }
    }

    @Test
    fun navigationCreatesAndReleasesRoomScopeOffline() {
        val activity = compose.activity
        var open by mutableStateOf(true)
        val sessions = mutableListOf<RoomSession>()
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    CompositionLocalProvider(LocalOffline provides true) {
                        if (open) {
                            val room = rememberRoomNavigation(
                                start = Page.RoomSetup(ContentType.FILM),
                                showAds = false,
                                openPremium = {},
                                back = { open = false },
                            )
                            DisposableEffect(room.session) {
                                sessions.add(room.session)
                                onDispose {}
                            }
                            room.Dialogs()
                        }
                    }
                }
            }
        }
        compose.runOnIdle { open = false }
        compose.runOnIdle { open = true }
        compose.runOnIdle {
            assertEquals(2, sessions.size)
            assertNotSame(sessions.first(), sessions.last())
        }
    }

    private fun assertLimited() {
        text(R.string.joint_limit).assertIsDisplayed()
        text(R.string.joint_plan).assertIsDisplayed()
        text(R.string.joint_reward).assertIsDisplayed()
        text(R.string.joint_create).assertDoesNotExist()
        copyCode().assertDoesNotExist()
        text(R.string.joint_share).assertDoesNotExist()
        compose.onNodeWithText("ABC123").assertDoesNotExist()
        assertEquals(0, creates.get())
    }

    @Test
    fun noRoundsBlocksCreationButAllowsGuestAndPremium() = withRoom {
        compose.runOnIdle { RoomSetupViewModel(vm.session).create() }
        awaitCatalog()
        assertLimited()
        text(R.string.joint_plan).performClick()
        compose.runOnIdle { assertTrue(openedPremium) }
        var joined: ContentType? = null
        compose.runOnIdle {
            entry.editCode("ABC123")
            entry.join { joined = it }
        }
        compose.waitUntil(12000) { !entry.viewState.value.busy }
        compose.runOnIdle { assertEquals(ContentType.FILM, joined) }
    }

    @Test
    fun lastRoundSpentElsewhereThenRewardRestoresCreation() {
        remaining = 1
        withRoom {
            remaining = 0
            text(R.string.joint_create).performClick()
            awaitCatalog()
            assertLimited()
            compose.runOnIdle { RoomDialogsViewModel(vm.session).reward(UUID.randomUUID().toString()) }
            awaitCatalog()
            text(R.string.joint_create).performClick()
            awaitCatalog()
            copyCode().assertExists()
            assertEquals(1, creates.get())
        }
    }

    @Test
    fun restoredInvitationNeedsQuota() {
        waiting = true
        withRoom {
            assertLimited()
            text(R.string.joint_cancel_invite).assertExists()
            compose.runOnIdle { RoomDialogsViewModel(vm.session).reward(UUID.randomUUID().toString()) }
            awaitCatalog()
            copyCode().assertExists()
            assertEquals(0, creates.get())
        }
    }

    @Test
    fun navigateFromLobbyToTransferPlayAndResults() {
        waiting = true
        remaining = 1
        fun roomState(seat: Int, status: String, version: Int) = """
            {"roomId":7,"mode":"LOCAL","activeSeat":$seat,"creator":true,"round":1,
             "contentType":"films","status":"$status","version":$version,"total":1,
             "players":[{"login":"host","online":true,"me":true},{"login":"Guest","online":true}],
             "cards":[{"id":1,"title":"Test","description":"","posterUrl":null,"year":2020,
             "actors":[],"genres":[],"durationMinutes":90,"director":null}]}
        """
        withRoom {
            copyCode().assertExists()
            snapshot = roomState(1, "ACTIVE", 2)
            compose.waitUntil(8000) { vm.session.snapshot.value.canVote }
            compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
            snapshot = roomState(2, "ACTIVE", 3)
            compose.waitUntil(8000) { vm.session.snapshot.value.passing }
            compose.onNodeWithTag("swipe-deck").assertDoesNotExist()
            text(R.string.joint_ready).performClick()
            compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
            systemBack()
            text(R.string.joint_ready).assertIsDisplayed()
            compose.onNodeWithTag("swipe-deck").assertDoesNotExist()
            systemBack()
            assertEquals(0, exits)
            text(R.string.joint_ready).performClick()
            compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
            snapshot = roomState(1, "COMPLETED", 4)
            compose.waitUntil(8000) { vm.session.snapshot.value.room?.status == "COMPLETED" }
            text(R.string.joint_zero_title).assertIsDisplayed()
            text(R.string.joint_close).performClick()
            text(R.string.joint_cancel).performClick()
            text(R.string.joint_zero_title).assertIsDisplayed()
            systemBack()
            assertEquals(1, exits)
        }
    }

    @Test
    fun switchRequiresConfirmationAndNoPreemptiveDelete() {
        waiting = true
        withRoom {
            var joined: ContentType? = null
            compose.runOnIdle {
                entry.editCode("XYZ234")
                entry.join { joined = it }
            }
            compose.waitUntil(5000) { !entry.viewState.value.busy }
            assertTrue(entry.viewState.value.confirming)
            assertEquals(0, joins.get())
            compose.runOnIdle { entry.join { joined = it } }
            compose.waitUntil(5000) { !entry.viewState.value.busy }
            assertEquals(1, joins.get())
            assertEquals(0, deletes.get())
            assertEquals(ContentType.FILM, joined)
        }
    }

    @Test
    fun repeatedRewardUsesSameEvent() = withRoom {
        awaitCatalog()
        failOnce = true
        val event = UUID.randomUUID().toString()
        compose.runOnIdle { RoomDialogsViewModel(vm.session).reward(event) }
        compose.waitUntil(5000) { vm.session.snapshot.value.error != null && !vm.session.snapshot.value.busy }
        assertEquals(event, vm.session.snapshot.value.rewardId)
        assertFalse(vm.session.snapshot.value.hasRounds)
        compose.runOnIdle { RoomDialogsViewModel(vm.session).reward(requireNotNull(vm.session.snapshot.value.rewardId)) }
        compose.waitUntil(5000) { vm.session.snapshot.value.hasRounds && !vm.session.snapshot.value.busy }
        assertEquals(2, rewards.size)
        assertEquals(rewards.first(), rewards.last())
        assertTrue(rewards.first().contains(event))
        assertNull(vm.session.snapshot.value.rewardId)
    }

    @Test
    fun unlimitedCreatorDoesNotNeedNumericBalance() {
        unlimited = true
        remaining = null
        withRoom {
            text(R.string.joint_create).performClick()
            awaitCatalog()
            text(R.string.joint_share).assertExists()
            assertEquals(1, creates.get())
        }
    }
}
