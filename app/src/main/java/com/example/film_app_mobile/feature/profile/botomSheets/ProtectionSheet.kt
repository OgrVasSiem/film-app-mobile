package com.example.film_app_mobile.feature.profile.botomSheets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.AppBottomSheet

@Composable
internal fun ProtectionSheet(
    login: String,
    visible: Boolean = true,
    busy: Boolean,
    subtitle: Int,
    available: suspend (String) -> Boolean,
    submit: (String, String) -> Unit,
    dismiss: () -> Unit,
    loginChangeRequired: Boolean = false,
    error: Int? = null,
    clearError: () -> Unit = {},
) {
    AppBottomSheet(
        visible = visible,
        dismiss = dismiss,
        title = stringResource(R.string.protect_profile),
        subtitle = stringResource(subtitle),
        dismissEnabled = !busy,
    ) {
        ProtectProfileForm(login, loginChangeRequired, error, clearError, busy, available, submit)
    }
}
