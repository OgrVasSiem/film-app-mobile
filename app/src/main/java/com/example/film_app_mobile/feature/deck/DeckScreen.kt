package com.example.film_app_mobile.feature.deck

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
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
import com.example.film_app_mobile.data.mapper.*
import com.example.film_app_mobile.feature.deck.botomSheets.DeckFilmSheet
import com.example.film_app_mobile.feature.deck.components.DeckCarousel
import com.example.film_app_mobile.feature.deck.components.PackCompletion
import com.example.film_app_mobile.feature.deck.state.DeckState

@Composable
internal fun DeckRoute(
    deck: DeckSource,
    back: () -> Unit,
    viewModel: DeckViewModel = hiltViewModel(),
    home: () -> Unit = back,
    adsEnabled: Boolean = false,
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    key(state.contentType) { DeckScreen(deck, back, home, adsEnabled, viewModel, state) }
}

@Composable
private fun DeckScreen(
    deck: DeckSource,
    back: () -> Unit,
    home: () -> Unit,
    adsEnabled: Boolean,
    viewModel: DeckViewModel,
    state: DeckState,
) {
    val type = state.contentType ?: com.example.film_app_mobile.core.models.ContentType.FILM
    val busy = state.request.busy

    LifecycleResumeEffect(viewModel, type) {
        viewModel.load(type, deck)
        onPauseOrDispose {}
    }

    val title =
        when (deck) {
            DeckSource.Personal -> stringResource(R.string.home_evening)
            is DeckSource.Editorial ->
                state.catalog?.packs?.find { it.id == deck.packId }?.title.orEmpty()

            is DeckSource.Periodic ->
                state.catalog
                    ?.sections
                    ?.firstOrNull { it.key == deck.period.name }
                    ?.title
                    ?.takeIf { it.isNotBlank() } ?: stringResource(deck.period.title)
        }
    val premiumDeck =
        (deck as? DeckSource.Editorial)?.let { source ->
            state.catalog?.packs?.find { it.id == source.packId }?.premium
        } == true
    androidx.activity.compose.BackHandler {
        if (!state.completed) back()
    }
    PackCompletion(state = state, adsEnabled = adsEnabled, home = home)

    CatalogDeadline(
        if (deck == DeckSource.Personal)
            state.personalSection?.takeIf { it.state == "EXHAUSTED" }?.nextRefreshAt
        else
            state.catalog
                ?.sections
                ?.find { it.key == (deck as? DeckSource.Periodic)?.period?.name }
                ?.nextRefreshAt,
        { state.request.busy },
    ) {
        viewModel.load(type = type, deck = deck)
    }

    RequestFeedback(state.request, viewModel.request::retry, state.cards.isNotEmpty()) {
        DeckFilmSheet(
            type = type,
            film = state.detail,
            decide = { id, target -> viewModel.choose(type, deck, id, target) },
        ) {
            viewModel.dismissDetails()
        }

        val visibleCards = remember(state.cards) { state.cards.take(3).map { it.ui() } }
        var downward by remember(state.cards.firstOrNull()?.id) { mutableFloatStateOf(0f) }
        var drag by remember(state.cards.firstOrNull()?.id) { mutableFloatStateOf(0f) }
        val background =
            lerp(
                AppTheme.colors.background,
                if (downward > 0f) AppTheme.colors.watched
                else if (drag > 0f) AppTheme.colors.swipeLike else AppTheme.colors.swipeDislike,
                maxOf(downward, kotlin.math.abs(drag)).coerceIn(0f, 1f) * .28f,
            )

        Scaffold(
            containerColor = background,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                Box(Modifier.background(AppTheme.colors.background).statusBarsPadding()) {
                    AppTopBar(
                        title,
                        background = AppTheme.colors.background,
                        subtitle =
                            if (
                                deck == DeckSource.Personal &&
                                    state.personalSection?.state == "READY"
                            )
                                stringResource(
                                    R.string.personal_remaining,
                                    state.personalSection?.availableCount ?: 0,
                                )
                            else if (state.cards.isNotEmpty())
                                stringResource(
                                    R.string.deck_progress,
                                    state.sessionDecisions + 1,
                                    state.openingCount ?: (state.sessionDecisions + state.cards.size).toLong(),
                                )
                            else null,
                        back = { if (!state.completed) back() },
                        action = {
                            if (state.sessionDecisions > 0)
                                Row(
                                    Modifier.padding(end = 12.dp)
                                        .background(
                                            AppTheme.colors.surface,
                                            androidx.compose.foundation.shape.CircleShape,
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    androidx.compose.material3.Icon(
                                        androidx.compose.ui.res.painterResource(
                                            R.drawable.material_check_circle
                                        ),
                                        null,
                                        Modifier.size(15.dp),
                                        tint = AppTheme.colors.swipeLike,
                                    )
                                    AppText(
                                        state.sessionDecisions.toString(),
                                        style = AppTheme.typography.button,
                                        color = AppTheme.colors.textPrimary,
                                    )
                                }
                        },
                    )
                }
            },
        ) { pad ->
            Column(modifier = Modifier.fillMaxSize().padding(pad)) {
                if (state.cards.isNotEmpty()) {
                    DeckCarousel(
                        cards = visibleCards,
                        busy = busy,
                        modifier = Modifier.fillMaxWidth().weight(1f).testTag("swipe-deck"),
                        type = type,
                        premium = premiumDeck,
                        downwardProgress = { downward = it },
                        progress = { drag = it },
                        openDetail = { viewModel.details(type, it) },
                    ) { f, target, reject ->
                        viewModel.choose(
                            type = type,
                            deck = deck,
                            id = f.id,
                            target = target,
                            reject = reject,
                        )
                    }

                    if (
                        state.cards.size <= 3 &&
                            state.cursor != null &&
                            !busy &&
                            state.request.error == null
                    ) {
                        SideEffect { viewModel.more(type, deck) }
                    }
                } else if (
                    deck == DeckSource.Personal &&
                        state.personalSection?.state in setOf("EXHAUSTED", "NEEDS_SELECTION")
                ) {
                    PersonalDeckStatus(requireNotNull(state.personalSection))
                } else if (
                    (busy ||
                        state.request ==
                            com.example.film_app_mobile.presentation.RequestStatus.Idle) &&
                        !state.completed
                ) {
                    ContentSlot(Modifier.weight(1f))
                    Spacer(Modifier.height(88.dp))
                } else if (!state.completed)
                    AppText(
                        stringResource(
                            when (state.deckState) {
                                "NEEDS_SELECTION" -> R.string.recommendations_need_selection
                                else -> R.string.empty_list
                            }
                        ),
                        Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
            }
        }
        // Block all input between the last swipe and the interstitial so no action slips through.
        if (state.completed) {
            Box(
                Modifier.fillMaxSize()
                    .background(background)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = AppTheme.colors.accent
                )
            }
        }
    }
}
