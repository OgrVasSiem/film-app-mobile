package com.example.film_app_mobile.feature.roomLobby.components

import com.example.film_app_mobile.components.AccountAvatar
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.components.room.JointRoundOffer
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomLobby.state.RoomLobbyState

@Composable
internal fun JointRoomCard(
    state: RoomLobbyState,
    offline: Boolean,
    openPremium: () -> Unit,
    refresh: () -> Unit,
    reward: (String) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
) {
    val room = state.room
    val partner = room.partner
    val waiting = room.status == "WAITING"
    val title = state.title
        ?: stringResource(if (room.packId == null) R.string.joint_mix else R.string.joint_active)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                title,
                Modifier.weight(1f),
                style = AppTheme.typography.cardTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (room.round > 0) {
                AppText(
                    stringResource(R.string.joint_round, room.round),
                    color = AppTheme.colors.textSecondary,
                    style = AppTheme.typography.caption,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (partner != null && room.players.isEmpty()) {
                AccountAvatar(partner.avatarUrl, Modifier.size(36.dp))
                Spacer(Modifier.width(8.dp))
            }
            AppText(
                text = if (partner == null) stringResource(state.type.value) else "@" + partner.login,
                modifier = Modifier.weight(1f),
                style = AppTheme.typography.button,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (partner?.online == true) {
                AppText(
                    stringResource(R.string.joint_online), color = AppTheme.colors.swipeLike,
                    style = AppTheme.typography.caption
                )
                Spacer(Modifier.width(12.dp))
            }

            if (!waiting) {
                Icon(
                    painter = painterResource(R.drawable.decision_heart),
                    contentDescription = stringResource(R.string.joint_matches),
                    modifier = Modifier.size(17.dp),
                    tint = AppTheme.colors.holidayBadge
                )

                AppText(
                    text = " " + room.matches.size,
                    style = AppTheme.typography.button
                )
            }
        }

        if (room.players.isNotEmpty()) {
            JointNote(stringResource(R.string.joint_players, room.players.size, room.capacity))
            room.players.forEach { player ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccountAvatar(player.avatarUrl, Modifier.size(32.dp))
                    JointNote(player.login, if (player.online) AppTheme.colors.accent else AppTheme.colors.textSecondary)
                }
            }
        }
        if (waiting) {
            if (room.creator && !state.hasRounds) {
                JointRoundOffer(state.offer, refresh, reward, openPremium)
            }
        } else {
            if (!offline) JointNote(stringResource(R.string.joint_paused))

            JointButton(
                label = R.string.joint_matches,
                secondary = true,
                enabled = !state.busy && !offline,
                click = matches,
            )
        }

        AppText(
            text = stringResource(if (waiting) R.string.joint_cancel_invite else R.string.joint_close),
            modifier = Modifier
                .clickable(
                    enabled = !state.busy,
                    role = Role.Button,
                    onClick = close,
                )
                .padding(8.dp),
            style = AppTheme.typography.button, color = AppTheme.colors.swipeDislike,
        )
    }
}
