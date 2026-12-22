package com.example.film_app_mobile.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.dataStore.MoodDataStore
import com.example.film_app_mobile.core.dataStore.RatingPromptDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Mood
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.home.state.HomeState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val repo: SectionRepository,
    private val profiles: ProfileRepository,
    private val contentTypeStore: ContentTypeDataStore,
    private val moodStore: MoodDataStore,
    private val rating: RatingPromptDataStore,
) : ViewModel() {

    val changes: StateFlow<Long> = repo.changes
    private val _viewState = MutableStateFlow(HomeState())
    val viewState: StateFlow<HomeState> = _viewState.asStateFlow()

    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        viewModelScope.launch {
            contentTypeStore.selection.collect { type ->
                if (viewState.value.contentType != type) {
                    request.reset()
                    _viewState.update {
                        HomeState(
                            contentType = type,
                            hasPremium = it.hasPremium,
                            streak = it.streak,
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            profiles.premium.collect { active ->
                _viewState.update { it.copy(hasPremium = active) }
            }
        }

        viewModelScope.launch {
            moodStore.selection.collect { (type, mood) ->
                val state = viewState.value
                if (state.contentType != type || state.mood == mood) return@collect
                _viewState.update { it.copy(mood = mood) }
                if (state.catalog?.sections?.any { it.key == "SINGLE" } == true) {
                    request.run(autoRetry = true) {
                        val pick = repo.pick(type, mood.query)
                        if (viewState.value.mood == mood) {
                            _viewState.update { it.copy(single = pick) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            profiles.changes.collect { profile ->
                _viewState.update {
                    it.copy(
                        streak = profile?.streakDays,
                        weekActivity = profile?.activeDays.orEmpty()
                    )
                }
            }
        }
    }

    fun dismissRating(rated: Boolean) {
        _viewState.update { it.copy(showRating = false) }
        if (rated) viewModelScope.launch { rating.markDone() }
    }

    fun selectContentType(type: ContentType) {
        viewModelScope.launch { contentTypeStore.select(type) }
    }

    fun selectMood(
        type: ContentType,
        mood: Mood
    ) {
        viewModelScope.launch { moodStore.select(type, mood) }
    }

    fun dismissDetails() {
        _viewState.update { it.copy(detail = null) }
    }

    fun details(type: ContentType, id: Long) =
        request.run(autoRetry = true) {
            val film = repo.card(type = type, id = id)

            _viewState.update { it.copy(detail = film) }
        }

    fun rate(type: ContentType, id: Long, value: Int?) =
        request.run {
            val previous = viewState.value.detail
            _viewState.update { state ->
                state.copy(
                    detail =
                        state.detail?.let {
                            if (it.id == id) it.copy(viewerRating = value) else it
                        }
                )
            }
            try {
                repo.rate(type, id, value)
            } catch (e: Exception) {
                _viewState.update { it.copy(detail = previous) }
                throw e
            }
        }

    fun load(type: ContentType) {
        if (viewState.value.contentType != type) return

        request.run(autoRetry = true) {
            refresh(type)
        }
    }

    private suspend fun refresh(
        type: ContentType,
        refreshSingle: Boolean = true,
    ) {
        val catalog = repo.catalog(type)
        val pick =
            if (refreshSingle && catalog.sections.any { it.key == "SINGLE" })
                repo.pick(type, viewState.value.mood.query)
            else null
        _viewState.update {
            it.copy(catalog = catalog, single = if (refreshSingle) pick else it.single)
        }
        val later = repo.overview(type).sections["LATER"]?.totalCount
        _viewState.update { it.copy(laterCount = later ?: it.laterCount) }
        profiles.fresh()

        loadPreviewPosters(type)
    }

    private suspend fun loadPreviewPosters(type: ContentType) {
        val sections = _viewState.value.catalog?.sections.orEmpty()
        val previews =
            sections
                .filter { it.state == "READY" && it.key == "FOR_YOU" }
                .associate { section ->
                    val posters =
                        try {
                            repo.preview(type = type, key = section.key)
                        } catch (_: IOException) {
                            viewState.value.previewPosters[section.key].orEmpty()
                        }
                    section.key to posters
                }
        _viewState.update { it.copy(previewPosters = previews) }
    }

    fun choose(type: ContentType, id: Long, target: String) {
        request.run {
            val state = viewState.value
            val pick = state.single ?: return@run
            if (state.contentType != type || pick.completedToday || pick.film?.id != id) return@run

            repo.decide(type, id, target)
            _viewState.update { it.copy(single = pick.copy(completedToday = true), detail = null) }
            request.continueWith {
                refresh(type, refreshSingle = false)
                // Просьба оценить приложение — только после завершения решения и
                // обновления, чтобы диалог не выскакивал посреди свайпа.
                val show = try {
                    rating.claimPrompt()
                } catch (_: IOException) {
                    false
                }
                if (show && viewState.value.contentType == type && viewState.value.detail == null) {
                    _viewState.update { it.copy(showRating = true) }
                }
            }
        }
    }
}
