package com.example.film_app_mobile.components.room

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.JointRewardedAd
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.room.state.RoundOfferState
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun JointLimitActions(
    state: RoundOfferState,
    reward: (String) -> Unit,
    premium: () -> Unit,
    offerReward: Boolean,
    onLoading: (Boolean) -> Unit = {},
) {
    val activity = LocalActivity.current
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    if (loading && activity != null) {
        val ad = remember(activity) {
            JointRewardedAd(activity, reward) { success ->
                loading = false
                onLoading(false)
                failed = !success
            }
        }
        DisposableEffect(ad) { onDispose(ad::dispose) }
        LaunchedEffect(ad) {
            (activity.application as ClickerApplication).adsReady.await()
            ad.load()
        }
    }

    if (offerReward && state.adsEnabled) {
        if (failed) JointNote(stringResource(R.string.joint_reward_failed))
        JointButton(
            when {
                state.rewardId != null -> R.string.retry
                loading -> R.string.joint_reward_loading
                else -> R.string.joint_reward
            },
            enabled = !loading && !state.busy && activity != null,
        ) {
            val id = state.rewardId
            if (id != null) {
                reward(id)
            } else {
                failed = false
                loading = true
                onLoading(true)
            }
        }
    }
    if (offerReward || state.adsEnabled) {
        JointButton(
            R.string.joint_plan,
            icon = R.drawable.sheet_crown,
            enabled = !loading && !state.busy,
            background = if (offerReward) AppTheme.colors.gold.copy(alpha = .15f) else AppTheme.colors.gold,
            foreground = if (offerReward) AppTheme.colors.gold else AppTheme.colors.onGold,
        ) {
            premium()
        }
    }
}
