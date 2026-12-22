package com.example.film_app_mobile.feature.folder

import androidx.lifecycle.*
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.LibraryFolder
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.folder.state.FolderState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.currentCoroutineContext
import javax.inject.Inject
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.example.film_app_mobile.R

@HiltViewModel
internal class FolderViewModel @Inject constructor(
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

    fun details(
        type: ContentType,
        id: Long
    ) = request.run(autoRetry = true) {
        val state = viewState.value
        val film = if (state.status == LibraryFolder.JOINT.name) {
            state.cards.find { it.id == id } ?: return@run
        } else repo.card(type, id)

        _viewState.update {
            it.copy(
                detail = film,
                detailStatus = null
            )
        }
    }

    fun rate(
        type: ContentType,
        id: Long,
        value: Int?
    ) {
        val state = viewState.value
        val original = state.ratingFor?.takeIf { it.id == id }
            ?: state.detail?.takeIf { it.id == id }
            ?: return

        request.run {
            repo.rate(
                type = type,
                id = id,
                value = value
            )

            val aggregate = recomputeAggregate(
                aggregate = original,
                old = original.viewerRating,
                new = value
            )

            _viewState.update { current ->
                if (current.contentType != type) return@update current

                current.copy(
                    detail = current.detail?.let {
                        if (it.id == id) {
                            it.copy(
                                viewerRating = value,
                                userRating = aggregate.first,
                                userVotes = aggregate.second,
                            )
                        } else {
                            it
                        }
                    },
                    cards = current.cards.map {
                        if (it.id == id) {
                            it.copy(
                                viewerRating = value,
                                userRating = aggregate.first,
                                userVotes = aggregate.second,
                            )
                        } else {
                            it
                        }
                    }
                )
            }
        }
    }

    fun openRating(
        type: ContentType,
        id: Long
    ) = request.run(autoRetry = true) {
        val state = viewState.value
        val film = if (state.status == LibraryFolder.JOINT.name) {
            state.cards.find { it.id == id } ?: return@run
        } else repo.card(type, id)

        _viewState.update { it.copy(ratingFor = film) }
    }

    fun closeRating() {
        _viewState.update { it.copy(ratingFor = null) }
    }

    private fun recomputeAggregate(
        aggregate: Film,
        old: Int?,
        new: Int?,
    ): Pair<Double?, Long> {
        var votes = aggregate.userVotes ?: 0L
        var sum = (aggregate.userRating ?: 0.0) * votes
        if (old != null) {
            sum -= old; votes -= 1
        }
        if (new != null) {
            sum += new; votes += 1
        }
        return if (votes > 0)
            sum / votes to votes
        else null to 0L
    }

    fun load(type: ContentType, status: String, filter: JointFilter? = null) {
        if (viewState.value.contentType != type || viewState.value.confirmingClear) return

        if (viewState.value.status != status) {
            request.reset()
            _viewState.value = FolderState(
                contentType = type,
                status = status,
                groupKey = filter?.takeIf { it.type == type && status == LibraryFolder.JOINT.name }?.key,
            )
        }

        request.run(autoRetry = true) {
            refresh(
                type = type,
                status = status
            )
        }
    }

    private suspend fun refresh(
        type: ContentType,
        status: String
    ) {
        if (status == LibraryFolder.JOINT.name) {
            val overview = repo.overview(type)
            val matches = overview.jointMatches
            currentCoroutineContext().ensureActive()

            _viewState.update { state ->
                state.copy(
                    cards = matches,
                    groups = overview.jointGroups,
                    groupKey = state.groupKey?.takeIf { key -> overview.jointGroups.any { it.key == key } },
                    genre = state.genre?.takeIf { genre -> matches.any { genre in it.genres } },
                    cursor = null,
                )
            }
            return
        }

        page(
            type = type,
            status = status,
            after = null
        )
    }

    fun confirmClear(visible: Boolean) {
        val state = viewState.value
        if (state.request.busy || state.status != LibraryFolder.JOINT.name) return
        if (visible && state.cards.isEmpty()) return
        request.clearError()
        _viewState.update { it.copy(confirmingClear = visible) }
    }

    fun clearJointMatches() {
        val state = viewState.value
        val type = state.contentType ?: return
        if (!state.confirmingClear || state.status != LibraryFolder.JOINT.name || state.cards.isEmpty()) return
        request.run {
            repo.clearJointMatches(type)
            _viewState.update {
                if (it.contentType != type || it.status != state.status) it
                else FolderState(contentType = type, status = state.status, request = it.request)
            }
        }
    }

    fun group(key: String?) {
        _viewState.update { it.copy(groupKey = key, genre = null) }
    }

    fun filter(
        type: ContentType,
        status: String,
        genre: String?,
        sort: String
    ) {
        if (viewState.value.savingDecision) return

        if (status == LibraryFolder.JOINT.name) {
            _viewState.update {
                it.copy(
                    genre = genre,
                    sort = sort
                )
            }
            return
        }

        request.reset()

        _viewState.update {
            FolderState(
                contentType = type,
                status = status,
                genre = genre,
                sort = sort
            )
        }

        load(
            type = type,
            status = status
        )
    }

    fun more(
        type: ContentType,
        status: String
    ) {
        request.run(autoRetry = true) {
            val next = viewState.value.cursor ?: return@run

            _viewState.update {
                it.copy(
                    paging = true,
                    pageError = null
                )
            }

            try {
                page(
                    type = type,
                    status = status,
                    after = next
                )

                _viewState.update { it.copy(paging = false) }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()

                val error = (e as? RequestFailure)?.messageId ?: R.string.request_error

                _viewState.update {
                    it.copy(
                        paging = false,
                        pageError = error
                    )
                }

                if (error == R.string.connection_error) throw e
            }
        }
    }

    private suspend fun page(
        type: ContentType,
        status: String,
        after: String?
    ) {
        val filter = viewState.value

        val result = repo.page(
            type = type,
            path = "library/page",
            status = status,
            cursor = after,
            previous = filter.cards,
            genre = filter.genre,
            sort = filter.sort
        )

        currentCoroutineContext().ensureActive()

        _viewState.update {
            it.copy(
                cards = result.items,
                cursor = result.nextCursor,
                pageError = null
            )
        }
    }

    fun choose(
        type: ContentType,
        status: String,
        id: Long,
        target: String?
    ) {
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
                request.continueWith {
                    val filter = viewState.value
                    val count = filter.cards.size + 1
                    var result = repo.page(
                        type = type,
                        path = "library/page",
                        status = status,
                        cursor = null,
                        genre = filter.genre,
                        sort = filter.sort
                    )

                    while (result.items.size < count && result.nextCursor != null) {
                        result = repo.page(
                            type = type,
                            path = "library/page",
                            status = status,
                            cursor = result.nextCursor,
                            previous = result.items,
                            genre = filter.genre,
                            sort = filter.sort
                        )
                    }

                    _viewState.update {
                        it.copy(
                            cards = result.items,
                            cursor = result.nextCursor
                        )
                    }
                }
            }
        }
    }
}
