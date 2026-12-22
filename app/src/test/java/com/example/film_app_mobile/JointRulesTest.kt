package com.example.film_app_mobile

import com.example.film_app_mobile.components.deck.needsSwipeAd
import com.example.film_app_mobile.core.models.forGroup
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.core.network.dto.JointGroupDto
import com.example.film_app_mobile.core.network.dto.Overview
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.feature.roomSetup.state.RoomDraft
import com.example.film_app_mobile.feature.roomSetup.state.RoomMode
import org.junit.Assert.*
import org.junit.Test

class JointRulesTest {
    @Test
    fun nativeCardIsEverySixteenthSlotAndNeverRepeatedAfterUndo() {
        val positions = (0..60).filter { needsSwipeAd(true, it, 0) }
        assertEquals(listOf(16, 32, 48, 64), positions.mapIndexed { index, n -> n + index + 1 })
        assertFalse(needsSwipeAd(true, 15, 15))
        assertFalse(needsSwipeAd(false, 15, 0))
    }

    @Test
    fun draftValidatesCapacityAndLocalName() {
        for (n in 2..9) assertEquals(n in 3..8, RoomDraft(RoomMode.COMPANY, n).valid)
        val local = RoomDraft(RoomMode.LOCAL, 8, " Саша ")
        assertEquals("Саша", local.guest)
        assertEquals(2, local.capacity)
        assertFalse(local.copy(name = "  ").valid)
        assertTrue(local.copy(name = "a".repeat(32)).valid)
        assertFalse(local.copy(name = "a".repeat(33)).valid)
        assertNull(local.copy(mode = RoomMode.COMPANY).guest)
    }

    @Test
    fun oldServerStaysFlatAndLegacyDoesNotShadowRealKeys() {
        val cards = (1L..3L).map {
            FilmDto(it, "Film $it", "", null, null, null, emptyList(), null, emptyList())
        }
        val old = Overview(emptyMap(), cards)
        assertTrue(old.ui().jointGroups.isEmpty())
        val history = old.copy(jointGroups = listOf(
            JointGroupDto("legacy", "PAIR", listOf("Ира"), listOf(2, 1, 2)),
            JointGroupDto("two", "PAIR", listOf("Ира"), listOf(1)),
        )).ui()
        val groups = history.jointGroups
        assertEquals(3, groups.map { it.key }.distinct().size)
        assertEquals(listOf(2L, 1L), history.jointMatches.forGroup(groups, "legacy").map { it.id })
        assertEquals(listOf(1L), history.jointMatches.forGroup(groups, "two").map { it.id })
        assertEquals(listOf(3L), groups.single { it.kind == "LEGACY" }.filmIds)
    }
}
