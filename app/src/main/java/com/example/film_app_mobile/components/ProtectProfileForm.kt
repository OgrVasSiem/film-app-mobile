package com.example.film_app_mobile.components

import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.*
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

private val loginPattern = Regex("[a-z0-9._-]{3,32}")

@Composable
internal fun ProtectProfileForm(
    currentLogin: String,
    loginChangeRequired: Boolean,
    error: Int?,
    clearError: () -> Unit,
    busy: Boolean,
    available: suspend (String) -> Boolean,
    submit: (String, String) -> Unit,
) {
    var login by remember { mutableStateOf(currentLogin) }
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val candidate = login.trim().lowercase(java.util.Locale.ROOT)
    val changed = candidate != currentLogin
    val valid = loginPattern.matches(candidate)
    val passwordValid = validPassword(password)
    val passwordError = password.isNotEmpty() && !passwordValid
    val mismatch = repeat.isNotEmpty() && repeat != password
    var availability by remember(candidate) { mutableStateOf<Int?>(null) }

    var checkVersion by remember(candidate) { mutableIntStateOf(0) }
    LaunchedEffect(candidate, currentLogin, checkVersion) {
        if (changed && valid) {
            kotlinx.coroutines.delay(400)
            availability =
                try {
                    if (available(candidate)) R.string.login_free else R.string.login_taken
                } catch (failure: com.example.film_app_mobile.data.error.RequestFailure) {
                    failure.messageId
                }
        }
    }

    error?.let { AppText(stringResource(it), color = AppTheme.colors.swipeDislike) }
    if (loginChangeRequired && !changed) AppText(stringResource(R.string.choose_login_first))
    if (changed && !valid) AppText(stringResource(R.string.login_rules))
    if (changed)
        availability?.let {
            AppText(
                stringResource(it),
                color =
                    if (it == R.string.login_free) AppTheme.colors.accent
                    else AppTheme.colors.swipeDislike,
            )
        }
    if (
        changed &&
            availability != null &&
            availability !in listOf(R.string.login_free, R.string.login_taken)
    ) {
        Link(stringResource(R.string.retry), !busy) {
            availability = null
            checkVersion++
        }
    }
    AccountField(
        stringResource(R.string.username),
        login,
        {
            clearError()
            login = loginInput(it)
        },
        enabled = !busy,
        invalid =
            error == R.string.login_taken ||
                changed && (!valid || availability != null && availability != R.string.login_free),
    )
    if (!loginChangeRequired) AppText(
        text = stringResource(R.string.protection_login_notice),
        style = AppTheme.typography.caption,
        color = AppTheme.colors.textSecondary,
    )

    AccountField(
        stringResource(R.string.password),
        password,
        {
            clearError()
            password = newPasswordInput(it)
        },
        enabled = !busy,
        secret = true,
        invalid = passwordError,
    )
    AppText(
        stringResource(R.string.protection_length),
        style = AppTheme.typography.caption,
        color = if (passwordError) AppTheme.colors.swipeDislike else AppTheme.colors.textSecondary,
    )
    AccountField(
        stringResource(R.string.repeat_password),
        repeat,
        { repeat = newPasswordInput(it) },
        enabled = !busy,
        secret = true,
        invalid = mismatch || (repeat.isNotEmpty() && passwordError),
    )
    if (mismatch) AppText(stringResource(R.string.protection_mismatch))

    Action(
        label =
            stringResource(if (busy) R.string.protection_saving else R.string.protection_submit),
        enabled =
            !busy &&
                ((!changed && !loginChangeRequired) ||
                    (changed &&
                        valid &&
                        availability == R.string.login_free &&
                        error != R.string.login_taken)) &&
                passwordValid &&
                repeat == password,
        busy = busy,
        action = { submit(candidate, password) },
    )
}
