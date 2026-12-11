package com.example.film_app_mobile.feature.deck.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.library.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.ui.model.*

@Composable
internal fun DeckPoster(movie: Film, type: ContentType, openDetail: ((Long) -> Unit)? = null) {

    var details by remember(movie.id) { mutableStateOf(false) }
    if (details) {
        FilmDetailSheet(film = movie, type = type, dismiss = { details = false })
    }

    Box(
        modifier =
            Modifier.fillMaxSize().clickable {
                if (openDetail != null) openDetail(movie.id) else details = true
            }
    ) {
        Poster(url = movie.posterUrl, modifier = Modifier.fillMaxSize(), scale = ContentScale.Crop)

        Box(
            Modifier.fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0f),
                        .45f to Color.Black.copy(alpha = .05f),
                        .72f to Color.Black.copy(alpha = .55f),
                        1f to Color.Black.copy(alpha = .9f),
                    )
                )
        )

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                text = movie.title,
                style =
                    AppTheme.typography.title.copy(
                        fontSize = AppTheme.typography.title.fontSize * 1.5f,
                        lineHeight = AppTheme.typography.title.lineHeight * 1.45f,
                    ),
                color = Color.White,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )

            val meta = metadata(movie, type)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (meta.isNotBlank())
                    AppText(
                        meta,
                        style =
                            AppTheme.typography.caption.copy(
                                fontSize = (AppTheme.typography.caption.fontSize.value + 1).sp
                            ),
                        color = Color.White.copy(alpha = .72f),
                    )
                movie.rating?.let {
                    AppText(
                        stringResource(R.string.detail_stars, it),
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = .14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.gold,
                    )
                }
            }

            val genres = movie.genres.filter(String::isNotBlank).take(3)
            if (genres.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    genres.forEach { genre ->
                        AppText(
                            genre,
                            Modifier.clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = .12f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            style = AppTheme.typography.caption,
                            color = Color.White.copy(alpha = .85f),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (movie.description.isNotBlank())
                AppText(
                    movie.description,
                    style =
                        AppTheme.typography.synopsis.copy(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                        ),
                    color = Color.White.copy(alpha = .75f),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
        }
    }
}
