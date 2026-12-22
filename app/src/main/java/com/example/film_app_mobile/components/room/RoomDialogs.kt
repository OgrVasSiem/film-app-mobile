package com.example.film_app_mobile.components.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.components.botomSheets.JointHistorySheet
import com.example.film_app_mobile.components.botomSheets.JointLimitSheet
import com.example.film_app_mobile.components.dialogs.CloseRoomDialog
import com.example.film_app_mobile.components.dialogs.MatchDialog
import com.example.film_app_mobile.components.room.state.RoomPanel
import com.example.film_app_mobile.components.room.state.roundOffer
import com.example.film_app_mobile.presentation.room.RoomSession

@Composable
internal fun RoomDialogs(
    session: RoomSession,
    viewModel: RoomDialogsViewModel,
    history: JointHistoryViewModel,
    openPremium: () -> Unit,
    leaveRound: (() -> Unit) -> Unit,
) {
    val snapshot by session.snapshot.collectAsStateWithLifecycle()
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val limit = snapshot.limit
    val room = snapshot.room

    when {
        limit != null -> JointLimitSheet(
            limit = limit,
            state = snapshot.roundOffer(),
            error = snapshot.error,
            dismiss = viewModel::dismiss,
            reward = viewModel::reward,
            premium = openPremium,
        )
        room == null || snapshot.passing -> Unit
        state.panel == RoomPanel.HISTORY -> JointHistorySheet(
            room = room,
            history = history,
            dismiss = viewModel::dismiss,
            detail = viewModel::detail,
        )
        state.panel == RoomPanel.CLOSE -> CloseRoomDialog(
            busy = snapshot.busy,
            error = snapshot.error,
            dismiss = viewModel::dismiss,
            close = { leaveRound(viewModel::close) },
        )
    }

    if (room == null || snapshot.passing || limit != null) return
    val detail = state.detail
    val match = snapshot.celebrations.firstOrNull()
    if (detail != null) {
        FilmDetailSheet(detail, type = snapshot.type, dismiss = { viewModel.detail(null) })
    } else if (match != null && state.panel == null) {
        MatchDialog(match, session::dismissMatch)
    }
}
