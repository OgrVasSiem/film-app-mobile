package com.example.film_app_mobile.components.room.state

import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class RoundOfferState(
    val remaining: Int?,
    val adsEnabled: Boolean,
    val busy: Boolean,
    val rewardId: String?,
)

internal fun RoomSnapshot.roundOffer() = RoundOfferState(
    remaining = catalog?.sessionsRemaining,
    adsEnabled = catalog?.adsEnabled != false,
    busy = busy,
    rewardId = rewardId,
)
