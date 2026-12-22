package com.example.film_app_mobile.feature.roomLobby.state

import com.example.film_app_mobile.components.room.state.RoundOfferState
import com.example.film_app_mobile.components.room.state.roundOffer
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.JointCatalog
import com.example.film_app_mobile.core.models.JointRoom
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class RoomLobbyState(
    val room: JointRoom,
    val type: ContentType,
    val title: String?,
    val avatarUrl: String?,
    val catalog: JointCatalog?,
    val restoring: Boolean,
    val hasRounds: Boolean,
    val busy: Boolean,
    val offline: Boolean,
    val error: Int?,
    val notice: Int?,
    val offer: RoundOfferState,
) {
    val showInvitation = room.status == "WAITING" && room.code.isNotBlank() && (!room.creator || hasRounds)
}

internal fun RoomSnapshot.lobbyState(profileAvatar: String? = null): RoomLobbyState? {
    val active = room ?: return null
    return RoomLobbyState(
        room = active,
        avatarUrl = active.players.firstOrNull { it.me }?.avatarUrl ?: profileAvatar,
        type = type,
        title = catalog?.packs?.find { it.id == active.packId }?.title,
        catalog = catalog,
        restoring = restoring,
        hasRounds = hasRounds,
        busy = busy,
        offline = offline,
        error = localError,
        notice = notice,
        offer = roundOffer(),
    )
}
