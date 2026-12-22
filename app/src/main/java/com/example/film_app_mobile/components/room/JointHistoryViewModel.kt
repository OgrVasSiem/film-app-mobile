package com.example.film_app_mobile.components.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.components.room.state.JointHistoryState
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.JointRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class JointHistoryViewModel @Inject constructor(
    private val repo: JointRepository,
) : ViewModel() {
    private val _viewState = MutableStateFlow(JointHistoryState())
    val viewState = _viewState.asStateFlow()
    private var request: Job? = null

    fun load(roomId: Long) {
        request?.cancel()
        request = viewModelScope.launch {
            _viewState.value = JointHistoryState(roomId, loading = true)
            try {
                val films = repo.matches(roomId)
                _viewState.update { it.copy(films = films, loading = false) }
            } catch (failure: RequestFailure) {
                _viewState.update { it.copy(error = failure.messageId, loading = false) }
            }
        }
    }
}
