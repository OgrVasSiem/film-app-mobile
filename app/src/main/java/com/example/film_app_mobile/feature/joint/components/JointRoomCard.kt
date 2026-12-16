package com.example.film_app_mobile.feature.joint.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.JointRoomDto
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.state.JointSheet
import com.example.film_app_mobile.feature.joint.state.JointState

@Composable
internal fun JointRoomCard(
    state: JointState,
    room: JointRoomDto,
    vm: JointViewModel,
    offline: Boolean,
    openPremium: () -> Unit,
) {
    val partner = room.partner
    val waiting = room.status == "WAITING"
    val title = state.catalog?.packs?.find { it.id == room.packId }?.title
        ?: stringResource(if (room.packId == null) R.string.joint_mix else R.string.joint_active)
    val type = ContentType.entries.first { it.apiKey == room.contentType }
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppText(
                if (partner == null) stringResource(type.value) else "@" + partner.login,
                Modifier.weight(1f), style = AppTheme.typography.button,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (partner?.online == true) {
                AppText(stringResource(R.string.joint_online), color = AppTheme.colors.swipeLike,
                    style = AppTheme.typography.caption)
                Spacer(Modifier.width(12.dp))
            }
            if (!waiting) {
                Icon(painterResource(R.drawable.decision_heart), stringResource(R.string.joint_matches),
                    Modifier.size(17.dp), tint = AppTheme.colors.holidayBadge)
                AppText(" " + room.matches.size, style = AppTheme.typography.button)
            }
        }
        if (waiting) {
            if (state.hasRounds) {
                Invitation(room)
                JointQuota(state.catalog)
            } else {
                JointRoundOffer(state, vm, openPremium)
            }
        } else {
            JointNote(stringResource(if (offline || state.offline) R.string.joint_offline else R.string.joint_partner_away))
            JointButton(R.string.joint_matches, secondary = true, enabled = !state.busy && !offline) { vm.matches() }
        }
        AppText(
            stringResource(if (waiting) R.string.joint_cancel_invite else R.string.joint_close),
            Modifier.clickable(enabled = !state.busy, role = Role.Button) { vm.present(JointSheet.CLOSE) }
                .padding(8.dp),
            style = AppTheme.typography.button, color = AppTheme.colors.swipeDislike,
        )
    }
}

@Composable
private fun Invitation(room: JointRoomDto) {
    val context = LocalContext.current
    var copied by remember(room.code) { mutableStateOf(false) }
    val message = stringResource(R.string.joint_message, room.code, room.inviteUrl)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_profile), null, Modifier.size(44.dp), tint = AppTheme.colors.accent)
        Icon(painterResource(R.drawable.decision_heart), null, Modifier.size(24.dp), tint = AppTheme.colors.holidayBadge)
        Icon(painterResource(R.drawable.joint_add), null, Modifier.size(44.dp), tint = AppTheme.colors.textSecondary)
    }
    JointNote(stringResource(R.string.joint_wait), AppTheme.colors.textPrimary)
    JointNote(stringResource(R.string.joint_send))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        room.code.forEach {
            AppText(
                it.toString(),
                Modifier.weight(1f).background(AppTheme.colors.textField, RoundedCornerShape(10.dp))
                    .padding(vertical = 12.dp),
                style = AppTheme.typography.title.copy(fontFamily = FontFamily.Monospace),
                textAlign = TextAlign.Center,
            )
        }
    }
    JointButton(if (copied) R.string.joint_copied else R.string.joint_copy) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.joint_code), room.code))
        copied = true
    }
    JointButton(R.string.joint_share, secondary = true) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
        context.startActivity(Intent.createChooser(send, null))
    }
}
