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
import com.example.film_app_mobile.components.dialogs.ClearJointMatchesDialog
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.feature.library.botomSheets.LibraryFilmSheet
import com.example.film_app_mobile.feature.library.components.JointMatches
import com.example.film_app_mobile.feature.library.components.LibraryPreview
import com.example.film_app_mobile.feature.library.state.LibraryState
import kotlinx.coroutines.flow.drop

@Composable
internal fun LibraryRoute(
    open: (LibraryFolder, JointFilter?) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
    openJoint: (ContentType) -> Unit = {},
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    key(state.contentType) {
        LibraryRouteContent(open = open, viewModel = viewModel, state = state, openJoint = openJoint)
    }
}

@Composable
private fun LibraryRouteContent(
    open: (LibraryFolder, JointFilter?) -> Unit,
    viewModel: LibraryViewModel,
    state: LibraryState,
    openJoint: (ContentType) -> Unit,
) {
    val type = state.contentType ?: ContentType.FILM

    LifecycleResumeEffect(viewModel, type) {
        viewModel.load(type)
        onPauseOrDispose {}
    }

    LaunchedEffect(viewModel, type) { viewModel.changes.drop(1).collect { viewModel.load(type) } }

    if (state.confirmingClear) {
        ClearJointMatchesDialog(
            type = type,
            request = state.request,
            dismiss = { viewModel.confirmClear(false) },
            confirm = viewModel::clearJointMatches,
        )
    } else {
        TrackRequest(state.request, viewModel.request::retry)
    }

    LibraryFilmSheet(type, state, viewModel)

    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar(title = stringResource(R.string.library_title)) },
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 12.dp)
        ) {
            ContentTypeSwitch(type = type, switch = viewModel::selectContentType)

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (state.sections.isEmpty() && state.request != com.example.film_app_mobile.presentation.RequestStatus.Success) {
                    ContentSlot(Modifier.padding(horizontal = 4.dp).height(196.dp))
                } else JointMatches(
                    groups = mapOf(type to state.jointMatches),
                    filters = state.jointGroups,
                    selected = state.selectedGroup,
                    select = viewModel::selectGroup,
                    start = { openJoint(type) },
                    clear = if (state.jointMatches.isNotEmpty()) {
                        { viewModel.confirmClear(true) }
                    } else null,
                    openFolder = {
                        open(LibraryFolder.JOINT, state.selectedGroup?.let { JointFilter(type, it) })
                    },
                )

                Spacer(Modifier.height(16.dp))

                LibraryPreview(
                    state = state,
                    openList = { key -> open(LibraryFolder.valueOf(key), null) },
                    openDetail = { viewModel.details(type = type, id = it) },
                )
            }
        }
    }
}
