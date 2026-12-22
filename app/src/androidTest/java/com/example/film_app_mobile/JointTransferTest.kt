package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.navigation.RoomNavigationViewModel
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class JointTransferTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun transferAfterLastVoteAndRestoreGuest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("jointDev") == "true")
        check(BuildConfig.DEBUG && BuildConfig.API_BASE_URL == "http://127.0.0.1:8081/api/")
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val profiles = stack.retrofit.create(ProfileApi::class.java)
        val account = AccountSession(compose.activity, profiles, UUID.randomUUID().toString())
        val repo = JointRepository(account, stack)
        val type = ContentType.FILM
        // Keep the room owner across rotation, as the app does for its navigation entries.
        val vm = RoomNavigationViewModel(repo)

        fun attach() {
            val activity = compose.activity
            compose.runOnUiThread {
                activity.setContent {
                    AppTheme { RoomTestHost(type, {}, {}, false, vm) }
                }
            }
        }

        fun checkTransfer() {
            compose.waitUntil(12000) { vm.session.snapshot.value.passing }
            compose.onNodeWithTag("swipe-deck").assertDoesNotExist()
            compose.onNodeWithText(compose.activity.getString(R.string.joint_ready)).performClick()
            compose.waitUntil(12000) { vm.session.snapshot.value.canVote }
            compose.onNodeWithTag("swipe-deck").assertIsDisplayed()
            for (id in listOf(R.string.joint_close, R.string.joint_matches, R.string.deck_undo_vote)) {
                compose.onNodeWithContentDescription(compose.activity.getString(id)).assertDoesNotExist()
            }
            assertEquals(2, vm.session.snapshot.value.room?.activeSeat)
            assertTrue(vm.session.snapshot.value.room!!.decisions.none { it.decision != null })
        }

        runBlocking { account.start(stack.retrofit.create(AuthApi::class.java).start()) }
        try {
            val first = runBlocking {
                val pack = repo.catalog(type).packs.first { !it.premium }.id
                val room = repo.state(repo.create(type, pack, 2, "Саша").roomId)
                room.cards.dropLast(1).forEach { repo.vote(room, it.id, "WILL_WATCH") }
                room.cards.first().id
            }
            attach()
            compose.waitUntil(12000) { vm.session.snapshot.value.canVote }
            compose.onNodeWithTag("swipe-deck").performTouchInput { swipeLeft() }
            checkTransfer()
            assertEquals(first, vm.session.snapshot.value.current?.id)
            val old = compose.activity
            compose.runOnUiThread {
                old.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            compose.waitUntil(12000) {
                compose.activity !== old && compose.activity.resources.configuration.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
            }
            attach()
            checkTransfer()
            assertEquals(first, vm.session.snapshot.value.current?.id)
        } finally {
            val activity = compose.activity
            compose.runOnUiThread {
                activity.setContent {}
                activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            runBlocking {
                try {
                    profiles.delete(account.auth, mapOf("confirmed" to true))
                } finally {
                    account.jointMatches.clear(account.owner.value)
                    account.endSession()
                }
            }
        }
    }
}
