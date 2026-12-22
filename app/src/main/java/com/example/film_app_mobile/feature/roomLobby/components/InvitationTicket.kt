package com.example.film_app_mobile.feature.roomLobby.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.components.room.roomGradient
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomLobby.state.RoomLobbyState

@Composable
internal fun InvitationTicket(state: RoomLobbyState) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(roomGradient())) {
        TicketHeader(state)
        TicketPerforation()
        InvitationCode(state.room.code)
    }
}

@Composable
private fun TicketHeader(state: RoomLobbyState) {
    val room = state.room
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.room_ticket),
            contentDescription = null,
            modifier = Modifier.size(40.dp)
                .background(AppTheme.colors.accent.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(10.dp),
            tint = AppTheme.colors.accent,
        )
        Column(Modifier.weight(1f)) {
            AppText(
                text = state.title ?: stringResource(if (room.packId == null) R.string.joint_mix else R.string.joint_active),
                style = RoomText.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = stringResource(
                    R.string.joint_summary,
                    stringResource(state.type.value),
                    stringResource(if (room.capacity > 2) R.string.joint_company else R.string.joint_pair),
                ),
                style = RoomText.description,
                color = AppTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppText(
            text = stringResource(R.string.app_name).uppercase(),
            style = RoomText.caption.copy(letterSpacing = 0.6.sp),
            color = AppTheme.colors.accent,
        )
    }
}

@Composable
private fun TicketPerforation() {
    val cutout = AppTheme.colors.background
    val dash = AppTheme.colors.accent.copy(alpha = 0.3f)
    Canvas(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(20.dp)) {
        drawCircle(cutout, center.y, Offset(0f, center.y))
        drawCircle(cutout, center.y, Offset(size.width, center.y))
        drawLine(
            color = dash,
            start = Offset(14.dp.toPx(), center.y),
            end = Offset(size.width - 14.dp.toPx(), center.y),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
        )
    }
}

@Composable
private fun InvitationCode(code: String) {
    val context = LocalContext.current
    val label = stringResource(R.string.joint_room_code)
    var copies by remember(code) { mutableIntStateOf(0) }
    val copied = copies > 0
    if (copied) {
        LaunchedEffect(copies) {
            delay(2200)
            copies = 0
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppText(label, style = RoomText.label, color = AppTheme.colors.textSecondary)
        Row(
            modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button) {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText(label, code))
                    copies++
                }
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = code,
                modifier = Modifier.weight(1f, fill = false),
                style = RoomText.code,
                autoSize = TextAutoSize.StepBased(14.sp, 32.sp, 0.5.sp),
                color = AppTheme.colors.textPrimary,
                maxLines = 1,
                softWrap = false,
            )
            Icon(
                painterResource(if (copied) R.drawable.sheet_check else R.drawable.room_copy),
                contentDescription = stringResource(R.string.joint_copy),
                modifier = Modifier.size(36.dp)
                    .background(if (copied) AppTheme.colors.roomSuccess else AppTheme.colors.accent.copy(alpha = 0.15f), CircleShape)
                    .padding(8.dp),
                tint = if (copied) AppTheme.colors.swipeLike else AppTheme.colors.accent,
            )
        }
        if (copied) {
            Row(
                modifier = Modifier.background(AppTheme.colors.roomSuccess, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(painterResource(R.drawable.material_check_circle), null, Modifier.size(16.dp), AppTheme.colors.swipeLike)
                AppText(stringResource(R.string.joint_copied), style = RoomText.caption, color = AppTheme.colors.swipeLike)
            }
        }
    }
}
