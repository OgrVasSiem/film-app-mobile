package com.example.film_app_mobile.feature.phoneTransfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.feature.phoneTransfer.state.transferState
import com.example.film_app_mobile.presentation.room.RoomSession
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class PhoneTransferViewModel(private val session: RoomSession) : ViewModel() {
    val viewState = session.snapshot
        .map { it.transferState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, session.snapshot.value.transferState())

    fun ready() {
        if (!viewState.value.offline) session.ready()
    }
}
