package com.example.film_app_mobile.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.EmptyListCard
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.library.state.LibraryState

private val folders =
    linkedMapOf("WILL_WATCH" to R.string.will_watch, "WATCHED" to R.string.watched)

@Composable
internal fun LibraryPreview(
    state: LibraryState,
    openList: (String) -> Unit,
    openDetail: (Long) -> Unit,
) {
    for ((key, label) in folders) {
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(text = stringResource(label), style = AppTheme.typography.title)

            state.totals[key]?.let { count ->
                AppText(
                    count.toString(),
                    Modifier.padding(start = 8.dp),
                    color = AppTheme.colors.textSecondary,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clickable { openList(key) }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = stringResource(R.string.see_all),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.accent,
                )
                NavigationArrow()
            }
        }

        val items = state.sections[key].orEmpty()
        val loaded =
            key in state.sections ||
                state.request == com.example.film_app_mobile.presentation.RequestStatus.Success

        if (items.isEmpty() && loaded) {
            EmptyListCard(
                stringResource(
                    if (key == "WATCHED") R.string.empty_watched_hint
                    else R.string.empty_watchlist_hint
                )
            )
        } else if (items.isEmpty()) {
            ContentSlot(Modifier.height(204.dp))
        } else {
            Box(
                Modifier.fillMaxWidth().heightIn(min = 204.dp),
                contentAlignment = Alignment.Center,
            ) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items.size, key = { items[it].id }) { index ->
                        val movie = items[index]
                        Column(
                            Modifier.width(112.dp)
                                .semantics { contentDescription = movie.title }
                                .clickable { openDetail(movie.id) }
                        ) {
                            Box(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .height(168.dp)
                                        .clip(RoundedCornerShape(10.dp))
                            ) {
                                Poster(
                                    url = movie.posterUrl,
                                    modifier = Modifier.fillMaxSize(),
                                    scale = ContentScale.Crop,
                                )
                                movie.rating?.let { rating ->
                                    AppText(
                                        stringResource(R.string.detail_stars, rating),
                                        Modifier.padding(6.dp)
                                            .background(
                                                AppTheme.colors.background.copy(alpha = .9f),
                                                RoundedCornerShape(6.dp),
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = AppTheme.typography.caption,
                                        color = AppTheme.colors.gold,
                                    )
                                }
                            }
                            AppText(
                                movie.title,
                                Modifier.padding(top = 6.dp).heightIn(min = 32.dp),
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AppTheme.colors.surface)
            .clickable(role = Role.Button) { openList("WONT_WATCH") }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painterResource(R.drawable.archive_box),
            null,
            Modifier.size(24.dp),
            tint = AppTheme.colors.accent,
        )
        AppText(
            stringResource(R.string.archive_n, state.archiveCount),
            Modifier.weight(1f),
            style = AppTheme.typography.button,
        )
        NavigationArrow()
    }
}
