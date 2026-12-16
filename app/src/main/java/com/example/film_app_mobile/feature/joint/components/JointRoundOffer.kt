package com.example.film_app_mobile.feature.joint.components

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.JointRewardedAd
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.state.JointState

@Composable
internal fun JointRoundOffer(state: JointState, vm: JointViewModel, premium: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(AppTheme.colors.surface, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.catalog?.sessionsRemaining == null) {
            JointNote(stringResource(R.string.joint_quota_unknown))
            JointButton(R.string.retry, enabled = !state.busy) { vm.refresh() }
        } else {
            JointRoundHeader()
            JointLimitActions(state, vm, premium, offerReward = true)
        }
    }
}

@Composable
internal fun JointRoundHeader() {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(painterResource(R.drawable.joint_heart), null, Modifier.size(56.dp))
        AppText(
            stringResource(R.string.joint_limit),
            style = AppTheme.typography.title,
            textAlign = TextAlign.Center,
        )
        JointNote(stringResource(R.string.joint_reward_hint))
    }
}

@Composable
internal fun JointLimitActions(
    state: JointState,
    vm: JointViewModel,
    premium: () -> Unit,
    offerReward: Boolean,
    onLoading: (Boolean) -> Unit = {},
) {
    val activity = LocalActivity.current
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    if (loading && activity != null) {
        val ad = remember(activity) {
            JointRewardedAd(activity, vm::reward) { success ->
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

    if (offerReward) {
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
                vm.reward(id)
            } else {
                failed = false
                loading = true
                onLoading(true)
            }
        }
    }
    if (offerReward || state.catalog?.adsEnabled != false) {
        JointButton(
            R.string.joint_plan,
            icon = R.drawable.sheet_crown,
            enabled = !loading && !state.busy,
            background = if (offerReward) AppTheme.colors.gold.copy(alpha = .15f) else AppTheme.colors.gold,
            foreground = if (offerReward) AppTheme.colors.gold else AppTheme.colors.onGold,
        ) {
            vm.present(null)
            premium()
        }
    }
}
