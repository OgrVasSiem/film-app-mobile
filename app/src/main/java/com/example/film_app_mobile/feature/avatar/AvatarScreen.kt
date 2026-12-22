package com.example.film_app_mobile.feature.avatar

import com.example.film_app_mobile.core.designsystem.component.Action
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.avatar.components.AvatarEditor
import com.example.film_app_mobile.feature.avatar.components.DinosaurGrid

@Composable
internal fun AvatarRoute(
    back: () -> Unit,
    viewModel: AvatarViewModel = hiltViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(PickVisualMedia(), viewModel::pick)
    val busy = state.request.busy
    val editing = state.photo != null
    val exit: () -> Unit = {
        if (editing) viewModel.cancel() else back()
    }
    BackHandler(enabled = editing || (busy && state.choices != null)) {
        if (!busy) exit()
    }
    LaunchedEffect(state.saved) { if (state.saved) back() }
    TrackRequest(state.request, viewModel.request::retry)
    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(stringResource(R.string.avatar_title), back = {
                if (!busy || state.choices == null) exit()
            })
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val photo = state.photo
            if (photo != null) {
                AvatarEditor(photo, state.crop, busy, viewModel::adjust)
                Action(
                    label = stringResource(R.string.save),
                    busy = busy,
                    enabled = !busy,
                    action = viewModel::upload,
                )
                Link(stringResource(R.string.cancel), enabled = !busy, action = viewModel::cancel)
            } else {
                AccountAvatar(state.url, Modifier.size(120.dp))
                if (state.choices != null || state.request.error == null) {
                    DinosaurGrid(state.choices, state.current, !busy, viewModel::select)
                }
                if (state.choices != null) {
                    Action(
                        label = stringResource(R.string.avatar_upload),
                        busy = busy,
                        enabled = !busy,
                        action = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    )
                }
            }
        }
    }
}
