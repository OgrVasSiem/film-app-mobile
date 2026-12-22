package com.example.film_app_mobile.components.room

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
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.room.state.RoundOfferState
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun JointRoundOffer(
    state: RoundOfferState,
    refresh: () -> Unit,
    reward: (String) -> Unit,
    premium: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(AppTheme.colors.surface, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.remaining == null) {
            JointNote(stringResource(R.string.joint_quota_unknown))
            JointButton(R.string.retry, enabled = !state.busy, click = refresh)
        } else {
            JointRoundHeader()
            JointLimitActions(state, reward, premium, offerReward = true)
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
