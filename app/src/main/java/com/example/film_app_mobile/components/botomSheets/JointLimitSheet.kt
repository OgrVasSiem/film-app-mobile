package com.example.film_app_mobile.components.botomSheets

import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.room.JointLimitActions
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.components.room.JointRoundHeader
import com.example.film_app_mobile.components.room.RoomFeedback
import com.example.film_app_mobile.components.room.state.RoundOfferState
import com.example.film_app_mobile.presentation.room.state.RoomLimit

@Composable
internal fun JointLimitSheet(
    limit: RoomLimit,
    state: RoundOfferState,
    error: Int?,
    dismiss: () -> Unit,
    reward: (String) -> Unit,
    premium: () -> Unit,
) {
    var loading by remember { mutableStateOf(false) }
    val title = when (limit) {
        RoomLimit.PREMIUM -> R.string.joint_premium_pack
        RoomLimit.PARTNER_LIMIT -> R.string.joint_partner_limit
        else -> null
    }
    AppBottomSheet(
        dismiss = dismiss,
        dismissEnabled = !loading && !state.busy,
        title = title?.let { stringResource(it) },
        subtitle = if (limit == RoomLimit.PREMIUM) stringResource(R.string.joint_benefits) else null,
    ) {
        if (limit == RoomLimit.LIMIT) JointRoundHeader()
        RoomFeedback(state.busy, error)
        if (limit == RoomLimit.PARTNER_LIMIT) {
            JointNote(stringResource(R.string.joint_join_limit))
        } else JointLimitActions(
            state = state,
            reward = reward,
            premium = {
                dismiss()
                premium()
            },
            offerReward = limit == RoomLimit.LIMIT,
            onLoading = { loading = it },
        )
    }
}
