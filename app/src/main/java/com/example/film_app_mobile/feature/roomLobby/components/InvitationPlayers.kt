package com.example.film_app_mobile.feature.roomLobby.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AccountAvatar
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointRoom

@Composable
internal fun InvitationPlayers(room: JointRoom, avatarUrl: String?) {
    val group = room.capacity > 2
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            Icon(
                painterResource(R.drawable.room_spark),
                null,
                Modifier.align(Alignment.TopStart).offset((-24).dp, (-8).dp).size(20.dp),
                AppTheme.colors.accent.copy(alpha = 0.4f),
            )
            Icon(
                painterResource(R.drawable.room_spark),
                null,
                Modifier.align(Alignment.BottomEnd).offset(20.dp, 4.dp).size(16.dp),
                AppTheme.colors.gold.copy(alpha = 0.5f),
            )
            Row(
                modifier = Modifier.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    AccountAvatar(
                        url = avatarUrl,
                        modifier = Modifier.size(72.dp).border(2.dp, AppTheme.colors.accent, CircleShape),
                    )
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(18.dp)
                            .background(AppTheme.colors.background, CircleShape)
                            .padding(2.dp).background(AppTheme.colors.swipeLike, CircleShape),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeartLink()
                    Icon(
                        painterResource(R.drawable.decision_heart),
                        null,
                        Modifier.size(28.dp).background(AppTheme.colors.textField, CircleShape).padding(6.dp),
                        AppTheme.colors.accent,
                    )
                    HeartLink()
                }
                EmptyPlayer()
            }
        }
        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                text = stringResource(if (group) R.string.joint_wait else R.string.joint_wait_pair),
                style = RoomText.headline,
                textAlign = TextAlign.Center,
            )
            AppText(
                text = stringResource(if (group) R.string.joint_send_group else R.string.joint_send),
                color = AppTheme.colors.textSecondary,
                style = RoomText.body,
                textAlign = TextAlign.Center,
            )
        }
        if (group) {
            AppText(
                stringResource(R.string.joint_players, room.players.size.coerceAtLeast(1), room.capacity),
                style = RoomText.label,
                color = AppTheme.colors.accent,
            )
            if (room.companions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    room.companions.forEach { player ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AccountAvatar(player.avatarUrl, Modifier.size(28.dp))
                            AppText(
                                player.login,
                                style = RoomText.label,
                                color = if (player.online) AppTheme.colors.accent else AppTheme.colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeartLink() {
    val color = AppTheme.colors.accent.copy(alpha = 0.5f)
    Canvas(Modifier.size(16.dp, 2.dp)) {
        drawLine(
            color = color,
            start = Offset(0f, center.y),
            end = Offset(size.width, center.y),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
        )
    }
}

@Composable
private fun EmptyPlayer() {
    val pulse = rememberInfiniteTransition(label = "invite").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val accent = AppTheme.colors.accent
    Box(
        modifier = Modifier.size(72.dp).background(AppTheme.colors.roomMuted, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            Modifier.requiredSize(84.dp).graphicsLayer {
                val scale = 1f + pulse.value * 0.14f
                scaleX = scale
                scaleY = scale
                alpha = 0.55f - pulse.value * 0.4f
            }.border(2.dp, accent.copy(alpha = 0.4f), CircleShape),
        )
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = accent.copy(alpha = 0.7f),
                radius = size.minDimension / 2f - 1.dp.toPx(),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                ),
            )
        }
        Icon(painterResource(R.drawable.room_person_add), null, Modifier.size(28.dp), accent)
    }
}
