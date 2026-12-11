package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.EmptyListCard
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.core.network.dto.FilmPick

@Composable
internal fun DailyRecommendation(
    single: FilmPick?,
    contentType: ContentType,
    busy: Boolean,
    onClickDetails: (ContentType, Long) -> Unit,
    onClickChoose: (ContentType, Long, String) -> Unit,
) {
    AppText(text = stringResource(R.string.home_pick), style = AppTheme.typography.title)
    Spacer(Modifier.height(8.dp))

    val film = single?.film
    Box(Modifier.fillMaxWidth().heightIn(min = 250.dp)) {
        when {
            film != null ->
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .background(AppTheme.colors.surface, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RecommendationDetails(film, contentType) {
                        onClickDetails(contentType, film.id)
                    }

                    if (single.completedToday) {
                        DailyPickCompleted(contentType)
                    } else {
                        RecommendationActions(enabled = !busy) {
                            onClickChoose(contentType, film.id, it)
                        }
                    }
                }

            single?.completedToday == true -> DailyPickCompleted(contentType)
            !busy -> EmptyListCard()
            else -> ContentSlot(Modifier.height(250.dp))
        }
    }
}

@Composable
private fun RecommendationDetails(
    film: FilmDto,
    contentType: ContentType,
    onClickDetails: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClickDetails() },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth(.35f)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppTheme.colors.border)
        ) {
            Poster(
                url = film.posterUrl,
                modifier = Modifier.fillMaxSize(),
                scale = ContentScale.Crop,
            )

            film.rating?.let {
                AppText(
                    text = "★ " + it.value,
                    modifier =
                        Modifier.align(Alignment.TopStart)
                            .padding(5.dp)
                            .background(AppTheme.colors.goldSurface, RoundedCornerShape(16.dp))
                            .padding(4.dp),
                    color = AppTheme.colors.gold,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(film.title, style = AppTheme.typography.title)

            AppText(
                listOfNotNull(
                        film.year?.toString(),
                        film.durationMinutes?.let { stringResource(contentType.durationLabel, it) },
                        film.genres.joinToString().ifBlank { null },
                    )
                    .joinToString(" · "),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
            )

            AppText(film.description, maxLines = 4, overflow = TextOverflow.Ellipsis)

            film.director?.let {
                AppText(stringResource(R.string.director, it), style = AppTheme.typography.caption)
            }
        }
    }
}

@Composable
private fun RecommendationActions(enabled: Boolean, onChoose: (String) -> Unit) {
    Row {
        RecommendationAction(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.wont_watch),
            icon = R.drawable.decision_cross,
            tint = AppTheme.colors.swipeDislike,
            enabled = enabled,
            onClick = { onChoose("WONT_WATCH") },
        )
        RecommendationAction(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.watched),
            icon = R.drawable.decision_eye,
            tint = AppTheme.colors.accent,
            enabled = enabled,
            onClick = { onChoose("WATCHED") },
        )
        RecommendationAction(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.will_watch),
            icon = R.drawable.decision_heart,
            tint = AppTheme.colors.swipeLike,
            enabled = enabled,
            onClick = { onChoose("WILL_WATCH") },
        )
    }
}

@Composable
private fun RecommendationAction(
    modifier: Modifier,
    label: String,
    icon: Int,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier =
                Modifier.size(44.dp)
                    .background(tint.copy(alpha = .16f), RoundedCornerShape(50))
                    .padding(11.dp),
            colorFilter = ColorFilter.tint(tint),
        )
        AppText(label, style = AppTheme.typography.caption)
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
