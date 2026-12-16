package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.feature.joint.JointEntry
import com.example.film_app_mobile.components.JointMatches
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.data.repository.SectionRepository
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.joint.JointRoute
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.state.JointSheet
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class JointDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun roomJourneyOnLocalDev() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("jointDev") == "true")
        val showAds = InstrumentationRegistry.getArguments().getString("jointAds") == "true"
        // The API builds absolute poster URLs using the incoming port. Match the app image loader.
        check(BuildConfig.DEBUG && BuildConfig.API_BASE_URL == "http://127.0.0.1:8081/api/")
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val users = stack.retrofit.create(AuthApi::class.java)
        val profiles = stack.retrofit.create(ProfileApi::class.java)
        val sections = stack.retrofit.create(SectionApi::class.java)
        val sessions = mutableListOf<AccountSession>()
        val activity = compose.activity
        fun profile(): AccountSession = runBlocking {
            val session = AccountSession(activity, profiles, UUID.randomUUID().toString())
            session.start(users.start())
            sessions.add(session)
            session
        }
        fun button(id: Int) = compose.onAllNodesWithText(activity.getString(id)).onLast()
        fun capture(name: String, node: SemanticsNodeInteraction) {
            if (InstrumentationRegistry.getArguments().getString("jointShots") != "true") return
            // Let Coil finish decoding the remote poster before capturing the optional preview.
            if (name == "joint-deck" || name == "joint-selection") android.os.SystemClock.sleep(2500)
            val image = node.captureToImage().asAndroidBitmap()
            activity.cacheDir.resolve("$name.png").outputStream().use {
                image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        try {
            val host = profile()
            val guest = profile()
            val creator = JointRepository(host, stack)
            val participant = JointRepository(guest, stack)
            val entry = JointViewModel(creator)
            lateinit var vm: JointViewModel
            var open by mutableStateOf<ContentType?>(null)
            fun visit(type: ContentType) {
                vm = JointViewModel(creator)
                open = type
            }
            val before = runBlocking { sections.overview("films/library/overview", host.auth) }
            compose.runOnUiThread {
                activity.setContent {
                    AppTheme {
                        val type = open
                        if (type == null) {
                            Box(Modifier.padding(12.dp).testTag("joint-art")) {
                                JointEntry(ContentType.FILM, null, {}, ::visit, {}, entry)
                            }
                        } else {
                            JointRoute(
                                type = type,
                                openPremium = {},
                                back = { open = null },
                                showAds = showAds,
                                vm = vm,
                            )
                        }
                    }
                }
            }
            capture("joint-entry", compose.onNodeWithTag("joint-art"))
            button(R.string.joint_create).performClick()
            compose.waitUntil(12000) { !vm.viewState.value.busy && vm.viewState.value.catalog != null }
            assertFalse("No film packs on dev", vm.viewState.value.catalog!!.packs.isEmpty())
            button(R.string.joint_what).assertIsDisplayed()
            compose.onNodeWithText(activity.getString(R.string.joint_code)).assertDoesNotExist()
            capture("joint-selection", compose.onRoot())
            button(R.string.joint_create).performClick()
            compose.waitUntil(12000) { vm.viewState.value.room?.status == "WAITING" && !vm.viewState.value.busy }
            val invitation = requireNotNull(vm.viewState.value.room)
            button(R.string.joint_wait).assertExists()
            val id = invitation.roomId
            val joined = runBlocking { participant.join(invitation.code) }
            assertEquals("ACTIVE", joined.status)
            compose.waitUntil(12000) { vm.viewState.value.canVote }
            compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
            compose.onNodeWithTag("joint-art").assertIsDisplayed()
            button(R.string.joint_code).performClick()
            compose.onNode(hasSetTextAction()).assertIsDisplayed().performTextInput("ABC123")
            assertNull(open)
            assertEquals("ABC123", entry.viewState.value.code)
            compose.runOnUiThread { entry.dismiss() }
            button(R.string.joint_create).performClick()
            compose.waitUntil(12000) { vm.viewState.value.canVote }
            assertEquals(id, vm.viewState.value.room?.roomId)
            assertNull(vm.viewState.value.sheet)
            val deck = requireNotNull(vm.viewState.value.room)
            val first = deck.cards.first()
            assertNotNull(com.example.film_app_mobile.data.image.resolveImageUrl(first.posterUrl))
            val tagApi = stack.retrofit.create(JointApi::class.java)
            runBlocking {
                val response = tagApi.state(guest.auth, id, null)
                val tag = requireNotNull(response.headers()["ETag"])
                assertEquals(304, tagApi.state(guest.auth, id, tag).code())
                participant.vote(joined, first.id, "WILL_WATCH")
                assertNull(creator.state(id).decisions.first().partnerDecision)
            }
            val carousel = compose.onNodeWithTag("swipe-deck")
            carousel.assertIsDisplayed().performTouchInput { swipeDown() }
            compose.waitForIdle()
            assertEquals(first.id, vm.viewState.value.current?.id)
            compose.onNodeWithContentDescription(activity.getString(R.string.watched)).assertDoesNotExist()
            capture("joint-deck", compose.onRoot())
            carousel.performTouchInput { swipeRight() }
            compose.waitUntil(12000) { vm.viewState.value.celebrations.firstOrNull()?.id == first.id }
            button(R.string.dialog_ok).performClick()
            compose.waitUntil(6000) { vm.viewState.value.celebrations.isEmpty() && !vm.viewState.value.busy }
            runBlocking {
                assertTrue(creator.vote(deck, first.id, "WILL_WATCH").match == true)
                deck.cards.drop(1).forEach { film ->
                    creator.vote(deck, film.id, "WONT_WATCH")
                    if (film.id != deck.cards.last().id) participant.vote(joined, film.id, "WILL_WATCH")
                }
                compose.waitUntil(12000) { vm.viewState.value.current == null }
                button(R.string.joint_finished).assertIsDisplayed()
                capture("joint-waiting", compose.onRoot())
                participant.vote(joined, deck.cards.last().id, "WILL_WATCH")
                assertEquals(listOf(first.id), creator.matches(id).map { it.id })
                assertEquals(before.sections, sections.overview("films/library/overview", host.auth).sections)
            }
            compose.waitUntil(12000) { vm.viewState.value.room?.status == "COMPLETED" }
            assertEquals(1, vm.viewState.value.room?.stats?.matches)
            capture("joint-results", compose.onRoot())
            button(R.string.joint_matches).performClick()
            compose.waitUntil(12000) { vm.viewState.value.history.size == 1 && !vm.viewState.value.busy }
            button(R.string.joint_resume).performScrollTo().performClick()
            runBlocking { participant.state(id) }
            compose.waitUntil(6000) { vm.viewState.value.room?.partner?.online == true }
            button(R.string.joint_next).performClick()
            var heartbeat = android.os.SystemClock.elapsedRealtime()
            compose.waitUntil(if (showAds) 120000 else 12000) {
                if (android.os.SystemClock.elapsedRealtime() - heartbeat > 5000) {
                    runBlocking { participant.state(id) }
                    heartbeat = android.os.SystemClock.elapsedRealtime()
                }
                vm.viewState.value.room?.round == 2 && !vm.viewState.value.busy
            }
            assertEquals(2, runBlocking { participant.state(id).round })
            compose.waitUntil(12000) { vm.viewState.value.canVote }
            val secondRound = requireNotNull(vm.viewState.value.room)
            val next = secondRound.cards.first()
            compose.onNodeWithContentDescription(activity.getString(R.string.will_watch)).performClick()
            compose.waitUntil(12000) { vm.viewState.value.current?.id != next.id }
            runBlocking { participant.vote(secondRound, next.id, "WILL_WATCH") }
            compose.waitUntil(12000) { vm.viewState.value.celebrations.firstOrNull()?.id == next.id }
            button(R.string.dialog_ok).performClick()
            compose.onNodeWithContentDescription(activity.getString(R.string.joint_close)).performClick()
            compose.waitForIdle()
            button(R.string.joint_close).performClick()
            compose.waitUntil(12000) { vm.viewState.value.room == null && !vm.viewState.value.busy }
            runBlocking {
                assertNull(participant.catalog(ContentType.FILM).room)
                val saved = SectionRepository(host, stack).overview(ContentType.FILM)
                assertEquals(setOf(first.id, next.id), saved.jointMatches.orEmpty().map { it.id }.toSet())
                assertEquals(before.sections, saved.sections)
                assertTrue(host.jointMatches.read(host.owner.value, ContentType.SERIES).isEmpty())
                compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
                val series = creator.catalog(ContentType.SERIES)
                assertEquals("series", series.contentType)
                val type = if (series.packs.any { !it.premium }) ContentType.SERIES else ContentType.FILM
                val room = participant.create(type, null)
                fun joinByCode(code: String) {
                    compose.waitForIdle()
                    button(R.string.joint_code).performClick()
                    compose.onNode(hasSetTextAction()).performTextInput(code.lowercase())
                    button(R.string.joint_submit).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                }
                joinByCode(room.code)
                compose.waitUntil(12000) { open != null && vm.viewState.value.canVote }
                assertEquals(type.apiKey, vm.viewState.value.room?.contentType)
                InstrumentationRegistry.getInstrumentation().sendStatus(
                    0, android.os.Bundle().apply { putString("joinedType", type.apiKey) }
                )
                participant.close(room.roomId)
                compose.waitUntil(12000) { vm.viewState.value.room == null }
                compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
                val other = JointRepository(profile(), stack)
                if (creator.catalog(type).sessionsRemaining == 1) {
                    val last = creator.create(type, null)
                    other.join(last.code)
                    creator.close(last.roomId)
                }
                assertEquals(0, creator.catalog(type).sessionsRemaining)
                val invite = other.create(type, null)
                joinByCode(invite.code)
                compose.waitUntil(12000) { open != null || entry.viewState.value.error != null }
                if (open == null) {
                    assertEquals(R.string.joint_join_limit, entry.viewState.value.error)
                    assertEquals(JointSheet.JOIN, entry.viewState.value.sheet)
                    compose.onNodeWithText(activity.getString(R.string.joint_reward)).assertDoesNotExist()
                    compose.runOnUiThread { entry.dismiss() }
                } else {
                    compose.waitUntil(12000) { vm.viewState.value.room?.roomId == invite.roomId }
                    assertEquals(0, creator.catalog(type).sessionsRemaining)
                }
                other.close(invite.roomId)
                assertTrue(other.catalog(type).room == null)
                if (InstrumentationRegistry.getArguments().getString("jointReward") == "true") {
                    check(BuildConfig.REWARDED_ID == "demo-rewarded-yandex")
                    compose.runOnUiThread { visit(type) }
                    compose.waitUntil(12000) { vm.viewState.value.catalog?.sessionsRemaining == 0 }
                    button(R.string.joint_limit).assertIsDisplayed()
                    button(R.string.joint_plan).assertIsDisplayed()
                    compose.onNodeWithText(activity.getString(R.string.joint_create)).assertDoesNotExist()
                    compose.onNodeWithText(activity.getString(R.string.joint_copy)).assertDoesNotExist()
                    button(R.string.joint_reward).performClick()
                    compose.waitUntil(120000) {
                        vm.viewState.value.notice == R.string.joint_reward_success &&
                            compose.runOnUiThread { activity.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.RESUMED }
                    }
                    assertEquals(1, creator.catalog(type).sessionsRemaining)
                }
                val films = saved.jointMatches.orEmpty().map { it.ui() }
                compose.runOnUiThread {
                    activity.setContent {
                        AppTheme {
                            Box(Modifier.padding(12.dp).testTag("saved")) {
                                JointMatches(mapOf(ContentType.FILM to films)) {}
                            }
                        }
                    }
                }
                button(R.string.joint_saved).assertIsDisplayed()
                compose.onNodeWithText(first.title).assertIsDisplayed().performClick()
                compose.waitForIdle()
                compose.onAllNodesWithText(first.title).assertCountEquals(2)
            }
        } finally {
            compose.runOnUiThread { activity.setContent {} }
            runBlocking {
                sessions.forEach {
                    try {
                        profiles.delete(it.auth, mapOf("confirmed" to true))
                    } finally {
                        it.jointMatches.clear(it.owner.value)
                        it.endSession()
                    }
                }
            }
        }
    }
}
