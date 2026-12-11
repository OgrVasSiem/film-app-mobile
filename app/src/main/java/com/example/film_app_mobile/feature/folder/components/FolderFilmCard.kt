package com.example.film_app_mobile.feature.folder.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.FilmDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun FolderFilmCard(
    film: FilmDto,
    type: ContentType,
    status: String?,
    busy: Boolean,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    details: () -> Unit,
    choose: (String) -> Unit,
) {
    val actions =
        listOfNotNull(
            if (status != "WILL_WATCH")
                Triple("WILL_WATCH", R.drawable.decision_heart, AppTheme.colors.willWatch)
            else null,
            if (status != "WATCHED")
                Triple("WATCHED", R.drawable.decision_eye, AppTheme.colors.accent)
            else null,
            if (status != "WONT_WATCH")
                Triple("WONT_WATCH", R.drawable.decision_cross, AppTheme.colors.wontWatch)
            else null,
        )
    val actionsWidth = (actions.size * 48 + (actions.size - 1) * 8 + 12).dp
    val widthPx = with(LocalDensity.current) { actionsWidth.toPx() }
    val scope = rememberCoroutineScope()
    var offset by remember(film.id) { mutableFloatStateOf(0f) }
    var settleJob by remember(film.id) { mutableStateOf<Job?>(null) }
    val latestOpen by rememberUpdatedState(open)

    LaunchedEffect(open, film.id) {
        if (!open && offset != 0f) {
            settleJob?.cancel()
            settleJob =
                scope.launch {
                    animate(offset, 0f, animationSpec = tween(200)) { value, _ -> offset = value }
                }
        }
    }

    Box(Modifier.fillMaxWidth().clipToBounds()) {
        Row(
            Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            actions.forEach { (target, icon, tint) ->
                Box(
                    Modifier.size(48.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = .16f))
                        .clickable(enabled = !busy, role = Role.Button) {
                            onOpenChange(false)
                            choose(target)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(icon),
                        stringResource(
                            when (target) {
                                "WILL_WATCH" -> R.string.will_watch
                                "WATCHED" -> R.string.watched
                                else -> R.string.wont_watch
                            }
                        ),
                        Modifier.size(22.dp),
                        tint = tint,
                    )
                }
            }
        }
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .offset { IntOffset((offset * widthPx).toInt(), 0) }
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppTheme.colors.surface)
                    .pointerInput(film.id, busy) {
                        if (!busy)
                            detectHorizontalDragGestures(
                                onDragStart = { settleJob?.cancel() },
                                onDragEnd = {
                                    val target = if (offset < -.35f) -1f else 0f
                                    onOpenChange(target == -1f)
                                    settleJob?.cancel()
                                    settleJob =
                                        scope.launch {
                                            animate(
                                                offset,
                                                target,
                                                animationSpec = tween(200),
                                            ) { value, _ ->
                                                offset = value
                                            }
                                        }
                                },
                                onDragCancel = {
                                    val target = if (latestOpen) -1f else 0f
                                    settleJob?.cancel()
                                    settleJob =
                                        scope.launch {
                                            animate(
                                                offset,
                                                target,
                                                animationSpec = tween(200),
                                            ) { value, _ ->
                                                offset = value
                                            }
                                        }
                                },
                                onHorizontalDrag = { change, amount ->
                                    change.consume()
                                    offset = (offset + amount / widthPx).coerceIn(-1f, 0f)
                                },
                            )
                    }
                    .clickable {
                        if (open) onOpenChange(false) else details()
                    },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier.fillMaxHeight().fillMaxWidth(.35f).background(AppTheme.colors.border)
            ) {
                Poster(
                    url = film.posterUrl,
                    modifier = Modifier.fillMaxSize(),
                    scale = ContentScale.Crop,
                )
            }

            Column(
                Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                RecommendationTitle(title = film.title)

                val duration = film.durationMinutes?.let { stringResource(type.durationLabel, it) }

                AppText(
                    text =
                        listOfNotNull(
                                film.year?.toString(),
                                duration,
                                film.genres.take(2).joinToString().ifBlank { null },
                            )
                            .joinToString(" · "),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                )

                film.rating?.let {
                    AppText(
                        stringResource(R.string.kp_rating, it.value),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.gold,
                    )
                }

                if (film.description.isNotBlank()) {
                    AppText(
                        text = film.description,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                    )
                }
            }
        }
    }
}
