package com.example.film_app_mobile.feature.folder

import androidx.compose.runtime.*
import androidx.lifecycle.*
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.LibraryFolder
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

    fun selectContentType(type: ContentType) {
        if (viewState.value.savingDecision) return
        viewModelScope.launch { contentTypeStore.select(type) }
    }

    fun dismissDetails() {
        _viewState.update { it.copy(detail = null, detailStatus = null) }
    }

    fun details(type: ContentType, id: Long) = request.run(autoRetry = true) {
        val film = repo.card(type, id)
        _viewState.update { it.copy(detail = film, detailStatus = null) }
    }

    fun rate(type: ContentType, id: Long, value: Int?) {
        val state = viewState.value
        val original = state.ratingFor?.takeIf { it.id == id }
            ?: state.detail?.takeIf { it.id == id }
            ?: return
        request.run {
            repo.rate(type, id, value)
            val aggregate = recomputeAggregate(original.userRating, original.viewerRating, value)
            _viewState.update { current ->
                if (current.contentType != type) return@update current
                current.copy(
                    detail = current.detail?.let {
                        if (it.id == id) it.copy(viewerRating = value, userRating = aggregate) else it
                    },
                    cards = current.cards.map {
                        if (it.id == id) it.copy(viewerRating = value, userRating = aggregate) else it
                    },
                )
            }
        }
    }

    fun openRating(type: ContentType, id: Long) = request.run(autoRetry = true) {
        val film = repo.card(type, id)
        _viewState.update { it.copy(ratingFor = film) }
    }

    fun closeRating() {
        _viewState.update { it.copy(ratingFor = null) }
    }

    private fun recomputeAggregate(
        aggregate: UserRatingDto?,
        old: Int?,
        new: Int?,
    ): UserRatingDto? {
        var votes = aggregate?.votes ?: 0L
        var sum = (aggregate?.value ?: 0.0) * votes
        if (old != null) { sum -= old; votes -= 1 }
        if (new != null) { sum += new; votes += 1 }
        return if (votes > 0)
            UserRatingDto(sum / votes, votes)
        else null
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
        if (status == LibraryFolder.JOINT.name) {
            val matches = repo.overview(type).jointMatches.orEmpty()
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            _viewState.update { state ->
                state.copy(
                    cards = matches,
                    genre = state.genre?.takeIf { genre -> matches.any { genre in it.genres } },
                    cursor = null,
                )
            }
            return
        }
        page(type, status, null)
        // Все фильмы фильтра удалены — сбрасываем жанр и сразу показываем остальные.
        if (viewState.value.cards.isEmpty() && viewState.value.genre != null) {
            _viewState.update { it.copy(genre = null) }
            page(type, status, null)
        }
    }

    fun filter(type: ContentType, status: String, genre: String?, sort: String) {
        if (viewState.value.savingDecision) return
        if (status == LibraryFolder.JOINT.name) {
            _viewState.update { it.copy(genre = genre, sort = sort) }
            return
        }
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
                state.copy(
                    detailStatus = if (state.detail?.id == id) target else state.detailStatus,
                    cards = if (status == LibraryFolder.JOINT.name || target == status) {
                        state.cards
                    } else {
                        state.cards.filterNot { it.id == id }
                    },
                )
            }
            if (target == status) {
                // A second action in the open sheet can move the film back into this folder.
                // Reconcile its server sort position without replacing the list with page one.
                request.continueWith {
                    val filter = viewState.value
                    val count = filter.cards.size + 1
                    var result = repo.page(type, "library/page", status, null, genre = filter.genre, sort = filter.sort)
                    while (result.items.size < count && result.nextCursor != null) {
                        result = repo.page(type, "library/page", status, result.nextCursor, result.items, filter.genre, filter.sort)
                    }
                    _viewState.update { it.copy(cards = result.items, cursor = result.nextCursor) }
                }
            }
        }
}
