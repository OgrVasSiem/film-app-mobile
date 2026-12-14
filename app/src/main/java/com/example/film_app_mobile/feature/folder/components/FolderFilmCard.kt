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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.FilmDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Карточка папки по спеке AI-дизайнера (2026-12-14): постер 108dp, заголовок cardTitle,
// мета caption в одну строку, описание body, внизу — «Кинопоиск» и пилюля «Твоя оценка» с шевроном.
@Composable
internal fun FolderFilmCard(
    film: FilmDto,
    type: ContentType,
    status: String?,
    busy: Boolean,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    details: () -> Unit,
    onRateClick: () -> Unit,
    choose: (String) -> Unit,
) {
    val actions =
        listOfNotNull(
            if (status != "WILL_WATCH")
                Quadruple("WILL_WATCH", R.drawable.decision_heart, AppTheme.colors.willWatch, R.string.decide_will_short)
            else null,
            if (status != "WATCHED")
                Quadruple("WATCHED", R.drawable.decision_eye, AppTheme.colors.watched, R.string.decide_watched_short)
            else null,
            if (status != "WONT_WATCH")
                Quadruple("WONT_WATCH", R.drawable.decision_cross, AppTheme.colors.wontWatch, R.string.decide_wont_short)
            else null,
        )
    val actionsWidth = (actions.size * 56 + 12).dp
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

    Box(
        Modifier.fillMaxWidth()
            .clipToBounds()
            .background(AppTheme.colors.sheet, RoundedCornerShape(16.dp))
    ) {
        Row(
            Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            actions.forEach { (target, icon, tint, label) ->
                Column(
                    Modifier.width(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !busy, role = Role.Button) {
                            onOpenChange(false)
                            choose(target)
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val onTint =
                        when (target) {
                            "WILL_WATCH" -> AppTheme.colors.onWillWatch
                            "WATCHED" -> AppTheme.colors.onWatched
                            else -> AppTheme.colors.onWontWatch
                        }
                    Box(
                        Modifier.size(48.dp)
                            .background(tint, CircleShape)
                            .then(
                                if (target == "WATCHED")
                                    Modifier.border(1.dp, AppTheme.colors.border, CircleShape)
                                else Modifier
                            ),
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
                            tint = onTint,
                        )
                    }
                    AppText(
                        stringResource(label),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .offset { IntOffset((offset * widthPx).toInt(), 0) }
                    // Фиксированная высота: intrinsic-измерения недопустимы — внутри Poster
                    // (SubcomposeAsyncImage), который бросает на запрос интринсиков.
                    .height(if (film.description.isBlank()) 150.dp else 190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppTheme.colors.surface)
                    .border(1.dp, AppTheme.colors.border, RoundedCornerShape(16.dp))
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
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier.width(108.dp).fillMaxHeight().background(AppTheme.colors.textField)
            ) {
                Poster(
                    url = film.posterUrl,
                    modifier = Modifier.fillMaxSize(),
                    scale = ContentScale.Crop,
                )
            }

            Column(
                Modifier.weight(1f).fillMaxHeight().padding(12.dp),
            ) {
                AppText(
                    film.title,
                    style = AppTheme.typography.cardTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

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
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )

                if (film.description.isNotBlank()) {
                    AppText(
                        text = film.description,
                        style =
                            AppTheme.typography.body.copy(
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                            ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = AppTheme.colors.textPrimary.copy(alpha = .9f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                Spacer(Modifier.weight(1f))

                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        AppText(
                            stringResource(R.string.rating_kp_short),
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textSecondary,
                        )
                        AppText(
                            film.rating?.value?.let { stringResource(R.string.rating_value, it) }
                                ?: "—",
                            style = AppTheme.typography.cardTitle,
                            color = AppTheme.colors.gold,
                        )
                    }
                    Row(
                        Modifier.heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .background(AppTheme.colors.sheet)
                            .border(1.dp, AppTheme.colors.border, CircleShape)
                            .clickable(role = Role.Button, onClick = onRateClick)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column {
                            AppText(
                                stringResource(R.string.rating_own_label),
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textSecondary,
                                maxLines = 1,
                            )
                            AppText(
                                film.viewerRating?.toString() ?: "—",
                                style = AppTheme.typography.cardTitle,
                                color = AppTheme.colors.gold,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            null,
                            Modifier.size(16.dp).rotate(180f),
                            tint = AppTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

private data class Quadruple(
    val status: String,
    val icon: Int,
    val tint: androidx.compose.ui.graphics.Color,
    val label: Int,
)
