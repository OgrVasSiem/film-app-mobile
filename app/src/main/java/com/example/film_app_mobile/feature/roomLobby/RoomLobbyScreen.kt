package com.example.film_app_mobile.feature.roomLobby

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.film_app_mobile.components.room.RoomHeader
import com.example.film_app_mobile.feature.roomLobby.components.Invitation
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.components.deck.SwipeSkeleton
import com.example.film_app_mobile.components.room.JointNotice
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomLobby.components.JointRoomCard
import com.example.film_app_mobile.feature.roomLobby.state.RoomLobbyState
import com.example.film_app_mobile.presentation.room.RoomSession

@Composable
internal fun RoomLobbyRoute(
    session: RoomSession,
    openPremium: () -> Unit,
    reward: (String) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
    back: () -> Unit,
    viewModel: RoomLobbyViewModel = viewModel { RoomLobbyViewModel(session) },
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    state?.let {
        RoomLobbyScreen(
            state = it,
            openPremium = openPremium,
            reward = reward,
            matches = matches,
            close = close,
            back = back,
            refresh = viewModel::refresh,
        )
    }
}

@Composable
private fun RoomLobbyScreen(
    state: RoomLobbyState,
    openPremium: () -> Unit,
    reward: (String) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
    back: () -> Unit,
    refresh: () -> Unit,
) {
    Scaffold(
        containerColor = AppTheme.colors.background,
        topBar = { RoomHeader(back = back, invitation = state.showInvitation) },
    ) { padding ->
        if (state.showInvitation) {
            Invitation(
                state = state,
                modifier = Modifier.fillMaxSize().padding(padding),
                close = close,
                refresh = refresh,
            )
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.restoring) {
                    SwipeSkeleton(horizontalOnly = true)
                } else {
                    val shape = RoundedCornerShape(24.dp)
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().clip(shape)
                            .background(AppTheme.colors.surface).border(1.dp, AppTheme.colors.border, shape),
                    ) {
                        JointRoomCard(
                            state = state,
                            offline = LocalOffline.current || state.offline,
                            openPremium = openPremium,
                            refresh = refresh,
                            reward = reward,
                            matches = matches,
                            close = close,
                        )
                        JointNotice(state.notice, state.error, state.busy, refresh)
                    }
                }
            }
        }
    }
}
