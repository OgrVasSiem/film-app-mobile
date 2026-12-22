package com.example.film_app_mobile.components.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.components.room.state.RoomDialogState
import com.example.film_app_mobile.components.room.state.RoomPanel
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.room.RoomSession
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal class RoomDialogsViewModel(private val session: RoomSession) : ViewModel() {
    private val _viewState = MutableStateFlow(RoomDialogState())
    val viewState = _viewState.asStateFlow()

    init {
        viewModelScope.launch {
            session.snapshot.map { Triple(it.room?.roomId, it.room?.round, it.room?.activeSeat) }
                .distinctUntilChanged()
                .collect { _viewState.value = RoomDialogState() }
        }
    }

    fun matches() = present(RoomPanel.HISTORY)

    fun confirmClose() = present(RoomPanel.CLOSE)

    private fun present(panel: RoomPanel) {
        session.clearError()
        _viewState.value = RoomDialogState(panel)
    }

    fun detail(film: Film?) = _viewState.update { it.copy(detail = film) }

    fun dismiss() {
        if (session.snapshot.value.busy) return
        _viewState.value = RoomDialogState()
        session.limit(null)
    }

    fun hideGuestContent() {
        _viewState.value = RoomDialogState()
    }

    fun close() = session.submit { session.leave() }

    fun reward(eventId: String) = session.submit {
        session.rememberReward(eventId)
        session.rewardGranted(session.repo.reward(eventId))
        session.catalog()
    }
}
