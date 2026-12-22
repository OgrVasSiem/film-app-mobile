package com.example.film_app_mobile.feature.roomSwipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.feature.roomSwipe.state.swipeState
import com.example.film_app_mobile.presentation.room.RoomSession
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class RoomSwipeViewModel(private val session: RoomSession) : ViewModel() {
    val viewState = session.snapshot
        .map { it.swipeState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, session.snapshot.value.swipeState())

    fun vote(id: Long, decision: String, reject: () -> Unit) {
        val before = session.snapshot.value
        val room = before.room ?: return reject()
        if (!before.canVote || before.current?.id != id ||
            (decision != "WILL_WATCH" && decision != "WONT_WATCH")
        ) return reject()

        session.submit(onFailure = reject) {
            // A poll in front of this vote may have advanced the round or the local seat.
            val latest = session.snapshot.value
            val live = latest.room ?: return@submit reject()
            if (live.roomId != room.roomId || live.round != room.round || live.activeSeat != room.activeSeat ||
                !live.connected || latest.passing || latest.paused || latest.current?.id != id
            ) return@submit reject()
            session.recordVote(live, id, decision)
        }
    }
}
