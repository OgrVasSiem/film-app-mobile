package com.example.film_app_mobile.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.review.state.ReviewState
import com.example.film_app_mobile.presentation.PackActions
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class ReviewViewModel @Inject constructor(
    private val contentTypeStore: ContentTypeDataStore,
    private val sectionRepository: SectionRepository,
    private val profiles: ProfileRepository
) : ViewModel() {
    private val _viewState = MutableStateFlow(ReviewState())
    val viewState: StateFlow<ReviewState> = _viewState.asStateFlow()

    val actions = PackActions(sectionRepository, viewModelScope)

    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        observeContentType()
        observePremium()
    }

    private fun observeContentType() {
        viewModelScope.launch {
            contentTypeStore.selection.collectLatest { type ->
                request.reset()
                actions.reset()

                _viewState.update {
                    ReviewState(
                        contentType = type,
                        hasPremium = it.hasPremium
                    )
                }

                refresh()
                combine(sectionRepository.catalogs(type), sectionRepository.pendingLikes(type)) { catalog, likes ->
                    catalog to likes
                }.collect { (catalog, likes) ->
                    _viewState.update { it.copy(catalog = catalog, pendingLikes = likes) }
                }
            }
        }
    }

    fun refresh() {
        val type = viewState.value.contentType
        request.run(autoRetry = true) {
            sectionRepository.catalog(type)
            profiles.fresh()
        }
    }

    private fun observePremium() {
        viewModelScope.launch {
            profiles.premium.collect { active ->
                _viewState.update { it.copy(hasPremium = active) }
            }
        }
    }

    fun exhaustedChange(exhausted: DeckSource?) {
        _viewState.update { it.copy(exhausted = exhausted) }
    }

    fun selectContentType(type: ContentType) {
        viewModelScope.launch { contentTypeStore.select(type) }
    }
}
