package com.example.film_app_mobile.feature.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.analytics.TrackScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.deck.components.DeckCarousel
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

@Composable
private fun StepHint(step: Int, wrong: Boolean) {
    val (icon, tint, title, text, rotation) =
        when (step) {
            0 ->
                Quint(
                    R.drawable.decision_heart,
                    AppTheme.colors.swipeLike,
                    R.string.onboarding_step1_title,
                    R.string.onboarding_step1_text,
                    0f,
                )
            1 ->
                Quint(
                    R.drawable.decision_cross,
                    AppTheme.colors.swipeDislike,
                    R.string.onboarding_step2_title,
                    R.string.onboarding_step2_text,
                    180f,
                )
            2 ->
                Quint(
                    R.drawable.decision_eye,
                    AppTheme.colors.accent,
                    R.string.onboarding_step3_title,
                    R.string.onboarding_step3_text,
                    90f,
                )
            else ->
                Quint(
                    R.drawable.material_schedule,
                    AppTheme.colors.later,
                    R.string.onboarding_step4_title,
                    R.string.onboarding_step4_text,
                    270f,
                )
        }
    val pulse by
        rememberInfiniteTransition(label = "hint").animateFloat(
            0f,
            1f,
            infiniteRepeatable(tween(900), RepeatMode.Restart),
            label = "pulse",
        )
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppTheme.colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(44.dp).background(tint.copy(alpha = .16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), null, Modifier.size(22.dp), tint = tint)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AppText(stringResource(title), style = AppTheme.typography.button)
                AppText(
                    stringResource(text),
                    style = AppTheme.typography.body,
                    color = AppTheme.colors.textPrimary.copy(alpha = .8f),
                )
            }
            Icon(
                painterResource(R.drawable.material_arrow_forward),
                null,
                Modifier.size(26.dp)
                    .rotate(rotation)
                    .offset(
                        x = if (rotation == 90f || rotation == 270f) 0.dp
                              else (pulse * 8).dp * if (rotation == 180f) -1 else 1,
                        y = when (rotation) {
                            90f -> (pulse * 8).dp
                            270f -> -(pulse * 8).dp
                            else -> 0.dp
                        },
                    ),
                tint = tint,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            repeat(4) { index ->
                Box(
                    Modifier.size(8.dp)
                        .background(
                            if (index <= step) tint else AppTheme.colors.border,
                            CircleShape,
                        )
                )
            }
        }
        if (wrong)
            AppText(
                stringResource(R.string.onboarding_wrong),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.swipeDislike,
            )
    }
}

private data class Quint(
    val icon: Int,
    val tint: Color,
    val title: Int,
    val text: Int,
    val rotation: Float,
)
