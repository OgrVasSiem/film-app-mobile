package com.example.film_app_mobile.feature.premium

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.*
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppAlertDialog
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.botomSheets.LegalDocumentSheet
import com.example.film_app_mobile.feature.premium.botomSheets.PremiumSheet
import com.example.film_app_mobile.feature.profile.botomSheets.ProtectionSheet

@Composable
internal fun PremiumRoute(
    back: () -> Unit,
    viewModel: PremiumViewModel = hiltViewModel(),
    dailyCompleted: Boolean = false,
) {
    var document by rememberSaveable { mutableStateOf<Int?>(null) }
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    if (state.purchased) {
        AppAlertDialog(
            title = stringResource(R.string.premium_success_title),
            text = stringResource(R.string.premium_success_body),
            icon = R.drawable.sheet_crown,
            iconTint = AppTheme.colors.gold,
            dismiss = {
                viewModel.close()
                back()
            },
        )
    } else if (document != null) {
        LegalDocumentSheet(document!!) { document = null }
    } else {
        val login = state.protectLogin
        if (login != null) {
            ProtectionSheet(
                login,
                state.request.busy,
                R.string.protect_purchase,
                viewModel::available,
                viewModel::protect,
                viewModel::dismissProtection,
                loginChangeRequired = state.loginChangeRequired,
                error = state.request.error,
                clearError = viewModel::clearError,
            )
        } else {
            PremiumSheet(
                state,
                {
                    viewModel.close()
                    back()
                },
                viewModel::buy,
                viewModel::select,
                dailyCompleted = dailyCompleted,
            ) {
                document = it
            }
        }
    }
}
