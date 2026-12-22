package com.example.film_app_mobile.presentation.room.state

import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.JointRoom

internal fun RoomSnapshot.withRoom(room: JointRoom, additions: List<Film>): RoomSnapshot {
    val previous = this.room ?: return this
    val same = room.round == previous.round && room.activeSeat == previous.activeSeat
    val transfer = room.local && room.status == "ACTIVE" && room.activeSeat == 2
    return copy(
        room = room,
        syncing = false,
        offline = false,
        paused = false,
        passing = transfer && (!same || previous.cards.isEmpty() || passing),
        limit = if (same) limit else null,
        error = if (offline || paused || error == R.string.server_error) null else error,
        celebrations = if (same) celebrations + additions else additions,
    )
}
