package com.example.film_app_mobile.navigation

import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal fun RoomSnapshot.destination(start: Page.RoomSetup, disconnected: Boolean): Page.Room {
    val currentRoom = room ?: return start
    val active = currentRoom.status == "ACTIVE"
    val guest = currentRoom.local && active && currentRoom.activeSeat == 2
    val unavailable = disconnected || offline || paused
    return when {
        guest && (passing || unavailable || current == null) -> Page.PhoneTransfer
        currentRoom.cards.isEmpty() -> Page.RoomLobby
        currentRoom.status == "COMPLETED" || active && current == null -> Page.RoomResults
        active && currentRoom.connected && !paused -> Page.RoomSwipe
        else -> Page.RoomLobby
    }
}
