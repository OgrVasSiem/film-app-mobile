package com.example.film_app_mobile.presentation.room

import com.example.film_app_mobile.core.models.JointRoom
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class RoomObserver(
    private val repo: JointRepository,
    private val requests: Mutex,
    private val viewState: StateFlow<RoomSnapshot>,
    private val applyRoom: (JointRoom) -> Unit,
    private val catalog: suspend () -> Unit,
    private val handle: (RequestFailure) -> Unit,
) {
    suspend fun observe(id: Long) {
        var interval = 1250L
        var waitingPolls = 0
        while (currentCoroutineContext().isActive) {
            requests.withLock {
                val state = viewState.value
                val before = state.room
                if (before == null || before.roomId != id) return
                try {
                    val room = repo.state(id, force = state.syncing || state.offline)
                    applyRoom(room)
                    val waiting = room.status == "WAITING" && room.creator && state.catalog?.unlimited != true
                    if (before.round != room.round || before.status == "WAITING" && room.status == "ACTIVE" ||
                        waiting && ++waitingPolls >= 4
                    ) {
                        waitingPolls = 0
                        catalog()
                    }
                    interval = 1250L
                } catch (failure: RequestFailure) {
                    handle(failure)
                    interval = (interval * 2).coerceAtMost(10000L)
                    if (failure.code == "NOT_FOUND") return
                }
            }
            delay(interval)
        }
    }
}
