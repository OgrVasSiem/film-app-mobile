package com.example.film_app_mobile.feature.phoneTransfer.state

import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class PhoneTransferState(
    val name: String,
    val offline: Boolean,
)

internal fun RoomSnapshot.transferState() = PhoneTransferState(
    name = room?.players?.getOrNull(1)?.login.orEmpty(),
    offline = offline || paused || current == null,
)
