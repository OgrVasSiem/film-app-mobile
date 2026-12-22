package com.example.film_app_mobile.feature.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.ContentTypeSwitch
import com.example.film_app_mobile.components.botomSheets.PackFilmSheet
import com.example.film_app_mobile.components.dialogs.DeckFinishedDialog
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Catalog
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Pack
import com.example.film_app_mobile.core.models.Period
import com.example.film_app_mobile.core.models.RecommendationSummary
import com.example.film_app_mobile.feature.home.components.HomeDaily
import com.example.film_app_mobile.feature.review.components.EditorialRecommendations
import com.example.film_app_mobile.feature.review.components.GenreRow
import kotlin.collections.filter
import kotlin.collections.orEmpty

@Composable
internal fun ReviewScreen(
    viewModel: ReviewViewModel = hiltViewModel(),
    open: (DeckSource) -> Unit,
    openPremium: () -> Unit,
    openDailyPremium: () -> Unit = openPremium,
    openAuthor: (ContentType, Long) -> Unit,
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    PackFilmSheet(viewModel.actions, state.contentType, state.request, viewModel.request::retry)

    LifecycleResumeEffect(viewModel) {
        if (viewModel.viewState.value.catalog != null) viewModel.refresh()
        onPauseOrDispose {}
    }

    ReviewScreenContent(
        contentType = state.contentType,
        selectContentType = viewModel::selectContentType,
        catalog = state.catalog,
        open = open,
        hasPremium = state.hasPremium,
        exhausted = state.exhausted,
        onChangeExhausted = viewModel::exhaustedChange,
        openDailyPremium = openDailyPremium,
        openPremium = openPremium,
        pendingLikes = state.pendingLikes,
        like = { viewModel.actions.like(state.contentType, it) },
        details = { viewModel.actions.open(state.contentType, it) },
        openAuthor = { openAuthor(state.contentType, it.id) },
    )
}

@Composable
fun ReviewScreenContent(
    contentType: ContentType,
    selectContentType: (ContentType) -> Unit,
    catalog: Catalog?,
    open: (DeckSource) -> Unit,
    hasPremium: Boolean?,
    exhausted: DeckSource?,
    onChangeExhausted: (DeckSource?) -> Unit,
    openDailyPremium: () -> Unit,
    openPremium: () -> Unit,
    pendingLikes: Set<Long> = emptySet(),
    like: (Pack) -> Unit = {},
    details: (Long) -> Unit = {},
    openAuthor: (Pack) -> Unit = {},
) {
    val sections = catalog?.sections?.associateBy { it.key } ?: mapOf()

    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.app_name),
            )
        },
    ) { padding ->
        val (authors, genres) = catalog?.packs.orEmpty()
            .filter { BuildConfig.PREMIUM_ENABLED || !it.locked }
            .partition { it.isAuthor }

        key(contentType) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item("switch") { ContentTypeSwitch(type = contentType, switch = selectContentType) }
                item("daily") {
                    AppText(stringResource(R.string.home_daily), style = AppTheme.typography.title)
                }
                item("periods") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(Period.entries, key = { it.name }) { period ->
                            HomeDaily(
                                type = contentType,
                                period = period,
                                open = open,
                                section = sections[period.name],
                                onExhausted = { onChangeExhausted(DeckSource.Periodic(period)) },
                            )
                        }
                    }
                }
                if (catalog == null || authors.isNotEmpty()) {
                    item("authors") {
                        EditorialRecommendations(
                            packs = authors,
                            pending = catalog == null,
                            pendingLikes = pendingLikes,
                            like = like,
                        ) { pack ->
                            if (pack.locked) openPremium() else openAuthor(pack)
                        }
                    }
                }
                items(genres, key = { it.id }) { pack ->
                    GenreRow(
                        pack = pack,
                        open = {
                            if (pack.locked) openPremium()
                            else if (!pack.finished) open(DeckSource.Editorial(pack.id))
                        },
                        details = details,
                    )
                }
            }
        }
    }

    if (exhausted != null) {
        DeckFinishedDialog(
            deck = exhausted,
            type = contentType,
            catalog = catalog,
            dismiss = { onChangeExhausted(null) },
            premium = if (hasPremium == false && exhausted is DeckSource.Periodic) {
                {
                    onChangeExhausted(null)
                    openDailyPremium()
                }
            } else null,
        )
    }
}

@Preview
@Composable
private fun ReviewScreenContentPreview() {
    AppTheme {
        ReviewScreenContent(
            contentType = ContentType.FILM,
            selectContentType = {},
            catalog = Catalog(
                packs = listOf(),
                recommendations = RecommendationSummary(
                    deckState = "",
                    availableCount = 12
                ),
                sections = listOf(),
                contentType = "film"
            ),
            open = {},
            hasPremium = true,
            exhausted = null,
            onChangeExhausted = {},
            openDailyPremium = {},
            openPremium = {}
        )
    }
}
