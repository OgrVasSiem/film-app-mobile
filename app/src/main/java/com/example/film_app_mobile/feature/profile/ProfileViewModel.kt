package com.example.film_app_mobile.feature.profile

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.R
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.core.dataStore.AppThemeMode
import com.example.film_app_mobile.core.dataStore.ThemeDataStore
import com.example.film_app_mobile.data.repository.AuthRepository
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.feature.profile.state.ProfileState
import com.example.film_app_mobile.presentation.ScreenRequest
import com.example.film_app_mobile.ui.model.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel
@Inject
constructor(
    private val profiles: ProfileRepository,
    private val auth: AuthRepository,
    private val sections: com.example.film_app_mobile.data.repository.SectionRepository,
    private val selection: com.example.film_app_mobile.core.dataStore.ContentTypeDataStore,
) : ViewModel() {
    private val _viewState = MutableStateFlow(ProfileState())
    val viewState: StateFlow<ProfileState> = _viewState.asStateFlow()
    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        viewModelScope.launch {
            profiles.changes.collect { profile -> _viewState.update { it.copy(profile = profile) } }
        }
    }

    fun showProtection() {
        request.clearError()
        _viewState.update { it.copy(protecting = true) }
    }

    fun closeProtection() {
        if (request.status.busy) return
        request.clearError()
        _viewState.update { it.copy(protecting = false) }
    }

    suspend fun available(login: String) = profiles.available(login)

    fun protect(login: String, password: String) =
        request.run {
            val protected = profiles.protect(login, password)
            if (protected.passwordProtected) {
                _viewState.update { it.copy(protecting = false) }
            }
        }

    suspend fun selectLibrary(type: com.example.film_app_mobile.core.models.ContentType) = selection.select(type)

    fun open() = load()

    fun load() =
        request.run(autoRetry = true) {
            val hold = if (viewState.value.profile == null) 600L else 0L
            val started = System.currentTimeMillis()
            val fresh = profiles.fresh()
            val overviews =
                com.example.film_app_mobile.core.models.ContentType.entries.associateWith { type ->
                    sections.overview(type)
                }
            // Keep the skeleton cards on screen until the shimmer reads, then publish at once.
            val left = hold - (System.currentTimeMillis() - started)
            if (left > 0) kotlinx.coroutines.delay(left)
            _viewState.update { state ->
                state.copy(
                    profile = fresh,
                    totals = overviews.mapValues { (_, overview) ->
                        overview.sections.mapValues { it.value.totalCount }
                    },
                    jointMatches = overviews.mapValues { (_, overview) ->
                        overview.jointMatches.orEmpty().map { it.ui() }
                    },
                )
            }
        }

    fun logout() = request.run { auth.logout() }
}
