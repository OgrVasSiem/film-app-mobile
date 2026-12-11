package com.example.film_app_mobile.feature.settings.components

import androidx.compose.runtime.Composable
import com.example.film_app_mobile.R
import com.example.film_app_mobile.feature.settings.SettingsViewModel
import com.example.film_app_mobile.feature.settings.botomSheets.ChangePasswordSheet
import com.example.film_app_mobile.feature.settings.botomSheets.DeleteProfileSheet
import com.example.film_app_mobile.feature.settings.botomSheets.RenameSheet
import com.example.film_app_mobile.feature.settings.state.SettingsDialog
import com.example.film_app_mobile.feature.settings.state.SettingsState

@Composable
internal fun SettingsDialogs(state: SettingsState, viewModel: SettingsViewModel) {
    when (state.dialog) {
        SettingsDialog.Rename ->
            RenameSheet(state, viewModel::changeLogin, viewModel::saveLogin, viewModel::closeDialog)
        SettingsDialog.Password ->
                ChangePasswordSheet(
                    state.request,
                    viewModel.request::clearError,
                    viewModel::changePassword,
                    viewModel::closeDialog,
                )
        SettingsDialog.Delete ->
            DeleteProfileSheet(state.request.busy, viewModel::closeDialog, viewModel::delete)
        null -> Unit
    }
}
