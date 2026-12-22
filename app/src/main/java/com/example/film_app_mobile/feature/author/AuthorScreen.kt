package com.example.film_app_mobile.feature.author

import com.example.film_app_mobile.core.designsystem.component.Action
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.PackFilmSheet
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Pack
import com.example.film_app_mobile.feature.author.components.AuthorHeader
import com.example.film_app_mobile.feature.author.state.AuthorState

@Composable
internal fun AuthorRoute(
    type: ContentType,
    id: Long,
    back: () -> Unit,
    swipe: () -> Unit,
    premium: () -> Unit,
    viewModel: AuthorViewModel = hiltViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(type, id) {
        viewModel.open(type, id)
        onPauseOrDispose {}
    }
    PackFilmSheet(viewModel.actions, type, state.request, viewModel.request::retry)
    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar(stringResource(R.string.editorial_recommendations), back = back) },
        bottomBar = {
            state.pack?.let { pack ->
                val label = when {
                    pack.locked -> R.string.pack_premium_label
                    pack.finished -> R.string.pack_swipe_done
                    pack.availableCount < (pack.totalCount ?: 0) -> R.string.pack_swipe_continue
                    else -> R.string.pack_swipe_start
                }
                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Action(
                        label = stringResource(label),
                        enabled = pack.locked || !pack.finished,
                        action = if (pack.locked) premium else swipe,
                    )
                }
            }
        },
    ) { padding ->
        AuthorGrid(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = state,
            like = { viewModel.actions.like(type, it) },
            details = { viewModel.actions.open(type, it) },
            more = viewModel::more,
            retry = viewModel.paging::retry,
        )
    }
}

@Composable
internal fun AuthorGrid(
    modifier: Modifier,
    state: AuthorState,
    like: (Pack) -> Unit,
    details: (Long) -> Unit,
    more: () -> Unit,
    retry: () -> Unit,
) {
    val pack = state.pack
    LazyVerticalGrid(
        columns = GridCells.Adaptive(100.dp),
        modifier = modifier,
        state = rememberLazyGridState(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            if (pack != null) AuthorHeader(pack, state.pendingLike, like)
            else if (state.request.error == null) ContentSlot(Modifier.fillMaxWidth().aspectRatio(1.4f))
        }
        if (pack?.locked == true || (pack == null && state.request.error != null)) return@LazyVerticalGrid
        items(state.items, key = { it.id }) { film ->
            Poster(
                film.posterUrl,
                Modifier.fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.colors.surface)
                    .semantics { contentDescription = film.title }
                    .clickable(role = Role.Button) { details(film.id) },
                ContentScale.Crop,
            )
        }
        when {
            state.paging.error != null -> item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppText(stringResource(requireNotNull(state.paging.error)))
                    Link(stringResource(R.string.retry), enabled = true, action = retry)
                }
            }
            !state.loaded && state.request.error == null -> items(9) {
                ContentSlot(Modifier.fillMaxWidth().aspectRatio(2f / 3f))
            }
            state.cursor != null -> item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                LaunchedEffect(state.cursor) { more() }
                ContentSlot(Modifier.fillMaxWidth().height(46.dp))
            }
        }
    }
}
