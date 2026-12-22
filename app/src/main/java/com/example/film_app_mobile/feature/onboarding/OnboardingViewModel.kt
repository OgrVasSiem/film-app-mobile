package com.example.film_app_mobile.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.Period
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.onboarding.state.OnboardingState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

@HiltViewModel
internal class OnboardingViewModel
@Inject
constructor(
    private val repo: SectionRepository,
    private val contentTypeStore: ContentTypeDataStore,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    val request = ScreenRequest(viewModelScope) { status ->
        _state.update { it.copy(request = status) }
    }

    init {
        load()
    }

    private fun load() = request.run(autoRetry = true) {
        val type = contentTypeStore.selection.first()
        var lastFailure: com.example.film_app_mobile.data.error.RequestFailure? = null
        val sources = Period.entries.map { repo.deckPath(DeckSource.Periodic(it)) } +
            try {
                repo.catalog(type).packs.filterNot { it.locked }.map { repo.deckPath(DeckSource.Editorial(it.id)) }
            } catch (failure: com.example.film_app_mobile.data.error.RequestFailure) {
                lastFailure = failure
                emptyList()
            }
        for (path in sources) {
            val films = try {
                repo.page(type, path, null, null).items.take(EXPECTED.size)
            } catch (failure: com.example.film_app_mobile.data.error.RequestFailure) {
                lastFailure = failure
                continue
            }
            if (films.size == EXPECTED.size) {
                _state.update { it.copy(cards = films, type = type) }
                return@run
            }
        }
        throw lastFailure ?: com.example.film_app_mobile.data.error.RequestFailure(
            com.example.film_app_mobile.R.string.request_error,
        )
    }

    fun performStep(step: Int) {
        val current = state.value
        if (current.step != step || current.request.busy) return
        val card = current.cards.firstOrNull() ?: return
        val decision = EXPECTED.getOrNull(step) ?: return
        choose(card, decision) {}
    }

    fun choose(film: Film, target: String, reject: () -> Unit) {
        val current = _state.value
        if (current.cards.firstOrNull()?.id != film.id) return reject()
        if (target != EXPECTED.getOrNull(current.step)) {
            reject()
            _state.update { it.copy(wrong = true, attempt = it.attempt + 1) }
            return
        }
        _state.update { it.copy(cards = it.cards.drop(1), step = it.step + 1, wrong = false) }

    }

    fun clearWrong() {
        _state.update { it.copy(wrong = false) }
    }

    companion object {
        val EXPECTED = listOf("WILL_WATCH", "WONT_WATCH", "WATCHED", "LATER")
    }
}
