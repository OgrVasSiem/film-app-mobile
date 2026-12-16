package com.example.film_app_mobile.feature.library

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.feature.library.botomSheets.LibraryFilmSheet
import com.example.film_app_mobile.feature.library.components.LibraryPreview
import com.example.film_app_mobile.feature.library.state.LibraryState
import kotlinx.coroutines.flow.drop

@Composable
internal fun LibraryRoute(
    open: (LibraryFolder) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    key(state.contentType) {
        LibraryRouteContent(open = open, viewModel = viewModel, state = state)
    }
}

@Composable
private fun LibraryRouteContent(
    open: (LibraryFolder) -> Unit,
    viewModel: LibraryViewModel,
    state: LibraryState,
) {
    val type = state.contentType ?: com.example.film_app_mobile.core.models.ContentType.FILM

    LifecycleResumeEffect(viewModel, type) {
        viewModel.load(type)
        onPauseOrDispose {}
    }

    LaunchedEffect(viewModel, type) { viewModel.changes.drop(1).collect { viewModel.load(type) } }

    RequestFeedback(state.request, viewModel.request::retry, state.sections.isNotEmpty()) {
        LibraryFilmSheet(type, state, viewModel)

        Scaffold(
            containerColor = AppTheme.colors.background,
            contentWindowInsets = WindowInsets(0),
            topBar = { AppTopBar(title = stringResource(R.string.library_title)) },
        ) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp)) {
                ContentTypeSwitch(type = type, switch = viewModel::selectContentType)

                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    JointMatches(mapOf(type to state.jointMatches)) {
                        open(LibraryFolder.JOINT)
                    }
                    Spacer(Modifier.height(16.dp))
                    LibraryPreview(
                        state = state,
                        openList = { key -> open(LibraryFolder.valueOf(key)) },
                        openDetail = { viewModel.details(type = type, id = it) },
                    )
                }
            }
        }
    }
}
