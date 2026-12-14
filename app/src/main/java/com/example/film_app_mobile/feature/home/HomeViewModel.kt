package com.example.film_app_mobile.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.ContentType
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
internal class HomeViewModel
@Inject
constructor(
    private val repo: SectionRepository,
    private val profiles: ProfileRepository,
    private val contentTypeStore: ContentTypeDataStore,
    private val moodStore: com.example.film_app_mobile.core.dataStore.MoodDataStore,
) : ViewModel() {

    fun selectContentType(type: ContentType) {
        viewModelScope.launch { contentTypeStore.select(type) }
    }

    fun selectMood(type: ContentType, mood: com.example.film_app_mobile.core.models.Mood) {
        viewModelScope.launch { moodStore.select(type, mood) }
    }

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
                _viewState.update { it.copy(mood = mood, single = null) }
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
                    it.copy(streak = profile?.streakDays, weekActivity = profile?.activeDays.orEmpty())
                }
            }
        }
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
            refresh(type, holdMillis = if (viewState.value.catalog == null) 600L else 0L)
        }
    }

    private suspend fun refresh(
        type: ContentType,
        refreshSingle: Boolean = true,
        holdMillis: Long = 0L,
    ) {
        val started = System.currentTimeMillis()
        val catalog = repo.catalog(type)
        val pick =
            if (refreshSingle && catalog.sections.any { it.key == "SINGLE" })
                repo.pick(type, viewState.value.mood.query)
            else null
        val later =
            runCatching { repo.overview(type).sections["LATER"]?.totalCount }.getOrNull()
        val left = holdMillis - (System.currentTimeMillis() - started)
        if (left > 0) delay(left.milliseconds)
        _viewState.update {
            it.copy(
                catalog = catalog,
                single = if (refreshSingle) pick else it.single,
                laterCount = later ?: it.laterCount,
            )
        }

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
            _viewState.update { it.copy(single = pick.copy(completedToday = true)) }
            request.continueWith { refresh(type, refreshSingle = false) }
        }
    }
}
