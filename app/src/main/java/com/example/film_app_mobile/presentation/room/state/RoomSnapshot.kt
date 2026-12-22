package com.example.film_app_mobile.presentation.room.state

import com.example.film_app_mobile.core.models.*

internal enum class RoomLimit { LIMIT, PARTNER_LIMIT, PREMIUM }

internal data class RoomSnapshot(
    val type: ContentType = ContentType.FILM,
    val catalog: JointCatalog? = null,
    val room: JointRoom? = null,
    val limit: RoomLimit? = null,
    val passing: Boolean = false,
    val paused: Boolean = false,
    val busy: Boolean = false,
    val offline: Boolean = false,
    val syncing: Boolean = false,
    val error: Int? = null,
    val notice: Int? = null,
    val celebrations: List<Film> = emptyList(),
    val login: String = "",
    val rewardId: String? = null,
) {
    val restoring: Boolean
        get() = room != null && room.status != "WAITING" && room.cards.isEmpty()

    val localError: Int?
        get() = error?.takeUnless {
            it == com.example.film_app_mobile.R.string.connection_error ||
                it == com.example.film_app_mobile.R.string.server_error
        }

    val hasRounds: Boolean
        get() = catalog?.unlimited == true || (catalog?.sessionsRemaining ?: 0) > 0

    val current: Film?
        get() = room?.remaining?.firstOrNull()

    val canVote: Boolean
        get() = !offline && !busy && !syncing && room?.status == "ACTIVE" &&
            !passing && !paused && room.connected && current != null && celebrations.isEmpty() && limit == null
}
