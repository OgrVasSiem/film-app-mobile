package com.example.film_app_mobile.presentation.room.state

import com.example.film_app_mobile.R
import com.example.film_app_mobile.data.error.RequestFailure

internal fun RoomSnapshot.withFailure(failure: RequestFailure): RoomSnapshot =
    when (failure.code) {
        "LIMIT_REACHED" -> copy(
            catalog = catalog?.copy(unlimited = false, sessionsRemaining = 0),
            limit = if (room?.status == "COMPLETED") RoomLimit.LIMIT else null,
        )
        "PARTNER_LIMIT_REACHED" -> copy(limit = RoomLimit.PARTNER_LIMIT, error = null)
        "PREMIUM_REQUIRED" -> copy(limit = RoomLimit.PREMIUM, error = null)
        "REWARD_NOT_NEEDED" -> copy(rewardId = null, limit = null)
        "ALREADY_IN_ROOM" -> copy(limit = null, notice = R.string.joint_already)
        "RATE_LIMITED" -> copy(error = R.string.joint_slow)
        "PARTNER_OFFLINE" -> copy(paused = true, syncing = true)
        "WRONG_TURN", "INVALID_SEAT", "STALE_ROUND", "ALREADY_DECIDED",
        "HOST_ONLY", "NOT_FINISHED", "CARD_NOT_FOUND", "WAITING" -> copy(syncing = true)
        else -> {
            val message = when (failure.code) {
                "BUSY" -> R.string.joint_busy
                "INVALID_ROOM" -> R.string.joint_invalid_room
                "SELF_JOIN" -> R.string.joint_self
                "FULL" -> R.string.joint_full
                "EMPTY_DECK" -> R.string.joint_empty
                else -> failure.messageId
            }
            copy(error = message, offline = message == R.string.connection_error)
        }
    }
