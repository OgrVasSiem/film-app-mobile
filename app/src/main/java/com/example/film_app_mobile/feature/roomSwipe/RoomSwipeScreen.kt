package com.example.film_app_mobile.feature.roomSwipe

import com.example.film_app_mobile.components.room.RoomAvatars
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.components.deck.SwipeScreen
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.feature.roomSwipe.components.RoomActions
import com.example.film_app_mobile.feature.roomSwipe.state.RoomSwipeState
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.presentation.room.RoomSession

@Composable
internal fun RoomSwipeRoute(
    session: RoomSession,
    adsEnabled: Boolean,
    back: () -> Unit,
    detail: (Film) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
    viewModel: RoomSwipeViewModel = viewModel { RoomSwipeViewModel(session) },
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    state?.let {
        RoomSwipeScreen(
            state = it,
            adsEnabled = adsEnabled,
            back = back,
            detail = detail,
            matches = matches,
            close = close,
            vote = viewModel::vote,
        )
    }
}

@Composable
private fun RoomSwipeScreen(
    state: RoomSwipeState,
    adsEnabled: Boolean,
    back: () -> Unit,
    detail: (Film) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
    vote: (Long, String, () -> Unit) -> Unit,
) {
    key(state.seat) {
        SwipeScreen(
            title = state.title ?: stringResource(R.string.joint_mix),
            subtitle = stringResource(R.string.deck_progress, state.decisions + 1, state.total),
            cards = state.cards,
            type = state.type,
            status = if (state.canVote && !LocalOffline.current) RequestStatus.Success else RequestStatus.Loading,
            adsEnabled = adsEnabled,
            decisions = state.decisions,
            remaining = (state.total - state.decisions).toLong(),
            premium = state.premium,
            horizontalOnly = true,
            back = back,
            error = state.error,
            open = { id -> state.cards.firstOrNull { it.id == id }?.let(detail) },
            choose = { film, decision, reject -> vote(film.id, decision, reject) },
            action = {
                RoomAvatars(state.companions)
                if (!state.guest) RoomActions(state.matches, state.busy, matches, close)
            },
        )
    }
}
