package com.example.film_app_mobile.feature.settings.botomSheets

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.AppBottomSheet
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.settings.state.SettingsState

@Composable
internal fun RenameSheet(
    state: SettingsState,
    change: (String) -> Unit,
    save: () -> Unit,
    dismiss: () -> Unit,
) {
    AppBottomSheet(
        dismiss = dismiss,
        dismissEnabled = !state.request.busy,
        title = stringResource(R.string.rename_login),
        subtitle = stringResource(R.string.rename_hint),
    ) {
        AppText(stringResource(R.string.new_login), style = AppTheme.typography.caption)
        if (state.loginDraft.trim().equals(state.profile?.login, ignoreCase = true)) {
            AppText(
                stringResource(R.string.rename_unchanged),
                color = AppTheme.colors.textSecondary
            )
        }
        val error = state.loginFeedback != null && state.loginFeedback != R.string.login_free
        state.loginFeedback?.let {
            AppText(
                stringResource(it),
                color = if (error) AppTheme.colors.swipeDislike else AppTheme.colors.accent,
            )
        }
        if (
            error &&
            state.loginFeedback != R.string.login_rules &&
            state.loginFeedback != R.string.login_taken
        ) {
            Link(stringResource(R.string.retry), !state.request.busy) { change(state.loginDraft) }
        }
        OutlinedTextField(
            isError = error,
            value = state.loginDraft,
            onValueChange = change,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.request.busy,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors =
                OutlinedTextFieldDefaults.colors(
                    errorTextColor = AppTheme.colors.swipeDislike,
                    errorBorderColor = AppTheme.colors.swipeDislike,
                    focusedContainerColor = AppTheme.colors.surface,
                    unfocusedContainerColor = AppTheme.colors.surface,
                    focusedBorderColor = AppTheme.colors.accent,
                    unfocusedBorderColor = AppTheme.colors.border,
                    focusedTextColor = AppTheme.colors.textPrimary,
                    unfocusedTextColor = AppTheme.colors.textPrimary,
                ),
        )
        state.request.error?.let {
            AppText(stringResource(it), color = AppTheme.colors.swipeDislike)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = dismiss,
                enabled = !state.request.busy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppTheme.colors.surface),
            ) {
                AppText(stringResource(R.string.cancel))
            }
            Button(
                onClick = save,
                enabled = state.loginAvailable && !state.request.busy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = AppTheme.colors.accent,
                        disabledContainerColor = AppTheme.colors.surface,
                    ),
            ) {
                if (state.request.busy) CircularProgressIndicator(Modifier.size(18.dp))
                else
                    AppText(
                        stringResource(R.string.save_changes),
                        color =
                            if (state.loginAvailable) AppTheme.colors.onAccent
                            else AppTheme.colors.textSecondary,
                    )
            }
        }
    }
}
