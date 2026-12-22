package com.example.film_app_mobile.feature.library.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AccountAvatar
import com.example.film_app_mobile.components.BlockIcon
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointGroup

@Composable
internal fun JointParticipants(groups: List<JointGroup>, selected: String?, select: (String?) -> Unit) {
    if (groups.isEmpty()) return
    Row(
        Modifier.padding(top = 16.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Participant(null, selected == null) { select(null) }
        groups.forEach { group ->
            Participant(group, group.key == selected) { select(group.key) }
        }
    }
}

@Composable
private fun Participant(group: JointGroup?, active: Boolean, choose: () -> Unit) {
    val colors = AppTheme.colors
    val name = when (group?.kind) {
        null -> stringResource(R.string.joint_everyone)
        "COMPANY" -> stringResource(R.string.joint_history_company)
        "LOCAL" -> group.names.firstOrNull().orEmpty().ifBlank { stringResource(R.string.joint_local) }
        "LEGACY" -> stringResource(R.string.joint_legacy)
        else -> group.names.firstOrNull().orEmpty().ifBlank { stringResource(R.string.joint_unknown) }
    }
    Column(
        modifier = Modifier.width(56.dp).selectable(active, role = Role.Tab, onClick = choose),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape)
                .background(colors.blockLayer.copy(.4f))
                .then(if (active) Modifier.border(2.dp, colors.blockCoral, CircleShape) else Modifier)
                .padding(4.dp).clip(CircleShape).background(colors.blockLayer),
            contentAlignment = Alignment.Center,
        ) {
            when (group?.kind) {
                null, "LEGACY" -> BlockIcon(R.drawable.ic_block_users_20, colors.blockIce)
                "LOCAL" -> BlockIcon(R.drawable.ic_block_smartphone_20, colors.blockCoral)
                "COMPANY" -> CompanyAvatar(group)
                else -> PersonAvatar(group.names.firstOrNull(), group.avatarUrls.firstOrNull())
            }
        }
        Spacer(Modifier.height(6.dp))
        AppText(
            text = name,
            color = if (active) colors.blockCoral else colors.blockCaption,
            style = AppTheme.typography.caption.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = if (group?.kind == "COMPANY") 11.sp else 12.sp,
                lineHeight = 12.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Spacer(Modifier.size(4.dp).then(if (active) Modifier.background(colors.blockCoral, CircleShape) else Modifier))
    }
}

@Composable
private fun CompanyAvatar(group: JointGroup) {
    val colors = AppTheme.colors
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(colors.blockPurple, colors.blockIce)))) {
        group.names.take(2).forEachIndexed { index, name ->
            Box(Modifier.offset(if (index == 0) (-4).dp else 20.dp, 8.dp).size(24.dp).clip(CircleShape)) {
                PersonAvatar(
                    name, group.avatarUrls.getOrNull(index),
                    if (index == 0) colors.blockCoral else colors.blockMint,
                )
            }
        }
        if (group.names.size > 2) {
            Box(
                Modifier.offset(10.dp, 16.dp).size(24.dp).background(colors.blockBlue, CircleShape)
                    .border(2.dp, colors.onPoster.copy(.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = stringResource(R.string.joint_history_extra, group.names.size - 2),
                    style = AppTheme.typography.button.copy(fontSize = 9.sp, lineHeight = 11.sp),
                    color = colors.onPoster,
                )
            }
        }
    }
}

@Composable
private fun PersonAvatar(name: String?, url: String?, background: Color? = null) {
    val colors = AppTheme.colors
    if (!url.isNullOrBlank()) {
        AccountAvatar(url, Modifier.fillMaxSize())
    } else {
        Box(
            Modifier.fillMaxSize().then(
                if (background == null) Modifier.background(Brush.linearGradient(listOf(colors.blockCoral, colors.blockViolet)))
                else Modifier.background(background)
            ),
            contentAlignment = Alignment.Center,
        ) {
            val size = if (background == null) 16.sp else 12.sp
            AppText(
                text = name?.trim()?.take(1)?.uppercase().orEmpty().ifBlank { stringResource(R.string.for_you_unknown) },
                style = AppTheme.typography.button.copy(fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size),
                color = colors.onPoster,
            )
        }
    }
}
