package com.example.film_app_mobile.feature.home.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.home.JointEntryViewModel
import com.example.film_app_mobile.feature.home.botomSheets.JoinSheet

@Composable
internal fun JointEntry(
    type: ContentType,
    invitation: String?,
    consumed: () -> Unit,
    open: (ContentType) -> Unit,
    vm: JointEntryViewModel = hiltViewModel(),
) {
    val state by vm.viewState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(type) {
        vm.resume(type)
        onPauseOrDispose {}
    }
    LaunchedEffect(invitation) {
        if (invitation != null) {
            vm.editCode(invitation)
            consumed()
        }
    }
    JointCard(
        hasRoom = state.roomType != null,
        create = { open(state.roomType ?: type) },
        join = { vm.editCode("") },
    )
    JoinSheet(state = state, vm = vm, join = { vm.join(open) })
}
