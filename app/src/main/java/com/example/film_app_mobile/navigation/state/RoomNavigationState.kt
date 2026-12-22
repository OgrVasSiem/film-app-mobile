package com.example.film_app_mobile.navigation.state

import com.example.film_app_mobile.R
import com.example.film_app_mobile.navigation.Page
import com.example.film_app_mobile.navigation.destination
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class RoomNavigationState(
    val page: Page.Room,
    val roomId: Long?,
    val round: Int?,
    val adsEnabled: Boolean,
    val restoring: Boolean,
    val request: RequestStatus,
)

internal fun RoomSnapshot.navigationState(start: Page.RoomSetup, offline: Boolean): RoomNavigationState {
    val networkError = error?.takeIf { it == R.string.connection_error || it == R.string.server_error }
    return RoomNavigationState(
        page = destination(start, offline),
        roomId = room?.roomId,
        round = room?.round,
        adsEnabled = catalog?.adsEnabled == true,
        restoring = restoring,
        request = networkError?.let { RequestStatus.Error(it, autoRetry = room == null) }
            ?: RequestStatus.Success,
    )
}
