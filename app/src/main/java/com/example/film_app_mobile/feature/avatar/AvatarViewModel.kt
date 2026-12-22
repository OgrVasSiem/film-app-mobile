package com.example.film_app_mobile.feature.avatar

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.models.AvatarCrop
import com.example.film_app_mobile.data.image.encodeAvatar
import com.example.film_app_mobile.data.image.readPhoto
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.feature.avatar.state.AvatarState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class AvatarViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _viewState = MutableStateFlow(AvatarState())
    val viewState: StateFlow<AvatarState> = _viewState.asStateFlow()
    val request = ScreenRequest(viewModelScope) { status ->
        _viewState.update { it.copy(request = status) }
    }

    init {
        viewModelScope.launch {
            profiles.changes.collect { profile ->
                _viewState.update { it.copy(current = profile?.avatarId, url = profile?.avatarUrl) }
            }
        }
        request.run(autoRetry = true) {
            val choices = profiles.avatars()
            _viewState.update { it.copy(choices = choices) }
        }
    }

    fun select(id: String) = request.run {
        profiles.selectAvatar(id)
        _viewState.update { it.copy(saved = true) }
    }

    fun pick(uri: Uri?) {
        if (uri == null) return
        request.run {
            val photo = readPhoto(context.contentResolver, uri)
            _viewState.update { it.copy(photo = photo, crop = AvatarCrop()) }
        }
    }

    fun adjust(scale: Float, dx: Float, dy: Float) {
        _viewState.update { state ->
            val photo = state.photo ?: return@update state
            state.copy(crop = state.crop.adjust(photo.width, photo.height, scale, dx, dy))
        }
    }

    fun cancel() {
        if (request.status.busy) return
        request.reset()
        _viewState.update { it.copy(photo = null, crop = AvatarCrop()) }
    }

    fun upload() {
        val state = viewState.value
        val photo = state.photo ?: return
        request.run {
            profiles.uploadAvatar(encodeAvatar(photo, state.crop))
            _viewState.update { it.copy(saved = true, photo = null) }
        }
    }
}
