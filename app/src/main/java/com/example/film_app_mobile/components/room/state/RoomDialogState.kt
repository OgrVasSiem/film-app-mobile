package com.example.film_app_mobile.components.room.state

import com.example.film_app_mobile.core.models.Film

internal enum class RoomPanel { HISTORY, CLOSE }

internal data class RoomDialogState(
    val panel: RoomPanel? = null,
    val detail: Film? = null,
)
