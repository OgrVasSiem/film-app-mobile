package com.example.film_app_mobile.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.film_app_mobile.analytics.TrackScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.components.TrackRequest
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.auth.components.LoginContent
import com.example.film_app_mobile.feature.auth.components.WelcomeContent
import com.example.film_app_mobile.feature.auth.state.AuthState
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun AuthRoute(viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    TrackScreen(if (state.existingAccount) "login" else "welcome")

    AuthScreenContent(
        state = state,
        viewModel = viewModel
    )
}

@Composable
private fun AuthScreenContent(
    state: AuthState,
    viewModel: AuthViewModel
) {
    TrackRequest(
        status = if (state.existingAccount && state.request.error !in listOf(com.example.film_app_mobile.R.string.connection_error, com.example.film_app_mobile.R.string.server_error)) { RequestStatus.Success } else { state.request },
        retry = viewModel.request::retry,
        hasTopBar = false,
    )

    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (state.existingAccount) {
            LoginContent(
                modifier = Modifier
                    .padding(padding)
                    .navigationBarsPadding()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing
                            .only(WindowInsetsSides.Horizontal)
                    ),
                state = state,
                onBack = { viewModel.showLogin(false) },
                onLoginChange = viewModel::login,
                onPasswordChange = viewModel::password,
                onSubmit = viewModel::submit,
            )
        } else {
            WelcomeContent(
                modifier = Modifier.padding(padding),
                request = state.request,
                onStart = viewModel::begin,
                onLogin = { viewModel.showLogin(true) },
            )
        }
    }
}
