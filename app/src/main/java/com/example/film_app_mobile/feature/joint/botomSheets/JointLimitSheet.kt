package com.example.film_app_mobile.feature.joint.botomSheets

import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppBottomSheet
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.components.JointLimitActions
import com.example.film_app_mobile.feature.joint.components.JointRoundHeader
import com.example.film_app_mobile.feature.joint.state.JointSheet
import com.example.film_app_mobile.feature.joint.state.JointState

@Composable
internal fun JointLimitSheet(state: JointState, vm: JointViewModel, premium: () -> Unit) {
    var loading by remember { mutableStateOf(false) }
    val title = when (state.sheet) {
        JointSheet.PREMIUM -> R.string.joint_premium_pack
        JointSheet.PARTNER_LIMIT -> R.string.joint_partner_limit
        else -> null
    }
    AppBottomSheet(
        dismiss = { if (!loading) vm.dismiss() },
        title = title?.let { stringResource(it) },
        subtitle = title?.let { stringResource(R.string.joint_benefits) },
    ) {
        if (state.sheet == JointSheet.LIMIT) JointRoundHeader()
        Feedback(state)
        JointLimitActions(
            state = state,
            vm = vm,
            premium = premium,
            offerReward = state.sheet == JointSheet.LIMIT,
            onLoading = { loading = it },
        )
    }
}
