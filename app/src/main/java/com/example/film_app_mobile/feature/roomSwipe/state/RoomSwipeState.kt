package com.example.film_app_mobile.feature.roomSwipe.state

import com.example.film_app_mobile.core.models.JointPartner
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class RoomSwipeState(
    val type: ContentType,
    val seat: Int?,
    val guest: Boolean,
    val title: String?,
    val premium: Boolean,
    val cards: List<Film>,
    val decisions: Int,
    val total: Int,
    val matches: Int?,
    val companions: List<JointPartner>,
    val busy: Boolean,
    val canVote: Boolean,
    val error: Int?,
)

internal fun RoomSnapshot.swipeState(): RoomSwipeState? {
    val active = room ?: return null
    if (passing || active.status != "ACTIVE" || current == null) return null
    val pack = catalog?.packs?.find { it.id == active.packId }
    val guest = active.local && active.activeSeat == 2
    return RoomSwipeState(
        type = type,
        seat = active.activeSeat,
        guest = guest,
        title = if (guest) active.players.getOrNull(1)?.login else pack?.title,
        premium = pack?.premium == true,
        cards = active.remaining.take(3),
        decisions = active.cards.size - active.remaining.size,
        total = active.total,
        matches = active.matches.size.takeUnless { active.local },
        companions = active.companions,
        busy = busy,
        canVote = canVote,
        error = localError,
    )
}
