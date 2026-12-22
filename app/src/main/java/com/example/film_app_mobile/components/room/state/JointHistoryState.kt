package com.example.film_app_mobile.components.room.state

import com.example.film_app_mobile.core.models.Film

internal data class JointHistoryState(
    val roomId: Long? = null,
    val films: List<Film> = emptyList(),
    val loading: Boolean = false,
    val error: Int? = null,
)
