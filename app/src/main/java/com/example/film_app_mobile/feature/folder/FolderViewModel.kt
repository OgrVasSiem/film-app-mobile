package com.example.film_app_mobile.feature.folder

import androidx.compose.runtime.*
import androidx.lifecycle.*
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.folder.state.FolderState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
internal class FolderViewModel
@Inject
constructor(
    private val repo: SectionRepository,
    private val contentTypeStore: ContentTypeDataStore,
) : ViewModel() {

    val changes: StateFlow<Long> = repo.changes

    private val _viewState = MutableStateFlow(FolderState())
    val viewState: StateFlow<FolderState> = _viewState.asStateFlow()

    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        viewModelScope.launch {
            contentTypeStore.selection.collect { type ->
                if (viewState.value.contentType != type) {
                    request.reset()
                    _viewState.update { FolderState(contentType = type) }
                }
            }
        }
    }

    fun dismissDetails() {
        _viewState.update { it.copy(detail = null, detailStatus = null) }
    }

    fun details(type: ContentType, id: Long) = request.run(autoRetry = true) {
        val film = repo.card(type, id)
        _viewState.update { it.copy(detail = film, detailStatus = null) }
    }

    fun load(type: ContentType, status: String) {
        if (viewState.value.contentType != type) return
        if (viewState.value.status != status) {
            request.reset()
            _viewState.value = FolderState(contentType = type, status = status)
        }
        request.run(autoRetry = true, minLoadingMillis = if (viewState.value.cards.isEmpty()) 600L else 0L) {
            refresh(type, status)
        }
    }

    private suspend fun refresh(type: ContentType, status: String) {
        page(type, status, null)
        // Все фильмы фильтра удалены — сбрасываем жанр и сразу показываем остальные.
        if (viewState.value.cards.isEmpty() && viewState.value.genre != null) {
            _viewState.update { it.copy(genre = null) }
            page(type, status, null)
        }
    }

    fun filter(type: ContentType, status: String, genre: String?, sort: String) {
        if (viewState.value.savingDecision) return
        request.reset()
        _viewState.update {
            FolderState(contentType = type, status = status, genre = genre, sort = sort)
        }
        load(type, status)
    }

    fun more(type: ContentType, status: String) =
        request.run(autoRetry = true) {
            val next = viewState.value.cursor ?: return@run
            _viewState.update { it.copy(paging = true, pageError = null) }
            try {
                page(type, status, next)
                _viewState.update { it.copy(paging = false) }
            } catch (e: Exception) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val error =
                    (e as? com.example.film_app_mobile.data.error.RequestFailure)?.messageId
                        ?: com.example.film_app_mobile.R.string.request_error
                _viewState.update { it.copy(paging = false, pageError = error) }
                if (error == com.example.film_app_mobile.R.string.connection_error) throw e
            }
        }

    private suspend fun page(type: ContentType, status: String, after: String?) {
        val filter = viewState.value
        val result =
            repo.page(type, "library/page", status, after, filter.cards, filter.genre, filter.sort)
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        _viewState.update {
            it.copy(cards = result.items, cursor = result.nextCursor, pageError = null)
        }
    }

    fun choose(type: ContentType, status: String, id: Long, target: String?) =
        request.run {
            _viewState.update { it.copy(savingDecision = true) }
            try {
                repo.decide(type, id, target)
            } finally {
                _viewState.update { it.copy(savingDecision = false) }
            }
            _viewState.update { state ->
                if (state.detail?.id == id) state.copy(detailStatus = target) else state
            }
            _viewState.update { state -> state.copy(cards = state.cards.filterNot { it.id == id }) }
            request.continueWith { refresh(type, status) }
        }
}
