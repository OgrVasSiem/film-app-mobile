package com.example.film_app_mobile.feature.roomLobby.components

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.room.JointNotice
import com.example.film_app_mobile.components.room.RoomAction
import com.example.film_app_mobile.components.room.RoomRounds
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomLobby.state.RoomLobbyState

@Composable
internal fun Invitation(
    state: RoomLobbyState,
    modifier: Modifier,
    close: () -> Unit,
    refresh: () -> Unit,
) {
    BoxWithConstraints(modifier) {
        val contentHeight = (maxHeight - 88.dp).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = contentHeight).padding(top = 12.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                InvitationPlayers(state.room, state.avatarUrl)
                Spacer(Modifier.height(24.dp))
                InvitationTicket(state)
                Spacer(Modifier.height(24.dp))
                InvitationActions(state, refresh)
            }
            Box(
                modifier = Modifier.padding(top = 16.dp, bottom = 24.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !state.busy, role = Role.Button, onClick = close)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    stringResource(R.string.joint_cancel_invite),
                    style = RoomText.action,
                    color = AppTheme.colors.swipeDislike,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun InvitationActions(state: RoomLobbyState, refresh: () -> Unit) {
    val context = LocalContext.current
    val message = stringResource(R.string.joint_message, state.room.code, state.room.inviteUrl)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoomAction(
            label = R.string.joint_share,
            enabled = !state.busy,
            icon = R.drawable.room_share,
        ) {
            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
            context.startActivity(Intent.createChooser(intent, null))
        }
        if (state.room.creator && state.catalog != null) RoomRounds(state.catalog)
        JointNotice(state.notice, state.error, state.busy, refresh)
    }
}
