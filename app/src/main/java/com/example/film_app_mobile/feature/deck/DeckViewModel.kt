package com.example.film_app_mobile.feature.deck

import androidx.compose.runtime.*
import androidx.lifecycle.*
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.deck.state.DeckState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
internal class DeckViewModel
@Inject
constructor(
    private val repo: SectionRepository,
    private val profiles: ProfileRepository,
    private val contentTypeStore: ContentTypeDataStore,
    private val rating: com.example.film_app_mobile.core.dataStore.RatingPromptDataStore,
) : ViewModel() {

    private val _viewState = MutableStateFlow(DeckState())
    val viewState: StateFlow<DeckState> = _viewState.asStateFlow()
    private val ratingDismissed = MutableStateFlow(false)
    val showRatingPrompt: StateFlow<Boolean> =
        combine(rating.promptVisible, ratingDismissed) { visible, dismissed -> visible && !dismissed }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        viewModelScope.launch {
            contentTypeStore.selection.collect { type ->
                if (viewState.value.contentType != type) {
                    request.reset()
                    _viewState.update { DeckState(contentType = type) }
                }
            }
        }
    }

    fun dismissRatingPrompt() {
        ratingDismissed.value = true
    }

    fun acceptRatingPrompt() {
        ratingDismissed.value = true
        viewModelScope.launch { rating.markDone() }
    }

    fun dismissDetails() {
        _viewState.update { it.copy(detail = null) }
    }

    fun details(type: ContentType, id: Long) = request.run(autoRetry = true) {
        val film = repo.card(type, id)
        _viewState.update { it.copy(detail = film) }
    }

    fun rate(type: ContentType, id: Long, value: Int?) = request.run {
        val previous = viewState.value.detail
        applyLocalRating(id, value)
        try {
            repo.rate(type, id, value)
        } catch (e: Exception) {
            _viewState.update { it.copy(detail = previous) }
            throw e
        }
    }

    private fun applyLocalRating(id: Long, value: Int?) {
        _viewState.update { state ->
            state.copy(
                detail = state.detail?.let { if (it.id == id) it.copy(viewerRating = value) else it }
            )
        }
    }

    fun load(type: ContentType, deck: DeckSource) {
        if (viewState.value.contentType != type || viewState.value.completed) return
        request.run(autoRetry = true, minLoadingMillis = if (viewState.value.cards.isEmpty()) 600L else 0L) { refresh(type, deck) }
    }

    private suspend fun refresh(type: ContentType, deck: DeckSource) {
        if (deck == DeckSource.Personal) {
            syncPersonal(type, restart = true)
        } else {
            val response = repo.catalog(type)
            val remaining = when (deck) {
                is DeckSource.Periodic ->
                    response.sections.find { it.key == deck.period.name }?.availableCount
                is DeckSource.Editorial ->
                    response.packs.find { it.id == deck.packId }?.availableCount
                DeckSource.Personal -> null
            }
            _viewState.update {
                it.copy(
                    catalog = response,
                    openingCount = it.openingCount ?: remaining?.takeIf { count -> count > 0 },
                )
            }
            page(type, deck, null)
        }
    }

    private suspend fun syncPersonal(type: ContentType, restart: Boolean) {
        val response = repo.catalog(type)
        val section = response.sections.firstOrNull { it.key == "FOR_YOU" }
        if (section?.state != "READY" || section.availableCount <= 0) {
            _viewState.update {
                it.copy(
                    catalog = response,
                    cards = emptyList(),
                    cursor = null,
                    deckState = section?.state,
                )
            }
            return
        }
        _viewState.update { it.copy(catalog = response) }
        if (restart || viewState.value.cards.isEmpty()) {
            val after = if (restart) null else viewState.value.cursor
            page(type, DeckSource.Personal, after)
            if (after != null && viewState.value.cards.isEmpty()) page(type, DeckSource.Personal, null)
        }
    }

    fun more(type: ContentType, deck: DeckSource) =
        request.run(autoRetry = true) { viewState.value.cursor?.let { page(type, deck, it) } }

    private suspend fun page(type: ContentType, deck: DeckSource, after: String?) {
        val result =
            try {
                repo.page(type, repo.deckPath(deck), null, after, viewState.value.cards, shuffle = true)
            } catch (e: com.example.film_app_mobile.data.error.RequestFailure) {
                if (e.messageId == com.example.film_app_mobile.R.string.premium_required) {
                    _viewState.update { it.copy(cards = emptyList(), cursor = null) }
                    profiles.fresh()
                    repo.catalog(type)
                }
                throw e
            }
        _viewState.update {
            it.copy(cards = result.items, cursor = result.nextCursor, deckState = result.state)
        }
    }

    fun choose(
        type: ContentType,
        deck: DeckSource,
        id: Long,
        target: String?,
        reject: () -> Unit = {},
    ) =
        request.run {
            try {
                repo.decide(type, id, target)
            } catch (e: Exception) {
                reject()
                throw e
            }
            _viewState.update { state ->
                state.copy(
                    cards = state.cards.filterNot { it.id == id },
                    undo = if (target == null) null else id,
                    decisions =
                        if (target == null) state.decisions - id
                        else state.decisions + (id to target),
                )
            }
            request.continueWith {
                if (deck == DeckSource.Personal) {
                    syncPersonal(type, restart = target == null)
                    if (target != null && viewState.value.personalSection?.state == "EXHAUSTED")
                        _viewState.update { it.copy(completed = true) }
                } else if (target == null) refresh(type, deck)
                else {
                    while (viewState.value.cards.isEmpty() && viewState.value.cursor != null) page(type, deck, viewState.value.cursor)
                    if (viewState.value.cards.isEmpty()) {
                        _viewState.update { it.copy(completed = true) }
                    }
                }
            }
        }

}
