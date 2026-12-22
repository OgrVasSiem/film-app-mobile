package com.example.film_app_mobile.feature.roomSetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.JointPack
import com.example.film_app_mobile.feature.roomSetup.state.RoomDraft
import com.example.film_app_mobile.feature.roomSetup.state.RoomMode
import com.example.film_app_mobile.feature.roomSetup.state.setupState
import com.example.film_app_mobile.presentation.room.RoomSession
import com.example.film_app_mobile.presentation.room.state.RoomLimit
import kotlinx.coroutines.flow.*

internal class RoomSetupViewModel(private val session: RoomSession) : ViewModel() {
    private val draft = MutableStateFlow(RoomDraft())
    val viewState = combine(session.snapshot, draft) { snapshot, form ->
        snapshot.setupState(form)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, session.snapshot.value.setupState(draft.value))

    fun mode(mode: RoomMode) = draft.update { it.copy(mode = mode) }
    fun size(size: Int) = draft.update { it.copy(size = size.coerceIn(3, 8)) }
    fun name(name: String) = draft.update { it.copy(name = name.trimStart().take(32)) }

    fun select(pack: JointPack?) {
        if (pack?.premium == true && session.repo.currentProfile?.premium != true) {
            session.limit(RoomLimit.PREMIUM)
        } else {
            draft.update { it.copy(packId = pack?.id) }
            session.clearError()
        }
    }

    fun selectType(type: ContentType) {
        if (session.snapshot.value.type == type || session.snapshot.value.busy) return
        draft.update { it.copy(packId = null) }
        session.selectType(type)
    }

    fun refresh() = session.refresh()

    fun create() = session.submit {
        val form = draft.value
        val before = session.snapshot.value.setupState(form)
        if (!before.canCreate) return@submit
        // The last round may have been spent on another device.
        session.catalog()
        val state = session.snapshot.value.setupState(form)
        if (!state.canCreate || state.type != before.type || state.selected != before.selected) return@submit
        val supportsModes = state.catalog?.dailyFreeRounds != null
        if (!supportsModes && form.mode != RoomMode.SWIPES) return@submit
        val capacity = form.capacity.takeIf { supportsModes }
        session.enter(session.repo.create(state.type, state.selected, capacity, form.guest))
    }
}
