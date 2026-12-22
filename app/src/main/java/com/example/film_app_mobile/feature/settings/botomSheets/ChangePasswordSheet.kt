package com.example.film_app_mobile.feature.settings.botomSheets

import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.AppBottomSheet
import com.example.film_app_mobile.core.designsystem.component.*
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun ChangePasswordSheet(
    request: RequestStatus,
    clear: () -> Unit,
    save: (String, String) -> Unit,
    dismiss: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var wasFocused by remember { mutableStateOf(false) }
    var finishedEditing by remember { mutableStateOf(false) }
    val passwordValid = validPassword(next)
    val passwordError = finishedEditing && next.isNotEmpty() && !passwordValid
    AppBottomSheet(
        dismiss = dismiss,
        dismissEnabled = !request.busy,
        title = stringResource(R.string.change_password),
    ) {
        AccountField(
            stringResource(R.string.current_password),
            current,
            {
                current = it
                clear()
            },
            !request.busy,
            secret = true,
            invalid = request.error == R.string.invalid_current,
        )
        request.error?.let { AppText(stringResource(it), color = AppTheme.colors.swipeDislike) }
        AccountField(
            stringResource(R.string.new_password),
            next,
            { next = newPasswordInput(it) },
            !request.busy,
            secret = true,
            invalid = passwordError,
            onFocus = { focused ->
                if (wasFocused && !focused) finishedEditing = true
                wasFocused = focused
            },
        )
        AppText(
            stringResource(R.string.protection_length),
            style = AppTheme.typography.caption,
            color = if (passwordError) AppTheme.colors.swipeDislike else AppTheme.colors.textSecondary,
        )
        Action(
            stringResource(
                if (request.busy) R.string.protection_saving else R.string.change_password
            ),
            !request.busy && current.isNotEmpty() && passwordValid,
            request.busy,
        ) {
            save(current, next)
        }
    }
}
