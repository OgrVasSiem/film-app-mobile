package com.example.film_app_mobile.feature.roomResults.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomResults.state.PlayerScore

@Composable
internal fun RowScope.Score(player: PlayerScore) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.weight(1f).background(AppTheme.colors.surface, shape)
            .border(1.dp, AppTheme.colors.border, shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(56.dp).background(AppTheme.colors.accent.copy(alpha = .14f), CircleShape)
                .border(2.dp, AppTheme.colors.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AppText(player.login.take(1).uppercase(), style = AppTheme.typography.title, color = AppTheme.colors.accent)
        }
        AppText(
            stringResource(R.string.profile_handle, player.login),
            style = AppTheme.typography.button, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Total(true, player.yes)
            Total(false, player.no)
        }
    }
}

@Composable
private fun Total(yes: Boolean, count: Int) {
    val tint = if (yes) AppTheme.colors.swipeLike else AppTheme.colors.swipeDislike
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painterResource(if (yes) R.drawable.decision_heart else R.drawable.decision_cross),
            stringResource(if (yes) R.string.joint_yes else R.string.joint_no),
            Modifier.size(16.dp),
            tint = tint,
        )
        AppText(count.toString(), style = AppTheme.typography.button, color = tint)
    }
}
