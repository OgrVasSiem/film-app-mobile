package com.example.film_app_mobile.feature.premium

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.botomSheets.LegalDocumentSheet
import com.example.film_app_mobile.feature.premium.components.*
import com.example.film_app_mobile.feature.premium.dialogs.PurchaseSuccessDialog
import com.example.film_app_mobile.feature.premium.state.*
import com.example.film_app_mobile.feature.profile.botomSheets.ProtectionSheet

@Composable
internal fun PremiumRoute(
    back: () -> Unit,
    viewModel: PremiumViewModel = hiltViewModel(),
    dailyCompleted: Boolean = false,
) {
    var document by rememberSaveable { mutableStateOf<Int?>(null) }
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val close = {
        viewModel.close()
        back()
    }
    PremiumScreen(
        state = state,
        back = close,
        buy = viewModel::buy,
        select = viewModel::select,
        dailyCompleted = dailyCompleted,
        openDocument = { document = it },
    )
    PurchaseSuccessDialog(visible = state.purchased, dismiss = close)
    LegalDocumentSheet(
        title = document.takeUnless { state.purchased },
        dismiss = { document = null },
    )
    val showOffer = !state.purchased && document == null
    ProtectionSheet(
        visible = showOffer && state.protectLogin != null,
        login = state.protectLogin.orEmpty(),
        busy = state.request.busy,
        subtitle = R.string.protect_purchase,
        available = viewModel::available,
        submit = viewModel::protect,
        dismiss = viewModel::dismissProtection,
        loginChangeRequired = state.loginChangeRequired,
        error = state.request.error,
        clearError = viewModel::clearError,
    )
}

@Composable
private fun PremiumScreen(
    state: PremiumState,
    back: () -> Unit,
    buy: () -> Unit,
    select: (PremiumTerm) -> Unit,
    dailyCompleted: Boolean,
    openDocument: (Int) -> Unit,
) {
    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.premium_sheet_title),
                back = back,
                background = AppTheme.colors.background,
            )
        },
        bottomBar = {
            if (!state.active) {
                PurchaseFooter(
                    enabled = !state.request.busy,
                    buy = buy,
                    notice = state.request.error ?: state.notice,
                    openDocument = openDocument,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (state.active) {
                ActivePremium()
                AppText(stringResource(R.string.premium_thanks), style = AppTheme.typography.cardTitle)
            } else {
                AppText(
                    text = stringResource(
                        if (dailyCompleted) R.string.daily_premium_offer else R.string.premium_subtitle
                    ),
                    style = AppTheme.typography.cardTitle,
                )
                AppText(stringResource(R.string.term_select), color = AppTheme.colors.textSecondary)
                TermSelector(state.term, state.prices, state.pricesLoading, !state.request.busy, select)
            }
            Benefits()
        }
    }
}
