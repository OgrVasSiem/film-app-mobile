package com.example.film_app_mobile.feature.joint.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.*

internal enum class JointSheet { JOIN, MATCHES, CLOSE, LIMIT, PARTNER_LIMIT, PREMIUM }

internal data class JointState(
    val type: ContentType = ContentType.FILM,
    val catalog: JointCatalogDto? = null,
    val selected: Long? = null,
    val room: JointRoomDto? = null,
    val sheet: JointSheet? = null,
    val code: String = "",
    val busy: Boolean = false,
    val offline: Boolean = false,
    val syncing: Boolean = false,
    val error: Int? = null,
    val notice: Int? = null,
    val history: List<FilmDto> = emptyList(),
    val celebrations: List<FilmDto> = emptyList(),
    val detail: FilmDto? = null,
    val login: String = "",
    val rateLimited: Boolean = false,
    val rewardId: String? = null,
) {
    val hasRounds: Boolean
        get() = catalog?.unlimited == true || (catalog?.sessionsRemaining ?: 0) > 0

    val canCreate: Boolean
        get() = room == null && hasRounds && !catalog?.packs.isNullOrEmpty()

    val current: FilmDto?
        get() = room?.cards?.firstOrNull { film ->
            room.decisions.none { it.filmId == film.id && it.decision != null }
        }

    val canVote: Boolean
        get() = !offline && !busy && !syncing && room?.status == "ACTIVE" &&
            room.partner?.online == true && current != null && celebrations.isEmpty() && sheet == null && detail == null
}
