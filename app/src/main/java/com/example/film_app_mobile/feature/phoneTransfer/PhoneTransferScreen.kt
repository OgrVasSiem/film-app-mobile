package com.example.film_app_mobile.feature.phoneTransfer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.phoneTransfer.state.PhoneTransferState
import com.example.film_app_mobile.presentation.room.RoomSession

@Composable
internal fun PhoneTransferRoute(
    session: RoomSession,
    viewModel: PhoneTransferViewModel = viewModel { PhoneTransferViewModel(session) },
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    PhoneTransferScreen(state, viewModel::ready)
}

@Composable
private fun PhoneTransferScreen(state: PhoneTransferState, ready: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppTheme.colors.background).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppText(stringResource(R.string.joint_pass), style = AppTheme.typography.title, textAlign = TextAlign.Center)
        JointNote(stringResource(R.string.joint_guest_turn, state.name), AppTheme.colors.accent)
        if (state.offline || LocalOffline.current) {
            JointNote(stringResource(R.string.joint_offline))
        } else {
            JointButton(R.string.joint_ready, click = ready)
        }
    }
}
