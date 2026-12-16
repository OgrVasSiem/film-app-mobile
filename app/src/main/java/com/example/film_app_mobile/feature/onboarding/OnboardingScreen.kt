package com.example.film_app_mobile.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.analytics.TrackScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.feature.onboarding.components.StepHint
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.components.deck.DeckCarousel
import kotlinx.coroutines.delay

@Composable
internal fun OnboardingRoute(
    viewModel: OnboardingViewModel = hiltViewModel(),
    done: () -> Unit,
) {
    TrackScreen("onboarding")
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.wrong) {
        if (state.wrong) {
            delay(1600)
            viewModel.clearWrong()
        }
    }
    LaunchedEffect(state.step) {
        if (state.step >= 4) done()
    }
    var horizontal by remember(state.step) { mutableFloatStateOf(0f) }
    var downward by remember(state.step) { mutableFloatStateOf(0f) }
    val tint = when {
        downward > 0f -> AppTheme.colors.watched
        downward < 0f -> AppTheme.colors.later
        horizontal > 0f -> AppTheme.colors.swipeLike
        else -> AppTheme.colors.swipeDislike
    }
    val background = lerp(
        AppTheme.colors.background,
        tint,
        maxOf(abs(horizontal), abs(downward)).coerceIn(0f, 1f) * .22f,
    )
    Box(Modifier.fillMaxSize().background(background)) {
        Scaffold(
            containerColor = background,
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.onboarding_title),
                    background = background,
                    action = {
                        AppText(
                            stringResource(R.string.onboarding_skip),
                            Modifier.clickable(
                                    role = androidx.compose.ui.semantics.Role.Button,
                                    onClick = done,
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            style = AppTheme.typography.button,
                            color = AppTheme.colors.accent,
                        )
                    },
                )
            },
        ) { pad ->
            Column(
                Modifier.fillMaxSize()
                    .padding(pad)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    state.step >= 4 -> ContentSlot(Modifier.fillMaxWidth().weight(1f))
                    state.connectionFailed || state.loading -> ContentSlot(Modifier.fillMaxWidth().weight(1f))
                    state.failed || state.cards.isEmpty() ->
                        Column(
                            Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppText(
                                stringResource(R.string.request_error),
                                color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                            )
                            Action(stringResource(R.string.retry), true, viewModel::load)
                        }
                    else -> {
                        DeckCarousel(
                            cards = state.cards,
                            busy = false,
                            progress = { horizontal = it },
                            downwardProgress = { downward = it },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                                .testTag("onboarding-carousel"),
                            type = state.type ?: ContentType.FILM,
                            openDetail = null,
                        ) { film, target, reject ->
                            viewModel.choose(film, target, reject)
                        }
                        StepHint(step = state.step, wrong = state.wrong)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        com.example.film_app_mobile.components.ConnectionBadge(
            visible = state.connectionFailed && !com.example.film_app_mobile.components.LocalOffline.current,
            retry = viewModel::load.takeUnless { state.loading },
        )
    }
}
