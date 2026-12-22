package com.example.film_app_mobile.feature.author

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.PackMode
import com.example.film_app_mobile.core.models.PackPageKey
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.author.state.AuthorState
import com.example.film_app_mobile.presentation.PackActions
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class AuthorViewModel @Inject constructor(
    private val repository: SectionRepository,
) : ViewModel() {
    private val _viewState = MutableStateFlow(AuthorState())
    val viewState: StateFlow<AuthorState> = _viewState.asStateFlow()
    private var observation: Job? = null
    val actions = PackActions(repository, viewModelScope)
    val request = ScreenRequest(viewModelScope) { status ->
        _viewState.update { it.copy(request = status) }
    }
    val paging = ScreenRequest(viewModelScope) { status ->
        _viewState.update { it.copy(paging = status) }
    }

    fun open(type: ContentType, id: Long) {
        val key = repository.packKey(type, id, PackMode.COMPOSITION)
        if (key != viewState.value.key) observe(key)
        request.run(autoRetry = true) {
            val pack = repository.catalog(type).packs.find { it.id == id && it.isAuthor }
                ?: throw RequestFailure(R.string.content_unavailable)
            if (!pack.locked && !viewState.value.loaded) more()
        }
    }

    private fun observe(key: PackPageKey) {
        observation?.cancel()
        request.reset()
        paging.reset()
        actions.reset()
        _viewState.value = AuthorState(key = key)
        observation = viewModelScope.launch {
            combine(repository.catalogs(key.type), repository.pendingLikes(key.type)) { catalog, ids ->
                catalog?.packs?.find { it.id == key.packId && it.isAuthor } to (key.packId in ids)
            }.collect { (pack, pending) ->
                _viewState.update { it.copy(pack = pack, pendingLike = pending) }
            }
        }
    }

    fun more() {
        val state = viewState.value
        val key = state.key ?: return
        if (state.loaded && state.cursor == null) return
        paging.run {
            val page = repository.composition(key, state.cursor)
            val seen = state.seenCursors + listOfNotNull(state.cursor)
            _viewState.update {
                it.copy(
                    items = (it.items + page.items).distinctBy { film -> film.id },
                    loaded = true,
                    cursor = page.nextCursor?.takeUnless(seen::contains),
                    seenCursors = seen,
                )
            }
        }
    }
}
