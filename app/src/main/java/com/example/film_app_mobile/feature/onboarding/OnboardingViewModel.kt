package com.example.film_app_mobile.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.feature.onboarding.state.OnboardingState
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Period
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.ui.model.Film
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
internal class OnboardingViewModel
@Inject
constructor(
    private val repo: SectionRepository,
    private val contentTypeStore: ContentTypeDataStore,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, failed = false) }
            val started = System.currentTimeMillis()
            try {
                val type = contentTypeStore.selection.first()

                var networkFailure = false
                val recordFailure: (Throwable) -> Unit = { failure ->
                    if (failure is kotlinx.coroutines.CancellationException) throw failure
                    if ((failure as? com.example.film_app_mobile.data.error.RequestFailure)?.messageId == com.example.film_app_mobile.R.string.connection_error) networkFailure = true
                }
                val sources =
                    listOf(
                        repo.deckPath(DeckSource.Periodic(Period.DAY)),
                        repo.deckPath(DeckSource.Periodic(Period.HOLIDAY)),
                        repo.deckPath(DeckSource.Periodic(Period.MONTH)),
                    ) +
                        runCatching { repo.catalog(type).packs.filter { !it.locked } }
                            .onFailure(recordFailure).getOrDefault(emptyList())
                            .map { repo.deckPath(DeckSource.Editorial(it.id)) }
                var films = emptyList<Film>()
                for (path in sources) {
                    films =
                        runCatching { repo.page(type, path, null, null).items }
                            .onFailure(recordFailure).getOrDefault(emptyList())
                            .take(4)
                            .map { it.ui() }
                    if (films.size >= 4) break
                }
                val left = 600L - (System.currentTimeMillis() - started)
                if (left > 0) delay(left.milliseconds)
                _state.update {
                    it.copy(cards = films, loading = false, failed = films.size < 4, connectionFailed = films.size < 4 && networkFailure, type = type)
                }
            } catch (_: Exception) {
                _state.update { it.copy(loading = false, failed = true) }
            }
        }
    }

    fun choose(film: Film, target: String, reject: () -> Unit) {
        val current = _state.value
        if (target != EXPECTED.getOrNull(current.step) ||
            current.cards.firstOrNull()?.id != film.id
        ) {
            reject()
            _state.update { it.copy(wrong = true) }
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
