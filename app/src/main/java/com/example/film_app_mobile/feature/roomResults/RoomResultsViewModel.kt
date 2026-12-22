package com.example.film_app_mobile.feature.roomResults

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.feature.roomResults.state.resultsState
import com.example.film_app_mobile.presentation.room.RoomSession
import com.example.film_app_mobile.presentation.room.state.RoomLimit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class RoomResultsViewModel(private val session: RoomSession) : ViewModel() {
    val viewState = session.snapshot
        .map { it.resultsState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, session.snapshot.value.resultsState())

    fun next() {
        val before = viewState.value ?: return
        if (!before.canStart) return
        session.submit {
            val snapshot = session.snapshot.value
            val room = snapshot.room ?: return@submit
            if (!room.creator || room.status != "COMPLETED" ||
                room.roomId != before.room.roomId || room.round != before.room.round
            ) return@submit
            if (snapshot.hasRounds) {
                session.enter(session.repo.next(room))
            } else {
                session.limit(RoomLimit.LIMIT)
            }
        }
    }
}
