package com.example.film_app_mobile.feature.roomLobby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.feature.roomLobby.state.lobbyState
import com.example.film_app_mobile.presentation.room.RoomSession
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal class RoomLobbyViewModel(private val session: RoomSession) : ViewModel() {
    val viewState = combine(session.snapshot, session.repo.profile) { snapshot, profile ->
        snapshot.lobbyState(profile?.avatarUrl)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        session.snapshot.value.lobbyState(session.repo.currentProfile?.avatarUrl),
    )

    fun refresh() = session.refresh()
}
