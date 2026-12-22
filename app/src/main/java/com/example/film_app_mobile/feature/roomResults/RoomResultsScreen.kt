package com.example.film_app_mobile.feature.roomResults

import com.example.film_app_mobile.components.room.RoomAvatars
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.resources.russianQuantity
import com.example.film_app_mobile.feature.roomResults.components.ChoiceRow
import com.example.film_app_mobile.feature.roomResults.components.Score
import com.example.film_app_mobile.feature.roomResults.state.RoomResultsState
import com.example.film_app_mobile.presentation.room.RoomSession

@Composable
internal fun RoomResultsRoute(
    session: RoomSession,
    back: () -> Unit,
    detail: (Film) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
    leaveRound: (() -> Unit) -> Unit,
    viewModel: RoomResultsViewModel = viewModel { RoomResultsViewModel(session) },
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    state?.let {
        RoomResultsScreen(
            state = it,
            back = back,
            detail = detail,
            matches = matches,
            close = close,
            next = { leaveRound(viewModel::next) },
        )
    }
}

@Composable
private fun RoomResultsScreen(
    state: RoomResultsState,
    back: () -> Unit,
    detail: (Film) -> Unit,
    matches: () -> Unit,
    close: () -> Unit,
    next: () -> Unit,
) {
    val room = state.room
    val offline = LocalOffline.current || state.offline
    val answers = state.answers
    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = back, modifier = Modifier.background(AppTheme.colors.surface, CircleShape)) {
                    NavigationArrow(back = true, description = stringResource(R.string.nav_back))
                }
                RoomAvatars(room.companions)
                AppText(
                    stringResource(R.string.joint_close),
                    Modifier.clickable(enabled = !state.busy, role = Role.Button, onClick = close)
                        .padding(vertical = 12.dp),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.swipeDislike,
                )
            }
        },
        bottomBar = {
            Column {
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(AppTheme.colors.border))
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!offline && !room.connected) JointNote(stringResource(R.string.joint_paused))
                    state.error?.let { JointNote(stringResource(it), AppTheme.colors.swipeDislike) }
                    if (state.canStart) {
                        JointButton(
                            R.string.joint_next,
                            enabled = !state.busy && !offline && room.connected,
                            click = next,
                        )
                    }
                    JointButton(R.string.joint_matches, secondary = state.canStart, enabled = !state.busy && !offline) {
                        matches()
                    }
                    if (state.finished && !room.creator) JointNote(stringResource(R.string.joint_wait_for_host))
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppText(
                        when {
                            !state.finished -> stringResource(R.string.joint_finished)
                            state.count == 0 -> stringResource(R.string.joint_zero_title)
                            else -> LocalContext.current.russianQuantity(R.plurals.joint_match_count, state.count)
                        },
                        Modifier.fillMaxWidth(),
                        style = AppTheme.typography.title.copy(fontSize = 28.sp, lineHeight = 34.sp),
                        textAlign = TextAlign.Center,
                        color = if (state.count > 0) AppTheme.colors.swipeLike else AppTheme.colors.textPrimary,
                    )
                    JointNote(
                        when {
                            !state.finished -> stringResource(R.string.joint_progress, state.partnerDone, room.total)
                            state.count == 0 -> stringResource(R.string.joint_zero_note)
                            else -> stringResource(R.string.joint_complete)
                        }
                    )
                }
            }
            items(state.scores.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { player -> Score(player) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item {
                AppText(
                    stringResource(
                        if (state.type == ContentType.SERIES) R.string.joint_round_series else R.string.joint_round_cards
                    ),
                    style = AppTheme.typography.title,
                )
            }
            items(room.cards, key = { it.id }) { film ->
                ChoiceRow(film, answers[film.id]) { detail(film) }
            }
        }
    }
}
