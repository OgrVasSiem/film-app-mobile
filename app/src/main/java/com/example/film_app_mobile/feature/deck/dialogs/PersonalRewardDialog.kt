package com.example.film_app_mobile.feature.deck.dialogs

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.dialogs.AppAlertDialog
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.RewardVideoResult
import com.example.film_app_mobile.feature.deck.state.DeckReward
import com.example.film_app_mobile.presentation.RequestStatus
import kotlinx.coroutines.CancellationException

@Composable
internal fun PersonalRewardDialog(
    reward: DeckReward,
    request: RequestStatus,
    watch: () -> Unit,
    play: suspend (Activity) -> RewardVideoResult,
    finish: (RewardVideoResult) -> Unit,
    retry: () -> Unit,
    home: () -> Unit,
) {
    val activity = LocalActivity.current
    if (reward == DeckReward.VIDEO) {
        LaunchedEffect(activity) {
            try {
                finish(if (activity == null) RewardVideoResult.Unavailable else play(activity))
            } catch (cancelled: CancellationException) {
                finish(RewardVideoResult.Skipped)
                throw cancelled
            }
        }
    }

    val message = when (reward) {
        DeckReward.VIDEO -> R.string.for_you_video_loading
        DeckReward.UNAVAILABLE -> R.string.for_you_video_unavailable
        DeckReward.SKIPPED -> R.string.for_you_video_skipped
        DeckReward.SAVING, DeckReward.REFILLING -> if (request.error != null) {
            R.string.for_you_reward_retry
        } else R.string.for_you_loading
    }
    val busy = request.busy || reward == DeckReward.VIDEO
    AppAlertDialog(
        title = stringResource(R.string.home_evening),
        text = stringResource(message),
        icon = R.drawable.ic_block_play_14,
        dismiss = home,
        showDefaultAction = false,
    ) {
        Action(
            label = stringResource(if (reward.canWatch) R.string.for_you_reward else R.string.retry),
            enabled = !busy,
            busy = busy,
            action = if (reward.canWatch) watch else retry,
        )
        AppText(
            text = stringResource(R.string.pack_go_home),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = home)
                .padding(12.dp),
            style = AppTheme.typography.button,
            color = AppTheme.colors.accent,
        )
    }
}
