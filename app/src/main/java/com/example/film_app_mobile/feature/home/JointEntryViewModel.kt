package com.example.film_app_mobile.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.feature.home.state.EntryState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
internal class JointEntryViewModel @Inject constructor(private val repo: JointRepository) : ViewModel() {
    private val _viewState = MutableStateFlow(EntryState())
    val viewState = _viewState.asStateFlow()
    private var refresh: Job? = null

    fun resume(type: ContentType) {
        refresh?.cancel()
        refresh = viewModelScope.launch {
            try {
                val room = repo.catalog(type).room
                _viewState.update { state ->
                    state.copy(roomType = ContentType.entries.find { it.apiKey == room?.contentType })
                }
            } catch (_: RequestFailure) {
                // The room screen retries the catalog on entry.
            }
        }
    }

    fun editCode(value: String) {
        val code = value.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.take(6).uppercase()
        _viewState.update { it.copy(joining = true, code = code, previousRoom = null, error = null) }
    }

    fun dismiss() {
        if (!viewState.value.busy) _viewState.update { EntryState(roomType = it.roomType) }
    }

    fun join(open: (ContentType) -> Unit) {
        val state = viewState.value
        if (state.busy || state.code.length != 6) return
        refresh?.cancel()
        _viewState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val old = repo.catalog(state.roomType ?: ContentType.FILM).room
                if (old != null && old.code != state.code && state.previousRoom != old.roomId) {
                    _viewState.update { it.copy(previousRoom = old.roomId) }
                    return@launch
                }
                val joined = repo.join(state.code)
                val type = ContentType.entries.first { it.apiKey == joined.contentType }
                _viewState.value = EntryState(roomType = type, busy = true)
                if (old != null && old.roomId != joined.roomId) {
                    val previousType = ContentType.entries.first { it.apiKey == old.contentType }
                    viewModelScope.launch { repo.refreshHistory(previousType) }
                }
                open(type)
            } catch (failure: RequestFailure) {
                val message = when (failure.code) {
                    "PARTNER_LIMIT_REACHED", "LIMIT_REACHED" -> R.string.joint_join_limit
                    "PREMIUM_REQUIRED" -> R.string.joint_join_premium
                    "ALREADY_IN_ROOM" -> R.string.joint_switch_unavailable
                    "SELF_JOIN" -> R.string.joint_self
                    "FULL" -> R.string.joint_full
                    "NOT_FOUND" -> R.string.joint_invalid
                    "BUSY" -> R.string.joint_busy
                    "INVALID_ROOM" -> R.string.joint_invalid_room
                    "RATE_LIMITED" -> R.string.joint_slow
                    else -> failure.messageId
                }
                _viewState.update { it.copy(error = message, previousRoom = null) }
            } finally {
                _viewState.update { it.copy(busy = false) }
            }
        }
    }
}
