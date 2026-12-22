package com.example.film_app_mobile.feature.settings.state

import com.example.film_app_mobile.core.dataStore.AppThemeMode
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.core.models.Profile

data class SettingsState(
    val dialog: SettingsDialog? = null,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val request: RequestStatus = RequestStatus.Idle,
    val loginDraft: String = "",
    val loginFeedback: Int? = null,
    val loginAvailable: Boolean = false,
    val profile: Profile? = null,
)

enum class SettingsDialog {
    Rename,
    Password,
    Delete,
}
