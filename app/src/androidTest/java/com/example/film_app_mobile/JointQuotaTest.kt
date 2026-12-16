package com.example.film_app_mobile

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
import com.example.film_app_mobile.feature.joint.JointRoute
import com.example.film_app_mobile.feature.joint.JointViewModel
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
    @Volatile private var remaining: Int? = 0
    @Volatile private var unlimited = false
    @Volatile private var waiting = false
    private var openedPremium = false
    private lateinit var vm: JointViewModel

    private val room = """{"roomId":7,"code":"ABC123","inviteUrl":"test","creator":true,
        "contentType":"films","round":0,"status":"WAITING","version":1}"""

    private val api = object : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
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
                "/api/joint/rooms/7/state" -> room
                "/api/joint/reward" -> {
                    remaining = 1
                    """{"sessionsRemaining":1}"""
                }
                "/api/joint/rooms/join" -> room.replace("\"creator\":true", "\"creator\":false")
                else -> return MockResponse.Builder().code(404).build()
            }
            return MockResponse.Builder().body(json).build()
        }
    }

    private fun withRoom(block: () -> Unit) {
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
                    vm = JointViewModel(JointRepository(account, stack))
                    activity.setContent {
                        AppTheme {
                            JointRoute(ContentType.FILM, { openedPremium = true }, {}, false, vm)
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
        compose.waitUntil(15000) { vm.viewState.value.run { catalog != null && !busy } }
    }

    private fun text(id: Int) = compose.onNodeWithText(compose.activity.getString(id))

    private fun assertLimited() {
        text(R.string.joint_limit).assertIsDisplayed()
        text(R.string.joint_plan).assertIsDisplayed()
        text(R.string.joint_reward).assertIsDisplayed()
        text(R.string.joint_create).assertDoesNotExist()
        text(R.string.joint_copy).assertDoesNotExist()
        text(R.string.joint_share).assertDoesNotExist()
        compose.onNodeWithText("A").assertDoesNotExist()
        assertEquals(0, creates.get())
    }

    @Test
    fun noRoundsBlocksCreationButAllowsGuestAndPremium() = withRoom {
        compose.runOnIdle { vm.create() }
        awaitCatalog()
        assertLimited()
        text(R.string.joint_plan).performClick()
        compose.runOnIdle { assertTrue(openedPremium) }
        var joined: ContentType? = null
        compose.runOnIdle {
            vm.editCode("ABC123")
            vm.join { joined = it }
        }
        awaitCatalog()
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
            compose.runOnIdle { vm.reward(UUID.randomUUID().toString()) }
            awaitCatalog()
            text(R.string.joint_create).performClick()
            awaitCatalog()
            text(R.string.joint_copy).assertExists()
            assertEquals(1, creates.get())
        }
    }

    @Test
    fun restoredInvitationNeedsQuota() {
        waiting = true
        withRoom {
            assertLimited()
            text(R.string.joint_cancel_invite).assertExists()
            compose.runOnIdle { vm.reward(UUID.randomUUID().toString()) }
            awaitCatalog()
            text(R.string.joint_copy).assertExists()
            assertEquals(0, creates.get())
        }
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
