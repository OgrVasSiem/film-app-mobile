package com.example.film_app_mobile

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.JointDecision
import com.example.film_app_mobile.core.models.JointPartner
import com.example.film_app_mobile.core.models.JointRoom
import com.example.film_app_mobile.core.models.JointStats
import com.example.film_app_mobile.feature.roomResults.state.PlayerScore
import com.example.film_app_mobile.feature.roomResults.state.resultsState
import com.example.film_app_mobile.feature.roomSwipe.state.swipeState
import com.example.film_app_mobile.navigation.Page
import com.example.film_app_mobile.navigation.destination
import com.example.film_app_mobile.navigation.state.navigationState
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot
import com.example.film_app_mobile.presentation.room.state.withRoom
import org.junit.Assert.*
import org.junit.Test

class RoomScreenStateTest {
    private val setup = Page.RoomSetup(ContentType.FILM)
    private val active = JointRoom(
        roomId = 7,
        creator = true,
        contentType = "films",
        round = 1,
        mode = "LOCAL",
        activeSeat = 1,
        status = "ACTIVE",
        version = 1,
        total = 2,
        cards = (1L..2L).map { Film(it, "Title", "", null, null, null, emptyList(), null, emptyList()) },
    )

    @Test
    fun changingSeatsRequiresTransferBeforeShowingGuestCards() {
        val first = RoomSnapshot(room = active)
        val transfer = first.withRoom(active.copy(activeSeat = 2, version = 2), emptyList())
        assertEquals(Page.PhoneTransfer, transfer.destination(setup, false))
        assertNull(transfer.swipeState())
        val ready = transfer.copy(passing = false)
        assertEquals(Page.RoomSwipe, ready.destination(setup, false))
        assertTrue(requireNotNull(ready.swipeState()).guest)
        assertEquals(Page.PhoneTransfer, ready.destination(setup, true))
    }

    @Test
    fun aVoteAdvancesOnlyTheDeckUntilTheLastCard() {
        val initial = RoomSnapshot(room = active)
        val votes = active.cards.map { JointDecision(it.id, decision = "WILL_WATCH") }
        val after = initial.copy(room = active.copy(decisions = votes.take(1)))
        assertEquals(initial.navigationState(setup, false), after.navigationState(setup, false))
        assertEquals(2L, requireNotNull(after.swipeState()).cards.first().id)
        val finished = initial.copy(room = active.copy(decisions = votes))
        assertEquals(Page.RoomResults, finished.destination(setup, false))
        assertFalse(requireNotNull(finished.resultsState()).canStart)
        assertNull(finished.swipeState())
    }

    @Test
    fun companyResultsUseAllParticipantsInOrder() {
        val room = active.copy(
            mode = "COMPANY",
            capacity = 3,
            status = "COMPLETED",
            players = listOf("a", "b", "c").map { JointPartner(it, true) },
            stats = JointStats(yesByPlayer = listOf(2, 0, 1), matches = 0),
        )
        val results = requireNotNull(RoomSnapshot(room = room).resultsState())
        assertEquals(
            listOf(PlayerScore("a", 2, 0), PlayerScore("b", 0, 2), PlayerScore("c", 1, 1)),
            results.scores,
        )
        assertTrue(results.canStart)
    }
}
