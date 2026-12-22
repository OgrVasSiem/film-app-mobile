package com.example.film_app_mobile.feature.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.dialogs.ClearJointMatchesDialog
import com.example.film_app_mobile.core.models.JointFilter
import com.example.film_app_mobile.core.models.forGroup
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.ContentTypeSwitch
import com.example.film_app_mobile.components.EmptyListCard
import com.example.film_app_mobile.components.JointFilters
import com.example.film_app_mobile.components.TrackRequest
import com.example.film_app_mobile.components.dialogs.RatingStarsDialog
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.LibraryFolder
import com.example.film_app_mobile.core.resources.russianQuantity
import com.example.film_app_mobile.feature.folder.botomSheets.FolderFilmSheet
import com.example.film_app_mobile.feature.folder.components.FolderFilmCard
import com.example.film_app_mobile.feature.folder.components.FolderFilters
import com.example.film_app_mobile.feature.folder.state.FolderState
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun FolderRoute(
    folder: LibraryFolder,
    back: () -> Unit,
    viewModel: FolderViewModel = hiltViewModel(),
    filter: JointFilter? = null,
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    key(state.contentType) {
        FolderScreen(
            folder = folder,
            filter = filter,
            back = back,
            viewModel = viewModel,
            state = state
        )
    }
}

@Composable
private fun FolderScreen(
    filter: JointFilter?,
    folder: LibraryFolder,
    back: () -> Unit,
    viewModel: FolderViewModel,
    state: FolderState,
) {
    val type = state.contentType ?: ContentType.FILM
    val status = folder.name
    val personalStatus = status.takeUnless { folder == LibraryFolder.JOINT }
    val cards = state.visibleCards
    val title =
        stringResource(
            when (folder) {
                LibraryFolder.WILL_WATCH -> R.string.will_watch
                LibraryFolder.WATCHED -> R.string.watched
                LibraryFolder.WONT_WATCH -> R.string.archive_title
                LibraryFolder.LATER -> R.string.later_folder
                LibraryFolder.JOINT -> R.string.joint_saved
            }
        )
    val busy = state.request.busy
    var openCard by remember(type, status) { mutableStateOf<Long?>(null) }

    LifecycleResumeEffect(viewModel, type) {
        viewModel.load(type = type, status = status, filter = filter)

        onPauseOrDispose {}
    }

    RatingStarsDialog(
        visible = state.ratingFor != null,
        filmTitle = state.ratingFor?.title.orEmpty(),
        current = state.ratingFor?.viewerRating,
        save = { value -> state.ratingFor?.let { viewModel.rate(type, it.id, value) } },
        dismiss = viewModel::closeRating,
    )

    if (state.confirmingClear) {
        ClearJointMatchesDialog(
            type = type,
            request = state.request,
            dismiss = { viewModel.confirmClear(false) },
            confirm = viewModel::clearJointMatches,
        )
    } else {
        TrackRequest(state.request, viewModel.request::retry)
    }

    FolderFilmSheet(
        type = type,
        film = state.detail,
        folder = when (state.detailStatus) {
            "WATCHED" -> stringResource(R.string.watched)
            "WILL_WATCH" -> stringResource(R.string.will_watch)
            "WONT_WATCH" -> stringResource(R.string.archive_title)
            "LATER" -> stringResource(R.string.later_folder)
            else -> title
        },
        status = state.detailStatus ?: personalStatus,
        decide = { id, target -> viewModel.choose(type, status, id, target) },
        rate = { id, value -> viewModel.rate(type, id, value) },
    ) {
        viewModel.dismissDetails()
    }

    val context = LocalContext.current

    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(title, subtitle = cards.size.takeIf { it > 0 }?.let { count ->
                context.russianQuantity(
                    if (type == ContentType.SERIES) R.plurals.folder_items_series
                    else R.plurals.folder_items_films,
                    count,
                )
            }, back = back, action = {
                FolderFilters(
                    genres =
                        remember(state.cards, state.groupKey) {
                            state.cards.forGroup(state.groups, state.groupKey).flatMap { it.genres }.distinct().sorted()
                        },
                    genre = state.genre,
                    sort = state.sort,
                ) { genre, sort ->
                    viewModel.filter(type, status, genre, sort)
                }
            })
        },
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 12.dp)
        ) {
            if (folder == LibraryFolder.JOINT) {
                ContentTypeSwitch(type, viewModel::selectContentType)
                JointFilters(
                    groups = state.groups,
                    selected = state.groupKey,
                    choose = viewModel::group,
                    clear = if (state.cards.isNotEmpty()) {
                        { viewModel.confirmClear(true) }
                    } else null,
                )
            }
            val list =
                key(type, status, state.genre, state.sort, state.groupKey) {
                    rememberLazyListState()
                }

            val nearEnd by remember(list, cards.size) {
                derivedStateOf {
                    (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >=
                            cards.size - 3
                }
            }

            LaunchedEffect(nearEnd, busy, state.cursor, state.pageError) {
                if (nearEnd && !busy && state.cursor != null && state.pageError == null)
                    viewModel.more(type, status)
            }

            LazyColumn(
                state = list,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(count = cards.size, key = { cards[it].id }) { index ->
                    val film = cards[index]

                    FolderFilmCard(
                        film = film,
                        type = type,
                        status = personalStatus,
                        busy = busy,
                        open = openCard == film.id,
                        onOpenChange = { openCard = if (it) film.id else null },
                        details = { viewModel.details(type = type, id = film.id) },
                        onRateClick = { viewModel.openRating(type = type, id = film.id) },
                    ) { target ->
                        viewModel.choose(
                            type = type,
                            status = status,
                            id = film.id,
                            target = target,
                        )
                    }
                }

                if (state.paging)
                    item {
                        LinearProgressIndicator(
                            Modifier.fillMaxWidth()
                        )
                    }
                state.pageError?.takeUnless { it == R.string.connection_error }?.let { error ->
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AppTheme.colors.sheet)
                                .border(
                                    1.dp,
                                    AppTheme.colors.border,
                                    RoundedCornerShape(14.dp),
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppText(
                                stringResource(error),
                                Modifier.weight(1f),
                                color = AppTheme.colors.textSecondary,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AppTheme.colors.accent)
                                    .clickable(
                                        enabled = !busy,
                                        role = Role.Button,
                                    ) { viewModel.more(type, status) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                AppText(
                                    stringResource(R.string.retry),
                                    style = AppTheme.typography.button,
                                    color = AppTheme.colors.onAccent,
                                )
                            }
                        }
                    }
                }

                if (cards.isEmpty() && state.cards.isEmpty() && state.request != RequestStatus.Success) {
                    items(5) { com.example.film_app_mobile.components.FilmRowSkeleton() }
                } else if (cards.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyListCard(
                                stringResource(
                                    when (folder) {
                                        LibraryFolder.WATCHED -> R.string.empty_watched_hint
                                        LibraryFolder.WILL_WATCH ->
                                            R.string.empty_watchlist_hint

                                        LibraryFolder.LATER -> R.string.empty_later_hint
                                        LibraryFolder.JOINT -> R.string.joint_saved_empty
                                        LibraryFolder.WONT_WATCH -> type.archiveHint
                                    }
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
