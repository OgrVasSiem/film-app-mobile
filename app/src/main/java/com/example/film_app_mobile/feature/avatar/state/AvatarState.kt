package com.example.film_app_mobile.feature.avatar.state

import android.graphics.Bitmap
import com.example.film_app_mobile.core.models.Avatar
import com.example.film_app_mobile.core.models.AvatarCrop
import com.example.film_app_mobile.presentation.RequestStatus

internal data class AvatarState(
    val current: String? = null,
    val url: String? = null,
    val choices: List<Avatar>? = null,
    val photo: Bitmap? = null,
    val crop: AvatarCrop = AvatarCrop(),
    val request: RequestStatus = RequestStatus.Idle,
    val saved: Boolean = false,
)
