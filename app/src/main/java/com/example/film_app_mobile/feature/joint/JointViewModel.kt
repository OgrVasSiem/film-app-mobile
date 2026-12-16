package com.example.film_app_mobile.feature.joint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.feature.joint.state.JointSheet
import com.example.film_app_mobile.feature.joint.state.JointState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
internal class JointViewModel @Inject constructor(
    private val repo: JointRepository,
) : ViewModel() {
    private val _viewState = MutableStateFlow(JointState())
    val viewState = _viewState.asStateFlow()
    private val requests = Mutex()

    init {
        viewModelScope.launch {
            var premium = repo.profile.value?.premium
            repo.profile.collect { profile ->
                _viewState.update { it.copy(login = profile?.login.orEmpty()) }
                if (profile != null && premium != profile.premium && viewState.value.catalog != null) {
                    reconcileCatalog()
                }
                premium = profile?.premium
            }
        }
    }

    fun editCode(text: String) {
        val code = text.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
            .take(6).uppercase()
        _viewState.update { it.copy(code = code, error = null) }
    }

    fun present(sheet: JointSheet?) {
        _viewState.update {
            it.copy(sheet = sheet, error = null, notice = null)
        }
    }

    fun dismiss() {
        if (viewState.value.busy) return
        _viewState.update {
            it.copy(
                sheet = null,
                error = null,
            )
        }
    }

    fun showDetail(film: FilmDto?) {
        _viewState.update { it.copy(detail = film) }
    }

    fun dismissMatch() {
        _viewState.update { it.copy(celebrations = it.celebrations.drop(1)) }
    }

    fun select(pack: JointPackDto?) {
        if (pack?.premium == true && repo.profile.value?.premium != true) {
            present(JointSheet.PREMIUM)
        } else {
            _viewState.update { it.copy(selected = pack?.id, error = null) }
        }
    }

    fun selectType(type: ContentType) {
        if (type != viewState.value.type) {
            _viewState.update { it.copy(type = type, selected = null, catalog = null) }
            refresh()
        }
    }

    fun start(type: ContentType) {
        if (viewState.value.catalog != null || viewState.value.busy) return
        _viewState.update {
            it.copy(type = type)
        }
    }

    fun claimExitAd(room: JointRoomDto) = repo.claimExitAd(room)

    fun refresh() = submit { catalog() }

    fun resume() {
        val state = viewState.value
        if (state.busy) return
        if (state.catalog == null) refresh() else reconcileCatalog()
    }

    private suspend fun catalog() {
        val type = viewState.value.type
        val initial = repo.catalog(type)
        val activeType = ContentType.entries.find { it.apiKey == initial.room?.contentType } ?: type
        val result = if (activeType == type) initial else repo.catalog(activeType)
        _viewState.update { state ->
            val same = result.room != null && result.room?.roomId == state.room?.roomId
            state.copy(
                catalog = result,
                type = activeType,
                room = if (same) state.room else result.room,
                syncing = if (same) state.syncing else result.room != null,
                offline = state.offline && same,
                selected = state.selected?.takeIf { id -> activeType == type && result.packs.any { it.id == id } },
            )
        }
    }

    fun create() = submit {
        val before = viewState.value
        if (!before.canCreate) return@submit
        // Остаток мог измениться, пока пользователь выбирал подборку.
        catalog()
        val state = viewState.value
        if (!state.canCreate || state.type != before.type || state.selected != before.selected) return@submit
        enter(repo.create(state.type, state.selected))
    }

    fun join(open: (ContentType) -> Unit) = submit {
        val state = viewState.value
        if (state.code.length != 6 || state.rateLimited) return@submit
        val joined = repo.join(state.code)
        val type = ContentType.entries.first { it.apiKey == joined.contentType }
        _viewState.update { it.copy(code = "", sheet = null) }
        open(type)
    }

    fun next() = submit {
        val room = viewState.value.room ?: return@submit
        if (!room.creator || room.status != "COMPLETED") return@submit
        if (viewState.value.hasRounds) enter(repo.next(room)) else present(JointSheet.LIMIT)
    }

    private suspend fun enter(room: JointRoomDto) {
        _viewState.update {
            it.copy(
                room = room,
                type = ContentType.entries.first { type -> type.apiKey == room.contentType },
                syncing = true,
                sheet = null,
                code = "",
                history = emptyList(),
                celebrations = emptyList(),
            )
        }
        catalog()
    }

    fun close() = submit {
        val room = viewState.value.room ?: return@submit
        repo.close(room.roomId)
        clearRoom()
        catalog()
    }

    private fun clearRoom(message: Int? = null) {
        _viewState.update {
            JointState(type = it.type, login = it.login, notice = message, catalog = it.catalog?.copy(room = null))
        }
    }

    fun matches() = submit {
        val room = viewState.value.room ?: return@submit
        present(JointSheet.MATCHES)
        _viewState.update { it.copy(history = emptyList()) }
        val films = repo.matches(room.roomId)
        _viewState.update { it.copy(history = films) }
    }

    fun vote(id: Long, decision: String, reject: () -> Unit) {
        val before = viewState.value
        if (!before.canVote || before.current?.id != id ||
            (decision != "WILL_WATCH" && decision != "WONT_WATCH")
        ) return reject()
        val room = before.room ?: return reject()
        submit(onFailure = reject) {
            val live = viewState.value.room ?: return@submit reject()
            if (live.round != room.round || live.roomId != room.roomId ||
                live.partner?.online != true || viewState.value.current?.id != id
            ) return@submit reject()
            _viewState.update { it.copy(syncing = true) }
            val vote = repo.vote(live, id, decision)
            val updated = live.copy(
                decisions = live.decisions.filterNot { it.filmId == id } + vote,
                matches = if (vote.match == true) (live.matches + id).distinct() else live.matches,
            )
            applyRoom(updated)
        }
    }

    private fun applyRoom(room: JointRoomDto) {
        _viewState.update { state ->
            val prior = state.room
            val same = prior?.roomId == room.roomId && prior.round == room.round
            val additions = if (same && prior?.partner != null) {
                room.cards.filter { it.id in room.matches && it.id !in prior.matches }
            } else emptyList()
            state.copy(
                room = room,
                syncing = false,
                offline = false,
                error = if (state.offline) null else state.error,
                celebrations = if (same) state.celebrations + additions else emptyList(),
                history = if (same) state.history else emptyList(),
                detail = if (same) state.detail else null,
            )
        }
    }

    suspend fun observeRoom(id: Long) {
        var interval = 1250L
        while (currentCoroutineContext().isActive) {
            requests.withLock {
                val state = viewState.value
                val before = state.room
                if (before == null || before.roomId != id) return
                try {
                    val room = repo.state(id, force = state.syncing || state.offline)
                    applyRoom(room)
                    if (before.round != room.round) catalog()
                    if (state.sheet == JointSheet.MATCHES &&
                        (before.matches != room.matches || before.round != room.round)
                    ) {
                        val history = repo.matches(id)
                        _viewState.update { it.copy(history = history) }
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

    fun reward(eventId: String) = submit {
        _viewState.update { it.copy(rewardId = eventId) }
        val reward = repo.reward(eventId)
        _viewState.update {
            it.copy(
                catalog = it.catalog?.copy(sessionsRemaining = reward.sessionsRemaining),
                rewardId = null,
                notice = R.string.joint_reward_success,
                sheet = null,
            )
        }
        catalog()
    }

    private fun submit(onFailure: () -> Unit = {}, action: suspend () -> Unit) {
        if (viewState.value.busy) return
        _viewState.update { it.copy(busy = true, error = null, notice = null) }
        viewModelScope.launch {
            try {
                requests.withLock { action() }
            } catch (failure: RequestFailure) {
                handle(failure)
                onFailure()
            } finally {
                _viewState.update { it.copy(busy = false) }
            }
        }
    }

    private fun reconcileCatalog() {
        viewModelScope.launch {
            viewState.first { !it.busy }
            requests.withLock {
                try {
                    catalog()
                } catch (failure: RequestFailure) {
                    _viewState.update { it.copy(error = failure.messageId) }
                }
            }
        }
    }

    private fun handle(failure: RequestFailure) {
        val state = viewState.value
        if (state.sheet == JointSheet.JOIN) {
            val message = when (failure.code) {
                "LIMIT_REACHED", "PARTNER_LIMIT_REACHED" -> R.string.joint_join_limit
                "PREMIUM_REQUIRED" -> R.string.joint_join_premium
                "ALREADY_IN_ROOM" -> R.string.joint_switch_unavailable
                "NOT_FOUND" -> R.string.joint_invalid
                else -> null
            }
            if (message != null) {
                _viewState.update { it.copy(error = message) }
                return
            }
        }
        when (failure.code) {
            "NOT_FOUND" -> {
                clearRoom(R.string.joint_expired)
                reconcileCatalog()
            }
            "LIMIT_REACHED" -> _viewState.update { current ->
                current.copy(
                    catalog = current.catalog?.copy(unlimited = false, sessionsRemaining = 0),
                    sheet = if (current.room?.status == "COMPLETED") JointSheet.LIMIT else null,
                )
            }
            "PARTNER_LIMIT_REACHED" -> present(JointSheet.PARTNER_LIMIT)
            "PREMIUM_REQUIRED" -> present(JointSheet.PREMIUM)
            "REWARD_NOT_NEEDED" -> {
                _viewState.update { it.copy(rewardId = null, sheet = null) }
                reconcileCatalog()
            }
            "ALREADY_IN_ROOM" -> {
                _viewState.update { it.copy(sheet = null, notice = R.string.joint_already) }
                reconcileCatalog()
            }
            "RATE_LIMITED" -> {
                _viewState.update { it.copy(rateLimited = true, error = R.string.joint_slow) }
                viewModelScope.launch {
                    delay(60000)
                    _viewState.update { it.copy(rateLimited = false, error = null) }
                }
            }
            "STALE_ROUND", "ALREADY_DECIDED", "HOST_ONLY", "NOT_FINISHED", "CARD_NOT_FOUND",
            "WAITING", "PARTNER_OFFLINE" -> _viewState.update { it.copy(syncing = true) }
            else -> {
                val message = when (failure.code) {
                    "SELF_JOIN" -> R.string.joint_self
                    "FULL" -> R.string.joint_full
                    "EMPTY_DECK" -> R.string.joint_empty
                    else -> failure.messageId
                }
                _viewState.update {
                    it.copy(error = message, offline = message == R.string.connection_error)
                }
            }
        }
    }
}
