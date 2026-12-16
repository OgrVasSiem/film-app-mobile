package com.example.film_app_mobile.feature.joint

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.components.JointCard
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.joint.botomSheets.JointSheets
import com.example.film_app_mobile.feature.joint.state.JointSheet

@Composable
internal fun JointEntry(
    type: ContentType,
    invitation: String?,
    consumed: () -> Unit,
    open: (ContentType) -> Unit,
    openPremium: () -> Unit,
    vm: JointViewModel = hiltViewModel(),
) {
    val state by vm.viewState.collectAsStateWithLifecycle()
    LaunchedEffect(invitation) {
        if (invitation != null) {
            vm.editCode(invitation)
            vm.present(JointSheet.JOIN)
            consumed()
        }
    }
    JointCard(
        create = { open(type) },
        join = {
            vm.editCode("")
            vm.present(JointSheet.JOIN)
        },
    )
    if (state.sheet != null) {
        JointSheets(state, vm, openPremium, join = { vm.join(open) })
    }
}
