package com.example.film_app_mobile.feature.deck

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.DeckAd
import com.example.film_app_mobile.ads.playDeckReward
import com.example.film_app_mobile.ads.rememberNativeDeckAd
import com.example.film_app_mobile.components.TrackRequest
import com.example.film_app_mobile.components.deck.SwipeScreen
import com.example.film_app_mobile.components.dialogs.DeckFinishedDialog
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.RewardVideoResult
import com.example.film_app_mobile.feature.deck.botomSheets.DeckFilmSheet
import com.example.film_app_mobile.feature.deck.components.PackCompletion
import com.example.film_app_mobile.feature.deck.components.isPremium
import com.example.film_app_mobile.feature.deck.components.resolveTitle
import com.example.film_app_mobile.feature.deck.dialogs.PersonalRewardDialog
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun DeckRoute(
    deck: DeckSource,
    back: () -> Unit,
    viewModel: DeckViewModel = hiltViewModel(),
    home: () -> Unit = back,
    adsEnabled: Boolean = false,
    startReward: Boolean = false,
    loadAd: @Composable () -> DeckAd? = { rememberNativeDeckAd() },
    playReward: suspend (Activity) -> RewardVideoResult = ::playDeckReward,
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val type = state.contentType
    val personal = deck == DeckSource.Personal

    LaunchedEffect(deck) { viewModel.open(deck, startReward) }

    val reward = state.reward
    if (personal && (state.completed || (reward != null && !adsEnabled))) {
        LaunchedEffect(Unit) { home() }
        return
    }
    if (personal && reward != null) {
        Box(Modifier.fillMaxSize().background(AppTheme.colors.background))
        PersonalRewardDialog(
            reward = reward,
            request = state.request,
            watch = viewModel::watchReward,
            play = playReward,
            finish = viewModel::finishReward,
            retry = viewModel.request::retry,
            home = home,
        )
        return
    }

    TrackRequest(state.request, viewModel.request::retry)
    val empty =
        !personal && state.cards.isEmpty() && state.cursor == null && state.request == RequestStatus.Success
    val finished = state.completed || empty
    BackHandler { if (!finished) back() }
    if (!personal) {
        var exiting by rememberSaveable(deck) { mutableStateOf(false) }
        PackCompletion(
            confirmed = exiting,
            adsEnabled = adsEnabled,
            home = home,
        )
        if (finished && !exiting) {
            DeckFinishedDialog(
                deck = deck,
                type = type,
                catalog = state.catalog,
                dismiss = { if (state.completed) exiting = true else back() },
                undo = if (state.previous != null) viewModel::undo else null,
                busy = state.request.busy,
                undoFailed = state.request.error != null,
            )
        }
    }

    key(deck, state.batch) {
        SwipeScreen(
            title = state.resolveTitle(deck),
            subtitle = when {
                state.cards.isEmpty() -> null
                state.training -> stringResource(
                    R.string.for_you_training_progress,
                    state.sessionDecisions + 1,
                    state.sessionDecisions + (state.personalRemaining ?: state.cards.size.toLong()),
                )
                personal && state.personalSection?.state == "READY" ->
                    stringResource(
                        R.string.personal_remaining,
                        state.personalRemaining ?: state.personalSection?.availableCount ?: 0,
                    )
                else -> stringResource(
                    R.string.deck_progress,
                    state.sessionDecisions + 1,
                    state.openingCount ?: (state.sessionDecisions + state.cards.size).toLong(),
                )
            },
            cards = state.cards.take(3),
            type = type,
            status = state.request,
            premium = state.isPremium(deck),
            adsEnabled = adsEnabled,
            remaining = state.personalRemaining ?: state.openingCount?.minus(state.sessionDecisions),
            loadAd = loadAd,
            decisions = state.sessionDecisions,
            back = { if (!finished) back() },
            open = { viewModel.details(type, it) },
            undo = if (state.previous != null) viewModel::undo else null,
            choose = { film, target, reject -> viewModel.choose(type, deck, film.id, target, reject) },
            action = { DecisionCount(state.sessionDecisions) },
        )
    }

    DeckFilmSheet(state, deck, viewModel)
}

@Composable
private fun DecisionCount(count: Int) {
    if (count == 0) return
    Row(
        Modifier.padding(end = 12.dp)
            .background(AppTheme.colors.surface, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painterResource(R.drawable.material_check_circle),
            null,
            Modifier.size(15.dp),
            tint = AppTheme.colors.swipeLike,
        )
        AppText(count.toString(), style = AppTheme.typography.button)
    }
}
