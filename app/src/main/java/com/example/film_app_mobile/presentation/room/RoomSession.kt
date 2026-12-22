package com.example.film_app_mobile.presentation.room

import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.presentation.room.state.RoomLimit
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot
import com.example.film_app_mobile.presentation.room.state.withFailure
import com.example.film_app_mobile.presentation.room.state.withRoom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// One request queue per visit. Changing screen must not cancel a vote or start a second poll.
internal class RoomSession(
    val repo: JointRepository,
    private val scope: CoroutineScope,
) {
    private val _snapshot = MutableStateFlow(RoomSnapshot())
    val snapshot = _snapshot.asStateFlow()
    private val requests = Mutex()
    private val observer = RoomObserver(repo, requests, snapshot, ::applyRoom, ::catalog, ::handle)

    init {
        scope.launch {
            var premium = repo.currentProfile?.premium
            repo.profile.collect { profile ->
                _snapshot.update { it.copy(login = profile?.login.orEmpty()) }
                if (profile != null && premium != profile.premium && snapshot.value.catalog != null) {
                    reconcileCatalog()
                }
                premium = profile?.premium
            }
        }
    }

    fun limit(value: RoomLimit?) {
        _snapshot.update { it.copy(limit = value, error = null, notice = null) }
    }

    fun clearError() {
        _snapshot.update { it.copy(error = null) }
    }

    fun dismissMatch() {
        _snapshot.update { it.copy(celebrations = it.celebrations.drop(1)) }
    }

    fun selectType(type: ContentType) {
        if (type != snapshot.value.type) {
            _snapshot.update { it.copy(type = type, catalog = null) }
            refresh()
        }
    }

    fun start(type: ContentType) {
        if (snapshot.value.catalog != null || snapshot.value.busy) return
        _snapshot.update {
            it.copy(type = type)
        }
    }

    fun refresh() = submit { catalog() }

    fun resume() {
        val state = snapshot.value
        if (state.busy) return
        if (state.catalog == null) refresh() else reconcileCatalog()
    }

    suspend fun catalog() {
        val type = snapshot.value.type
        val initial = repo.catalog(type)
        val activeType = ContentType.entries.find { it.apiKey == initial.room?.contentType } ?: type
        val result = if (activeType == type) initial else repo.catalog(activeType)
        _snapshot.update { state ->
            val same = result.room != null && result.room?.roomId == state.room?.roomId
            state.copy(
                catalog = result,
                type = activeType,
                room = if (same) state.room else result.room,
                passing = if (same) state.passing else result.room?.let {
                    it.local && it.status == "ACTIVE" && it.activeSeat == 2
                } == true,
                paused = same && state.paused,
                celebrations = if (same) state.celebrations else emptyList(),
                syncing = if (same) state.syncing else result.room != null,
                offline = state.offline && same,
                error = state.error?.takeUnless { it == R.string.connection_error || it == R.string.server_error },
            )
        }
    }

    suspend fun enter(room: JointRoom) {
        _snapshot.update {
            it.copy(
                room = room,
                type = ContentType.entries.first { type -> type.apiKey == room.contentType },
                syncing = true,
                limit = null,
                passing = room.local && room.status == "ACTIVE" && room.activeSeat == 2,
                paused = false,
                celebrations = emptyList(),
            )
        }
        catalog()
    }

    private fun refreshHistory() {
        val type = snapshot.value.type
        scope.launch { repo.refreshHistory(type) }
    }

    private fun clearRoom(message: Int? = null) {
        _snapshot.update {
            RoomSnapshot(
                type = it.type,
                login = it.login,
                notice = message,
                busy = it.busy,
                catalog = it.catalog?.copy(room = null),
            )
        }
    }

    suspend fun recordVote(room: JointRoom, id: Long, decision: String) {
        _snapshot.update { it.copy(syncing = true) }
        repo.vote(room, id, decision)
        applyRoom(repo.state(room.roomId, force = true))
    }

    fun ready() {
        _snapshot.update { it.copy(passing = false) }
    }

    fun protectGuest() {
        _snapshot.update {
            if (it.room?.local == true && it.room.activeSeat == 2 && it.room.status == "ACTIVE") {
                it.copy(passing = true, limit = null, celebrations = emptyList())
            } else it
        }
    }

    private fun applyRoom(room: JointRoom) {
        val previous = snapshot.value.room ?: return
        if (previous.roomId != room.roomId || room.version < previous.version || room.round < previous.round) return
        val additions = if (previous.cards.isEmpty() || (room.local && room.status != "COMPLETED")) {
            emptyList()
        } else {
            room.cards.filter { it.id in room.matches && it.id !in previous.matches && repo.claimMatch(room, it.id) }
        }
        if (room.status == "COMPLETED" && (previous.status != "COMPLETED" || previous.cards.isEmpty())) refreshHistory()
        _snapshot.update { it.withRoom(room, additions) }
    }

    suspend fun observeRoom(id: Long) = observer.observe(id)

    fun rewardGranted(remaining: Int?) {
        _snapshot.update {
            it.copy(
                catalog = it.catalog?.copy(sessionsRemaining = remaining),
                rewardId = null,
                notice = R.string.joint_reward_success,
                limit = null,
            )
        }
    }

    fun rememberReward(eventId: String) {
        _snapshot.update { it.copy(rewardId = eventId) }
    }

    suspend fun leave() {
        val room = snapshot.value.room ?: return
        repo.close(room.roomId)
        refreshHistory()
        clearRoom()
        catalog()
    }

    fun submit(onFailure: () -> Unit = {}, action: suspend () -> Unit) {
        if (snapshot.value.busy) return
        _snapshot.update { it.copy(busy = true, error = null, notice = null) }
        scope.launch {
            try {
                requests.withLock { action() }
            } catch (failure: RequestFailure) {
                handle(failure)
                onFailure()
            } finally {
                _snapshot.update { it.copy(busy = false) }
            }
        }
    }

    private fun reconcileCatalog() {
        scope.launch {
            snapshot.first { !it.busy }
            requests.withLock {
                try {
                    catalog()
                } catch (failure: RequestFailure) {
                    _snapshot.update { it.copy(error = failure.messageId) }
                }
            }
        }
    }

    private fun handle(failure: RequestFailure) {
        if (failure.code == "NOT_FOUND") {
            if (snapshot.value.room != null) refreshHistory()
            clearRoom(R.string.joint_expired)
            reconcileCatalog()
            return
        }
        _snapshot.update { it.withFailure(failure) }
        if (failure.code == "REWARD_NOT_NEEDED" || failure.code == "ALREADY_IN_ROOM") {
            reconcileCatalog()
        }
    }
}
