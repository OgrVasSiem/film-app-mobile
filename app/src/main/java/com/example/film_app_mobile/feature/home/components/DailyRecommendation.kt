package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.EmptyListCard
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.PosterRating
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Mood
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.core.network.dto.FilmPick

@Composable
internal fun DailyRecommendation(
    single: FilmPick?,
    contentType: ContentType,
    busy: Boolean,
    onClickDetails: (ContentType, Long) -> Unit,
    onClickChoose: (ContentType, Long, String) -> Unit,
    mood: Mood = Mood.ANY,
    onMood: (Mood) -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(
            text = stringResource(R.string.home_evening_pick),
            Modifier.weight(1f),
            style = AppTheme.typography.title,
        )
        MoodSelector(mood = mood, onMood = onMood)
    }
    Spacer(Modifier.height(8.dp))

    val film = single?.film
    Box(Modifier
        .fillMaxWidth()
        .heightIn(min = 150.dp)) {
        when {
            film != null ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(AppTheme.colors.surface, RoundedCornerShape(16.dp))
                            .border(1.dp, AppTheme.colors.border, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RecommendationDetails(
                        film,
                        contentType,
                        enabled = !busy,
                        showActions = !single.completedToday,
                        doneText =
                            stringResource(
                                when (contentType) {
                                    ContentType.FILM -> R.string.pick_done_film
                                    ContentType.SERIES -> R.string.pick_done_series
                                }
                            ),
                        onDetails = { onClickDetails(contentType, film.id) },
                    ) { id, target ->
                        onClickChoose(contentType, id, target)
                    }
                }

            single?.completedToday == true -> DailyPickCompleted(contentType)
            !busy -> EmptyListCard()
            else -> ContentSlot(Modifier.height(150.dp))
        }
    }
}

@Composable
private fun MoodSelector(mood: Mood, onMood: (Mood) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clip(CircleShape)
                .background(AppTheme.colors.accent.copy(alpha = .12f))
                .border(1.dp, AppTheme.colors.accent.copy(alpha = .45f), CircleShape)
                .clickable(role = Role.Button) { expanded = true }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppText(
                stringResource(mood.label),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.accent,
                maxLines = 1,
            )
            Icon(
                painterResource(R.drawable.material_arrow_forward),
                stringResource(R.string.mood_select),
                Modifier
                    .size(14.dp)
                    .rotate(90f),
                tint = AppTheme.colors.accent,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(AppTheme.colors.sheet, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            containerColor = AppTheme.colors.sheet,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            for (entry in Mood.entries) {
                val selected = entry == mood
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            expanded = false
                            if (!selected) onMood(entry)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppText(
                        stringResource(entry.label),
                        Modifier.weight(1f),
                        style =
                            if (selected) AppTheme.typography.button
                            else AppTheme.typography.body,
                        color =
                            if (selected) AppTheme.colors.accent
                            else AppTheme.colors.textPrimary,
                    )
                    if (selected) {
                        Icon(
                            painterResource(R.drawable.material_check_circle),
                            null,
                            Modifier.size(16.dp),
                            tint = AppTheme.colors.accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationDetails(
    film: FilmDto,
    contentType: ContentType,
    enabled: Boolean,
    showActions: Boolean = true,
    doneText: String = "",
    onDetails: () -> Unit,
    onChoose: (Long, String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .width(100.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.colors.border)
                    .clickable(role = Role.Button, onClick = onDetails),
        ) {
            Poster(
                url = film.posterUrl,
                modifier = Modifier.fillMaxSize(),
                scale = ContentScale.Crop,
            )

            PosterRating(
                rating = film.rating?.value,
                modifier = Modifier.align(Alignment.TopStart),
                userRating = film.userRating?.value
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                film.title,
                Modifier.clickable(role = Role.Button, onClick = onDetails),
                style = AppTheme.typography.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            AppText(
                listOfNotNull(
                    film.year?.toString(),
                    film.durationMinutes?.let { stringResource(contentType.durationLabel, it) },
                    film.genres.joinToString().ifBlank { null },
                )
                    .joinToString(" · "),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.weight(1f))

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(if (showActions) Modifier else Modifier.blur(3.dp)),
                    horizontalArrangement = Arrangement.spacedBy(
                        10.dp,
                        Alignment.CenterHorizontally
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RecommendationAction(
                        icon = R.drawable.decision_cross,
                        label = stringResource(R.string.wont_watch),
                        tint = AppTheme.colors.swipeDislike,
                        enabled = enabled && showActions,
                        onClick = { onChoose(film.id, "WONT_WATCH") },
                    )
                    RecommendationAction(
                        icon = R.drawable.decision_eye,
                        label = stringResource(R.string.watched),
                        tint = AppTheme.colors.accent,
                        enabled = enabled && showActions,
                        onClick = { onChoose(film.id, "WATCHED") },
                    )
                    RecommendationAction(
                        icon = R.drawable.decision_heart,
                        label = stringResource(R.string.will_watch),
                        tint = AppTheme.colors.swipeLike,
                        enabled = enabled && showActions,
                        onClick = { onChoose(film.id, "WILL_WATCH") },
                    )
                }
                if (!showActions) {
                    AppText(
                        doneText,
                        Modifier.padding(horizontal = 4.dp),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationAction(
    icon: Int,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = .16f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

@Composable
private fun DailyPickCompleted(type: ContentType) {
    AppText(
        text =
            stringResource(
                when (type) {
                    ContentType.FILM -> R.string.daily_pick_film_tomorrow
                    ContentType.SERIES -> R.string.daily_pick_series_tomorrow
                }
            ),
        style = AppTheme.typography.button,
        color = AppTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}
