package com.example.film_app_mobile.feature.settings

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.dataStore.AppThemeMode
import com.example.film_app_mobile.core.dataStore.ThemeDataStore
import com.example.film_app_mobile.data.repository.AuthRepository
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.feature.settings.state.SettingsDialog
import com.example.film_app_mobile.feature.settings.state.SettingsState
import com.example.film_app_mobile.presentation.ScreenRequest
import com.example.film_app_mobile.ui.model.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    private val profiles: ProfileRepository,
    private val themeStore: ThemeDataStore,
) : ViewModel() {
    private val _viewState = MutableStateFlow(SettingsState())
    val viewState: StateFlow<SettingsState> = _viewState.asStateFlow()
    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        viewModelScope.launch {
            themeStore.themeFlow.collect { mode -> _viewState.update { it.copy(themeMode = mode) } }
        }
        viewModelScope.launch {
            profiles.changes.collect { profile -> _viewState.update { it.copy(profile = profile) } }
        }
    }

    fun setTheme(dark: Boolean) {
        viewModelScope.launch {
            themeStore.saveTheme(if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT)
        }
    }

    private var loginCheck: kotlinx.coroutines.Job? = null

    fun changeLogin(value: String) {
        request.clearError()
        loginCheck?.cancel()
        val draft = com.example.film_app_mobile.components.loginInput(value)
        val candidate = draft.trim().lowercase(java.util.Locale.ROOT)
        val valid = candidate.matches(Regex("[a-z0-9._-]{3,32}"))
        _viewState.update {
            it.copy(
                loginDraft = draft,
                loginAvailable = false,
                loginFeedback = if (valid) null else R.string.login_rules,
            )
        }
        if (!valid || candidate == viewState.value.profile?.login) return
        loginCheck =
            viewModelScope.launch {
                delay(400.milliseconds)
                val feedback =
                    try {
                        if (profiles.available(candidate)) R.string.login_free
                        else R.string.login_taken
                    } catch (failure: com.example.film_app_mobile.data.error.RequestFailure) {
                        failure.messageId
                    }
                _viewState.update {
                    if (it.loginDraft != draft || it.dialog != SettingsDialog.Rename)
                        return@update it
                    it.copy(
                        loginAvailable = feedback == R.string.login_free,
                        loginFeedback = feedback,
                    )
                }
            }
    }

    fun saveLogin() {
        val state = viewState.value
        if (!state.loginAvailable || state.dialog != SettingsDialog.Rename) return
        request.run {
            try {
                profiles.rename(state.loginDraft.trim().lowercase(java.util.Locale.ROOT))
            } catch (e: com.example.film_app_mobile.data.error.RequestFailure) {
                if (e.messageId != R.string.login_taken) throw e
                _viewState.update { it.copy(loginAvailable = false, loginFeedback = e.messageId) }
                return@run
            }
            dismissDialog()
        }
    }

    fun showDialog(dialog: SettingsDialog) {
        request.clearError()
        _viewState.update {
            it.copy(
                dialog = dialog,
                loginDraft = viewState.value.profile?.login.orEmpty(),
                loginFeedback = null,
                loginAvailable = false,
            )
        }
    }

    fun closeDialog() {
        if (!request.status.busy) {
            request.clearError()
            dismissDialog()
        }
    }

    private fun dismissDialog() {
        loginCheck?.cancel()
        _viewState.update {
            it.copy(
                dialog = null,
                loginDraft = "",
                loginFeedback = null,
                loginAvailable = false,
            )
        }
    }

    fun changePassword(current: String, password: String) =
        request.run {
            profiles.changePassword(current, password)
            dismissDialog()
        }

    fun delete() = request.run { profiles.delete() }

}
