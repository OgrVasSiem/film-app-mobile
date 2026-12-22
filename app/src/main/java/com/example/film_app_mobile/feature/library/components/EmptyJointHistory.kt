package com.example.film_app_mobile.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.BlockAction
import com.example.film_app_mobile.components.BlockIcon
import com.example.film_app_mobile.components.ScaledArtwork
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType

@Composable
internal fun EmptyJointHistory(type: ContentType, start: () -> Unit) {
    val colors = AppTheme.colors
    val movies = type == ContentType.FILM
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        val width = (maxWidth - 202.dp).coerceIn(60.dp, 124.dp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppText(
                    text = stringResource(
                        if (movies) R.string.joint_history_empty_films else R.string.joint_history_empty_series
                    ),
                    color = colors.onPoster.copy(.80f),
                    style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 19.25.sp),
                )
                BlockAction(
                    text = stringResource(
                        if (movies) R.string.joint_history_start_films else R.string.joint_history_start_series
                    ),
                    icon = R.drawable.ic_block_users_15,
                    colors = listOf(colors.blockRose, colors.blockCoral),
                    tint = colors.onPoster,
                    modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = start),
                    leading = true,
                    height = 38.dp,
                )
            }
            ScaledArtwork(124.dp, 116.dp, width) {
                Ticket(front = false, movies)
                Ticket(front = true, movies)
                Box(
                    Modifier.offset(44.dp, 62.dp).size(36.dp).shadow(8.dp, CircleShape).background(colors.blockRose),
                    contentAlignment = Alignment.Center,
                ) {
                    BlockIcon(R.drawable.ic_block_heart_16, colors.onPoster)
                }
            }
        }
    }
}

@Composable
private fun Ticket(front: Boolean, movies: Boolean) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val gradient = if (front) listOf(colors.blockIce, colors.blockPurple)
        else listOf(colors.blockRose, colors.blockViolet)
    Column(
        Modifier.offset(if (front) 40.dp else 0.dp, if (front) 30.dp else 14.dp)
            .rotate(if (front) 9f else -10f).size(84.dp, 58.dp)
            .background(Brush.linearGradient(gradient), shape)
            .then(if (front) Modifier.border(1.dp, colors.onPoster.copy(.3f), shape) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        BlockIcon(
            if (front) R.drawable.ic_block_clapperboard_20 else R.drawable.ic_block_ticket_20,
            colors.onPoster,
        )
        AppText(
            text = stringResource(
                when {
                    !front -> R.string.joint_ticket_cinema
                    movies -> R.string.joint_ticket_film
                    else -> R.string.joint_ticket_series
                }
            ),
            color = colors.onPoster,
            style = AppTheme.typography.caption.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold),
        )
    }
}
