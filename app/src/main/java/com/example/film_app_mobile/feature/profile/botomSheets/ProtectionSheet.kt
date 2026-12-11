package com.example.film_app_mobile.feature.profile.botomSheets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*

@Composable
internal fun ProtectionSheet(
    login: String,
    busy: Boolean,
    subtitle: Int,
    available: suspend (String) -> Boolean,
    submit: (String, String) -> Unit,
    dismiss: () -> Unit,
    loginChangeRequired: Boolean = false,
    error: Int? = null,
    clearError: () -> Unit = {},
) {
    AppBottomSheet(dismiss, stringResource(R.string.protect_profile), stringResource(subtitle)) {
        ProtectProfileForm(login, loginChangeRequired, error, clearError, busy, available, submit)
    }
}
