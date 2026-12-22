package com.example.film_app_mobile.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.presentation.room.RoomSession
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@HiltViewModel
internal class RoomNavigationViewModel @Inject constructor(
    repo: JointRepository,
) : ViewModel() {
    val session = RoomSession(repo, viewModelScope)

    suspend fun observe(start: Page.RoomSetup) {
        session.start(start.type)
        session.resume()
        session.snapshot
            .map { it.room?.roomId }
            .distinctUntilChanged()
            .collectLatest { id ->
                if (id != null) session.observeRoom(id)
            }
    }
}
