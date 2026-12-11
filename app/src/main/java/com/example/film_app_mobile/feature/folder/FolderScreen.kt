package com.example.film_app_mobile.feature.folder

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.*
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.feature.folder.botomSheets.FolderFilmSheet
import com.example.film_app_mobile.feature.folder.components.FolderFilmCard
import com.example.film_app_mobile.feature.folder.components.FolderFilters
import com.example.film_app_mobile.feature.folder.state.FolderState
import kotlinx.coroutines.flow.drop

@Composable
internal fun FolderRoute(
    folder: LibraryFolder,
    back: () -> Unit,
    viewModel: FolderViewModel = hiltViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    key(state.contentType) {
        FolderScreen(folder = folder, back = back, viewModel = viewModel, state = state)
    }
}

@Composable
private fun FolderScreen(
    folder: LibraryFolder,
    back: () -> Unit,
    viewModel: FolderViewModel,
    state: FolderState,
) {
    val type = state.contentType ?: ContentType.FILM
    val status = folder.name
    val title =
        stringResource(
            when (folder) {
                LibraryFolder.WILL_WATCH -> R.string.will_watch
                LibraryFolder.WATCHED -> R.string.watched
                LibraryFolder.WONT_WATCH -> R.string.archive_title
            }
        )
    val busy = state.request.busy
    var openCard by remember(type, status) { mutableStateOf<Long?>(null) }

    LifecycleResumeEffect(viewModel, type) {
        viewModel.load(type = type, status = status)

        onPauseOrDispose {}
    }

    LaunchedEffect(viewModel, type) {
        viewModel.changes.drop(1).collect { viewModel.load(type = type, status = status) }
    }

    RequestFeedback(state.request, viewModel.request::retry, state.cards.isNotEmpty()) {
        FolderFilmSheet(
            type = type,
            film = state.detail,
            folder = when (state.detailStatus) {
                "WATCHED" -> stringResource(R.string.watched)
                "WILL_WATCH" -> stringResource(R.string.will_watch)
                "WONT_WATCH" -> stringResource(R.string.archive_title)
                else -> title
            },
            status = state.detailStatus ?: status,
            decide = { id, target -> viewModel.choose(type, status, id, target) },
        ) {
            viewModel.dismissDetails()
        }

        Scaffold(
            containerColor = AppTheme.colors.background,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(title, back = back, action = {
                    FolderFilters(
                        genres =
                            remember(state.cards) {
                                state.cards.flatMap { it.genres }.distinct().sorted()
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
                val list =
                    key(type, status, state.genre, state.sort) {
                        rememberLazyListState()
                    }

                val nearEnd by remember(list, state.cards.size) {
                    derivedStateOf {
                        (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >=
                                state.cards.size - 3
                    }
                }

                LaunchedEffect(nearEnd, busy, state.cursor, state.pageError) {
                    if (nearEnd && !busy && state.cursor != null && state.pageError == null)
                        viewModel.more(type, status)
                }

                LazyColumn(
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = state.cards.size, key = { state.cards[it].id }) { index ->
                        val film = state.cards[index]

                        FolderFilmCard(
                            film = film,
                            type = type,
                            status = status,
                            busy = busy,
                            open = openCard == film.id,
                            onOpenChange = { openCard = if (it) film.id else null },
                            details = { viewModel.details(type = type, id = film.id) },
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
                            AppText(stringResource(error))
                            Link(stringResource(R.string.retry), !busy) {
                                viewModel.more(type, status)
                            }
                        }
                    }
                    if (
                        state.cards.isEmpty() &&
                        (busy ||
                                state.request ==
                                com.example.film_app_mobile.presentation.RequestStatus.Idle)
                    )
                        items(3) { ContentSlot(Modifier.height(128.dp)) }
                    else if (state.cards.isEmpty())
                        item {
                            Box(
                                Modifier.fillParentMaxSize(),
                                contentAlignment = androidx.compose.ui.Alignment.Center,
                            ) {
                                EmptyListCard(
                                    stringResource(
                                        when (folder) {
                                            LibraryFolder.WATCHED -> R.string.empty_watched_hint
                                            LibraryFolder.WILL_WATCH ->
                                                R.string.empty_watchlist_hint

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
